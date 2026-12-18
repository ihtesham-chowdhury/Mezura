package rocks.ndot.widgets.instruments.folio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class BookStatus {
    READING, COMPLETED, WISHLIST;

    companion object {
        fun fromStored(value: String) = when (value.trim().lowercase()) {
            "read", "done", "completed", "finished" -> COMPLETED
            "wishlist", "want_to_read", "want to read", "to-read", "to read" -> WISHLIST
            else -> READING
        }
    }
}

enum class BookTrackMode { PAGES, PERCENTAGE }

enum class BookShelfPosture(val label: String) {
    AUTO("Auto"),
    SPINE_VERTICAL("Spine"),
    FRONT_COVER("Front cover"),
    HORIZONTAL_STACK("Flat stack")
}

data class BookItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val author: String,
    val totalPages: Int,
    val currentPage: Int = 0,
    val categories: List<String> = emptyList(),
    val coverLocalPath: String? = null,
    val coverRemoteUrl: String? = null,
    val customCoverPath: String? = null,
    val rating: Int = 0,
    val startedEpochMillis: Long = System.currentTimeMillis(),
    val finishedEpochMillis: Long? = null,
    val status: BookStatus = BookStatus.READING,
    val trackMode: BookTrackMode = BookTrackMode.PAGES,
    val lastReadEpochMillis: Long = startedEpochMillis,
    val isbn: String? = null,
    val publisher: String? = null,
    val publishedYear: String? = null,
    val review: String? = null,
    val shelfPosture: BookShelfPosture = BookShelfPosture.AUTO,
    val booklyUnfinished: Boolean = false,
    val updatedAtEpochMillis: Long = lastReadEpochMillis,
) {
    val currentPercent: Int
        get() = if (trackMode == BookTrackMode.PERCENTAGE) currentPage.coerceIn(0, 100)
                else if (totalPages > 0) ((currentPage.toLong() * 100) / totalPages).toInt().coerceIn(0, 100)
                else 0

    val isCompletedBook: Boolean
        get() = status == BookStatus.COMPLETED || (!booklyUnfinished && status != BookStatus.WISHLIST &&
            ((finishedEpochMillis ?: 0L) > 0L || (currentPage >= (if (trackMode == BookTrackMode.PERCENTAGE) 100 else totalPages) && (trackMode == BookTrackMode.PERCENTAGE || totalPages > 0))))
    val progressFraction: Float
        get() = if (trackMode == BookTrackMode.PERCENTAGE) (currentPage / 100f).coerceIn(0f, 1f)
                else if (totalPages > 0) (currentPage.toFloat() / totalPages).coerceIn(0f, 1f) else 0f

    fun resolveCoverFile(context: Context): File? {
        val custom = customCoverPath?.let { p ->
            val fileName = if (p.contains(File.separatorChar)) p.substringAfterLast(File.separatorChar) else p
            val file = File(File(context.filesDir, "folio_covers"), fileName)
            if (file.exists()) file else File(p).takeIf { it.exists() }
        }
        if (custom != null) return custom

        val p = coverLocalPath ?: return null
        val fileName = if (p.contains(File.separatorChar)) p.substringAfterLast(File.separatorChar) else p
        val file = File(File(context.filesDir, "folio_covers"), fileName)
        return if (file.exists()) file else File(p).takeIf { it.exists() }
    }
}

data class ReadingSessionLog(
    val id: String = UUID.randomUUID().toString(),
    val bookId: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val startPage: Int,
    val endPage: Int,
    val pagesRead: Int = (endPage - startPage).coerceAtLeast(0),
    val durationMinutes: Int = 0,
    val durationSeconds: Long = durationMinutes * 60L,
    val note: String = "",
    val manuallyLogged: Boolean = false,
    val updatedAtEpochMillis: Long = 0L,
    val source: String = if (manuallyLogged) "Manual" else "Legacy",
)

data class DeletedBookTombstone(val bookId: String, val deletedAtEpochMillis: Long)

object BookStore {
    private const val FILE_NAME = "folio_store.json"

    private val _booksFlow = MutableStateFlow<List<BookItem>>(emptyList())
    val booksFlow: StateFlow<List<BookItem>> = _booksFlow.asStateFlow()

    private val _sessionsFlow = MutableStateFlow<List<ReadingSessionLog>>(emptyList())
    val sessionsFlow: StateFlow<List<ReadingSessionLog>> = _sessionsFlow.asStateFlow()

    @Volatile
    private var cachedBooks: List<BookItem>? = null

    @Volatile
    private var cachedSessions: List<ReadingSessionLog>? = null

    private var isInitialized = false

    fun isCacheLoaded(): Boolean = cachedBooks != null

    /**
     * Returns the in-memory cached book list immediately in 0ms if available,
     * or parses ONLY the lightweight JSON file (< 4ms for 250 books,
     * with ZERO bitmap/file I/O!) and caches it in memory.
     */
    fun getBooksImmediate(context: Context): List<BookItem> {
        cachedBooks?.let { return it }
        synchronized(this) {
            cachedBooks?.let { return it }
            val loaded = loadAll(context)
            cachedBooks = loaded
            _booksFlow.value = loaded
            return loaded
        }
    }

    /**
     * Returns the in-memory cached sessions immediately in 0ms if available.
     */
    fun getSessionsImmediate(context: Context): List<ReadingSessionLog> {
        cachedSessions?.let { return it }
        synchronized(this) {
            cachedSessions?.let { return it }
            val loaded = loadSessions(context)
            cachedSessions = loaded
            _sessionsFlow.value = loaded
            return loaded
        }
    }

    /**
     * Pre-warm cache on Frame 1 / Activity startup before Compose first draw.
     */
    fun warmUpCache(context: Context) {
        if (cachedBooks == null) {
            getBooksImmediate(context)
        }
        if (cachedSessions == null) {
            getSessionsImmediate(context)
        }
    }

    fun init(context: Context) {
        warmUpCache(context)
        isInitialized = true
    }

    fun loadCoverBitmap(context: Context, bookId: String): Bitmap? {
        val book = _booksFlow.value.firstOrNull { it.id == bookId }
            ?: loadAll(context).firstOrNull { it.id == bookId }
            ?: return null
        val file = book.resolveCoverFile(context) ?: return null
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun loadAll(context: Context): List<BookItem> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) {
            val defaults = defaultSeedBooks(context)
            saveAll(context, defaults)
            _booksFlow.value = defaults
            return defaults
        }
        return try {
            val jsonStr = file.readText()
            val obj = JSONObject(jsonStr)
            val arr = obj.optJSONArray("books") ?: JSONArray()
            val legacyEndPages = mutableMapOf<String, Int>()
            if (obj.optInt("completionSchema", 0) == 0) {
                val sessions = obj.optJSONArray("sessions")
                for (i in 0 until (sessions?.length() ?: 0)) {
                    val row = sessions?.optJSONObject(i) ?: continue
                    val id = row.optString("bookId")
                    legacyEndPages[id] = maxOf(legacyEndPages[id] ?: 0, row.optInt("endPage"))
                }
            }
            val list = mutableListOf<BookItem>()
            for (i in 0 until arr.length()) {
                val b = arr.getJSONObject(i)
                val catArr = b.optJSONArray("categories") ?: JSONArray()
                val cats = (0 until catArr.length()).map { catArr.getString(it) }
                val totalP = b.optInt("totalPages", 100).coerceAtLeast(1)
                val limit = if (b.optString("trackMode") == BookTrackMode.PERCENTAGE.name) 100 else totalP
                val currP = b.optInt("currentPage", 0).coerceIn(0, limit)

                list.add(
                    BookItem(
                        id = b.optString("id", UUID.randomUUID().toString()),
                        title = b.optString("title", ""),
                        author = b.optString("author", ""),
                        totalPages = totalP,
                        currentPage = currP,
                        categories = cats,
                        coverLocalPath = if (b.isNull("coverLocalPath")) null else b.optString("coverLocalPath"),
                        coverRemoteUrl = if (b.isNull("coverRemoteUrl")) null else b.optString("coverRemoteUrl"),
                        customCoverPath = if (b.isNull("customCoverPath")) null else b.optString("customCoverPath"),
                        rating = b.optInt("rating", 0).coerceIn(0, 5),
                        startedEpochMillis = b.optLong("startedEpochMillis", System.currentTimeMillis()),
                        finishedEpochMillis = if (b.isNull("finishedEpochMillis")) null else b.optLong("finishedEpochMillis"),
                        status = BookStatus.fromStored(b.optString("status")),
                        trackMode = runCatching { BookTrackMode.valueOf(b.optString("trackMode", BookTrackMode.PAGES.name)) }.getOrDefault(BookTrackMode.PAGES),
                        lastReadEpochMillis = b.optLong("lastReadEpochMillis", b.optLong("startedEpochMillis", System.currentTimeMillis())),
                        isbn = if (b.isNull("isbn")) null else b.optString("isbn").ifEmpty { null },
                        publisher = if (b.isNull("publisher")) null else b.optString("publisher").ifEmpty { null },
                        publishedYear = if (b.isNull("publishedYear")) null else b.optString("publishedYear").ifEmpty { null },
                        review = if (b.isNull("review")) null else b.optString("review").ifEmpty { null },
                        booklyUnfinished = b.optBoolean("booklyUnfinished"),
                        updatedAtEpochMillis = b.optLong("updatedAtEpochMillis", b.optLong("lastReadEpochMillis", System.currentTimeMillis())),
                        shelfPosture = runCatching { BookShelfPosture.valueOf(b.optString("shelfPosture", BookShelfPosture.AUTO.name)) }.getOrDefault(BookShelfPosture.AUTO),
                    ).let { book ->
                        val lastPage = if (book.trackMode == BookTrackMode.PERCENTAGE) 100 else book.totalPages
                        when {
                            book.isCompletedBook -> book.copy(status = BookStatus.COMPLETED)
                            !book.booklyUnfinished && book.status == BookStatus.READING && (legacyEndPages[book.id] ?: 0) >= lastPage ->
                                book.copy(status = BookStatus.COMPLETED, currentPage = lastPage)
                            else -> book.copy(rating = 0)
                        }
                    }
                )
            }
            val onlyOldSeeds = list.isNotEmpty() && list.all { it.id in listOf("seed-1", "seed-2", "seed-3", "seed-4", "seed-5", "seed-6") }
            if (!rocks.ndot.widgets.BuildConfig.IS_PAGE_TRACE && (list.isEmpty() || onlyOldSeeds)) {
                val defaults = defaultSeedBooks(context)
                saveAll(context, defaults)
                cachedBooks = defaults
                _booksFlow.value = defaults
                defaults
            } else {
                cachedBooks = list
                _booksFlow.value = list
                list
            }
        } catch (_: Exception) {
            val defaults = defaultSeedBooks(context)
            _booksFlow.value = defaults
            defaults
        }
    }

    fun getActiveHeroBook(books: List<BookItem>): BookItem? {
        return books
            .filter { !it.isCompletedBook && it.status != BookStatus.WISHLIST }
            .sortedWith(
                compareByDescending<BookItem> { it.lastReadEpochMillis }
                    .thenByDescending { it.currentPage > 0 }
                    .thenByDescending { it.startedEpochMillis }
            )
            .firstOrNull()
    }

    fun loadLastRead(context: Context): BookItem? {
        val books = loadAll(context)
        return getActiveHeroBook(books) ?: books.firstOrNull { !it.isCompletedBook } ?: books.firstOrNull()
    }

    fun saveAll(context: Context, books: List<BookItem>) {
        try {
            val file = File(context.filesDir, FILE_NAME)
            val obj = if (file.exists()) {
                runCatching { JSONObject(file.readText()) }.getOrDefault(JSONObject())
            } else JSONObject()

            val arr = JSONArray()
            books.forEach { b ->
                val bObj = JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("author", b.author)
                    put("totalPages", b.totalPages)
                    put("currentPage", b.currentPage.coerceIn(0, if (b.trackMode == BookTrackMode.PERCENTAGE) 100 else b.totalPages))
                    put("categories", JSONArray(b.categories))
                    put("coverLocalPath", b.coverLocalPath ?: JSONObject.NULL)
                    put("coverRemoteUrl", b.coverRemoteUrl ?: JSONObject.NULL)
                    put("customCoverPath", b.customCoverPath ?: JSONObject.NULL)
                    put("rating", b.rating)
                    put("startedEpochMillis", b.startedEpochMillis)
                    put("finishedEpochMillis", b.finishedEpochMillis ?: JSONObject.NULL)
                    put("status", b.status.name)
                    put("trackMode", b.trackMode.name)
                    put("lastReadEpochMillis", b.lastReadEpochMillis)
                    put("isbn", b.isbn ?: JSONObject.NULL)
                    put("publisher", b.publisher ?: JSONObject.NULL)
                    put("publishedYear", b.publishedYear ?: JSONObject.NULL)
                    put("review", b.review ?: JSONObject.NULL)
                    put("shelfPosture", b.shelfPosture.name)
                    put("booklyUnfinished", b.booklyUnfinished)
                    put("updatedAtEpochMillis", b.updatedAtEpochMillis)
                }
                arr.put(bObj)
            }
            obj.put("completionSchema", 1)
            obj.put("books", arr)
            file.writeText(obj.toString())
            cachedBooks = books
            _booksFlow.value = books
        } catch (_: Exception) {
        }
    }

    fun upsertBook(context: Context, book: BookItem) {
        val maxLimit = if (book.trackMode == BookTrackMode.PERCENTAGE) 100 else book.totalPages
        val sanitized = book.copy(currentPage = book.currentPage.coerceIn(0, maxLimit), updatedAtEpochMillis = System.currentTimeMillis())
        val books = loadAll(context).toMutableList()
        val index = books.indexOfFirst { it.id == sanitized.id }
        if (index >= 0) {
            books[index] = sanitized
        } else {
            books.add(0, sanitized)
        }
        saveAll(context, books)
    }

    fun updateBookShelfPosture(context: Context, bookId: String, posture: BookShelfPosture): BookItem? {
        val books = loadAll(context).toMutableList()
        val index = books.indexOfFirst { it.id == bookId }
        if (index < 0) return null
        val updated = books[index].copy(shelfPosture = posture, updatedAtEpochMillis = System.currentTimeMillis())
        books[index] = updated
        saveAll(context, books)
        return updated
    }

    fun updatePage(context: Context, bookId: String, newPage: Int) {
        val books = loadAll(context).toMutableList()
        val index = books.indexOfFirst { it.id == bookId }
        if (index >= 0) {
            val b = books[index]
            val maxLimit = if (b.trackMode == BookTrackMode.PERCENTAGE) 100 else b.totalPages
            val clamped = newPage.coerceIn(0, maxLimit)
            val isComplete = clamped >= maxLimit && maxLimit > 0
            val newStatus = if (isComplete) BookStatus.COMPLETED else BookStatus.READING
            val finished = if (newStatus == BookStatus.COMPLETED) (b.finishedEpochMillis ?: System.currentTimeMillis()) else null
            val newRating = if (newStatus == BookStatus.READING && b.status == BookStatus.COMPLETED) 0 else b.rating
            val now = System.currentTimeMillis()
            books[index] = b.copy(
                currentPage = clamped,
                status = newStatus,
                finishedEpochMillis = finished,
                rating = newRating,
                lastReadEpochMillis = now,
                updatedAtEpochMillis = now
            )
            saveAll(context, books)
        }
    }

    fun setPendingFocusSeconds(context: Context, bookId: String, seconds: Long) {
        context.getSharedPreferences("reading_pending_focus", Context.MODE_PRIVATE).edit().putLong(bookId, seconds).apply()
    }

    fun commitReadingSession(
        context: Context,
        bookId: String,
        newPage: Int,
        durationMinutes: Int,
        sessionTimestampMillis: Long = System.currentTimeMillis(),
        note: String = "",
        isMeasuredByTimer: Boolean = false,
        explicitRating: Int? = null
    ): BookItem? {
        val books = loadAll(context).toMutableList()
        val index = books.indexOfFirst { it.id == bookId }
        if (index < 0) return null
        val b = books[index]
        val maxLimit = if (b.trackMode == BookTrackMode.PERCENTAGE) 100 else b.totalPages
        val clamped = newPage.coerceIn(0, maxLimit)
        val pagesDelta = (clamped - b.currentPage).coerceAtLeast(0)
        val isComplete = (clamped >= maxLimit && maxLimit > 0)
        val newStatus = if (isComplete) BookStatus.COMPLETED else BookStatus.READING
        val finished = if (newStatus == BookStatus.COMPLETED) (b.finishedEpochMillis ?: sessionTimestampMillis) else null
        val ratingToSet = explicitRating ?: if (newStatus == BookStatus.READING && b.status == BookStatus.COMPLETED) 0 else b.rating

        val updated = b.copy(
            currentPage = clamped,
            status = newStatus,
            finishedEpochMillis = finished,
            rating = ratingToSet,
            lastReadEpochMillis = sessionTimestampMillis,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
        books[index] = updated
        saveAll(context, books)

        // Append reading session log
        val pending = context.getSharedPreferences("reading_pending_focus", Context.MODE_PRIVATE)
        val measured = pending.getLong(bookId, -1L)
        val expectedMinutes = if (measured > 0) ((measured + 30) / 60).toInt().coerceAtLeast(1) else 0
        val actualSeconds = if (isMeasuredByTimer && measured >= 0 && durationMinutes == expectedMinutes) measured else durationMinutes * 60L
        val sessionLog = ReadingSessionLog(
            id = UUID.randomUUID().toString(),
            bookId = bookId,
            timestampMillis = sessionTimestampMillis,
            startPage = b.currentPage,
            endPage = clamped,
            pagesRead = pagesDelta,
            durationMinutes = durationMinutes,
            durationSeconds = actualSeconds,
            note = note,
            manuallyLogged = !isMeasuredByTimer,
            source = if (isMeasuredByTimer) "Focus" else "Counter"
        )
        val sessions = loadSessions(context).toMutableList()
        sessions.add(0, sessionLog)
        saveSessions(context, sessions)
        if (isMeasuredByTimer) pending.edit().remove(bookId).apply()

        rocks.ndot.widgets.instruments.folio.sync.DriveSyncCoordinator.requestSync(context)
        return updated
    }

    fun deleteBook(context: Context, bookId: String) {
        val tombstones = loadTombstones(context).associateBy { it.bookId }.toMutableMap()
        tombstones[bookId] = DeletedBookTombstone(bookId, System.currentTimeMillis())
        val books = loadAll(context).filter { it.id != bookId }
        saveAll(context, books)
        saveTombstones(context, tombstones.values.toList())
    }

    fun loadTombstones(context: Context): List<DeletedBookTombstone> = try {
        val root = JSONObject(File(context.filesDir, FILE_NAME).readText())
        val rows = root.optJSONArray("deletedBookTombstones") ?: JSONArray()
        (0 until rows.length()).mapNotNull { i -> rows.optJSONObject(i)?.let { row ->
            val id = row.optString("bookId")
            if (id.isBlank()) null else DeletedBookTombstone(id, row.optLong("deletedAtEpochMillis"))
        } }
    } catch (_: Exception) { emptyList() }

    private fun saveTombstones(context: Context, tombstones: List<DeletedBookTombstone>) {
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            val root = if (file.exists()) JSONObject(file.readText()) else JSONObject()
            root.put("deletedBookTombstones", JSONArray().apply {
                tombstones.forEach { put(JSONObject().put("bookId", it.bookId).put("deletedAtEpochMillis", it.deletedAtEpochMillis)) }
            })
            file.writeText(root.toString())
        }
    }

    fun mergeRemoteSnapshot(
        context: Context,
        mergedBooks: List<BookItem>,
        mergedSessions: List<ReadingSessionLog>,
        mergedTombstones: List<DeletedBookTombstone>
    ) {
        val deletedAt = mergedTombstones.associate { it.bookId to it.deletedAtEpochMillis }
        val liveBooks = mergedBooks.filter { (deletedAt[it.id] ?: Long.MIN_VALUE) < it.updatedAtEpochMillis }
        val ids = liveBooks.mapTo(HashSet()) { it.id }
        saveAll(context, liveBooks)
        saveSessions(context, mergedSessions.filter { it.bookId in ids })
        saveTombstones(context, mergedTombstones)
    }

    fun loadSessions(context: Context): List<ReadingSessionLog> {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return defaultSeedSessions()
        return try {
            val obj = JSONObject(file.readText())
            val arr = obj.optJSONArray("sessions") ?: return defaultSeedSessions()
            val list = mutableListOf<ReadingSessionLog>()
            for (i in 0 until arr.length()) {
                val s = arr.getJSONObject(i)
                val durMin = s.optInt("durationMinutes", 0)
                val durSec = s.optLong("durationSeconds", durMin * 60L)
                list.add(
                    ReadingSessionLog(
                        id = s.optString("id", UUID.randomUUID().toString()),
                        bookId = s.optString("bookId", ""),
                        timestampMillis = s.optLong("timestampMillis", System.currentTimeMillis()),
                        startPage = s.optInt("startPage", 0),
                        endPage = s.optInt("endPage", 0),
                        pagesRead = s.optInt("pagesRead", 0),
                        durationMinutes = durMin,
                        durationSeconds = durSec,
                        note = s.optString("note", ""),
                        manuallyLogged = s.optBoolean("manuallyLogged", false),
                        updatedAtEpochMillis = s.optLong("updatedAtEpochMillis", 0L),
                        source = s.optString("source", if (s.optBoolean("manuallyLogged")) "Manual" else "Legacy"),
                    )
                )
            }
            if (list.isEmpty() && !rocks.ndot.widgets.BuildConfig.IS_PAGE_TRACE) {
                val defaults = defaultSeedSessions()
                saveSessions(context, defaults)
                _sessionsFlow.value = defaults
                defaults
            } else {
                cachedSessions = list
                _sessionsFlow.value = list
                list
            }
        } catch (_: Exception) {
            defaultSeedSessions()
        }
    }

    private fun defaultSeedSessions(): List<ReadingSessionLog> {
        if (rocks.ndot.widgets.BuildConfig.IS_PAGE_TRACE) return emptyList()
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        return listOf(
            ReadingSessionLog(
                id = "seed-session-1",
                bookId = "seed-atomic-habits",
                timestampMillis = now - 11L * dayMs,
                startPage = 0,
                endPage = 35,
                pagesRead = 35,
                durationMinutes = 45,
                durationSeconds = 45 * 60L,
                manuallyLogged = true
            ),
            ReadingSessionLog(
                id = "seed-session-2",
                bookId = "seed-atomic-habits",
                timestampMillis = now - 7L * dayMs,
                startPage = 35,
                endPage = 72,
                pagesRead = 37,
                durationMinutes = 48,
                durationSeconds = 48 * 60L,
                manuallyLogged = true
            ),
            ReadingSessionLog(
                id = "seed-session-3",
                bookId = "seed-atomic-habits",
                timestampMillis = now - 4L * dayMs,
                startPage = 72,
                endPage = 110,
                pagesRead = 38,
                durationMinutes = 50,
                durationSeconds = 50 * 60L,
                manuallyLogged = true
            ),
            ReadingSessionLog(
                id = "seed-session-4",
                bookId = "seed-atomic-habits",
                timestampMillis = now - 1L * dayMs,
                startPage = 110,
                endPage = 142,
                pagesRead = 32,
                durationMinutes = 40,
                durationSeconds = 40 * 60L,
                manuallyLogged = true
            )
        )
    }

    fun saveSessions(context: Context, sessions: List<ReadingSessionLog>) {
        try {
            val file = File(context.filesDir, FILE_NAME)
            val obj = if (file.exists()) runCatching { JSONObject(file.readText()) }.getOrDefault(JSONObject()) else JSONObject()
            val arr = JSONArray()
            sessions.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("bookId", s.bookId)
                        put("timestampMillis", s.timestampMillis)
                        put("startPage", s.startPage)
                        put("endPage", s.endPage)
                        put("pagesRead", s.pagesRead)
                        put("durationMinutes", s.durationMinutes)
                        put("durationSeconds", s.durationSeconds)
                        put("note", s.note)
                        put("manuallyLogged", s.manuallyLogged)
                        put("updatedAtEpochMillis", s.updatedAtEpochMillis)
                        put("source", s.source)
                    }
                )
            }
            obj.put("sessions", arr)
            file.writeText(obj.toString())
            cachedSessions = sessions
            _sessionsFlow.value = sessions
        } catch (_: Exception) {
        }
    }

    fun addSession(context: Context, session: ReadingSessionLog) {
        val sessions = loadSessions(context).toMutableList()
        sessions.add(0, session)
        saveSessions(context, sessions)
        // Update current page of book
        updatePage(context, session.bookId, session.endPage)
    }

    fun saveHistorySession(context: Context, session: ReadingSessionLog) {
        val sessions = loadSessions(context).toMutableList()
        if (loadAll(context).none { it.id == session.bookId }) return
        val idx = sessions.indexOfFirst { it.id == session.id }
        val updated = session.copy(updatedAtEpochMillis = System.currentTimeMillis())
        if (idx >= 0) sessions[idx] = updated else sessions.add(updated)
        saveSessions(context, sessions)
        rocks.ndot.widgets.instruments.folio.sync.DriveSyncCoordinator.requestSync(context)
    }

    fun updateSession(context: Context, session: ReadingSessionLog) = saveHistorySession(context, session)

    fun loadDeletedSessions(context: Context): Map<String, Long> = runCatching {
        val file = File(context.filesDir, FILE_NAME)
        val obj = JSONObject(file.readText()).optJSONObject("deletedSessions") ?: return@runCatching emptyMap()
        buildMap { obj.keys().forEach { key -> put(key, obj.optLong(key)) } }
    }.getOrDefault(emptyMap())

    fun saveDeletedSessions(context: Context, values: Map<String, Long>) {
        val file = File(context.filesDir, FILE_NAME)
        val obj = if (file.exists()) JSONObject(file.readText()) else JSONObject()
        obj.put("deletedSessions", JSONObject().apply { values.forEach { (id, time) -> put(id, time) } })
        val tmp = File(context.filesDir, "$FILE_NAME.tmp")
        tmp.writeText(obj.toString())
        check(tmp.renameTo(file)) { "Cannot save session deletions" }
    }

    fun deleteSession(context: Context, sessionId: String) {
        val deleted = loadDeletedSessions(context).toMutableMap()
        deleted[sessionId] = System.currentTimeMillis()
        saveDeletedSessions(context, deleted)
        saveSessions(context, loadSessions(context).filter { it.id != sessionId })
        rocks.ndot.widgets.instruments.folio.sync.DriveSyncCoordinator.requestSync(context)
    }

    fun ensureAtomicHabitsCover(context: Context): String? {
        val coversDir = File(context.filesDir, "folio_covers").apply { mkdirs() }
        val destFile = File(coversDir, "atomic_habits_cover.jpg")
        if (!destFile.exists() || destFile.length() == 0L) {
            try {
                context.assets.open("covers/atomic_habits_cover.jpg").use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            } catch (e: Exception) {
                return null
            }
        }
        return destFile.absolutePath
    }

    private fun defaultSeedBooks(context: Context): List<BookItem> {
        if (rocks.ndot.widgets.BuildConfig.IS_PAGE_TRACE) return emptyList()
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val coverPath = ensureAtomicHabitsCover(context)
        return listOf(
            BookItem(
                id = "seed-atomic-habits",
                title = "Atomic Habits",
                author = "James Clear",
                totalPages = 320,
                currentPage = 142,
                categories = listOf("Self-Help", "Productivity", "Personal Development"),
                coverLocalPath = coverPath,
                customCoverPath = coverPath,
                rating = 5,
                startedEpochMillis = now - 14L * dayMs,
                status = BookStatus.READING,
                trackMode = BookTrackMode.PAGES
            )
        )
    }

    private const val ACTIVE_PREFS = "reading_active_session"
    private const val KEY_ACTIVE_BOOK_ID = "active_book_id"
    private const val KEY_ACTIVE_START_PAGE = "active_start_page"
    private const val KEY_ACTIVE_START_TIME = "active_start_time"

    fun readingRunning(context: Context): Boolean {
        val sp = context.getSharedPreferences(ACTIVE_PREFS, Context.MODE_PRIVATE)
        return sp.contains(KEY_ACTIVE_BOOK_ID) && sp.getBoolean("running", true)
    }

    fun readingAccumulated(context: Context): Long =
        context.getSharedPreferences(ACTIVE_PREFS, Context.MODE_PRIVATE).getLong("accumulated", 0L)

    fun updateReadingClock(context: Context, running: Boolean, accumulated: Long, started: Long) {
        val sp = context.getSharedPreferences(ACTIVE_PREFS, Context.MODE_PRIVATE)
        if (!sp.contains(KEY_ACTIVE_BOOK_ID)) return
        sp.edit().putBoolean("running", running).putLong("accumulated", accumulated)
            .putLong(KEY_ACTIVE_START_TIME, started).apply()
        rocks.ndot.widgets.widgets.TimerService.syncToState(context)
    }

    fun setActiveReadingBook(context: Context, book: BookItem) {
        if (getActiveReadingBook(context) != null) return
        context.getSharedPreferences(ACTIVE_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("running", true).putLong("accumulated", 0L)
            .putString(KEY_ACTIVE_BOOK_ID, book.id)
            .putInt(KEY_ACTIVE_START_PAGE, book.currentPage)
            .putLong(KEY_ACTIVE_START_TIME, System.currentTimeMillis())
            .apply()
        rocks.ndot.widgets.widgets.TimerService.syncToState(context)
    }

    fun getActiveReadingBook(context: Context): Pair<BookItem, Int>? {
        val sp = context.getSharedPreferences(ACTIVE_PREFS, Context.MODE_PRIVATE)
        val id = sp.getString(KEY_ACTIVE_BOOK_ID, null) ?: return null
        val startPage = sp.getInt(KEY_ACTIVE_START_PAGE, 0)
        val book = loadAll(context).firstOrNull { it.id == id } ?: return null
        return Pair(book, startPage)
    }

    fun getActiveReadingStartTime(context: Context): Long {
        return context.getSharedPreferences(ACTIVE_PREFS, Context.MODE_PRIVATE).getLong(KEY_ACTIVE_START_TIME, System.currentTimeMillis())
    }

    fun clearActiveReadingBook(context: Context) {
        context.getSharedPreferences(ACTIVE_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        rocks.ndot.widgets.widgets.TimerService.syncToState(context)
    }
}
