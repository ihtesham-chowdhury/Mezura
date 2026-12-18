package rocks.ndot.widgets.instruments.folio.sync

import org.json.JSONArray
import org.json.JSONObject
import rocks.ndot.widgets.instruments.folio.BookItem
import rocks.ndot.widgets.instruments.folio.BookShelfPosture
import rocks.ndot.widgets.instruments.folio.BookStatus
import rocks.ndot.widgets.instruments.folio.BookTrackMode
import rocks.ndot.widgets.instruments.folio.DeletedBookTombstone
import rocks.ndot.widgets.instruments.folio.ReadingSessionLog

data class SyncLibraryPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMillis: Long = System.currentTimeMillis(),
    val sourceAppId: String,
    val books: List<BookItem>,
    val sessions: List<ReadingSessionLog>,
    val tombstones: List<DeletedBookTombstone>,
    val deletedSessions: Map<String, Long> = emptyMap(),
    val coverHashes: Map<String, String> = emptyMap()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("schemaVersion", schemaVersion)
        put("exportedAtEpochMillis", exportedAtEpochMillis)
        put("sourceAppId", sourceAppId)
        put("books", JSONArray().apply { books.forEach { put(it.toSyncJson()) } })
        put("sessions", JSONArray().apply { sessions.forEach { put(it.toSyncJson()) } })
        put("tombstones", JSONArray().apply { tombstones.forEach { put(JSONObject().put("bookId", it.bookId).put("deletedAtEpochMillis", it.deletedAtEpochMillis)) } })
        put("deletedSessions", JSONObject().apply { deletedSessions.forEach { (id, time) -> put(id, time) } })
        put("coverHashes", JSONObject().apply { coverHashes.forEach { (id, hash) -> put(id, hash) } })
    }

    companion object {
        fun fromJson(json: String): SyncLibraryPayload {
            val root = JSONObject(json)
            val booksArray = root.optJSONArray("books") ?: JSONArray()
            val sessionsArray = root.optJSONArray("sessions") ?: JSONArray()
            val tombstonesArray = root.optJSONArray("tombstones") ?: JSONArray()
            val coverHashObject = root.optJSONObject("coverHashes") ?: JSONObject()
            return SyncLibraryPayload(
                schemaVersion = root.optInt("schemaVersion", 1),
                exportedAtEpochMillis = root.optLong("exportedAtEpochMillis", 0L),
                sourceAppId = root.optString("sourceAppId", "unknown"),
                books = (0 until booksArray.length()).mapNotNull { booksArray.optJSONObject(it)?.toBookItem() },
                sessions = (0 until sessionsArray.length()).mapNotNull { sessionsArray.optJSONObject(it)?.toSession() },
                tombstones = (0 until tombstonesArray.length()).mapNotNull { index ->
                    tombstonesArray.optJSONObject(index)?.let { row -> row.optString("bookId").takeIf(String::isNotBlank)?.let { DeletedBookTombstone(it, row.optLong("deletedAtEpochMillis")) } }
                },
                deletedSessions = root.optJSONObject("deletedSessions")?.let { obj -> buildMap { obj.keys().forEach { put(it, obj.optLong(it)) } } } ?: emptyMap(),
                coverHashes = buildMap { coverHashObject.keys().forEach { key -> put(key, coverHashObject.optString(key)) } }
            )
        }
    }
}

private fun BookItem.toSyncJson() = JSONObject().apply {
    put("id", id); put("title", title); put("author", author); put("totalPages", totalPages)
    put("currentPage", currentPage); put("categories", JSONArray(categories)); put("rating", rating)
    put("startedEpochMillis", startedEpochMillis); put("finishedEpochMillis", finishedEpochMillis ?: JSONObject.NULL)
    put("status", status.name); put("trackMode", trackMode.name); put("lastReadEpochMillis", lastReadEpochMillis)
    put("isbn", isbn ?: JSONObject.NULL); put("publisher", publisher ?: JSONObject.NULL)
    put("publishedYear", publishedYear ?: JSONObject.NULL); put("review", review ?: JSONObject.NULL)
    put("shelfPosture", shelfPosture.name); put("booklyUnfinished", booklyUnfinished)
    put("coverRemoteUrl", coverRemoteUrl ?: JSONObject.NULL); put("updatedAtEpochMillis", updatedAtEpochMillis)
}

private fun JSONObject.toBookItem(): BookItem? = runCatching {
    val cats = optJSONArray("categories") ?: JSONArray()
    BookItem(
        id = getString("id"), title = optString("title"), author = optString("author"),
        totalPages = optInt("totalPages", 1).coerceAtLeast(1), currentPage = optInt("currentPage").coerceAtLeast(0),
        categories = (0 until cats.length()).map { cats.getString(it) }, coverRemoteUrl = optNullableString("coverRemoteUrl"),
        rating = optInt("rating"), startedEpochMillis = optLong("startedEpochMillis"),
        finishedEpochMillis = optLongOrNull("finishedEpochMillis"), status = enumValueOfOr("status", BookStatus.READING),
        trackMode = enumValueOfOr("trackMode", BookTrackMode.PAGES), lastReadEpochMillis = optLong("lastReadEpochMillis"),
        isbn = optNullableString("isbn"), publisher = optNullableString("publisher"), publishedYear = optNullableString("publishedYear"),
        review = optNullableString("review"), shelfPosture = enumValueOfOr("shelfPosture", BookShelfPosture.AUTO),
        booklyUnfinished = optBoolean("booklyUnfinished"), updatedAtEpochMillis = optLong("updatedAtEpochMillis", optLong("lastReadEpochMillis"))
    )
}.getOrNull()

private fun ReadingSessionLog.toSyncJson() = JSONObject().apply {
    put("id", id); put("bookId", bookId); put("timestampMillis", timestampMillis); put("startPage", startPage)
    put("endPage", endPage); put("pagesRead", pagesRead); put("durationMinutes", durationMinutes)
    put("durationSeconds", durationSeconds); put("note", note); put("manuallyLogged", manuallyLogged); put("updatedAtEpochMillis", updatedAtEpochMillis); put("source", source)
}

private fun JSONObject.toSession() = ReadingSessionLog(
    id = optString("id"), bookId = optString("bookId"), timestampMillis = optLong("timestampMillis"),
    startPage = optInt("startPage"), endPage = optInt("endPage"), pagesRead = optInt("pagesRead"),
    durationMinutes = optInt("durationMinutes"), durationSeconds = optLong("durationSeconds", optLong("durationMinutes") * 60L), updatedAtEpochMillis = optLong("updatedAtEpochMillis"),
    note = optString("note"), manuallyLogged = optBoolean("manuallyLogged"), source = optString("source", if (optBoolean("manuallyLogged")) "Manual" else "Legacy")
)

private fun JSONObject.optNullableString(name: String): String? = if (isNull(name)) null else optString(name).takeIf(String::isNotBlank)
private fun JSONObject.optLongOrNull(name: String): Long? = if (isNull(name) || !has(name)) null else optLong(name)
private inline fun <reified T : Enum<T>> JSONObject.enumValueOfOr(name: String, fallback: T): T =
    runCatching { enumValueOf<T>(optString(name)) }.getOrDefault(fallback)

object LibraryMergeEngine {
    fun merge(local: SyncLibraryPayload, remote: SyncLibraryPayload): SyncLibraryPayload {
        val tombstones = (local.tombstones + remote.tombstones)
            .groupBy { it.bookId }
            .map { (id, rows) -> DeletedBookTombstone(id, rows.maxOf { it.deletedAtEpochMillis }) }
        val deletedAt = tombstones.associate { it.bookId to it.deletedAtEpochMillis }
        val localById = local.books.associateBy { it.id }
        val remoteById = remote.books.associateBy { it.id }
        val mergedBooks = (localById.keys + remoteById.keys).mapNotNull { id ->
            val a = localById[id]
            val b = remoteById[id]
            val winner = when {
                a == null -> b
                b == null -> a
                b.updatedAtEpochMillis > a.updatedAtEpochMillis -> b
                b.updatedAtEpochMillis < a.updatedAtEpochMillis -> a
                b.currentPage > a.currentPage -> b
                b.currentPage < a.currentPage -> a
                b.rating > a.rating -> b
                else -> a
            } ?: return@mapNotNull null
            if ((deletedAt[id] ?: Long.MIN_VALUE) >= winner.updatedAtEpochMillis) return@mapNotNull null
            val localCover = a?.customCoverPath ?: a?.coverLocalPath
            if (winner.customCoverPath == null && winner.coverLocalPath == null && localCover != null) {
                winner.copy(customCoverPath = a?.customCoverPath, coverLocalPath = a?.coverLocalPath)
            } else winner
        }.sortedByDescending { it.lastReadEpochMillis }

        val deletedSessions = (local.deletedSessions.keys + remote.deletedSessions.keys).associateWith {
            maxOf(local.deletedSessions[it] ?: 0L, remote.deletedSessions[it] ?: 0L)
        }
        val liveBookIds = mergedBooks.mapTo(HashSet()) { it.id }
        val mergedSessions = (local.sessions + remote.sessions).groupBy { it.id }
            .mapNotNull { (id, rows) ->
                val latest = rows.maxWithOrNull(compareBy<ReadingSessionLog> { it.updatedAtEpochMillis }.thenBy { it.toString() })!!
                latest.takeIf { it.id.isNotBlank() && it.bookId in liveBookIds && (deletedSessions[id] ?: -1L) < it.updatedAtEpochMillis }
            }.sortedByDescending { it.timestampMillis }
        return SyncLibraryPayload(
            sourceAppId = local.sourceAppId,
            books = mergedBooks,
            sessions = mergedSessions,
            tombstones = tombstones,
            deletedSessions = deletedSessions,
            coverHashes = local.coverHashes + remote.coverHashes
        )
    }
}
