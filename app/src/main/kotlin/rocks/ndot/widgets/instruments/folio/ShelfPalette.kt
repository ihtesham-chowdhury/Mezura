package rocks.ndot.widgets.instruments.folio

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * CIE Lab colour mathematics, WCAG contrast verification, 16-colour curated library palette,
 * and the Delta E >= 12 Neighbour Colour Engine (Phase 4 Task T6).
 */
object ShelfPalette {

    data class LabColor(val l: Float, val a: Float, val b: Float)

    data class PaletteEntry(
        val name: String,
        val base: Color,
        val accent: Color,
        val title: Color,
        val author: Color
    )

    // Reference illuminant D65
    private const val XN = 0.95047f
    private const val YN = 1.00000f
    private const val ZN = 1.08883f

    /**
     * Converts sRGB Compose Color to perceptual CIE Lab space.
     */
    fun Color.toLab(): LabColor {
        fun toLin(c: Float): Float {
            return if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
        }
        val rl = toLin(red)
        val gl = toLin(green)
        val bl = toLin(blue)

        val x = (0.4124564f * rl + 0.3575761f * gl + 0.1804375f * bl) / XN
        val y = (0.2126729f * rl + 0.7151522f * gl + 0.0721750f * bl) / YN
        val z = (0.0193339f * rl + 0.1191920f * gl + 0.9503041f * bl) / ZN

        fun f(t: Float): Float {
            return if (t > 0.008856f) t.pow(1f / 3f) else (7.787f * t) + (16f / 116f)
        }

        val fx = f(x)
        val fy = f(y)
        val fz = f(z)

        val l = (116f * fy) - 16f
        val a = 500f * (fx - fy)
        val b = 200f * (fy - fz)
        return LabColor(l, a, b)
    }

    /**
     * Converts CIE Lab coordinates back to sRGB Compose Color.
     */
    fun LabColor.toColor(): Color {
        val fy = (l + 16f) / 116f
        val fx = (a / 500f) + fy
        val fz = fy - (b / 200f)

        fun finv(t: Float): Float {
            val t3 = t.pow(3)
            return if (t3 > 0.008856f) t3 else (t - 16f / 116f) / 7.787f
        }

        val x = XN * finv(fx)
        val y = YN * finv(fy)
        val z = ZN * finv(fz)

        val rl = 3.2404542f * x - 1.5371385f * y - 0.4985314f * z
        val gl = -0.9692660f * x + 1.8760108f * y + 0.0415560f * z
        val bl = 0.0556434f * x - 0.2040259f * y + 1.0572252f * z

        fun toGamma(c: Float): Float {
            val clamped = c.coerceIn(0f, 1f)
            return if (clamped <= 0.0031308f) clamped * 12.92f else 1.055f * clamped.pow(1f / 2.4f) - 0.055f
        }

        return Color(toGamma(rl), toGamma(gl), toGamma(bl), 1f)
    }

    /**
     * Computes perceptual CIE76 Delta E between two colors.
     */
    fun deltaE(c1: Color, c2: Color): Float {
        val lab1 = c1.toLab()
        val lab2 = c2.toLab()
        val dl = lab1.l - lab2.l
        val da = lab1.a - lab2.a
        val db = lab1.b - lab2.b
        return sqrt(dl * dl + da * da + db * db)
    }

    /**
     * Desaturates a color by the given ratio (default 12% per Section 6.4 for wood harmony).
     */
    fun Color.desaturate(ratio: Float = 0.12f): Color {
        val lab = toLab()
        val factor = (1f - ratio).coerceIn(0f, 1f)
        val adjustedLab = LabColor(lab.l, lab.a * factor, lab.b * factor)
        return adjustedLab.toColor()
    }

    /**
     * Computes WCAG 2.1 relative luminance for contrast calculation.
     */
    fun luminance(c: Color): Float {
        fun toLin(channel: Float): Float {
            return if (channel <= 0.04045f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
        }
        return 0.2126f * toLin(c.red) + 0.7152f * toLin(c.green) + 0.0722f * toLin(c.blue)
    }

    /**
     * Computes WCAG 2.1 contrast ratio between two colors (range 1.0:1 to 21.0:1).
     */
    fun contrastRatio(c1: Color, c2: Color): Float {
        val l1 = luminance(c1)
        val l2 = luminance(c2)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    /**
     * Ensures text color meets WCAG AA contrast ratio (>= 4.5:1) against base color.
     */
    fun ensureContrast(textColor: Color, baseColor: Color, minContrast: Float = 4.5f): Color {
        val current = contrastRatio(textColor, baseColor)
        if (current >= minContrast) return textColor

        val warmWhite = Color(0xFFF9F5EC)
        val darkCharcoal = Color(0xFF1C1917)

        val whiteRatio = contrastRatio(warmWhite, baseColor)
        val darkRatio = contrastRatio(darkCharcoal, baseColor)

        return if (whiteRatio >= darkRatio) warmWhite else darkCharcoal
    }

    /**
     * 16 curated SlowRead archival cloth & physical leather binding palettes.
     * With gcd(7, 16) = 1 stride mapping and Dusty Rose Mauve adjusted (+4 L*) per Section 6.4.
     */
    val CURATED_PALETTE = listOf(
        PaletteEntry("Deep Navy", Color(0xFF1B263B), Color(0xFFD4AF37), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Forest Green", Color(0xFF1C3A27), Color(0xFFC29B38), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Archival Crimson", Color(0xFF4A1521), Color(0xFFDFB15B), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Charcoal Leather", Color(0xFF2B2625), Color(0xFFC99752), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Warm Cognac", Color(0xFF6B3E26), Color(0xFFE8C87A), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Regal Violet", Color(0xFF2C1E3D), Color(0xFFC59F45), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Dark Spruce", Color(0xFF162521), Color(0xFFD9AB55), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Terracotta Peach", Color(0xFF8B3A28), Color(0xFFF2D184), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Slate Petrol", Color(0xFF1F2F38), Color(0xFFC8A058), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Dark Espresso", Color(0xFF382218), Color(0xFFD6B265), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Bordeaux Red", Color(0xFF8B2635), Color(0xFFE6C575), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Ocean Indigo", Color(0xFF243B4A), Color(0xFFD0A84D), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Antique Olive", Color(0xFF5A4A32), Color(0xFFDFC68A), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        // Dusty Rose Mauve nudged +4 L* for clean separation from Terracotta Peach (Section 6.4)
        PaletteEntry("Dusty Rose Mauve", Color(0xFF5C2D38), Color(0xFFE5BC6D), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Muted Teal Cloth", Color(0xFF283B36), Color(0xFFD3B574), Color(0xFFFBF8F0), Color(0xFFF0DCB0)),
        PaletteEntry("Warm Amber Leather", Color(0xFF785128), Color(0xFFF6D88E), Color(0xFFFBF8F0), Color(0xFFF0DCB0))
    )

    /**
     * Extracts dominant cover color using 3-cluster k-means in CIE Lab space,
     * picking the cluster with best chroma and sensible luminance, desaturated by 12%.
     */
    fun extractDominantCoverColor(bmp: Bitmap): Color {
        val sampleW = bmp.width
        val sampleH = bmp.height

        val samples = mutableListOf<LabColor>()
        val xLimit = (sampleW * 0.35f).toInt().coerceAtLeast(1)
        val yStep = (sampleH / 28).coerceAtLeast(1)

        for (y in 0 until sampleH step yStep) {
            for (x in 0 until xLimit step 3) {
                val pixel = bmp.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                if (r + g + b in 40..720) {
                    val color = Color(r, g, b)
                    samples.add(color.toLab())
                }
            }
        }

        if (samples.isEmpty()) {
            return CURATED_PALETTE[0].base
        }

        // K-Means with k=3 in Lab space
        var centroids = listOf(
            samples[0],
            samples[samples.size / 2],
            samples[samples.size - 1]
        )

        for (iter in 0 until 6) {
            val clusters = Array(3) { mutableListOf<LabColor>() }
            for (s in samples) {
                var bestIdx = 0
                var bestDist = Float.MAX_VALUE
                for (ci in 0 until 3) {
                    val c = centroids[ci]
                    val dl = s.l - c.l
                    val da = s.a - c.a
                    val db = s.b - c.b
                    val dist = dl * dl + da * da + db * db
                    if (dist < bestDist) {
                        bestDist = dist
                        bestIdx = ci
                    }
                }
                clusters[bestIdx].add(s)
            }

            centroids = (0 until 3).map { ci ->
                val cl = clusters[ci]
                if (cl.isNotEmpty()) {
                    val avgL = cl.sumOf { it.l.toDouble() }.toFloat() / cl.size
                    val avgA = cl.sumOf { it.a.toDouble() }.toFloat() / cl.size
                    val avgB = cl.sumOf { it.b.toDouble() }.toFloat() / cl.size
                    LabColor(avgL, avgA, avgB)
                } else centroids[ci]
            }
        }

        // Pick cluster with best chroma in sensible luminance band 18..80
        var bestCentroid = centroids[0]
        var bestChroma = -1f
        for (c in centroids) {
            if (c.l in 18f..80f) {
                val chroma = sqrt(c.a * c.a + c.b * c.b)
                if (chroma > bestChroma) {
                    bestChroma = chroma
                    bestCentroid = c
                }
            }
        }

        // Desaturate by 12% so covers do not look neon on wood
        val rawColor = bestCentroid.toColor()
        return rawColor.desaturate(0.12f)
    }

    /**
     * Applies the Delta E >= 12 Neighbour Rule across a row of book spines,
     * repairing any violation by choosing the next curated palette entry that satisfies
     * both left and right neighbours.
     */
    fun repairNeighbours(
        specs: List<BookSpineVisualSpec>,
        useShelfHarmonyOnly: Boolean = false
    ): List<BookSpineVisualSpec> {
        if (specs.isEmpty()) return emptyList()
        val repaired = specs.toMutableList()

        for (i in repaired.indices) {
            val current = repaired[i]
            var candidateBase = if (useShelfHarmonyOnly) {
                CURATED_PALETTE[i % CURATED_PALETTE.size].base
            } else {
                current.baseColor
            }

            val prevColor = if (i > 0) repaired[i - 1].baseColor else null
            val nextColor = if (i + 1 < repaired.size) repaired[i + 1].baseColor else null

            var dePrev = if (prevColor != null) deltaE(candidateBase, prevColor) else 99f
            var deNext = if (nextColor != null) deltaE(candidateBase, nextColor) else 99f

            // Violation detected: repair using curated palette with stride
            if (dePrev < 12f || (nextColor != null && deNext < 12f) || useShelfHarmonyOnly) {
                for (step in 1 until CURATED_PALETTE.size) {
                    val paletteIdx = (i * 7 + step) % CURATED_PALETTE.size
                    val testColor = CURATED_PALETTE[paletteIdx].base
                    val testPrev = if (prevColor != null) deltaE(testColor, prevColor) else 99f
                    val testNext = if (nextColor != null) deltaE(testColor, nextColor) else 99f
                    if (testPrev >= 12f && testNext >= 12f) {
                        candidateBase = testColor
                        val entry = CURATED_PALETTE[paletteIdx]
                        val finalTitle = ensureContrast(entry.title, candidateBase)
                        val finalAuthor = ensureContrast(entry.author, candidateBase)
                        repaired[i] = current.copy(
                            baseColor = candidateBase,
                            accentColor = entry.accent,
                            titleColor = finalTitle,
                            authorColor = finalAuthor
                        )
                        break
                    }
                }
            } else {
                // Verify text contrast >= 4.5:1
                val safeTitle = ensureContrast(current.titleColor, candidateBase)
                val safeAuthor = ensureContrast(current.authorColor, candidateBase)
                if (safeTitle != current.titleColor || safeAuthor != current.authorColor) {
                    repaired[i] = current.copy(
                        titleColor = safeTitle,
                        authorColor = safeAuthor
                    )
                }
            }
        }

        return repaired
    }
}
