package rocks.ndot.widgets.instruments.folio

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.min

/**
 * Script classification for spine typography layout and font selection.
 */
enum class SpineScriptClass { LATIN, BENGALI, MIXED }

/**
 * Pure measurement interface allowing deterministic unit testing on standard JVM
 * without depending on android.graphics.Paint mock stubs.
 */
interface SpineTextMeasurer {
    fun measureWidthPx(text: String, fontSizePx: Float, isBold: Boolean, script: SpineScriptClass): Float
    fun getFontMetricsPx(fontSizePx: Float, isBold: Boolean, script: SpineScriptClass): FontMetricsSnapshot
}

/**
 * Font metrics snapshot encapsulating baseline ascents, descents, and visual box height.
 */
data class FontMetricsSnapshot(
    val ascentPx: Float,   // Negative value above baseline (e.g. -22.5f)
    val descentPx: Float,  // Positive value below baseline (e.g. +6.0f)
    val leadingPx: Float = 0f
) {
    val visualHeightPx: Float get() = (descentPx - ascentPx)
    /** Exact vertical offset from the geometric center of a line box to its Paint baseline */
    val centerBaselineOffsetPx: Float get() = -(ascentPx + descentPx) * 0.5f
}

/**
 * Complete mathematical layout result for vertical spine rendering.
 * Origin (0,0) is at spine center (w/2, h/2). Rotated X axis runs from head (-h/2) to foot (+h/2).
 */
data class SpineTextLayoutResult(
    val titleLines: List<String>,
    val titleFontSizePx: Float,
    val titleLineStepPx: Float,
    val authorText: String?,
    val authorFontSizePx: Float,
    val titleZoneCenterOffsetPx: Float,  // Offset along rotated X axis from spine center (0f)
    val authorZoneCenterOffsetPx: Float, // Offset along rotated X axis from spine center (0f)
    val dividerOffsetPx: Float?,         // Optional ornamental dot X offset between Title & Author
    val scriptClass: SpineScriptClass,
    val fitsWithinBounds: Boolean,
    val autoPromote: Boolean = false,
    val letterSpacingEm: Float = 0f,
    val horizontalAuthorLines: List<String> = emptyList(),
    val horizontalAuthorFontSizePx: Float = 0f
) {
    // Backward-compatible properties for legacy callers
    val didOmitAuthor: Boolean get() = authorText.isNullOrBlank()
    val authorLines: List<String> get() = if (authorText.isNullOrBlank()) emptyList() else listOf(authorText)
    val titleCenterX: Float get() = titleZoneCenterOffsetPx
    val authorCenterX: Float get() = authorZoneCenterOffsetPx
    val titleLineSpacingPx: Float get() = titleLineStepPx
    val authorLineSpacingPx: Float get() = 0f
    val didUseCompactTitle: Boolean get() = false
}

/**
 * Result of the dedicated horizontal-stack spine text solver.
 * Horizontal book edges do not rotate text; they require distinct layout rules.
 */
data class HorizontalStackSpineLayoutResult(
    val titleLines: List<String>,
    val authorLines: List<String> = emptyList(),
    val titleFontSizePx: Float,
    val authorFontSizePx: Float? = null,
    val titleLineSpacingPx: Float,
    val titleZoneWidthPx: Float,
    val authorZoneWidthPx: Float = 0f,
    val titleCenterX: Float,
    val authorCenterX: Float = 0f,
    val didOmitAuthor: Boolean = false,
    val fitsWithinBounds: Boolean = true,
    val scriptClass: SpineScriptClass = SpineScriptClass.LATIN
)

/**
 * Developer-only diagnostics flag for spine text bounds verification.
 * In development builds, set to true to visualize inner safe bounds and highlight overflows.
 */
object BookcaseDebug {
    var showSpineDiagnostics: Boolean = false
}

/**
 * Normalizer for book titles and author names on physical spines.
 * Prevents subtitle clutter and overly long author strings from forcing ellipsis truncation.
 */
object SpineTextNormalizer {

    /**
     * Removes subtitles after ':', '—', '–', '(', '[', '|' only when title is > 18 chars,
     * so "The Intelligence Trap: Why Smart People Make Dumb Mistakes" becomes
     * "The Intelligence Trap" (just like the primary title printed on a real physical spine).
     * Never modifies the saved database metadata in BookStore.
     */
    fun cleanTitleForSpine(rawTitle: String, compact: Boolean = false): String {
        val t = rawTitle.trim().replace(Regex("\\s+"), " ")
        if (!compact && t.length <= 18) return t
        val delimiters = charArrayOf(':', '—', '–', '(', '[', '|')
        val idx = t.indexOfAny(delimiters)
        if (idx in 4..32) {
            return t.substring(0, idx).trim()
        }
        return t
    }

    /**
     * Extracts a compact, spine-authentic Author label so the author never steals
     * space from the title or truncates with "...":
     * - If multiple authors ("A & B" or Bengali conjunctions), takes the first author.
     * - For English names > 12 chars ("Viktor E. Frankl" -> "Frankl"),
     *   uses concise surname when spine length is tight.
     */
    fun cleanAuthorForSpine(rawAuthor: String, compact: Boolean = false): String {
        val firstAuthor = rawAuthor
            .split(Regex("[,;&]|\\s+(?:এবং|ও|and)\\s+", RegexOption.IGNORE_CASE))
            .firstOrNull()?.trim() ?: rawAuthor.trim()
        if (!compact || firstAuthor.length <= 12) return firstAuthor
        val parts = firstAuthor.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size >= 2) {
            return parts.last()
        }
        return firstAuthor
    }
}

/**
 * Android Paint implementation of SpineTextMeasurer.
 */
class AndroidPaintSpineTextMeasurer(
    private val paint: Paint,
    private val typefaceBengali: Typeface? = null,
    private val typefaceDefault: Typeface? = null
) : SpineTextMeasurer {
    override fun measureWidthPx(text: String, fontSizePx: Float, isBold: Boolean, script: SpineScriptClass): Float {
        configure(fontSizePx, isBold, script)
        return paint.measureText(text)
    }

    override fun getFontMetricsPx(fontSizePx: Float, isBold: Boolean, script: SpineScriptClass): FontMetricsSnapshot {
        configure(fontSizePx, isBold, script)
        val fm = paint.fontMetrics
        return FontMetricsSnapshot(
            ascentPx = fm.ascent,
            descentPx = fm.descent,
            leadingPx = fm.leading
        )
    }

    private fun configure(fontSizePx: Float, isBold: Boolean, script: SpineScriptClass) {
        paint.textSize = fontSizePx
        paint.isFakeBoldText = isBold
        if (script == SpineScriptClass.BENGALI || script == SpineScriptClass.MIXED) {
            if (typefaceBengali != null) paint.typeface = typefaceBengali
            paint.letterSpacing = 0f
        } else {
            if (typefaceDefault != null) paint.typeface = typefaceDefault
        }
    }
}

/**
 * Deterministic pure Kotlin implementation of SpineTextMeasurer for unit tests.
 */
class DeterministicSpineTextMeasurer(
    private val charWidthFactor: Float = 0.58f,
    private val ascentFactor: Float = 0.78f,
    private val descentFactor: Float = 0.22f
) : SpineTextMeasurer {
    override fun measureWidthPx(text: String, fontSizePx: Float, isBold: Boolean, script: SpineScriptClass): Float {
        val multiplier = if (script == SpineScriptClass.BENGALI || script == SpineScriptClass.MIXED) 0.65f else charWidthFactor
        val boldFactor = if (isBold) 1.05f else 1.0f
        return text.length * fontSizePx * multiplier * boldFactor
    }

    override fun getFontMetricsPx(fontSizePx: Float, isBold: Boolean, script: SpineScriptClass): FontMetricsSnapshot {
        val extra = if (script == SpineScriptClass.BENGALI) 1.25f else 1.0f
        return FontMetricsSnapshot(
            ascentPx = -fontSizePx * ascentFactor * extra,
            descentPx = fontSizePx * descentFactor * extra,
            leadingPx = 0f
        )
    }
}

/**
 * Detects whether a string is LATIN, BENGALI, or MIXED.
 */
fun detectScriptClass(text: String): SpineScriptClass {
    var hasBengali = false
    var hasLatin = false
    for (ch in text) {
        if (ch in '\u0980'..'\u09FF') hasBengali = true
        else if (ch in 'A'..'Z' || ch in 'a'..'z') hasLatin = true
    }
    return when {
        hasBengali && hasLatin -> SpineScriptClass.MIXED
        hasBengali -> SpineScriptClass.BENGALI
        else -> SpineScriptClass.LATIN
    }
}

/**
 * The Dynamic Zero-Ellipsis Spine Typography Engine.
 * Implements deterministic book-size policies (Pillar 1) across vertical spines and horizontal stacks.
 */
object DynamicSpineTextEngine {

    fun detectScriptClass(text: String): SpineScriptClass = rocks.ndot.widgets.instruments.folio.detectScriptClass(text)

    /**
     * Splits `words` into `lineCount` lines (1, 2, or 3) such that the maximum line width is minimized,
     * maintaining complete word boundaries and Bengali grapheme cluster integrity.
     */
    fun splitWordsBalanced(words: List<String>, lineCount: Int): List<String> {
        if (lineCount <= 1 || words.size <= 1) return listOf(words.joinToString(" "))
        if (lineCount == 2) {
            var bestSplit = 1
            var bestDiff = Int.MAX_VALUE
            val totalChars = words.sumOf { it.length }
            var runningChars = 0
            for (i in 1 until words.size) {
                runningChars += words[i - 1].length
                val diff = abs(runningChars - (totalChars - runningChars))
                if (diff < bestDiff) {
                    bestDiff = diff
                    bestSplit = i
                }
            }
            return listOf(
                words.subList(0, bestSplit).joinToString(" "),
                words.subList(bestSplit, words.size).joinToString(" ")
            )
        }
        // 3 lines balanced by character count
        if (words.size == 2) return words
        val totalChars = words.sumOf { it.length }
        val targetPerLine = totalChars / 3f
        val result = mutableListOf<String>()
        var currentLine = mutableListOf<String>()
        var currentLen = 0
        for ((idx, w) in words.withIndex()) {
            currentLine.add(w)
            currentLen += w.length
            val remainingWords = words.size - idx - 1
            val remainingLines = 3 - result.size - 1
            if (remainingLines > 0 && (currentLen >= targetPerLine || remainingWords == remainingLines)) {
                result.add(currentLine.joinToString(" "))
                currentLine = mutableListOf()
                currentLen = 0
            }
        }
        if (currentLine.isNotEmpty()) {
            if (result.size < 3) result.add(currentLine.joinToString(" "))
            else result[2] = result[2] + " " + currentLine.joinToString(" ")
        }
        return result
    }

    /**
     * The Bulletproof Vertical Spine Fitting Algorithm (Section 3.5).
     * Binary-searches the maximum font size in [minTitlePx..maxTitlePx] adhering to
     * the Height x Thickness Hierarchy and script safety rules.
     */
    fun fitVerticalSpine(
        rawTitle: String,
        rawAuthor: String,
        spineWidthPx: Float,
        spineHeightPx: Float,
        density: Float,            // LocalDensity.current.density
        fontScale: Float = 1.0f,   // LocalDensity.current.fontScale
        ornamentHeadFootReservePx: Float = 0f,
        measurer: SpineTextMeasurer
    ): SpineTextLayoutResult {
        val dp = density
        val sp = density * fontScale.coerceIn(0.85f, 1.15f)

        val spineWidthDp = spineWidthPx / dp
        val spineHeightDp = spineHeightPx / dp

        // Geometry (dp -> px):
        // Side insets: ix = 2.5 if W >= 28 else 1.5
        val ixPx = if (spineWidthDp >= 28f) 2.5f * dp else 1.5f * dp
        val topInsetPx = 0.06f * spineHeightPx
        val bottomInsetPx = 0.08f * spineHeightPx
        val hasBands = (ornamentHeadFootReservePx > 0f) || (spineWidthDp >= 26f)
        val bandReservePx = if (hasBands) 0.14f * spineHeightPx else 0f

        val Tmax = (spineWidthPx - ixPx * 2f).coerceAtLeast(6f * dp)
        val Lmax = (spineHeightPx - topInsetPx - bottomInsetPx - bandReservePx).coerceAtLeast(24f * dp)

        val script = detectScriptClass(rawTitle)
        val cleanTitle = SpineTextNormalizer.cleanTitleForSpine(rawTitle, compact = false)
        val displayTitle = if (script == SpineScriptClass.LATIN) cleanTitle.uppercase() else cleanTitle

        // Bengali rule: if W < 28dp, force n = 1 line (keeps upper matras and lower conjuncts clear)
        // Latin rule: if W < 22dp, force 1 line; < 28dp up to 2 lines; >= 28dp up to 3 lines
        val maxLinesAllowed = when {
            script == SpineScriptClass.BENGALI -> if (spineWidthDp < 28f) 1 else 2
            spineWidthDp < 22f || spineHeightDp < 85f -> 1
            spineWidthDp < 28f -> 2
            else -> 3
        }

        val minTitlePx = 5.8f * sp
        val maxTitlePx = 14.0f * sp

        // Thin spines: if W < 24dp, no author!
        val canTryAuthor = (spineWidthDp >= 24f) && (spineHeightDp >= 110f) && rawAuthor.isNotBlank()
        val authorCandidate = if (canTryAuthor) {
            val a = SpineTextNormalizer.cleanAuthorForSpine(rawAuthor, compact = true)
            if (script == SpineScriptClass.LATIN && detectScriptClass(a) == SpineScriptClass.LATIN) a.uppercase() else a
        } else null

        // Solve for largest size s in [5.8sp, 14.0sp] for a given available length
        fun solveLines(titleStr: String, availableLenPx: Float, letterSpacingEm: Float = 0f): Pair<List<String>, Float>? {
            val words = titleStr.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return Pair(emptyList(), minTitlePx)

            var bestLines: List<String>? = null
            var bestFontPx = -1f
            var bestLineCount = 1

            for (lc in 1..maxLinesAllowed.coerceAtMost(words.size).coerceAtLeast(1)) {
                val lines = splitWordsBalanced(words, lc)
                var lo = minTitlePx
                var hi = maxTitlePx
                var fittedPx = -1f

                repeat(12) {
                    val mid = (lo + hi) * 0.5f
                    val fm = measurer.getFontMetricsPx(mid, isBold = true, script = script)
                    val baseVisualH = fm.visualHeightPx
                    val lineStep = baseVisualH * (if (script == SpineScriptClass.BENGALI) 1.05f else 0.92f)
                    val totalThickness = baseVisualH + (lc - 1) * lineStep
                    val widestLine = lines.maxOf {
                        val baseW = measurer.measureWidthPx(it, mid, isBold = true, script = script)
                        if (letterSpacingEm != 0f) baseW * (1f + letterSpacingEm) else baseW
                    }

                    if (totalThickness <= Tmax && widestLine <= availableLenPx) {
                        fittedPx = mid
                        lo = mid
                    } else {
                        hi = mid
                    }
                }

                if (fittedPx >= minTitlePx) {
                    val candidateSizeSp = fittedPx / sp
                    if (bestLines == null) {
                        bestLines = lines
                        bestFontPx = fittedPx
                        bestLineCount = lc
                    } else if (candidateSizeSp >= 9.0f && bestLineCount > lc) {
                        bestLines = lines
                        bestFontPx = fittedPx
                        bestLineCount = lc
                    } else if (fittedPx > bestFontPx && (bestFontPx / sp) < 9.0f) {
                        bestLines = lines
                        bestFontPx = fittedPx
                        bestLineCount = lc
                    }
                }
            }

            return if (bestLines != null && bestFontPx >= minTitlePx) Pair(bestLines, bestFontPx) else null
        }

        // Phase 5 Task T2: Vertical text is 100% Book Title only (never append " • $author" to vertical string).
        // Optional horizontal Author at top cap (0°, 5.0sp..6.4sp) only if spineWidth >= 26dp.
        var hAuthorLines: List<String> = emptyList()
        var hAuthorFontPx = 0f
        var topCapReservePx = 0f

        if (spineWidthDp >= 26f && rawAuthor.isNotBlank()) {
            val aScript = detectScriptClass(rawAuthor)
            val cleanA = SpineTextNormalizer.cleanAuthorForSpine(rawAuthor, compact = true).let {
                if (aScript == SpineScriptClass.LATIN) it.uppercase() else it
            }
            val targetFontPx = (spineWidthPx * 0.22f).coerceIn(5.0f * sp, 6.4f * sp)
            val maxAvailableW = spineWidthPx - 4f * dp
            val words = cleanA.split(Regex("\\s+")).filter { it.isNotEmpty() }

            val singleLineWidth = measurer.measureWidthPx(cleanA, targetFontPx, isBold = true, script = aScript)
            if (singleLineWidth <= maxAvailableW) {
                hAuthorLines = listOf(cleanA)
                hAuthorFontPx = targetFontPx
                topCapReservePx = 18f * dp
            } else if (words.size in 2..3) {
                val twoLines = splitWordsBalanced(words, 2)
                val maxW = twoLines.maxOf { measurer.measureWidthPx(it, targetFontPx, isBold = true, script = aScript) }
                if (maxW <= maxAvailableW) {
                    hAuthorLines = twoLines
                    hAuthorFontPx = targetFontPx
                    topCapReservePx = 26f * dp
                }
            }
        }

        val usableSpineHeightPx = (Lmax - topCapReservePx).coerceAtLeast(24f * dp)
        val titleTargetBudgetPx = usableSpineHeightPx * 0.92f

        // Pass 1: Solve 100% Title within titleTargetBudgetPx or usableSpineHeightPx
        val solvedTitleOnly = solveLines(displayTitle, titleTargetBudgetPx)
            ?: solveLines(displayTitle, usableSpineHeightPx)
            ?: solveLines(
                SpineTextNormalizer.cleanTitleForSpine(rawTitle, compact = true).let {
                    if (script == SpineScriptClass.LATIN) it.uppercase() else it
                },
                usableSpineHeightPx
            )

        if (solvedTitleOnly != null) {
            val (lines, titleFontPx) = solvedTitleOnly
            val fm = measurer.getFontMetricsPx(titleFontPx, isBold = true, script = script)
            val lineStepPx = fm.visualHeightPx * (if (script == SpineScriptClass.BENGALI) 1.05f else 0.92f)
            val titleCenterOffset = if (topCapReservePx > 0f) topCapReservePx * 0.35f else 0f

            return SpineTextLayoutResult(
                titleLines = lines,
                titleFontSizePx = titleFontPx,
                titleLineStepPx = lineStepPx,
                authorText = null, // Strictly null: 100% Book Title only vertically!
                authorFontSizePx = 0f,
                titleZoneCenterOffsetPx = titleCenterOffset,
                authorZoneCenterOffsetPx = 0f,
                dividerOffsetPx = null,
                scriptClass = script,
                fitsWithinBounds = true,
                autoPromote = false,
                horizontalAuthorLines = hAuthorLines,
                horizontalAuthorFontSizePx = hAuthorFontPx
            )
        }

        // Pass C: Try letterSpacing = -0.02em at 5.8sp
        val solvedTracking = solveLines(displayTitle, Lmax, letterSpacingEm = -0.02f)
        if (solvedTracking != null) {
            val (lines, titleFontPx) = solvedTracking
            val fm = measurer.getFontMetricsPx(titleFontPx, isBold = true, script = script)
            val lineStepPx = fm.visualHeightPx * (if (script == SpineScriptClass.BENGALI) 1.05f else 0.92f)

            return SpineTextLayoutResult(
                titleLines = lines,
                titleFontSizePx = titleFontPx,
                titleLineStepPx = lineStepPx,
                authorText = null,
                authorFontSizePx = 0f,
                titleZoneCenterOffsetPx = 0f,
                authorZoneCenterOffsetPx = 0f,
                dividerOffsetPx = null,
                scriptClass = script,
                fitsWithinBounds = true,
                autoPromote = false,
                letterSpacingEm = -0.02f,
                horizontalAuthorLines = hAuthorLines,
                horizontalAuthorFontSizePx = hAuthorFontPx
            )
        }

        // Pass D: Still cannot fit at >= 5.8sp -> Flag autoPromote!
        val words = displayTitle.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val lines = splitWordsBalanced(words, maxLinesAllowed.coerceAtMost(words.size).coerceAtLeast(1))
        val fm = measurer.getFontMetricsPx(minTitlePx, isBold = true, script = script)
        val lineStepPx = fm.visualHeightPx * (if (script == SpineScriptClass.BENGALI) 1.05f else 0.92f)

        return SpineTextLayoutResult(
            titleLines = lines,
            titleFontSizePx = minTitlePx,
            titleLineStepPx = lineStepPx,
            authorText = null,
            authorFontSizePx = 0f,
            titleZoneCenterOffsetPx = 0f,
            authorZoneCenterOffsetPx = 0f,
            dividerOffsetPx = null,
            scriptClass = script,
            fitsWithinBounds = false,
            autoPromote = true,
            horizontalAuthorLines = hAuthorLines,
            horizontalAuthorFontSizePx = hAuthorFontPx
        )
    }

    /**
     * Backward-compatible bridge method using Android Paint.
     */
    fun solveVerticalSpineText(
        rawTitle: String,
        rawAuthor: String,
        spineHeightPx: Float,
        spineWidthPx: Float,
        usableLengthPx: Float,
        usableThicknessPx: Float,
        paint: Paint,
        minFontSizePx: Float,
        maxFontSizePx: Float,
        spineHeightDp: Float,
        spineThicknessDp: Float,
        bengaliTypeface: Typeface? = null
    ): SpineTextLayoutResult {
        val measurer = AndroidPaintSpineTextMeasurer(paint, typefaceBengali = bengaliTypeface)
        val density = if (spineHeightDp > 0f) spineHeightPx / spineHeightDp else 2.5f
        return fitVerticalSpine(
            rawTitle = rawTitle,
            rawAuthor = rawAuthor,
            spineWidthPx = spineWidthPx,
            spineHeightPx = spineHeightPx,
            density = density,
            fontScale = 1.0f,
            measurer = measurer
        )
    }

    /**
     * Solves horizontal-stack book edge typography (Task T3).
     * - Height >= 24dp: up to 2 title lines; author shown if width >= 136dp and fits at >= 8.5sp.
     * - Height < 24dp: 1 title line only, author omitted, 90% width to title.
     * - 0° rotation (drawn horizontally).
     */
    /**
     * Dedicated horizontal stack spine text layout solver (Phase 4 Task T7).
     * - Height >= 26dp: Author 26% width, Title 74% width, 1dp divider rule.
     * - Height < 26dp: 1 title line only, author omitted, full width to title.
     * - Strict clamping: Author text fitted to leftZoneWidth - 6dp, sized down to 5.0sp min.
     * - Title fit: 1 line up to 10sp if fits; otherwise 2 balanced lines at 7.0-9.5sp inside rightZoneWidth - 8dp.
     * - 0° rotation (drawn horizontally). Zero spillage outside stack borders.
     */
    fun solveHorizontalStackText(
        rawTitle: String,
        rawAuthor: String,
        edgeWidthPx: Float,
        edgeHeightPx: Float,
        edgeHeightDp: Float,
        paint: Paint? = null,
        minFontSizePx: Float,
        maxFontSizePx: Float,
        bengaliTypeface: Typeface? = null,
        measurer: SpineTextMeasurer? = null
    ): HorizontalStackSpineLayoutResult {
        val script = detectScriptClass(rawTitle)
        if (script == SpineScriptClass.BENGALI || script == SpineScriptClass.MIXED) {
            if (paint != null && bengaliTypeface != null) paint.typeface = bengaliTypeface
            paint?.letterSpacing = 0f
        }

        val cleanTitle = SpineTextNormalizer.cleanTitleForSpine(rawTitle)
        val cleanAuthor = SpineTextNormalizer.cleanAuthorForSpine(rawAuthor, compact = true)

        val dp = if (edgeHeightDp > 0f) edgeHeightPx / edgeHeightDp else 2.5f
        val sp = dp
        val hasAuthor = edgeHeightDp >= 26f && cleanAuthor.isNotBlank()

        val fallbackMeasurer = if (measurer == null && paint == null) DeterministicSpineTextMeasurer() else null

        fun measure(text: String, sizePx: Float): Float {
            return if (measurer != null) {
                measurer.measureWidthPx(text, sizePx, isBold = true, script = script)
            } else if (paint != null) {
                paint.textSize = sizePx
                paint.measureText(text)
            } else {
                fallbackMeasurer!!.measureWidthPx(text, sizePx, isBold = true, script = script)
            }
        }

        // Column split: Author 26%, Title 74% (Section 7, Task T7)
        val authorZoneW = if (hasAuthor) edgeWidthPx * 0.26f else 0f
        val titleZoneW = if (hasAuthor) edgeWidthPx * 0.74f else edgeWidthPx * 0.94f

        val usableAuthorW = (authorZoneW - 6f * dp).coerceAtLeast(10f)
        val usableTitleW = (titleZoneW - 8f * dp).coerceAtLeast(20f)

        // Fit author inside usableAuthorW: down to 5.0sp minimum, wrapped to 2 lines
        var bestAuthorLines = emptyList<String>()
        var bestAuthorFontSize: Float? = null

        if (hasAuthor) {
            val aWords = cleanAuthor.split(Regex("\\s+")).filter { it.isNotEmpty() }
            val candidateLinesList = if (aWords.size >= 2) {
                listOf(
                    listOf(aWords[0], aWords.drop(1).joinToString(" ")),
                    listOf(cleanAuthor)
                )
            } else {
                listOf(listOf(cleanAuthor))
            }

            var matched = false
            for (candidateLines in candidateLinesList) {
                for (s in (85 downTo 50 step 5)) {
                    val testSize = (s / 10f) * sp
                    val maxLineW = candidateLines.maxOf { measure(it, testSize) }
                    val blockH = candidateLines.size * (testSize * 1.05f)
                    if (maxLineW <= usableAuthorW && blockH <= edgeHeightPx * 0.82f) {
                        bestAuthorLines = candidateLines
                        bestAuthorFontSize = testSize
                        matched = true
                        break
                    }
                }
                if (matched) break
            }

            if (!matched) {
                var testSize = 5.0f * sp
                val longestWord = candidateLinesList[0].maxOf { it }
                val measuredW = measure(longestWord, testSize)
                if (measuredW > usableAuthorW) {
                    testSize = (testSize * (usableAuthorW / measuredW)).coerceAtLeast(4.0f * sp)
                }
                bestAuthorLines = candidateLinesList[0]
                bestAuthorFontSize = testSize
            }
        }

        // Title fit: 1 line up to 10sp if it fits, otherwise 2 balanced lines at 7.0-9.5sp inside usableTitleW
        val words = cleanTitle.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        var bestTitleLines = listOf(cleanTitle)
        var bestTitleFontSize = 7.0f * sp

        // 1. Try 1 line
        val singleLineW = measure(cleanTitle, 10.0f * sp)
        val singleLineFitSize = (10.0f * sp) * (usableTitleW / singleLineW.coerceAtLeast(1f))

        if (singleLineFitSize >= 8.5f * sp && edgeHeightDp >= 26f) {
            bestTitleLines = listOf(cleanTitle)
            bestTitleFontSize = singleLineFitSize.coerceAtMost(10.0f * sp)
        } else if (edgeHeightDp < 26f) {
            bestTitleLines = listOf(cleanTitle)
            bestTitleFontSize = singleLineFitSize.coerceIn(5.5f * sp, 10.0f * sp)
        } else {
            // Try 2 balanced lines
            val lines2 = splitWordsBalanced(words, 2)
            var found = false
            for (s in (95 downTo 70 step 5)) {
                val testSize = (s / 10f) * sp
                val maxLineW = lines2.maxOf { measure(it, testSize) }
                val blockH = 2 * (testSize * 1.08f)
                if (maxLineW <= usableTitleW && blockH <= edgeHeightPx * 0.85f) {
                    bestTitleLines = lines2
                    bestTitleFontSize = testSize
                    found = true
                    break
                }
            }
            if (!found) {
                val testSize = 5.8f * sp
                val maxLineW = lines2.maxOf { measure(it, testSize) }
                val scale = if (maxLineW > usableTitleW) (usableTitleW / maxLineW) else 1.0f
                bestTitleLines = lines2
                bestTitleFontSize = (testSize * scale).coerceAtLeast(4.8f * sp)
            }
        }

        val authorCenterX = if (hasAuthor) 3f * dp + usableAuthorW / 2f else 0f
        val titleCenterX = if (hasAuthor) authorZoneW + 4f * dp + usableTitleW / 2f else edgeWidthPx / 2f

        return HorizontalStackSpineLayoutResult(
            titleLines = bestTitleLines,
            authorLines = bestAuthorLines,
            titleFontSizePx = bestTitleFontSize,
            authorFontSizePx = bestAuthorFontSize,
            titleLineSpacingPx = bestTitleFontSize * 1.08f,
            titleZoneWidthPx = titleZoneW,
            authorZoneWidthPx = authorZoneW,
            titleCenterX = titleCenterX,
            authorCenterX = authorCenterX,
            didOmitAuthor = !hasAuthor && cleanAuthor.isNotBlank(),
            fitsWithinBounds = true,
            scriptClass = script
        )
    }

    /**
     * Backward-compatible overload for legacy callers.
     */
    fun solveDynamicSpineText(
        text: String,
        maxLengthPx: Float,
        maxThicknessPx: Float,
        paint: Paint,
        minFontSizePx: Float,
        maxFontSizePx: Float,
        maxAllowedLines: Int
    ): SpineTextLayoutResult {
        val cleaned = SpineTextNormalizer.cleanTitleForSpine(text)
        val words = cleaned.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) {
            return SpineTextLayoutResult(
                titleLines = emptyList(),
                titleFontSizePx = minFontSizePx,
                titleLineStepPx = minFontSizePx,
                authorText = null,
                authorFontSizePx = 0f,
                titleZoneCenterOffsetPx = 0f,
                authorZoneCenterOffsetPx = 0f,
                dividerOffsetPx = null,
                scriptClass = detectScriptClass(text),
                fitsWithinBounds = true
            )
        }

        var bestLayout: Pair<List<String>, Float>? = null
        val candidateLineCounts = (1..maxAllowedLines.coerceAtMost(words.size)).toList()

        for (lineCount in candidateLineCounts) {
            val lines = splitWordsBalanced(words, lineCount)
            val thicknessFactor = when (lineCount) {
                1 -> 0.72f
                2 -> 0.41f
                else -> 0.28f
            }
            val maxByThickness = (maxThicknessPx * thicknessFactor).coerceIn(minFontSizePx, maxFontSizePx)

            val oldSize = paint.textSize
            paint.textSize = 40f
            val widestAt40 = lines.maxOf { paint.measureText(it) }.coerceAtLeast(1f)
            paint.textSize = oldSize

            val exactFitByLength = 40f * (maxLengthPx / widestAt40)
            val achievedFontSize = min(maxByThickness, exactFitByLength).coerceIn(minFontSizePx, maxFontSizePx)

            if (bestLayout == null || achievedFontSize >= bestLayout.second) {
                bestLayout = Pair(lines, achievedFontSize)
            }
        }

        val (chosenLines, chosenFont) = bestLayout ?: Pair(listOf(cleaned), minFontSizePx)
        return SpineTextLayoutResult(
            titleLines = chosenLines,
            titleFontSizePx = chosenFont,
            titleLineStepPx = chosenFont * 1.08f,
            authorText = null,
            authorFontSizePx = 0f,
            titleZoneCenterOffsetPx = 0f,
            authorZoneCenterOffsetPx = 0f,
            dividerOffsetPx = null,
            scriptClass = detectScriptClass(text),
            fitsWithinBounds = true
        )
    }
}
