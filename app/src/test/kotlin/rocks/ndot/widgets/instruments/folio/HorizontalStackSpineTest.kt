package rocks.ndot.widgets.instruments.folio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HorizontalStackSpineTest {

    private val measurer = DeterministicSpineTextMeasurer()

    @Test
    fun test13SecondRecordingEdgeCasesRobinsonAndBengali() {
        val dp = 3.0f
        val sp = 3.0f
        val stackWidthPx = 148f * dp
        val stackHeightPx = 26f * dp

        // Defect cases identified from screen-20261108-013252.mp4 at 13s
        val testCases = listOf(
            Pair("Robinson Crusoe", "Robinson"),
            Pair("রেইনড্রপস", "হুমায়ূন আহমেদ"),
            Pair("Normal People", "Sally Rooney"),
            Pair("Pet Sematary", "Stephen King")
        )

        for ((title, author) in testCases) {
            val layout = DynamicSpineTextEngine.solveHorizontalStackText(
                rawTitle = title,
                rawAuthor = author,
                edgeWidthPx = stackWidthPx,
                edgeHeightPx = stackHeightPx,
                edgeHeightDp = 26f,
                minFontSizePx = 5.0f * sp,
                maxFontSizePx = 11.5f * sp,
                measurer = measurer
            )

            // Column split: Author 26%
            val expectedAuthorW = stackWidthPx * 0.26f
            assertEquals(expectedAuthorW, layout.authorZoneWidthPx, 1.0f)

            // Strict clamp check: no author line may exceed authorZoneWidth
            if (layout.authorLines.isNotEmpty() && layout.authorFontSizePx != null) {
                for (line in layout.authorLines) {
                    val measuredW = measurer.measureWidthPx(line, layout.authorFontSizePx!!, isBold = true, script = layout.scriptClass)
                    assertTrue(
                        "Author line '$line' width ($measuredW px) must be <= authorZoneWidth (${layout.authorZoneWidthPx} px)",
                        measuredW <= layout.authorZoneWidthPx + 0.5f
                    )
                }
            }

            // Strict title clamp check
            for (line in layout.titleLines) {
                val measuredW = measurer.measureWidthPx(line, layout.titleFontSizePx, isBold = true, script = layout.scriptClass)
                assertTrue(
                    "Title line '$line' width ($measuredW px) must be <= titleZoneWidth (${layout.titleZoneWidthPx} px)",
                    measuredW <= layout.titleZoneWidthPx + 0.5f
                )
            }
        }
    }

    @Test
    fun testNoTextCrossesZoneBoundaryAcross200Fixtures() {
        val dp = 3.0f
        val sp = 3.0f
        val stackWidthPx = 148f * dp
        val stackHeightPx = 26f * dp

        val authors = listOf(
            "Robinson", "Sally Rooney", "Stephen King", "Yuval Noah Harari",
            "হুমায়ূন আহমেদ", "রবীন্দ্রনাথ ঠাকুর", "Viktor E. Frankl", "Leo Tolstoy",
            "F. Scott Fitzgerald", "J.K. Rowling", "Arthur Conan Doyle", "George Orwell"
        )

        val titles = listOf(
            "The Way of Kings", "Atomic Habits", "Sapiens: A Brief History",
            "ডায়েরি", "গীতাঞ্জলি", "The Great Gatsby", "To Kill a Mockingbird",
            "Thinking, Fast and Slow", "Normal People", "Pet Sematary",
            "Dungeon Crawler Carl", "The Housemaid", "Identity Unknown"
        )

        for (i in 0 until 200) {
            val author = authors[i % authors.size]
            val title = titles[i % titles.size] + if (i % 3 == 0) " Vol. $i" else ""

            val layout = DynamicSpineTextEngine.solveHorizontalStackText(
                rawTitle = title,
                rawAuthor = author,
                edgeWidthPx = stackWidthPx,
                edgeHeightPx = stackHeightPx,
                edgeHeightDp = 26f,
                minFontSizePx = 5.0f * sp,
                maxFontSizePx = 11.5f * sp,
                measurer = measurer
            )

            assertTrue(layout.fitsWithinBounds)

            // Verify author boundary
            if (layout.authorLines.isNotEmpty() && layout.authorFontSizePx != null) {
                for (line in layout.authorLines) {
                    val lineW = measurer.measureWidthPx(line, layout.authorFontSizePx!!, isBold = true, script = layout.scriptClass)
                    assertTrue(
                        "Fixture $i: Author line '$line' ($lineW) > author zone (${layout.authorZoneWidthPx})",
                        lineW <= layout.authorZoneWidthPx + 0.5f
                    )
                }
            }

            // Verify title boundary
            for (line in layout.titleLines) {
                val lineW = measurer.measureWidthPx(line, layout.titleFontSizePx, isBold = true, script = layout.scriptClass)
                assertTrue(
                    "Fixture $i: Title line '$line' ($lineW) > title zone (${layout.titleZoneWidthPx})",
                    lineW <= layout.titleZoneWidthPx + 0.5f
                )
            }
        }
    }

    @Test
    fun testHeightBelow26DpProducesOneTitleLineOnly() {
        val dp = 3.0f
        val sp = 3.0f
        val stackWidthPx = 148f * dp
        val stackHeightPx = 22f * dp

        val layout = DynamicSpineTextEngine.solveHorizontalStackText(
            rawTitle = "The Great Gatsby",
            rawAuthor = "F. Scott Fitzgerald",
            edgeWidthPx = stackWidthPx,
            edgeHeightPx = stackHeightPx,
            edgeHeightDp = 22f, // < 26dp
            minFontSizePx = 5.0f * sp,
            maxFontSizePx = 11.5f * sp,
            measurer = measurer
        )

        assertEquals("Below 26dp must produce 1 title line only", 1, layout.titleLines.size)
        assertTrue("Below 26dp must omit author", layout.authorLines.isEmpty())
        assertTrue("didOmitAuthor flag must be true", layout.didOmitAuthor)
    }
}
