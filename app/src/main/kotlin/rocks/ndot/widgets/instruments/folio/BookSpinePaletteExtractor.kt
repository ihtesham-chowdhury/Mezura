package rocks.ndot.widgets.instruments.folio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.math.abs

/**
 * Visual binding styles representing physical book craftsmanship.
 */
enum class SpineBindingStyle(val label: String) {
    CLOTH_CLASSIC("Cloth Classic"),       // Matte fabric, clean minimal gold rules at head/tail
    GILT_LEATHER("Gilt Leather"),         // 4 raised horizontal ribs with dual specular highlight/shadow lines, gold foil title
    MODERN_TRADE("Modern Trade"),         // Flat minimalist cloth, bold typography, contrasting author tag, 0 ribs
    ARCHIVAL_LIBRARY("Archival Library"), // Framed parchment or gold title label, publisher seal
    DECORATIVE_EDITION("Decorative Edition") // Embossed ornamental medallion / filigree flourish, foil borders
}

data class BookSpineVisualSpec(
    val baseColor: Color,
    val shadowColor: Color,
    val highlightColor: Color,
    val accentColor: Color,
    val titleColor: Color,
    val authorColor: Color,
    val thicknessDp: Dp,
    val heightDp: Dp,
    val bindingStyle: SpineBindingStyle,
    val numRibs: Int,
    val coverBitmap: Bitmap? = null
)

/**
 * Derives authentic bookbinding spine palettes, dimensions, and texture specs
 * from book cover bitmaps (or deterministic physical cloth/leather palettes).
 * Enforces Phase 4 Colour System:
 * - Cover dominant colour extraction via CIE Lab k-means with 12% desaturation.
 * - Delta E >= 12 neighbour rule with palette repair.
 * - WCAG AA contrast ratio >= 4.5:1.
 */
object BookSpinePaletteExtractor {

    private val specCache = mutableMapOf<String, BookSpineVisualSpec>()

    fun getSpineSpec(context: Context, book: BookItem): BookSpineVisualSpec {
        specCache[book.id]?.let { return it }

        // Thickness mapped from pages: pocket books ~22dp, novels ~28dp, thick anthologies ~36dp
        val thickness = (22.0f + ((book.totalPages.coerceAtLeast(40) - 40).toFloat() / 760f) * 14.0f).coerceIn(22.0f, 36.0f).dp

        // Deterministic height variation across 6 steps for rich organic shelf rhythm (118dp..148dp)
        val heightSteps = listOf(118.dp, 124.dp, 130.dp, 136.dp, 142.dp, 148.dp)
        val stepIdx = abs(book.id.hashCode()) % heightSteps.size
        val height = heightSteps[stepIdx]

        // Deterministic binding style allocation
        val styles = SpineBindingStyle.values()
        val bindingStyle = styles[abs((book.title + book.id).hashCode()) % styles.size]
        val numRibs = when (bindingStyle) {
            SpineBindingStyle.GILT_LEATHER -> 4
            SpineBindingStyle.ARCHIVAL_LIBRARY -> 2
            SpineBindingStyle.DECORATIVE_EDITION -> 3
            SpineBindingStyle.CLOTH_CLASSIC -> 0
            SpineBindingStyle.MODERN_TRADE -> 0
        }

        var sampledBaseColor: Color? = null
        var coverBmp: Bitmap? = null

        val coverFile = book.resolveCoverFile(context)
        if (coverFile != null && coverFile.exists()) {
            try {
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                val bmp = BitmapFactory.decodeFile(coverFile.absolutePath, opts)
                if (bmp != null) {
                    coverBmp = bmp
                    // CIE Lab k-means 3 clusters, best chroma, 12% desaturation (Section 6.4)
                    sampledBaseColor = ShelfPalette.extractDominantCoverColor(bmp)
                }
            } catch (_: Exception) {}
        }

        // Fallback to 16 curated physical leather & archival cloth binding palettes
        val paletteIdx = abs((book.title + book.author).hashCode()) % ShelfPalette.CURATED_PALETTE.size
        val fallback = ShelfPalette.CURATED_PALETTE[paletteIdx]

        val base = sampledBaseColor ?: fallback.base
        val accent = fallback.accent

        // Derive highlight and shadow tones for realistic cylindrical lighting (key light top-left)
        val highlightColor = Color(
            (base.red * 1.14f).coerceAtMost(1f),
            (base.green * 1.14f).coerceAtMost(1f),
            (base.blue * 1.14f).coerceAtMost(1f)
        )
        val shadowColor = Color(
            base.red * 0.72f,
            base.green * 0.72f,
            base.blue * 0.72f
        )

        // Ensure WCAG contrast >= 4.5:1 against baseColor
        val titleColor = ShelfPalette.ensureContrast(fallback.title, base, 4.5f)
        val authorColor = ShelfPalette.ensureContrast(fallback.author, base, 4.5f)

        val spec = BookSpineVisualSpec(
            baseColor = base,
            shadowColor = shadowColor,
            highlightColor = highlightColor,
            accentColor = accent,
            titleColor = titleColor,
            authorColor = authorColor,
            thicknessDp = thickness,
            heightDp = height,
            bindingStyle = bindingStyle,
            numRibs = numRibs,
            coverBitmap = coverBmp
        )
        specCache[book.id] = spec
        return spec
    }

    /**
     * Resolves spine visual specifications for an entire shelf row and guarantees
     * that 100% of adjacent pairs satisfy Delta E >= 12 via neighbour repair.
     */
    fun getSpineSpecsForShelf(
        context: Context,
        books: List<BookItem>,
        shelfHarmony: Boolean = false
    ): List<BookSpineVisualSpec> {
        val raw = books.map { getSpineSpec(context, it) }
        return ShelfPalette.repairNeighbours(raw, useShelfHarmonyOnly = shelfHarmony)
    }

    fun clearCache() {
        specCache.clear()
    }
}
