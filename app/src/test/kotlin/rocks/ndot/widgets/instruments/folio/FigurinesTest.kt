package rocks.ndot.widgets.instruments.folio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import rocks.ndot.widgets.instruments.folio.shelf.cache.FigurineBitmapCache

class FigurinesTest {

    @Test
    fun testFigurineTypesExistAndNonNull() {
        val types = BookcaseFigurineType.values()
        assertTrue(types.contains(BookcaseFigurineType.NONE))
        assertTrue(types.contains(BookcaseFigurineType.SITTING_CAT))
        assertTrue(types.contains(BookcaseFigurineType.CRESCENT_MOON))
        assertTrue(types.contains(BookcaseFigurineType.PILLAR_CANDLE))
        assertTrue(types.contains(BookcaseFigurineType.BRASS_HOURGLASS))
    }

    @Test
    fun testCandleFlameFlickerFourFramesCycle() {
        // 12 fps 4-frame cycle
        for (i in 0 until 40) {
            val flameTick = i / 12f
            val frameIdx = ((flameTick * 12f).toInt() % 4 + 4) % 4
            assertTrue(frameIdx in 0..3)
            assertEquals(i % 4, frameIdx)
        }
    }

    @Test
    fun testFigurineCacheKeyGeneration() {
        val keyCat = FigurineBitmapCache.makeKey(BookcaseFigurineType.SITTING_CAT, 204, 246, 0)
        assertEquals("SITTING_CAT_204x246_f0", keyCat)

        val keyCandle = FigurineBitmapCache.makeKey(BookcaseFigurineType.PILLAR_CANDLE, 204, 246, 3)
        assertEquals("PILLAR_CANDLE_204x246_f3", keyCandle)
    }

    @Test
    fun testFigurineLayerModesMutuallyExclusive() {
        val modes = FigurineLayerMode.values()
        assertEquals(2, modes.size)
        assertEquals(FigurineLayerMode.BETWEEN_BOOKS, FigurineLayerMode.fromSavedOrDefault("BEHIND_BOOKS"))
        assertTrue(modes.contains(FigurineLayerMode.BETWEEN_BOOKS))
        assertTrue(modes.contains(FigurineLayerMode.IN_FRONT_OF_BOOKS))
    }
}
