package rocks.ndot.widgets.instruments.folio

import org.junit.Assert.*
import org.junit.Test

class ReadingCompletionTest {
    private val partial = BookItem(title = "Reading", author = "", totalPages = 110, currentPage = 25)

    @Test fun legacyStarsDoNotFinishABook() {
        assertFalse(partial.copy(rating = 5).isCompletedBook)
        assertFalse(partial.copy(totalPages = 429, currentPage = 33, rating = 5).isCompletedBook)
    }

    @Test fun importsRecogniseIndependentCompletionEvidence() {
        assertTrue(partial.copy(currentPage = 110).isCompletedBook)
        assertTrue(partial.copy(finishedEpochMillis = 1L).isCompletedBook)
        assertTrue(partial.copy(status = BookStatus.fromStored("Finished")).isCompletedBook)
        assertEquals(BookStatus.READING, BookStatus.fromStored("currently-reading"))
    }

    @Test fun aBooklyReadingStatusOverridesAnOverrun() {
        val book = partial.copy(currentPage = 110, booklyUnfinished = true)
        assertFalse(book.isCompletedBook)
        assertTrue(book.copy(status = BookStatus.COMPLETED).isCompletedBook)
    }

    @Test fun percentagesUseOneHundredAsTheEndpoint() {
        val book = partial.copy(totalPages = 25, trackMode = BookTrackMode.PERCENTAGE)
        assertFalse(book.isCompletedBook)
        assertTrue(book.copy(currentPage = 100).isCompletedBook)
    }
}
