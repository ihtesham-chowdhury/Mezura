package rocks.ndot.widgets.instruments.folio

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import rocks.ndot.widgets.instruments.folio.ShelfPalette.desaturate
import rocks.ndot.widgets.instruments.folio.ShelfPalette.toColor
import rocks.ndot.widgets.instruments.folio.ShelfPalette.toLab

class ShelfPaletteTest {

    @Test
    fun testCieLabRoundTripAccuracy() {
        val testColors = listOf(
            Color(0xFF1B263B), // Navy
            Color(0xFF4A1521), // Crimson
            Color(0xFF9E6472), // Dusty Rose
            Color(0xFF8B3A28), // Terracotta
            Color(0xFFF9F5EC), // Warm white
            Color(0xFF1C1917)  // Charcoal
        )

        for (c in testColors) {
            val lab = c.toLab()
            val recovered = lab.toColor()
            val delta = ShelfPalette.deltaE(c, recovered)
            assertTrue("Round-trip CIE Lab delta E ($delta) should be < 1.0", delta < 1.0f)
        }
    }

    @Test
    fun testDustyRoseMauveSeparationFromTerracottaPeach() {
        val terracotta = ShelfPalette.CURATED_PALETTE.first { it.name == "Terracotta Peach" }.base
        val dustyRose = ShelfPalette.CURATED_PALETTE.first { it.name == "Dusty Rose Mauve" }.base
        val delta = ShelfPalette.deltaE(terracotta, dustyRose)
        assertTrue("Terracotta Peach and Dusty Rose Mauve must have Delta E >= 12 (was $delta)", delta >= 12.0f)
    }

    @Test
    fun testAllCuratedPalettesMeetWcagContrast() {
        for (entry in ShelfPalette.CURATED_PALETTE) {
            val titleContrast = ShelfPalette.contrastRatio(entry.title, entry.base)
            val authorContrast = ShelfPalette.contrastRatio(entry.author, entry.base)
            assertTrue(
                "Palette '${entry.name}' title contrast ($titleContrast) must be >= 4.5:1",
                titleContrast >= 4.5f
            )
            assertTrue(
                "Palette '${entry.name}' author contrast ($authorContrast) must be >= 4.5:1",
                authorContrast >= 4.5f
            )
        }
    }

    @Test
    fun testNeighbourRule100PercentComplianceOn235Fixture() {
        val fixtureBooks = (1..235).map { idx ->
            BookItem(
                id = "book-fixture-$idx",
                title = "Library Volume $idx",
                author = "Author $idx",
                totalPages = 150 + (idx * 17) % 650,
                currentPage = 30,
                rating = 4,
                status = BookStatus.COMPLETED,
                shelfPosture = BookShelfPosture.AUTO
            )
        }

        // Generate synthetic spine visual specs for all 235 books
        val rawSpecs = fixtureBooks.mapIndexed { idx, book ->
            val palette = ShelfPalette.CURATED_PALETTE[idx % ShelfPalette.CURATED_PALETTE.size]
            BookSpineVisualSpec(
                baseColor = palette.base,
                shadowColor = palette.base,
                highlightColor = palette.accent,
                accentColor = palette.accent,
                titleColor = palette.title,
                authorColor = palette.author,
                thicknessDp = 28.dp,
                heightDp = 136.dp,
                bindingStyle = SpineBindingStyle.CLOTH_CLASSIC,
                numRibs = 0
            )
        }

        // Apply neighbour repair across rows of 11-12 books
        val rows = rawSpecs.chunked(12)
        for ((rowIdx, row) in rows.withIndex()) {
            val repairedRow = ShelfPalette.repairNeighbours(row)
            for (i in 0 until repairedRow.size - 1) {
                val de = ShelfPalette.deltaE(repairedRow[i].baseColor, repairedRow[i + 1].baseColor)
                assertTrue(
                    "Adjacent spines $i and ${i+1} on row $rowIdx must have Delta E >= 12 (was $de)",
                    de >= 12.0f
                )
            }
        }
    }

    @Test
    fun testTextContrastNeverBelow4Point5() {
        // Test contrast enforcement across arbitrary dark and light background colors
        val arbitraryColors = listOf(
            Color(0xFF101010),
            Color(0xFF234567),
            Color(0xFF89ABCD),
            Color(0xFFEFEFEF),
            Color(0xFFCCA563)
        )

        for (bg in arbitraryColors) {
            val text = Color(0xFFC0A669) // Sample text
            val safeText = ShelfPalette.ensureContrast(text, bg, 4.5f)
            val contrast = ShelfPalette.contrastRatio(safeText, bg)
            assertTrue("Contrast on background $bg must be >= 4.5 (was $contrast)", contrast >= 4.5f)
        }
    }

    @Test
    fun testDesaturationRatio() {
        val vibrant = Color(0xFFFF0055)
        val desaturated = vibrant.desaturate(0.12f)
        val labVibrant = vibrant.toLab()
        val labDesat = desaturated.toLab()

        val chroma1 = kotlin.math.sqrt(labVibrant.a * labVibrant.a + labVibrant.b * labVibrant.b)
        val chroma2 = kotlin.math.sqrt(labDesat.a * labDesat.a + labDesat.b * labDesat.b)
        assertTrue("Chroma should decrease after desaturation", chroma2 < chroma1)
        assertEquals(chroma1 * 0.88f, chroma2, 0.5f)
    }
}
