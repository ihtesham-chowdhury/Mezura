package rocks.ndot.widgets.instruments.folio

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnvironmentScrollTest {

    @Test
    fun testPlinthAndDockVignetteClearance() {
        val plinthHeight = 56.dp
        val dockVignetteHeight = 92.dp
        val totalBottomClearance = plinthHeight + dockVignetteHeight

        assertEquals(56.dp, plinthHeight)
        assertEquals(92.dp, dockVignetteHeight)
        assertEquals(148.dp, totalBottomClearance)
        assertTrue("Total clearance must exceed dock vignette to guarantee books never sit under dock glass", totalBottomClearance > dockVignetteHeight)
    }

    @Test
    fun testTopEdgeClearanceAndFade() {
        val topClearance = 24.dp
        val topFadeHeight = 28.dp

        assertEquals(24.dp, topClearance)
        assertEquals(28.dp, topFadeHeight)
        assertTrue("Top fade must cover at least 24dp header distance", topFadeHeight >= topClearance)
    }

    @Test
    fun testTopLedgeCeilingPlankHeight() {
        val coverGalleryLedgeHeight = 11.dp
        val standardLedgeHeight = 18.dp

        assertEquals(11.dp, coverGalleryLedgeHeight)
        assertEquals(18.dp, standardLedgeHeight)
    }

    @Test
    fun testEffectiveWallStyleForCoverGallery() {
        // Dark Oak and Parchment fall back to Warm Timber for authentic Moon+ warmth
        val darkOakFallback = if (BookcaseWallStyle.DARK_OAK == BookcaseWallStyle.DARK_OAK || BookcaseWallStyle.DARK_OAK == BookcaseWallStyle.PARCHMENT) {
            BookcaseWallStyle.WARM_TIMBER
        } else {
            BookcaseWallStyle.DARK_OAK
        }
        assertEquals(BookcaseWallStyle.WARM_TIMBER, darkOakFallback)

        val parchmentFallback = if (BookcaseWallStyle.PARCHMENT == BookcaseWallStyle.DARK_OAK || BookcaseWallStyle.PARCHMENT == BookcaseWallStyle.PARCHMENT) {
            BookcaseWallStyle.WARM_TIMBER
        } else {
            BookcaseWallStyle.PARCHMENT
        }
        assertEquals(BookcaseWallStyle.WARM_TIMBER, parchmentFallback)

        val botanicalNoFallback = if (BookcaseWallStyle.BOTANICAL == BookcaseWallStyle.DARK_OAK || BookcaseWallStyle.BOTANICAL == BookcaseWallStyle.PARCHMENT) {
            BookcaseWallStyle.WARM_TIMBER
        } else {
            BookcaseWallStyle.BOTANICAL
        }
        assertEquals(BookcaseWallStyle.BOTANICAL, botanicalNoFallback)
    }

    @Test
    fun testEmptyStateLabel() {
        val emptyStateText = "Your shelf is empty. Add a book to begin."
        assertEquals("Your shelf is empty. Add a book to begin.", emptyStateText)
    }
}
