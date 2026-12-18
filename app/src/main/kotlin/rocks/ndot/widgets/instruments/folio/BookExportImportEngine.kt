package rocks.ndot.widgets.instruments.folio

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import rocks.ndot.widgets.instruments.trace.TraceLedger
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.abs

/**
 * Universal Book Library Export, Migration & Full Archive Engine.
 *
 * Implements:
 * 1. Exact 31-Column Official Goodreads CSV Exporter (Universal migration to Bookmory, Slowread, StoryGraph, etc.)
 * 2. Exact 23-Column Official StoryGraph CSV Exporter (Preserves start-to-finish date ranges)
 * 3. Granular Reading Sessions CSV Exporter (Every historical timed and manual sitting)
 * 4. Complete Portable Library Archive (.ZIP) bundling Goodreads CSV, StoryGraph CSV, Sessions CSV,
 *    lossless JSON database, and all offline book covers under covers/
 * 5. Universal Importer auto-detecting Goodreads CSV, StoryGraph CSV, Bookmory/generic CSV, or Mezura ZIP/JSON
 * 6. Asynchronous cover fetcher for newly imported books missing offline artwork.
 */
object BookExportImportEngine {

    private const val TAG = "BookExportImport"

    // =========================================================================
    // RFC 4180 CSV UTILITIES
    // =========================================================================

    fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    fun parseCsv(csvText: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentCell = StringBuilder()
        var inQuotes = false
        var i = 0
        // Strip UTF-8 BOM if present
        val cleanText = if (csvText.startsWith("\uFEFF")) csvText.substring(1) else csvText
        val len = cleanText.length

        while (i < len) {
            val c = cleanText[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < len && cleanText[i + 1] == '"') {
                        currentCell.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentCell.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentCell.toString())
                        currentCell.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < len && cleanText[i + 1] == '\n') {
                            i++
                        }
                        currentRow.add(currentCell.toString())
                        currentCell.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentCell.toString())
                        currentCell.setLength(0)
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentCell.append(c)
                }
            }
            i++
        }
        if (currentCell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentCell.toString())
            rows.add(currentRow)
        }
        return rows
    }

    private fun cleanIsbn(raw: String?): String {
        if (raw == null) return ""
        return raw.replace(Regex("[^0-9Xx]"), "").trim().uppercase()
    }

    private fun formatGoodreadsIsbnCell(isbn: String?): String {
        val clean = cleanIsbn(isbn)
        return if (clean.isNotEmpty()) {
            "\"=\"\"$clean\"\"\""
        } else {
            "\"=\"\"\"\""
        }
    }

    private fun formatYyyyMmDd(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return ""
        val dt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        return dt.format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.ENGLISH))
    }

    private fun parseDateToEpochMillis(dateStr: String?): Long? {
        if (dateStr.isNullOrBlank()) return null
        val clean = dateStr.trim().replace('-', '/').replace('.', '/')
        val patterns = listOf(
            "yyyy/MM/dd",
            "yyyy/M/d",
            "MM/dd/yyyy",
            "M/d/yyyy",
            "dd/MM/yyyy",
            "d/M/yyyy"
        )
        for (pat in patterns) {
            try {
                val formatter = DateTimeFormatter.ofPattern(pat, Locale.ENGLISH)
                val ld = LocalDate.parse(clean, formatter)
                return ld.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (_: Exception) {}
        }
        return null
    }

    // =========================================================================
    // 1. OFFICIAL GOODREADS CSV EXPORTER
    // =========================================================================

    const val GOODREADS_HEADER = "Book Id,Title,Author,Author l-f,Additional Authors,ISBN,ISBN13,My Rating,Average Rating,Publisher,Binding,Number of Pages,Year Published,Original Publication Year,Date Read,Date Added,Bookshelves,Bookshelves with positions,Exclusive Shelf,My Review,Spoiler,Private Notes,Read Count,Recommended For,Recommended By,Owned Copies,Original Purchase Date,Original Purchase Location,Condition,Condition Description,BCID"

    fun exportGoodreadsCsv(
        books: List<BookItem>,
        sessions: List<ReadingSessionLog>
    ): String {
        val sb = StringBuilder()
        sb.append(GOODREADS_HEADER).append("\n")

        val sessionsByBook = sessions.groupBy { it.bookId }

        books.forEach { b ->
            val bookId = abs(b.id.hashCode()).toString()
            val title = escapeCsv(b.title)

            // Author formatting
            val authors = b.author.split(Regex("[,;& ও]")).map { it.trim() }.filter { it.isNotEmpty() }
            val primaryAuthor = authors.firstOrNull() ?: b.author
            val author = escapeCsv(primaryAuthor)

            // Author l-f
            val authorLf = if (!primaryAuthor.contains(",") && primaryAuthor.contains(" ")) {
                val parts = primaryAuthor.split(" ").filter { it.isNotEmpty() }
                val last = parts.last()
                val first = parts.dropLast(1).joinToString(" ")
                escapeCsv("$last, $first")
            } else {
                escapeCsv(primaryAuthor)
            }

            val additionalAuthors = if (authors.size > 1) {
                escapeCsv(authors.drop(1).joinToString(", "))
            } else ""

            val rawIsbn = cleanIsbn(b.isbn)
            val isbn10Cell = if (rawIsbn.length == 10) formatGoodreadsIsbnCell(rawIsbn) else "\"=\"\"\"\""
            val isbn13Cell = if (rawIsbn.length == 13) formatGoodreadsIsbnCell(rawIsbn) else formatGoodreadsIsbnCell(rawIsbn)

            val rating = if (b.isCompletedBook && b.rating > 0) b.rating.toString() else "0"
            val avgRating = if (b.rating > 0) String.format(Locale.US, "%.2f", b.rating.toDouble()) else "0.00"
            val publisher = escapeCsv(b.publisher.orEmpty())
            val binding = if (b.trackMode == BookTrackMode.PERCENTAGE) "Kindle Edition" else "Paperback"
            val numPages = if (b.totalPages > 0) b.totalPages.toString() else ""
            val yearPub = b.publishedYear.orEmpty()
            val origYear = b.publishedYear.orEmpty()

            val dateRead = if (b.isCompletedBook) formatYyyyMmDd(b.finishedEpochMillis ?: b.lastReadEpochMillis) else ""
            val dateAdded = formatYyyyMmDd(b.startedEpochMillis)

            val shelvesList = b.categories.map { it.trim().lowercase().replace(' ', '-') }
            val bookshelves = escapeCsv(shelvesList.joinToString(", "))
            val bookshelvesWithPos = ""

            val exclusiveShelf = when {
                b.isCompletedBook -> "read"
                b.currentPage > 0 -> "currently-reading"
                else -> "to-read"
            }

            val review = escapeCsv(b.review.orEmpty())
            val spoiler = ""

            // Rich Mezura metadata preservation in Private Notes
            val bookSessions = sessionsByBook[b.id].orEmpty()
            val totalMins = bookSessions.sumOf { it.durationMinutes }
            val coverRemote = b.coverRemoteUrl?.trim().orEmpty()
            val coverPart = if (coverRemote.isNotEmpty()) " | Cover: $coverRemote" else ""
            val notesStr = "Mezura Stats — Progress: ${b.currentPage}/${b.totalPages} (${b.currentPercent}%) | Reading Time: ${totalMins}m | Started: $dateAdded | Sessions: ${bookSessions.size}$coverPart"
            val privateNotes = escapeCsv(notesStr)

            val readCount = if (b.isCompletedBook) "1" else "0"
            val recommendedFor = ""
            val recommendedBy = ""
            val ownedCopies = "0"
            val origPurchaseDate = ""
            val origPurchaseLoc = ""
            val condition = ""
            val condDesc = ""
            val bcid = ""

            val row = listOf(
                bookId, title, author, authorLf, additionalAuthors,
                isbn10Cell, isbn13Cell, rating, avgRating, publisher,
                binding, numPages, yearPub, origYear, dateRead,
                dateAdded, bookshelves, bookshelvesWithPos, exclusiveShelf,
                review, spoiler, privateNotes, readCount, recommendedFor,
                recommendedBy, ownedCopies, origPurchaseDate, origPurchaseLoc,
                condition, condDesc, bcid
            ).joinToString(",")

            sb.append(row).append("\n")
        }

        return sb.toString()
    }

    // =========================================================================
    // 2. OFFICIAL STORYGRAPH CSV EXPORTER
    // =========================================================================

    const val STORYGRAPH_HEADER = "Title,Authors,Contributors,ISBN/UID,Format,Read Status,Date Added,Last Date Read,Dates Read,Read Count,Moods,Pace,Character- or Plot-Driven?,Strong Character Development?,Loveable Characters?,Diverse Characters?,Flawed Characters?,Star Rating,Review,Content Warnings,Content Warning Description,Tags,Owned?"

    fun exportStoryGraphCsv(
        books: List<BookItem>
    ): String {
        val sb = StringBuilder()
        sb.append(STORYGRAPH_HEADER).append("\n")

        books.forEach { b ->
            val title = escapeCsv(b.title)
            val authors = escapeCsv(b.author)
            val contributors = ""
            val isbn = cleanIsbn(b.isbn)
            val format = if (b.trackMode == BookTrackMode.PERCENTAGE) "digital" else "paperback"

            val readStatus = when {
                b.isCompletedBook -> "read"
                b.status == BookStatus.WISHLIST -> "to-read"
                b.currentPage > 0 -> "currently-reading"
                else -> "to-read"
            }

            val dateAdded = formatYyyyMmDd(b.startedEpochMillis)
            val lastDateRead = if (b.isCompletedBook || b.currentPage > 0) {
                formatYyyyMmDd(b.finishedEpochMillis ?: b.lastReadEpochMillis)
            } else ""

            val datesRead = when {
                b.isCompletedBook -> {
                    val finish = formatYyyyMmDd(b.finishedEpochMillis ?: b.lastReadEpochMillis)
                    if (dateAdded.isNotEmpty() && finish.isNotEmpty()) "$dateAdded-$finish" else finish
                }
                b.currentPage > 0 -> dateAdded
                else -> ""
            }

            val readCount = if (b.isCompletedBook) "1" else "0"
            val moods = ""
            val pace = ""
            val charPlot = ""
            val strongChar = ""
            val loveable = ""
            val diverse = ""
            val flawed = ""
            val starRating = if (b.rating > 0) b.rating.toString() else ""
            val review = escapeCsv(b.review.orEmpty())
            val contentWarnings = ""
            val contentWarningDesc = ""
            val tags = escapeCsv(b.categories.joinToString(", "))
            val owned = "Yes"

            val row = listOf(
                title, authors, contributors, isbn, format, readStatus,
                dateAdded, lastDateRead, datesRead, readCount, moods,
                pace, charPlot, strongChar, loveable, diverse, flawed,
                starRating, review, contentWarnings, contentWarningDesc,
                tags, owned
            ).joinToString(",")

            sb.append(row).append("\n")
        }

        return sb.toString()
    }

    // =========================================================================
    // 3. GRANULAR READING SESSIONS CSV EXPORTER
    // =========================================================================

    const val SESSIONS_HEADER = "Session ID,Date,Start Time,End Time,Book ID,Book Title,Author,ISBN13,Tracking Mode,Start Page,End Page,Pages Read,Progress Percent,Duration Minutes,Pace (Pages/Hr),Source"

    fun exportReadingSessionsCsv(
        books: List<BookItem>,
        sessions: List<ReadingSessionLog>
    ): String {
        val sb = StringBuilder()
        sb.append(SESSIONS_HEADER).append("\n")

        val bookMap = books.associateBy { it.id }
        val zone = ZoneId.systemDefault()
        val dateFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

        sessions.sortedByDescending { it.timestampMillis }.forEach { s ->
            val book = bookMap[s.bookId]
            val endInstant = Instant.ofEpochMilli(s.timestampMillis)
            val startInstant = Instant.ofEpochMilli(s.timestampMillis - (s.durationMinutes * 60_000L).coerceAtLeast(0L))

            val dateStr = endInstant.atZone(zone).toLocalDate().format(dateFmt)
            val startTimeStr = startInstant.atZone(zone).toLocalTime().format(timeFmt)
            val endTimeStr = endInstant.atZone(zone).toLocalTime().format(timeFmt)

            val bookTitle = escapeCsv(book?.title ?: "Unknown Book")
            val bookAuthor = escapeCsv(book?.author ?: "")
            val isbn13 = cleanIsbn(book?.isbn)
            val trackMode = book?.trackMode?.name ?: BookTrackMode.PAGES.name

            val pctStr = if (book != null && book.totalPages > 0) {
                "${(s.endPage * 100 / book.totalPages).coerceIn(0, 100)}%"
            } else ""

            val pace = if (s.durationMinutes > 0) {
                String.format(Locale.US, "%.1f", (s.pagesRead.toDouble() / s.durationMinutes.toDouble()) * 60.0)
            } else "0.0"

            val source = if (s.manuallyLogged) "Manual" else "The Counter"

            val row = listOf(
                s.id, dateStr, startTimeStr, endTimeStr, s.bookId,
                bookTitle, bookAuthor, isbn13, trackMode,
                s.startPage.toString(), s.endPage.toString(), s.pagesRead.toString(),
                pctStr, s.durationMinutes.toString(), pace, source
            ).joinToString(",")

            sb.append(row).append("\n")
        }

        return sb.toString()
    }

    // =========================================================================
    // 4. COMPLETE PORTABLE LIBRARY ARCHIVE ZIP EXPORTER
    // =========================================================================

    suspend fun exportFullLibraryArchiveZip(
        context: Context,
        outputStream: OutputStream
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val books = BookStore.loadAll(context)
            val sessions = BookStore.loadSessions(context)

            ZipOutputStream(BufferedOutputStream(outputStream)).use { zipOut ->
                // 1. goodreads_library_export.csv
                val goodreadsCsv = exportGoodreadsCsv(books, sessions)
                addTextEntryToZip("goodreads_library_export.csv", goodreadsCsv, zipOut)

                // 2. storygraph_export.csv
                val storyGraphCsv = exportStoryGraphCsv(books)
                addTextEntryToZip("storygraph_export.csv", storyGraphCsv, zipOut)

                // 3. mezura_reading_sessions.csv
                val sessionsCsv = exportReadingSessionsCsv(books, sessions)
                addTextEntryToZip("mezura_reading_sessions.csv", sessionsCsv, zipOut)

                // 4. mezura_library_full.json
                val fullJson = buildFullDatabaseJson(books, sessions)
                addTextEntryToZip("mezura_library_full.json", fullJson, zipOut)

                // 5. Covers and covers_manifest.csv
                val manifestSb = StringBuilder()
                manifestSb.append("Book ID,Title,ISBN13,Remote Cover URL,Archive Cover Filename\n")

                books.forEach { b ->
                    val coverFile = b.resolveCoverFile(context)
                    if (coverFile != null && coverFile.exists() && coverFile.isFile) {
                        val safeTitle = b.title.replace(Regex("[^a-zA-Z0-9_\\-\\.]"), "_").take(36)
                        val ext = if (coverFile.name.endsWith(".png", ignoreCase = true)) ".png" else ".jpg"
                        val archiveCoverPath = "covers/${b.id}_$safeTitle$ext"

                        addFileToZip(coverFile, archiveCoverPath, zipOut)
                        manifestSb.append("${b.id},${escapeCsv(b.title)},${cleanIsbn(b.isbn)},${escapeCsv(b.coverRemoteUrl.orEmpty())},$archiveCoverPath\n")
                    } else {
                        manifestSb.append("${b.id},${escapeCsv(b.title)},${cleanIsbn(b.isbn)},${escapeCsv(b.coverRemoteUrl.orEmpty())},\n")
                    }
                }

                addTextEntryToZip("covers_manifest.csv", manifestSb.toString(), zipOut)
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create full archive zip", e)
            false
        }
    }

    private fun addTextEntryToZip(entryName: String, content: String, zipOut: ZipOutputStream) {
        val entry = ZipEntry(entryName)
        zipOut.putNextEntry(entry)
        zipOut.write(content.toByteArray(Charsets.UTF_8))
        zipOut.closeEntry()
    }

    private fun addFileToZip(file: File, entryName: String, zipOut: ZipOutputStream) {
        FileInputStream(file).use { fis ->
            val entry = ZipEntry(entryName)
            zipOut.putNextEntry(entry)
            val buffer = ByteArray(8192)
            var len: Int
            while (fis.read(buffer).also { len = it } > 0) {
                zipOut.write(buffer, 0, len)
            }
            zipOut.closeEntry()
        }
    }

    private fun buildFullDatabaseJson(books: List<BookItem>, sessions: List<ReadingSessionLog>): String {
        val root = JSONObject()
        root.put("version", "1.0.13")
        root.put("exportedAtMillis", System.currentTimeMillis())

        val booksArr = JSONArray()
        books.forEach { b ->
            val bObj = JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("author", b.author)
                put("totalPages", b.totalPages)
                put("currentPage", b.currentPage)
                put("categories", JSONArray(b.categories))
                put("rating", b.rating)
                put("booklyUnfinished", b.booklyUnfinished)
                put("startedEpochMillis", b.startedEpochMillis)
                put("finishedEpochMillis", b.finishedEpochMillis ?: JSONObject.NULL)
                put("status", b.status.name)
                put("trackMode", b.trackMode.name)
                put("lastReadEpochMillis", b.lastReadEpochMillis)
                put("isbn", b.isbn ?: JSONObject.NULL)
                put("publisher", b.publisher ?: JSONObject.NULL)
                put("publishedYear", b.publishedYear ?: JSONObject.NULL)
                put("review", b.review ?: JSONObject.NULL)
                put("coverRemoteUrl", b.coverRemoteUrl ?: JSONObject.NULL)
            }
            booksArr.put(bObj)
        }
        root.put("books", booksArr)

        val sessionsArr = JSONArray()
        sessions.forEach { s ->
            val sObj = JSONObject().apply {
                put("id", s.id)
                put("bookId", s.bookId)
                put("timestampMillis", s.timestampMillis)
                put("startPage", s.startPage)
                put("endPage", s.endPage)
                put("pagesRead", s.pagesRead)
                put("durationMinutes", s.durationMinutes)
                put("note", s.note)
                put("manuallyLogged", s.manuallyLogged)
            }
            sessionsArr.put(sObj)
        }
        root.put("sessions", sessionsArr)

        return root.toString(2)
    }

    // =========================================================================
    // 5. DELIVERY HELPERS (SAVE VIA SAF & SHARE VIA FILEPROVIDER)
    // =========================================================================

    suspend fun exportTextToUri(context: Context, destinationUri: Uri, content: String): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(destinationUri)?.use { os ->
                os.write(content.toByteArray(Charsets.UTF_8))
                os.flush()
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write text to uri", e)
            false
        }
    }

    suspend fun exportZipToUri(context: Context, destinationUri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val os = context.contentResolver.openOutputStream(destinationUri) ?: return@withContext false
            exportFullLibraryArchiveZip(context, os)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write zip to uri", e)
            false
        }
    }

    fun shareCsvFile(context: Context, fileName: String, content: String, chooserTitle: String) {
        try {
            val cacheDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
            val file = File(cacheDir, fileName)
            file.writeText(content, Charsets.UTF_8)

            val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share CSV", e)
        }
    }

    fun shareZipArchive(context: Context, chooserTitle: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
                val fileName = "mezura_reading_archive_$stamp.zip"
                val cacheDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
                val file = File(cacheDir, fileName)

                FileOutputStream(file).use { fos ->
                    exportFullLibraryArchiveZip(context, fos)
                }

                val contentUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to share ZIP archive", e)
            }
        }
    }

    // =========================================================================
    // 6. UNIVERSAL LIBRARY IMPORTER
    // =========================================================================

    data class ImportSummary(
        val totalImported: Int = 0,
        val newBooks: Int = 0,
        val updatedBooks: Int = 0,
        val missingCovers: List<BookItem> = emptyList()
    )

    suspend fun importLibrary(
        context: Context,
        sourceUri: Uri
    ): ImportSummary = withContext(Dispatchers.IO) {
        try {
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(sourceUri)?.lowercase().orEmpty()
            val fileName = getFileNameFromUri(context, sourceUri).lowercase()

            val isZip = mimeType.contains("zip") || fileName.endsWith(".zip")

            if (isZip) {
                return@withContext importFromZip(context, sourceUri)
            }

            val text = contentResolver.openInputStream(sourceUri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (text.isBlank()) return@withContext ImportSummary()

            if (text.trimStart().startsWith("{")) {
                // JSON format
                return@withContext importFromJson(context, text)
            } else {
                // CSV format
                return@withContext importFromCsv(context, text)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to import library", e)
            ImportSummary()
        }
    }

    private suspend fun importFromZip(context: Context, sourceUri: Uri): ImportSummary = withContext(Dispatchers.IO) {
        val coversDir = File(context.filesDir, "folio_covers").apply { mkdirs() }
        var fullJsonText: String? = null
        var csvText: String? = null
        val buffer = ByteArray(8192)

        context.contentResolver.openInputStream(sourceUri)?.let { ins ->
            ZipInputStream(BufferedInputStream(ins)).use { zipIn ->
                var entry = zipIn.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        when {
                            name == "mezura_library_full.json" || name == "folio_store.json" || name.substringAfterLast('/').equals("Mezura_And_Bookly_Master_Import.json", ignoreCase = true) -> {
                                fullJsonText = zipIn.bufferedReader(Charsets.UTF_8).readText()
                            }
                            name == "goodreads_library_export.csv" || name == "storygraph_export.csv" -> {
                                if (csvText == null) {
                                    csvText = zipIn.bufferedReader(Charsets.UTF_8).readText()
                                }
                            }
                            name.startsWith("covers/") || name.startsWith("folio_covers/") -> {
                                val outFileName = name.substringAfterLast('/')
                                val outFile = File(coversDir, outFileName)
                                FileOutputStream(outFile).use { fos ->
                                    var count: Int
                                    while (zipIn.read(buffer).also { count = it } != -1) {
                                        fos.write(buffer, 0, count)
                                    }
                                }
                            }
                        }
                    }
                    zipIn.closeEntry()
                    entry = zipIn.nextEntry
                }
            }
        }

        if (!fullJsonText.isNullOrBlank()) {
            return@withContext importFromJson(context, fullJsonText!!)
        } else if (!csvText.isNullOrBlank()) {
            return@withContext importFromCsv(context, csvText!!)
        }
        ImportSummary()
    }

    private suspend fun importFromJson(context: Context, jsonStr: String): ImportSummary = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonStr)
        val booksArr = root.optJSONArray("books") ?: JSONArray()
        val importedBooks = mutableListOf<BookItem>()
        val isBookly = root.optString("sourceApp").startsWith("Bookly", ignoreCase = true)

        for (i in 0 until booksArr.length()) {
            val b = booksArr.getJSONObject(i)
            val catArr = b.optJSONArray("categories") ?: b.optJSONArray("collections") ?: JSONArray()
            val cats = (0 until catArr.length()).map { catArr.getString(it) }

            val totalP = b.optInt("totalPages", 100).coerceAtLeast(1)
            val limit = if (b.optString("trackMode") == BookTrackMode.PERCENTAGE.name) 100 else totalP
            val curP = b.optInt("currentPage", 0).coerceIn(0, limit)

            importedBooks.add(
                BookItem(
                    id = b.optString("id", UUID.randomUUID().toString()),
                    title = b.optString("title", "Untitled Book"),
                    author = b.optString("author", "Unknown Author"),
                    totalPages = totalP,
                    currentPage = curP,
                    categories = cats,
                    rating = b.optInt("rating", 0).coerceIn(0, 5),
                    startedEpochMillis = b.optLong("startedEpochMillis", b.optLong("startedAtMillis").takeIf { it > 0 }
                        ?: b.optLong("createdAtMillis", System.currentTimeMillis())),
                    finishedEpochMillis = b.optLong("finishedEpochMillis", b.optLong("finishedAtMillis")).takeIf { it > 0 },
                    status = if (b.optBoolean("isCompleted")) BookStatus.COMPLETED else BookStatus.fromStored(b.optString("status")),
                    trackMode = runCatching { BookTrackMode.valueOf(b.optString("trackMode", BookTrackMode.PAGES.name)) }.getOrDefault(BookTrackMode.PAGES),
                    lastReadEpochMillis = b.optLong("lastReadEpochMillis", System.currentTimeMillis()),
                    isbn = if (b.isNull("isbn")) null else b.optString("isbn"),
                    publisher = if (b.isNull("publisher")) null else b.optString("publisher"),
                    publishedYear = if (b.isNull("publishedYear")) null else b.optString("publishedYear"),
                    review = if (b.isNull("review")) null else b.optString("review"),
                    booklyUnfinished = b.optBoolean("booklyUnfinished") || (isBookly && b.has("isCompleted") && !b.optBoolean("isCompleted")),
                    coverRemoteUrl = listOf("coverRemoteUrl", "coverUrl").firstNotNullOfOrNull { key ->
                        if (b.isNull(key)) null else b.optString(key).takeIf(String::isNotBlank)
                    }
                )
            )
        }

        val bookIds = mutableMapOf<String, String>()
        val summary = mergeBooksIntoStore(context, importedBooks, bookIds)
        val sessionsArr = root.optJSONArray("sessions") ?: root.optJSONArray("readingSessions")
        if (sessionsArr != null) {
            val sessionsList = mutableListOf<ReadingSessionLog>()
            for (i in 0 until sessionsArr.length()) {
                val s = sessionsArr.getJSONObject(i)
                val bookId = bookIds[s.optString("bookId")] ?: continue
                val durationSeconds = s.optLong("durationSeconds", s.optLong("durationMinutes") * 60).coerceAtLeast(0)
                sessionsList.add(
                    ReadingSessionLog(
                        id = s.optString("id", s.optString("eventId", UUID.randomUUID().toString())),
                        bookId = bookId,
                        timestampMillis = s.optLong("timestampMillis", s.optLong("startedAt", System.currentTimeMillis())),
                        startPage = s.optInt("startPage", 0),
                        endPage = s.optInt("endPage", 0),
                        pagesRead = s.optInt("pagesRead", 0),
                        durationMinutes = s.optInt("durationMinutes", (durationSeconds / 60).toInt()),
                        durationSeconds = durationSeconds,
                        note = s.optString("note", ""),
                        manuallyLogged = s.optBoolean("manuallyLogged", false)
                    )
                )
            }
            if (sessionsList.isNotEmpty()) {
                val existingSessions = BookStore.loadSessions(context).toMutableList()
                val indexes = existingSessions.mapIndexed { index, session -> session.id to index }.toMap()
                sessionsList.distinctBy { it.id }.forEach { session ->
                    val index = indexes[session.id]
                    if (index == null) existingSessions.add(session)
                    else if (isBookly && existingSessions[index].durationSeconds <= 0) existingSessions[index] = session
                }
                BookStore.saveSessions(context, existingSessions)
            }
        }

        summary
    }

    private suspend fun importFromCsv(context: Context, csvText: String): ImportSummary = withContext(Dispatchers.IO) {
        val rows = parseCsv(csvText)
        if (rows.isEmpty()) return@withContext ImportSummary()

        val headerRow = rows[0].map { it.trim() }
        val dataRows = rows.drop(1)

        val headerJoined = headerRow.joinToString(",").lowercase()

        when {
            headerJoined.contains("exclusive shelf") || (headerJoined.contains("book id") && headerJoined.contains("author l-f")) -> {
                // Goodreads CSV
                importGoodreadsCsvRows(context, headerRow, dataRows)
            }
            headerJoined.contains("dates read") || (headerJoined.contains("read status") && headerJoined.contains("isbn/uid")) -> {
                // StoryGraph CSV
                importStoryGraphCsvRows(context, headerRow, dataRows)
            }
            else -> {
                // Generic / Bookmory CSV
                importGenericCsvRows(context, headerRow, dataRows)
            }
        }
    }

    private fun importGoodreadsCsvRows(context: Context, headers: List<String>, rows: List<List<String>>): ImportSummary {
        val hMap = headers.mapIndexed { idx, s -> s.lowercase() to idx }.toMap()

        fun get(row: List<String>, name: String): String {
            val idx = hMap[name.lowercase()] ?: return ""
            return if (idx < row.size) row[idx].trim() else ""
        }

        val imported = mutableListOf<BookItem>()

        rows.forEach { row ->
            if (row.all { it.isBlank() }) return@forEach
            val title = get(row, "Title")
            if (title.isBlank()) return@forEach

            val author = get(row, "Author").ifBlank { "Unknown Author" }
            val rawIsbn = cleanIsbn(get(row, "ISBN13").ifBlank { get(row, "ISBN") })
            val numPages = get(row, "Number of Pages").toIntOrNull() ?: 100
            val rating = get(row, "My Rating").toIntOrNull() ?: 0
            val publisher = get(row, "Publisher")
            val yearPub = get(row, "Year Published").ifBlank { get(row, "Original Publication Year") }
            val exclusiveShelf = get(row, "Exclusive Shelf").lowercase()
            val dateReadStr = get(row, "Date Read")
            val dateAddedStr = get(row, "Date Added")
            val review = get(row, "My Review")
            val notes = get(row, "Private Notes")
            val bookshelves = get(row, "Bookshelves")

            val isDone = exclusiveShelf == "read" || dateReadStr.isNotBlank() || (get(row, "Read Count").toIntOrNull() ?: 0) > 0
            val status = when {
                isDone -> BookStatus.COMPLETED
                exclusiveShelf == "currently-reading" -> BookStatus.READING
                exclusiveShelf == "to-read" -> BookStatus.WISHLIST
                else -> BookStatus.READING
            }

            val startedMillis = parseDateToEpochMillis(dateAddedStr) ?: System.currentTimeMillis()
            val finishedMillis = parseDateToEpochMillis(dateReadStr)

            // Parse embedded Mezura stats from notes if present
            var curP = if (isDone) numPages else 0
            var coverUrl: String? = null
            if (notes.isNotBlank()) {
                val progMatch = Regex("Progress:\\s*(\\d+)/(\\d+)").find(notes)
                if (progMatch != null) {
                    curP = progMatch.groupValues[1].toIntOrNull() ?: curP
                }
                val coverMatch = Regex("Cover:\\s*(\\S+)").find(notes)
                if (coverMatch != null) {
                    coverUrl = coverMatch.groupValues[1].trim()
                }
            }

            val cats = bookshelves.split(',').map { it.trim().replace('-', ' ') }.filter { it.isNotEmpty() }

            imported.add(
                BookItem(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    author = author,
                    totalPages = numPages.coerceAtLeast(1),
                    currentPage = curP.coerceIn(0, numPages),
                    categories = cats,
                    rating = rating.coerceIn(0, 5),
                    startedEpochMillis = startedMillis,
                    finishedEpochMillis = if (isDone) (finishedMillis ?: startedMillis) else null,
                    status = status,
                    trackMode = BookTrackMode.PAGES,
                    lastReadEpochMillis = finishedMillis ?: startedMillis,
                    isbn = rawIsbn.ifEmpty { null },
                    publisher = publisher.ifEmpty { null },
                    publishedYear = yearPub.ifEmpty { null },
                    review = review.ifEmpty { null },
                    coverRemoteUrl = coverUrl
                )
            )
        }

        return mergeBooksIntoStore(context, imported)
    }

    private fun importStoryGraphCsvRows(context: Context, headers: List<String>, rows: List<List<String>>): ImportSummary {
        val hMap = headers.mapIndexed { idx, s -> s.lowercase() to idx }.toMap()

        fun get(row: List<String>, name: String): String {
            val idx = hMap[name.lowercase()] ?: return ""
            return if (idx < row.size) row[idx].trim() else ""
        }

        val imported = mutableListOf<BookItem>()

        rows.forEach { row ->
            if (row.all { it.isBlank() }) return@forEach
            val title = get(row, "Title")
            if (title.isBlank()) return@forEach

            val authors = get(row, "Authors").ifBlank { "Unknown Author" }
            val rawIsbn = cleanIsbn(get(row, "ISBN/UID"))
            val format = get(row, "Format").lowercase()
            val trackMode = if (format.contains("digital") || format.contains("ebook")) BookTrackMode.PERCENTAGE else BookTrackMode.PAGES
            val readStatus = get(row, "Read Status").lowercase()

            val dateAddedStr = get(row, "Date Added")
            val datesReadStr = get(row, "Dates Read")
            val starRating = get(row, "Star Rating").toDoubleOrNull()?.toInt() ?: 0
            val review = get(row, "Review")
            val tags = get(row, "Tags")

            var startedMillis: Long? = null
            var finishedMillis: Long? = null

            if (datesReadStr.contains("-")) {
                val parts = datesReadStr.split("-")
                startedMillis = parseDateToEpochMillis(parts.getOrNull(0))
                finishedMillis = parseDateToEpochMillis(parts.getOrNull(1))
            } else if (datesReadStr.isNotBlank()) {
                val singleDate = parseDateToEpochMillis(datesReadStr)
                if (readStatus == "read") {
                    finishedMillis = singleDate
                } else {
                    startedMillis = singleDate
                }
            }

            if (startedMillis == null) {
                startedMillis = parseDateToEpochMillis(dateAddedStr) ?: System.currentTimeMillis()
            }

            val isDone = readStatus == "read" || finishedMillis != null
            val status = when {
                isDone -> BookStatus.COMPLETED
                readStatus == "currently-reading" -> BookStatus.READING
                readStatus == "to-read" || readStatus == "did-not-finish" -> BookStatus.WISHLIST
                else -> BookStatus.READING
            }

            val totalP = 100
            val curP = if (isDone) totalP else 0
            val cats = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }

            imported.add(
                BookItem(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    author = authors,
                    totalPages = totalP,
                    currentPage = curP,
                    categories = cats,
                    rating = starRating.coerceIn(0, 5),
                    startedEpochMillis = startedMillis,
                    finishedEpochMillis = if (isDone) (finishedMillis ?: startedMillis) else null,
                    status = status,
                    trackMode = trackMode,
                    lastReadEpochMillis = finishedMillis ?: startedMillis,
                    isbn = rawIsbn.ifEmpty { null },
                    review = review.ifEmpty { null }
                )
            )
        }

        return mergeBooksIntoStore(context, imported)
    }

    private fun importGenericCsvRows(context: Context, headers: List<String>, rows: List<List<String>>): ImportSummary {
        val hLower = headers.map { it.trim().lowercase().replace("_", " ") }

        fun findCol(vararg candidates: String): Int {
            for (c in candidates) {
                val idx = hLower.indexOf(c)
                if (idx >= 0) return idx
            }
            return -1
        }

        val titleCol = findCol("title", "book title", "name")
        val authorCol = findCol("author", "authors", "writer")
        val isbnCol = findCol("isbn13", "isbn", "uid")
        val totalPagesCol = findCol("total pages", "number of pages", "pages", "page count", "total number of pages")
        val curPageCol = findCol("current page", "pages read", "progress")
        val ratingCol = findCol("my rating", "star rating", "rating", "stars")
        val statusCol = findCol("exclusive shelf", "read status", "status", "shelf")
        val startCol = findCol("start date", "date added", "date started")
        val finishCol = findCol("date read", "finish date", "date finished", "last date read", "finished on", "finished date", "completion date", "finished at", "end date")
        val tagsCol = findCol("bookshelves", "tags", "categories", "genre")

        if (titleCol < 0) return ImportSummary()

        val imported = mutableListOf<BookItem>()

        rows.forEach { row ->
            if (row.all { it.isBlank() }) return@forEach
            val title = row.getOrNull(titleCol)?.trim().orEmpty()
            if (title.isBlank()) return@forEach

            val author = if (authorCol >= 0) row.getOrNull(authorCol)?.trim().orEmpty().ifBlank { "Unknown Author" } else "Unknown Author"
            val isbn = if (isbnCol >= 0) cleanIsbn(row.getOrNull(isbnCol)) else ""
            val totalP = (if (totalPagesCol >= 0) row.getOrNull(totalPagesCol)?.toIntOrNull() else null) ?: 100
            val curP = if (curPageCol >= 0) (row.getOrNull(curPageCol)?.toIntOrNull() ?: 0) else 0
            val rating = if (ratingCol >= 0) (row.getOrNull(ratingCol)?.toDoubleOrNull()?.toInt() ?: 0) else 0
            val statusStr = if (statusCol >= 0) row.getOrNull(statusCol)?.trim()?.lowercase().orEmpty() else ""
            val startStr = if (startCol >= 0) row.getOrNull(startCol) else null
            val finishStr = if (finishCol >= 0) row.getOrNull(finishCol) else null
            val tagsStr = if (tagsCol >= 0) row.getOrNull(tagsCol).orEmpty() else ""

            val startedMillis = parseDateToEpochMillis(startStr) ?: System.currentTimeMillis()
            val finishedMillis = parseDateToEpochMillis(finishStr)

            val isDone = BookStatus.fromStored(statusStr) == BookStatus.COMPLETED || finishedMillis != null || (totalPagesCol >= 0 && totalP > 0 && curP >= totalP)
            val status = when {
                isDone -> BookStatus.COMPLETED
                statusStr.contains("currently") || curP > 0 -> BookStatus.READING
                statusStr.contains("wish") || statusStr.contains("to-read") -> BookStatus.WISHLIST
                else -> BookStatus.READING
            }

            val cats = tagsStr.split(',').map { it.trim() }.filter { it.isNotEmpty() }

            imported.add(
                BookItem(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    author = author,
                    totalPages = totalP.coerceAtLeast(1),
                    currentPage = if (isDone) totalP else curP.coerceIn(0, totalP),
                    categories = cats,
                    rating = rating.coerceIn(0, 5),
                    startedEpochMillis = startedMillis,
                    finishedEpochMillis = if (isDone) (finishedMillis ?: startedMillis) else null,
                    status = status,
                    trackMode = BookTrackMode.PAGES,
                    lastReadEpochMillis = finishedMillis ?: startedMillis,
                    isbn = isbn.ifEmpty { null }
                )
            )
        }

        return mergeBooksIntoStore(context, imported)
    }

    private fun mergeBooksIntoStore(
        context: Context,
        incoming: List<BookItem>,
        bookIds: MutableMap<String, String>? = null
    ): ImportSummary {
        val existing = BookStore.loadAll(context).toMutableList()
        var newCount = 0
        var updatedCount = 0
        val missingCoverBooks = mutableListOf<BookItem>()

        incoming.forEach { inc ->
            val matchIdx = existing.indexOfFirst { ex ->
                ex.id == inc.id || (inc.isbn != null && inc.isbn.isNotBlank() && ex.isbn == inc.isbn) ||
                (ex.title.trim().equals(inc.title.trim(), ignoreCase = true) &&
                 ex.author.trim().equals(inc.author.trim(), ignoreCase = true))
            }

            if (matchIdx >= 0) {
                // Merge into existing
                val old = existing[matchIdx]
                bookIds?.put(inc.id, old.id)
                val merged = old.copy(
                    rating = when {
                        inc.isCompletedBook && inc.rating > 0 -> inc.rating
                        old.isCompletedBook -> old.rating
                        else -> 0
                    },
                    status = if (inc.isCompletedBook) BookStatus.COMPLETED else old.status,
                    finishedEpochMillis = inc.finishedEpochMillis ?: old.finishedEpochMillis,
                    booklyUnfinished = !inc.isCompletedBook && (inc.booklyUnfinished || old.booklyUnfinished),
                    currentPage = if (inc.currentPage > old.currentPage) inc.currentPage else old.currentPage,
                    totalPages = if (old.totalPages <= 100 && inc.totalPages > 100) inc.totalPages else old.totalPages,
                    isbn = old.isbn ?: inc.isbn,
                    publisher = old.publisher ?: inc.publisher,
                    publishedYear = old.publishedYear ?: inc.publishedYear,
                    review = old.review ?: inc.review,
                    categories = if (old.categories.isEmpty()) inc.categories else old.categories,
                    coverRemoteUrl = old.coverRemoteUrl ?: inc.coverRemoteUrl
                )
                existing[matchIdx] = merged
                updatedCount++

                if (merged.resolveCoverFile(context) == null) {
                    missingCoverBooks.add(merged)
                }
            } else {
                // Add new
                bookIds?.put(inc.id, inc.id)
                existing.add(if (inc.isCompletedBook) inc else inc.copy(rating = 0))
                newCount++

                if (inc.resolveCoverFile(context) == null) {
                    missingCoverBooks.add(inc)
                }
            }
        }

        BookStore.saveAll(context, existing)

        // Queue background cover fetching for missing covers
        if (missingCoverBooks.isNotEmpty()) {
            autoFetchMissingCovers(context, missingCoverBooks)
        }

        return ImportSummary(
            totalImported = incoming.size,
            newBooks = newCount,
            updatedBooks = updatedCount,
            missingCovers = missingCoverBooks
        )
    }

    // =========================================================================
    // 7. ASYNCHRONOUS COVER FETCHER
    // =========================================================================

    fun autoFetchMissingCovers(context: Context, books: List<BookItem>) {
        CoroutineScope(Dispatchers.IO).launch {
            books.forEach { b ->
                try {
                    val coverFile = b.resolveCoverFile(context)
                    if (coverFile == null || !coverFile.exists()) {
                        val query = "${b.title} ${b.author}".trim()
                        val results = BookMetadataFetcher.searchBooks(query, b.author)
                        val candidate = results.firstOrNull { !it.coverUrl.isNullOrBlank() }
                        if (candidate?.coverUrl != null) {
                            val cachedLocalPath = BookMetadataFetcher.downloadAndCacheCover(context, b.id, candidate.coverUrl!!)
                            if (cachedLocalPath != null) {
                                val currentList = BookStore.loadAll(context).toMutableList()
                                val idx = currentList.indexOfFirst { it.id == b.id }
                                if (idx >= 0) {
                                    currentList[idx] = currentList[idx].copy(
                                        coverLocalPath = cachedLocalPath,
                                        coverRemoteUrl = candidate.coverUrl
                                    )
                                    BookStore.saveAll(context, currentList)
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Cover fetch failed for ${b.title}", e)
                }
            }
        }
    }

    private fun getFileNameFromUri(context: Context, uri: Uri): String {
        var name = ""
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val idx = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = it.getString(idx)
            }
        }
        if (name.isBlank()) {
            name = uri.lastPathSegment.orEmpty()
        }
        return name
    }
}
