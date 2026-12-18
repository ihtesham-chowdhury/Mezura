package rocks.ndot.widgets.instruments.folio.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import rocks.ndot.widgets.instruments.folio.BookItem
import rocks.ndot.widgets.instruments.folio.ReadingSessionLog

class ReadingSyncRegressionTest {
    private val book = BookItem(id = "book", title = "Test", author = "Author", totalPages = 312)
    private fun row(id: String, seconds: Long, revision: Long = 0) = ReadingSessionLog(
        id = id, bookId = book.id, timestampMillis = 1000L,
        startPage = 49, endPage = 61, durationSeconds = seconds,
        durationMinutes = (seconds / 60).toInt(), updatedAtEpochMillis = revision
    )
    private fun payload(rows: List<ReadingSessionLog>, deleted: Map<String, Long> = emptyMap()) =
        SyncLibraryPayload(sourceAppId = "test", books = listOf(book), sessions = rows,
            tombstones = emptyList(), deletedSessions = deleted)

    @Test fun distinctSessionsSurviveMatchingTimes() {
        val merged = LibraryMergeEngine.merge(payload(listOf(row("a", 900))), payload(listOf(row("b", 900))))
        assertEquals(setOf("a", "b"), merged.sessions.map { it.id }.toSet())
    }
    @Test fun correctionReplacesOldDuration() {
        val merged = LibraryMergeEngine.merge(payload(listOf(row("a", 3600))), payload(listOf(row("a", 2700, 2))))
        assertEquals(1, merged.sessions.size)
        assertEquals(2700L, merged.sessions.single().durationSeconds)
    }
    @Test fun deletionSurvivesStaleReplica() {
        val merged = LibraryMergeEngine.merge(payload(listOf(row("a", 900))), payload(emptyList(), mapOf("a" to 10L)))
        assertTrue(merged.sessions.isEmpty())
        assertEquals(10L, merged.deletedSessions["a"])
    }
}
