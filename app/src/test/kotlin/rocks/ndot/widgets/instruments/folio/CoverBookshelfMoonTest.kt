package rocks.ndot.widgets.instruments.folio

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverBookshelfMoonTest {

    private fun createDummyBooks(count: Int): List<BookItem> {
        return (1..count).map { idx ->
            BookItem(
                id = "book-$idx",
                title = "Book Title $idx",
                author = "Author Name $idx",
                totalPages = 100 + (idx * 25),
                currentPage = 40,
                rating = (idx % 5) + 1,
                status = if (idx == 1) BookStatus.READING else BookStatus.COMPLETED,
                shelfPosture = BookShelfPosture.AUTO
            )
        }
    }

    @Test
    fun testCoverModeExactlyThreeCoversPerBay() {
        val books = createDummyBooks(235)
        val bayWidth = 360.dp

        val rows = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COVER_GALLERY,
            shelf1Figurine = BookcaseFigurineType.NONE,
            shelf1Layer = FigurineLayerMode.BETWEEN_BOOKS,
            shelf2Figurine = BookcaseFigurineType.NONE,
            shelf2Layer = FigurineLayerMode.BETWEEN_BOOKS,
            plaqueText = "READER",
            maxRowWidthDp = bayWidth
        )

        // 235 / 3 = 78 full rows of 3, plus 1 row of 1 = 79 rows
        assertEquals(79, rows.size)

        for (i in 0 until 78) {
            val row = rows[i]
            val covers = row.items.filterIsInstance<ShelfItemPlan.FaceOutCover>()
            assertEquals("Row $i must contain exactly 3 covers", 3, covers.size)

            // Gallery uses a proportional margin and gutter within the full viewport.
            val expectedCoverW = (360f - 2 * 360f * .046f - 2 * 360f * .045f) / 3f
            for (cover in covers) {
                assertEquals(expectedCoverW, cover.widthDp.value, 0.01f)
            }

            // Gutter follows the viewport width.
            val spacers = row.items.filterIsInstance<ShelfItemPlan.OrganicSpacer>()
            assertEquals("Row $i must have 2 spacers between 3 covers", 2, spacers.size)
            for (spacer in spacers) {
                assertEquals(16.2f, spacer.widthDp.value, .01f)
            }
        }

        // Remainder row
        val lastRow = rows.last()
        val lastCovers = lastRow.items.filterIsInstance<ShelfItemPlan.FaceOutCover>()
        assertEquals(1, lastCovers.size)
    }

    @Test
    fun testCoverModeNeverMixesSpinesOrHorizontalStacks() {
        val books = createDummyBooks(235)
        val rows = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COVER_GALLERY,
            shelf1Figurine = BookcaseFigurineType.NONE,
            shelf1Layer = FigurineLayerMode.BETWEEN_BOOKS,
            shelf2Figurine = BookcaseFigurineType.NONE,
            shelf2Layer = FigurineLayerMode.BETWEEN_BOOKS,
            plaqueText = "READER",
            maxRowWidthDp = 360.dp
        )

        for (row in rows) {
            val spines = row.items.filterIsInstance<ShelfItemPlan.VerticalSpine>()
            val stacks = row.items.filterIsInstance<ShelfItemPlan.HorizontalStack>()
            val leaning = row.items.filterIsInstance<ShelfItemPlan.LeaningPair>()

            assertTrue("Cover mode must NEVER contain vertical spines", spines.isEmpty())
            assertTrue("Cover mode must NEVER contain horizontal stacks", stacks.isEmpty())
            assertTrue("Cover mode must NEVER contain leaning pairs", leaning.isEmpty())
        }
    }

    @Test
    fun testCoverModeOmitsBrassPlaque() {
        val books = createDummyBooks(12)
        val rows = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = BookcaseLayoutPreset.COVER_GALLERY,
            shelf1Figurine = BookcaseFigurineType.NONE,
            shelf1Layer = FigurineLayerMode.BETWEEN_BOOKS,
            shelf2Figurine = BookcaseFigurineType.NONE,
            shelf2Layer = FigurineLayerMode.BETWEEN_BOOKS,
            plaqueText = "READER",
            maxRowWidthDp = 360.dp
        )

        for (row in rows) {
            assertFalse("Cover mode must omit brass plaque from ledges", row.hasPlaque)
        }
    }

    @Test
    fun testPillarsAndGuttersGeometryFillBayExactly() {
        val bayW = 360f
        val pillarW = 12f
        val gutterW = 16f
        val coverW = (bayW - 2 * pillarW - 4 * gutterW) / 3f

        // Total: 2 pillars (24) + 4 gutters (64) + 3 covers (3 * 90.6667 = 272)
        val total = 2 * pillarW + 4 * gutterW + 3 * coverW
        assertEquals(360f, total, 0.001f)
    }
}
