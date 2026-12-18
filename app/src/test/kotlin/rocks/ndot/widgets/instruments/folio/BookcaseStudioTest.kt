package rocks.ndot.widgets.instruments.folio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookcaseStudioTest {

    @Test
    fun testStudioTabsDefinition() {
        val tabs = listOf("APPEARANCE", "FIGURES", "LAYOUT", "DETAILS")
        assertEquals(4, tabs.size)
        assertEquals("APPEARANCE", tabs[0])
        assertEquals("FIGURES", tabs[1])
        assertEquals("LAYOUT", tabs[2])
        assertEquals("DETAILS", tabs[3])
    }

    @Test
    fun testCuratedWallAndWoodCount() {
        val wallOptions = listOf(
            BookcaseWallStyle.DARK_OAK,
            BookcaseWallStyle.WALNUT_PANELLING,
            BookcaseWallStyle.WARM_TIMBER,
            BookcaseWallStyle.DARK_WOOD,
            BookcaseWallStyle.BOTANICAL,
            BookcaseWallStyle.SAGE
        )
        assertEquals(6, wallOptions.size)

        val woodOptions = BookcaseLedgeStyle.values()
        assertEquals(4, woodOptions.size)
        assertTrue(woodOptions.contains(BookcaseLedgeStyle.CLASSIC))
        assertTrue(woodOptions.contains(BookcaseLedgeStyle.WALNUT))
        assertTrue(woodOptions.contains(BookcaseLedgeStyle.OAK))
        assertTrue(woodOptions.contains(BookcaseLedgeStyle.MAHOGANY))
    }

    @Test
    fun testFigurineStudioOptions() {
        val figurines = listOf(
            BookcaseFigurineType.NONE,
            BookcaseFigurineType.SITTING_CAT,
            BookcaseFigurineType.CRESCENT_MOON,
            BookcaseFigurineType.PILLAR_CANDLE,
            BookcaseFigurineType.BRASS_HOURGLASS
        )
        assertEquals(5, figurines.size)
    }

    @Test
    fun testLayoutPresetsCount() {
        val presets = listOf(
            BookcaseLayoutPreset.SPINE_COLLECTION,
            BookcaseLayoutPreset.COLLECTED_LIBRARY,
            BookcaseLayoutPreset.COVER_GALLERY,
            BookcaseLayoutPreset.STACKS_AND_VOLUMES,
            BookcaseLayoutPreset.MINIMAL_DISPLAY
        )
        assertEquals(5, presets.size)
    }

    @Test
    fun testBookcasePrefsLiveUpdateModel() {
        val defaultPrefs = BookcasePrefs()
        assertEquals(BookcaseWallStyle.DARK_OAK, defaultPrefs.wallStyle)
        assertEquals(BookcaseLedgeStyle.CLASSIC, defaultPrefs.ledgeStyle)
        assertFalse(defaultPrefs.showPlaque)
        assertTrue(defaultPrefs.showShadows)
        assertFalse(defaultPrefs.alignTops)
        assertTrue(defaultPrefs.leaningPair)

        val updated = defaultPrefs.copy(
            wallStyle = BookcaseWallStyle.WARM_TIMBER,
            alignTops = true,
            leaningPair = false
        )
        assertEquals(BookcaseWallStyle.WARM_TIMBER, updated.wallStyle)
        assertTrue(updated.alignTops)
        assertFalse(updated.leaningPair)
    }
}
