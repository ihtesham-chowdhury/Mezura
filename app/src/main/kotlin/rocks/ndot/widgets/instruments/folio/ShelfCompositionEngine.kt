package rocks.ndot.widgets.instruments.folio

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Architectural composition grammars for bookshelf rows,
 * matching SlowRead references and editorial library art direction.
 */
enum class ShelfCompositionGrammar(val label: String) {
    /** 01: Spines on left, 1 prominent face-out front cover off-center, horizontal stack or spine group on right */
    OFFSET_FEATURE_BOOK("Offset Feature Book"),

    /** 02: Continuous upright spine run across ~55-60% of shelf, horizontal flat stack, and end spines */
    SPINE_RUN_END_STACK("Spine Run + End Stack"),

    /** 03: Two face-out showcase covers book-ended by upright spine groups */
    TWO_COVER_GALLERY("Two Cover Gallery"),

    /** 04: Substantial horizontal book stack balanced by tall upright spine cluster */
    LOW_STACK_TALL_SPINES("Low Stack + Tall Spines"),

    /** 05: Dense, book-heavy upright archive run with 11-12 upright spines */
    LONG_ARCHIVE_RUN("Long Archive Run"),

    /** 06: Asymmetric collector shelf with large upright group and single cover or rich stack */
    ASYMMETRIC_COLLECTOR("Asymmetric Collector"),

    /** 07: Two spines leaning against an architectural bookend at one end of the bay */
    LEANING_PAIR("Leaning Pair")
}

/**
 * An item placed on a shelf row in the composition plan.
 */
sealed class ShelfItemPlan {
    data class VerticalSpine(val book: BookItem, val widthDp: Dp) : ShelfItemPlan()
    data class FaceOutCover(val book: BookItem, val widthDp: Dp = 88.dp) : ShelfItemPlan()
    data class HorizontalStack(val books: List<BookItem>, val widthDp: Dp = 148.dp) : ShelfItemPlan()
    data class LeaningPair(val books: List<BookItem>, val widthDp: Dp = 56.dp, val leanLeft: Boolean = false) : ShelfItemPlan()
    data class FigurineItem(val type: BookcaseFigurineType, val widthDp: Dp = 68.dp) : ShelfItemPlan()
    data class OrganicSpacer(val widthDp: Dp) : ShelfItemPlan()
}

/**
 * Canonical, single-instance placement descriptor for a figurine or ornament on a shelf.
 * Strictly at most one object per shelf row.
 */
data class BookcaseObjectPlacement(
    val placementId: String,          // Strictly "shelf_${shelfIndex}_object" (max 1 per shelf!)
    val objectType: BookcaseFigurineType,
    val shelfIndex: Int,              // 0 for Shelf 1, 1 for Shelf 2
    val depthLayer: FigurineLayerMode,// BETWEEN_BOOKS, IN_FRONT_OF_BOOKS, BEHIND_BOOKS
    val slotXRangePx: ClosedFloatingPointRange<Float> = 0f..0f
)

/**
 * Complete immutable architectural plan for a single shelf row.
 */
data class ShelfRowPlan(
    val shelfIndex: Int,
    val grammar: ShelfCompositionGrammar,
    val items: List<ShelfItemPlan>,
    val hasPlaque: Boolean = false,
    val totalWidthDp: Dp = 0.dp,
    val objectPlacement: BookcaseObjectPlacement? = null
) {
    val faceOutBook: BookItem?
        get() = items.filterIsInstance<ShelfItemPlan.FaceOutCover>().firstOrNull()?.book

    val horizontalStack: List<BookItem>
        get() = items.filterIsInstance<ShelfItemPlan.HorizontalStack>().firstOrNull()?.books ?: emptyList()

    val leaningPair: List<BookItem>
        get() = items.filterIsInstance<ShelfItemPlan.LeaningPair>().firstOrNull()?.books ?: emptyList()

    val leftSpines: List<BookItem>
        get() {
            val centerIdx = items.indexOfFirst {
                it is ShelfItemPlan.FaceOutCover || it is ShelfItemPlan.HorizontalStack || it is ShelfItemPlan.LeaningPair
            }
            if (centerIdx == -1) return items.filterIsInstance<ShelfItemPlan.VerticalSpine>().map { it.book }
            return items.take(centerIdx).filterIsInstance<ShelfItemPlan.VerticalSpine>().map { it.book }
        }

    val rightSpines: List<BookItem>
        get() {
            val centerIdx = items.indexOfLast {
                it is ShelfItemPlan.FaceOutCover || it is ShelfItemPlan.HorizontalStack || it is ShelfItemPlan.LeaningPair
            }
            if (centerIdx == -1) return emptyList()
            return items.drop(centerIdx + 1).filterIsInstance<ShelfItemPlan.VerticalSpine>().map { it.book }
        }

    val inlineFigurine: BookcaseFigurineType?
        get() = items.filterIsInstance<ShelfItemPlan.FigurineItem>().firstOrNull()?.type
}

/**
 * Deterministic, anti-repetitive Shelf Composition Engine.
 * Phase 4 Rules:
 * 1. Density:
 *    - Spine Collection: 11-12 spines per row, gap <= 1dp, fills 94-100% bay width.
 *    - Collected Library: 13-15 items per row (5-6 spines, cover or 4-book stack, 4-5 spines), fills 94-100% bay width.
 *    - Minimal Display: 6-8 items per row with 8-12dp space between items.
 * 2. No holes: Internal gap > 14dp is strictly prevented (all spacers <= 12dp except 68dp figurine slot).
 * 3. Bay ends: First and last items in every bay are spines (never a cover at the outer edge).
 * 4. Auto-promotion: When fitSpine returns autoPromote, book is displayed as a front cover.
 * 5. Anti-repetition: 3-shelf cooldown, never repeats adjacent grammar.
 */
object ShelfCompositionEngine {

    /**
     * Compute a stable hash seed from shelf index and book IDs.
     */
    private fun stableSeed(shelfIdx: Int, bookIds: List<String>): Int {
        var h = shelfIdx * 31 + 17
        for (id in bookIds) {
            h = (h * 37) xor id.hashCode()
        }
        return abs(h)
    }

    /**
     * Estimate width of a spine based on total pages (22dp to 36dp per Phase 4 geometry).
     */
    fun estimateSpineWidth(book: BookItem): Dp {
        val p = book.totalPages.coerceAtLeast(40).toFloat()
        return (22.0f + ((p - 40f) / 760f) * 14.0f).coerceIn(22.0f, 36.0f).dp
    }

    /**
     * Checks if a book title cannot fit on a vertical spine even at 5.8sp with author dropped,
     * triggering automatic promotion to face-out cover posture.
     */
    fun isAutoPromotedToCover(book: BookItem): Boolean {
        if (book.shelfPosture == BookShelfPosture.SPINE_VERTICAL) return false
        val estimatedWDp = estimateSpineWidth(book).value
        val measurer = DeterministicSpineTextMeasurer()
        val result = DynamicSpineTextEngine.fitVerticalSpine(
            rawTitle = book.title,
            rawAuthor = book.author,
            spineWidthPx = estimatedWDp * 3.0f,
            spineHeightPx = 136f * 3.0f,
            density = 3.0f,
            measurer = measurer
        )
        return result.autoPromote
    }

    /**
     * Packs the complete library into shelf rows according to the chosen arrangement behavior.
     */
    fun packShelves(
        books: List<BookItem>,
        behavior: BookcaseLayoutPreset,
        shelf1Figurine: BookcaseFigurineType = BookcaseFigurineType.NONE,
        shelf1Layer: FigurineLayerMode = FigurineLayerMode.IN_FRONT_OF_BOOKS,
        shelf2Figurine: BookcaseFigurineType = BookcaseFigurineType.NONE,
        shelf2Layer: FigurineLayerMode = FigurineLayerMode.BETWEEN_BOOKS,
        plaqueText: String = "",
        maxRowWidthDp: Dp = 370.dp,
        leaningPairEnabled: Boolean = true,
        strictOrder: Boolean = false,
        shelf1Slot: FigurineHorizontalSlot = FigurineHorizontalSlot.RIGHT_END,
        shelf2Slot: FigurineHorizontalSlot = FigurineHorizontalSlot.LEFT_END,
        galleryFullWidthDp: Dp = maxRowWidthDp
    ): List<ShelfRowPlan> {
        if (books.isEmpty()) return emptyList()

        if (behavior == BookcaseLayoutPreset.COVER_GALLERY) {
            return packCoverGalleryShelves(books, shelf1Figurine, shelf2Figurine, plaqueText, galleryFullWidthDp)
        }

        if (strictOrder || behavior in listOf(BookcaseLayoutPreset.READING_ROOM, BookcaseLayoutPreset.SPINE_COLLECTION,
                BookcaseLayoutPreset.MINIMAL_DISPLAY, BookcaseLayoutPreset.STACKS_AND_VOLUMES)) {
            val sequence = if (strictOrder || behavior == BookcaseLayoutPreset.SPINE_COLLECTION) books else books.chunked(5).flatMap { group ->
                group.sortedBy { it.shelfPosture != BookShelfPosture.SPINE_VERTICAL }
            }
            return packOrderedShelves(sequence, behavior, listOf(shelf1Figurine to shelf1Layer, shelf2Figurine to shelf2Layer), plaqueText, maxRowWidthDp, leaningPairEnabled)
                .map { positionFigure(it, if (it.shelfIndex == 0) shelf1Slot else shelf2Slot) }
        }

        val plans = mutableListOf<ShelfRowPlan>()
        val remaining = books.toMutableList()
        var shelfIdx = 0
        val recentGrammars = mutableListOf<ShelfCompositionGrammar>()

        while (remaining.isNotEmpty()) {
            val seed = stableSeed(shelfIdx, remaining.map { it.id })

            val shelfFigurine = when (shelfIdx) {
                0 -> shelf1Figurine
                1 -> shelf2Figurine
                else -> BookcaseFigurineType.NONE
            }
            val shelfLayer = when (shelfIdx) {
                0 -> shelf1Layer
                1 -> shelf2Layer
                else -> FigurineLayerMode.BETWEEN_BOOKS
            }

            val isPlaqueShelf = (shelfIdx == 1) || (remaining.size <= 8 && shelfIdx == 0)
            val showPlaque = isPlaqueShelf && plaqueText.isNotBlank()

            val allowedGrammars = getGrammarsForBehavior(behavior, leaningPairEnabled)

            // Anti-repetition: Enforce 3-shelf cooldown (exclude last 3 grammars)
            val excludedGrammars = recentGrammars.takeLast(3).toSet()
            var candidatePool = allowedGrammars.filter { it !in excludedGrammars }

            // If pool exhausted due to small allowedGrammars set, at least exclude immediate predecessor
            if (candidatePool.isEmpty()) {
                candidatePool = allowedGrammars.filter { it != recentGrammars.lastOrNull() }
            }
            if (candidatePool.isEmpty()) {
                candidatePool = allowedGrammars
            }

            // Check for explicit user overrides in remaining books
            val hasExplicitFaceOut = remaining.any { it.shelfPosture == BookShelfPosture.FRONT_COVER || isAutoPromotedToCover(it) }
            val hasExplicitStack = remaining.any { it.shelfPosture == BookShelfPosture.HORIZONTAL_STACK }

            val grammar = when {
                behavior == BookcaseLayoutPreset.SPINE_COLLECTION -> ShelfCompositionGrammar.LONG_ARCHIVE_RUN
                hasExplicitFaceOut -> {
                    candidatePool.firstOrNull {
                        it == ShelfCompositionGrammar.OFFSET_FEATURE_BOOK ||
                        it == ShelfCompositionGrammar.TWO_COVER_GALLERY ||
                        it == ShelfCompositionGrammar.ASYMMETRIC_COLLECTOR
                    } ?: ShelfCompositionGrammar.OFFSET_FEATURE_BOOK
                }
                hasExplicitStack -> {
                    candidatePool.firstOrNull {
                        it == ShelfCompositionGrammar.SPINE_RUN_END_STACK ||
                        it == ShelfCompositionGrammar.LOW_STACK_TALL_SPINES ||
                        it == ShelfCompositionGrammar.OFFSET_FEATURE_BOOK
                    } ?: ShelfCompositionGrammar.SPINE_RUN_END_STACK
                }
                else -> {
                    candidatePool[seed % candidatePool.size]
                }
            }

            recentGrammars.add(grammar)

            val plan = buildShelfRow(
                shelfIdx = shelfIdx,
                grammar = grammar,
                remaining = remaining,
                seed = seed,
                shelfFigurine = shelfFigurine,
                shelfLayer = FigurineLayerMode.BETWEEN_BOOKS,
                hasPlaque = showPlaque,
                maxRowWidthDp = maxRowWidthDp
            )

            plans.add(positionFigure(plan, if (shelfIdx == 0) shelf1Slot else shelf2Slot))
            shelfIdx++
        }

        return plans
    }

    private fun packOrderedShelves(
        books: List<BookItem>,
        preset: BookcaseLayoutPreset,
        figures: List<Pair<BookcaseFigurineType, FigurineLayerMode>>,
        plaque: String,
        width: Dp,
        leaningPairEnabled: Boolean
    ): List<ShelfRowPlan> = buildList {
        var cursor = 0
        while (cursor < books.size) {
            val row = size
            val items = mutableListOf<ShelfItemPlan>()
            val figure = figures.getOrNull(row)?.takeIf {
                it.first != BookcaseFigurineType.NONE
            }?.first
            val rowStart = cursor
            val figureWidth = figure?.let { figureSpec(it).footprint } ?: 0.dp
            var used = if (figure != null) figureWidth.value else 0f
            val lean = leaningPairEnabled && preset == BookcaseLayoutPreset.READING_ROOM && row % 3 != 2
            val available = width.value - (if (lean) 23f else 0f)
            while (cursor < books.size) {
                val book = books[cursor]
                val position = cursor - rowStart
                val spineOnly = preset == BookcaseLayoutPreset.SPINE_COLLECTION
                val preferCover = !spineOnly && when (book.shelfPosture) {
                    BookShelfPosture.FRONT_COVER -> true
                    BookShelfPosture.AUTO -> when (preset) {
                        BookcaseLayoutPreset.READING_ROOM -> if (lean) position == 0 else position in 0..2
                        BookcaseLayoutPreset.COLLECTED_LIBRARY -> position == 3
                        BookcaseLayoutPreset.MINIMAL_DISPLAY -> when (row % 4) {
                            0 -> position == 1
                            1 -> false
                            2 -> position == 0 || position == 3
                            else -> position == 4
                        }
                        else -> false
                    }
                    else -> false
                }
                val preferStack = !spineOnly && (book.shelfPosture == BookShelfPosture.HORIZONTAL_STACK ||
                    (book.shelfPosture == BookShelfPosture.AUTO && (
                        (preset == BookcaseLayoutPreset.STACKS_AND_VOLUMES && position == 1 + Math.floorMod(books[rowStart].id.hashCode() + row * 7, 4)) ||
                        (preset == BookcaseLayoutPreset.MINIMAL_DISPLAY && row % 4 == 1 && position == 2))))
                val gap = if (position == 0) 0f else if (spineOnly && position % 5 != 0) 2.5f else if (spineOnly) 5f else 3f
                val room = available - used - gap
                val coverWidth = (width.value * .22f).coerceIn(60f, 88f)
                val candidates = if (preferStack && room >= 114f) {
                    val target = if (Math.floorMod(books[cursor].id.hashCode() + row, 2) == 0) 4 else 3
                    books.subList(cursor, minOf(cursor + target, books.size)).takeWhile {
                        it === book || it.shelfPosture == BookShelfPosture.AUTO || it.shelfPosture == BookShelfPosture.HORIZONTAL_STACK
                    }
                } else emptyList()
                val item = when {
                    candidates.size >= 3 -> ShelfItemPlan.HorizontalStack(candidates, 114.dp)
                    preferCover && room >= coverWidth -> ShelfItemPlan.FaceOutCover(book, coverWidth.dp)
                    else -> ShelfItemPlan.VerticalSpine(book, estimateSpineWidth(book))
                }
                val itemWidth = when (item) {
                    is ShelfItemPlan.HorizontalStack -> item.widthDp.value
                    is ShelfItemPlan.FaceOutCover -> item.widthDp.value
                    is ShelfItemPlan.VerticalSpine -> item.widthDp.value
                    else -> 0f
                }
                if (position > 0 && itemWidth > room) break
                if (gap > 0f) items.add(ShelfItemPlan.OrganicSpacer(gap.dp))
                items.add(item)
                cursor += if (item is ShelfItemPlan.HorizontalStack) candidates.size else 1
                used += itemWidth + gap
            }

            if (lean) {
                val leanLeft = row % 2 != 0
                // Require an upright spine on the side toward which the pair tilts.
                val pairs = (0 until items.size - 4).filter { index ->
                    items[index] is ShelfItemPlan.VerticalSpine &&
                        items[index + 1] is ShelfItemPlan.OrganicSpacer &&
                        items[index + 2] is ShelfItemPlan.VerticalSpine &&
                        items[index + 3] is ShelfItemPlan.OrganicSpacer &&
                        items[index + 4] is ShelfItemPlan.VerticalSpine &&
                        (!leanLeft || index >= 2 && items[index - 2] is ShelfItemPlan.VerticalSpine)
                }
                val index = if (leanLeft) pairs.map { it + 2 }.lastOrNull {
                    it + 2 < items.size && items[it] is ShelfItemPlan.VerticalSpine &&
                        items[it + 2] is ShelfItemPlan.VerticalSpine
                } else pairs.firstOrNull()
                if (index != null) {
                    val first = items[index] as ShelfItemPlan.VerticalSpine
                    val second = items[index + 2] as ShelfItemPlan.VerticalSpine
                    val gap = (items[index + 1] as ShelfItemPlan.OrganicSpacer).widthDp
                    items.subList(index, index + 3).clear()
                    items.add(index, ShelfItemPlan.LeaningPair(listOf(first.book, second.book),
                        first.widthDp + second.widthDp + gap + 23.dp, leanLeft = leanLeft))
                    used += 23f
                }
            }
            if (figure != null) items.add(ShelfItemPlan.FigurineItem(figure, figureWidth))
            val flexible = items.count { it is ShelfItemPlan.VerticalSpine || it is ShelfItemPlan.FaceOutCover || it is ShelfItemPlan.HorizontalStack }
            val stretch = ((width.value - used) / flexible.coerceAtLeast(1)).coerceIn(0f, if (cursor < books.size) 1f else 0f).dp
            val fitted = items.map {
                when (it) {
                    is ShelfItemPlan.VerticalSpine -> it.copy(widthDp = it.widthDp + stretch)
                    is ShelfItemPlan.FaceOutCover -> it.copy(widthDp = it.widthDp + stretch)
                    is ShelfItemPlan.HorizontalStack -> it.copy(widthDp = it.widthDp + stretch)
                    else -> it
                }
            }
            add(ShelfRowPlan(row, ShelfCompositionGrammar.LONG_ARCHIVE_RUN, fitted,
                row == 1 && plaque.isNotBlank(), used.dp + stretch * flexible.toFloat()))
        }
    }

    private fun getGrammarsForBehavior(
        behavior: BookcaseLayoutPreset,
        leaningPairEnabled: Boolean = true
    ): List<ShelfCompositionGrammar> {
        return when (behavior) {
            BookcaseLayoutPreset.READING_ROOM,
            BookcaseLayoutPreset.COLLECTED_LIBRARY,
            BookcaseLayoutPreset.SLOWREAD_SIGNATURE -> {
                val base = mutableListOf(
                    ShelfCompositionGrammar.OFFSET_FEATURE_BOOK,
                    ShelfCompositionGrammar.SPINE_RUN_END_STACK,
                    ShelfCompositionGrammar.LOW_STACK_TALL_SPINES,
                    ShelfCompositionGrammar.ASYMMETRIC_COLLECTOR,
                    ShelfCompositionGrammar.LONG_ARCHIVE_RUN,
                    ShelfCompositionGrammar.TWO_COVER_GALLERY
                )
                if (leaningPairEnabled) {
                    base.add(ShelfCompositionGrammar.LEANING_PAIR)
                }
                base
            }
            BookcaseLayoutPreset.SPINE_COLLECTION,
            BookcaseLayoutPreset.CLASSIC_UPRIGHT -> listOf(
                ShelfCompositionGrammar.LONG_ARCHIVE_RUN
            )
            BookcaseLayoutPreset.COVER_GALLERY,
            BookcaseLayoutPreset.FACEOUT_SHOWCASE -> listOf(
                ShelfCompositionGrammar.OFFSET_FEATURE_BOOK,
                ShelfCompositionGrammar.TWO_COVER_GALLERY,
                ShelfCompositionGrammar.ASYMMETRIC_COLLECTOR,
                ShelfCompositionGrammar.SPINE_RUN_END_STACK
            )
            BookcaseLayoutPreset.STACKS_AND_VOLUMES -> listOf(
                ShelfCompositionGrammar.LOW_STACK_TALL_SPINES,
                ShelfCompositionGrammar.SPINE_RUN_END_STACK,
                ShelfCompositionGrammar.OFFSET_FEATURE_BOOK,
                ShelfCompositionGrammar.ASYMMETRIC_COLLECTOR
            )
            BookcaseLayoutPreset.MINIMAL_DISPLAY -> listOf(
                ShelfCompositionGrammar.OFFSET_FEATURE_BOOK,
                ShelfCompositionGrammar.SPINE_RUN_END_STACK,
                ShelfCompositionGrammar.ASYMMETRIC_COLLECTOR
            )
        }
    }

    /**
     * Moon+ Reader 3-Column Front-Cover Bookshelf (1000374729.png).
     * Partitions books into 3 front covers per bay. Zero spines mixed into bay.
     */
    fun packCoverGalleryShelves(
        books: List<BookItem>,
        shelf1Figurine: BookcaseFigurineType = BookcaseFigurineType.NONE,
        shelf2Figurine: BookcaseFigurineType = BookcaseFigurineType.NONE,
        plaqueText: String = "",
        maxRowWidthDp: Dp = 370.dp
    ): List<ShelfRowPlan> {
        if (books.isEmpty()) return emptyList()

        val plans = mutableListOf<ShelfRowPlan>()
        val remaining = books.toMutableList()
        var shelfIdx = 0

        while (remaining.isNotEmpty()) {
            val showPlaque = false // Brass plaque is omitted in Cover mode (Section 7, T1.4 & T8.1)
            val items = mutableListOf<ShelfItemPlan>()

            // (bay - 2*pillar (24dp) - 4*gutter(64dp)) / 3 = ~83-96dp
            val metrics = galleryMetrics(maxRowWidthDp)
            val coverW = metrics.width

            val takeCount = minOf(3, remaining.size)
            for (i in 0 until takeCount) {
                val b = remaining.removeAt(0)
                items.add(ShelfItemPlan.FaceOutCover(b, coverW))
                if (i < takeCount - 1) {
                    items.add(ShelfItemPlan.OrganicSpacer(metrics.gap))
                }
            }

            val totalW = items.sumOf {
                when (it) {
                    is ShelfItemPlan.FaceOutCover -> it.widthDp.value.toDouble()
                    is ShelfItemPlan.FigurineItem -> it.widthDp.value.toDouble()
                    is ShelfItemPlan.OrganicSpacer -> it.widthDp.value.toDouble()
                    is ShelfItemPlan.VerticalSpine -> it.widthDp.value.toDouble()
                    is ShelfItemPlan.HorizontalStack -> it.widthDp.value.toDouble()
                    is ShelfItemPlan.LeaningPair -> it.widthDp.value.toDouble()
                }
            }.toFloat().dp

            plans.add(
                ShelfRowPlan(
                    shelfIndex = shelfIdx,
                    grammar = ShelfCompositionGrammar.TWO_COVER_GALLERY,
                    items = items,
                    hasPlaque = showPlaque,
                    totalWidthDp = totalW
                )
            )
            shelfIdx++
        }

        return plans
    }

    private fun buildShelfRow(
        shelfIdx: Int,
        grammar: ShelfCompositionGrammar,
        remaining: MutableList<BookItem>,
        seed: Int,
        shelfFigurine: BookcaseFigurineType,
        shelfLayer: FigurineLayerMode = FigurineLayerMode.IN_FRONT_OF_BOOKS,
        hasPlaque: Boolean,
        maxRowWidthDp: Dp
    ): ShelfRowPlan {
        val items = mutableListOf<ShelfItemPlan>()
        var currentW = 0f
        val hasFigurine = shelfFigurine != BookcaseFigurineType.NONE && shelfLayer == FigurineLayerMode.BETWEEN_BOOKS
        val figSlotW = figureSpec(shelfFigurine).footprint.value
        val figMargin = 3f

        // Figurine placement: Shelf 0 on Right End; Shelf 1 on Left End
        val figOnLeft = hasFigurine && (shelfIdx % 2 == 1)
        val figOnRight = hasFigurine && (shelfIdx % 2 == 0)

        if (figOnLeft) {
            items.add(ShelfItemPlan.FigurineItem(shelfFigurine, figSlotW.dp))
            items.add(ShelfItemPlan.OrganicSpacer(figMargin.dp))
            currentW += figSlotW + figMargin
        }

        val maxW = maxRowWidthDp.value
        val maxBookW = if (figOnRight) (maxW - (figSlotW + figMargin)).coerceAtLeast(180f) else maxW

        fun canAdd(w: Float): Boolean = (currentW + w) <= maxBookW

        when (grammar) {
            ShelfCompositionGrammar.OFFSET_FEATURE_BOOK -> {
                // Rule: Bay ends are always upright spines!
                // 1. Left spines (5-6 books for Collected Library target density)
                val leftSpineCount = if (remaining.size >= 14) 5 else (remaining.size / 3).coerceIn(2, 5)
                for (i in 0 until leftSpineCount) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }

                // Small controlled gap (never > 12dp)
                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                // 2. Feature book: Face-out cover
                val faceOutBook = pickFaceOutBook(remaining)
                val faceOutW = 84f
                if (faceOutBook != null && canAdd(faceOutW)) {
                    items.add(ShelfItemPlan.FaceOutCover(faceOutBook, faceOutW.dp))
                    currentW += faceOutW
                } else if (faceOutBook != null) {
                    remaining.add(0, faceOutBook)
                }

                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                // 3. Optional middle 4-book stack if books are plentiful
                val stackW = 120f
                val hasExplicitStack = remaining.any { it.shelfPosture == BookShelfPosture.HORIZONTAL_STACK }
                val wantsStack = hasExplicitStack || ((seed % 2 == 0) && remaining.size >= 8)
                if (wantsStack && canAdd(stackW + 6f)) {
                    val stackBooks = pickStackBooks(remaining, targetCount = 4)
                    if (stackBooks.isNotEmpty()) {
                        items.add(ShelfItemPlan.HorizontalStack(stackBooks, stackW.dp))
                        currentW += stackW
                        if (canAdd(6f)) {
                            items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                            currentW += 6f
                        }
                    }
                }

                // 4. Right upright spines (4-5 books, holds bay right end)
                while (remaining.isNotEmpty()) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }
            }

            ShelfCompositionGrammar.SPINE_RUN_END_STACK -> {
                // Left continuous spine run across ~50% of shelf (5-6 books)
                val targetSpineCount = if (remaining.size >= 12) 6 else (remaining.size / 2).coerceAtLeast(3)
                for (i in 0 until targetSpineCount) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }

                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                // Horizontal stack (4 books)
                val stackW = 124f
                val stackBooks = pickStackBooks(remaining, targetCount = 4)
                if (stackBooks.isNotEmpty() && canAdd(stackW)) {
                    items.add(ShelfItemPlan.HorizontalStack(stackBooks, stackW.dp))
                    currentW += stackW
                    if (canAdd(6f)) {
                        items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                        currentW += 6f
                    }
                } else {
                    remaining.addAll(0, stackBooks)
                }

                // Right upright spines (4-5 books)
                while (remaining.isNotEmpty()) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }
            }

            ShelfCompositionGrammar.TWO_COVER_GALLERY -> {
                // Rule: Bay ends are ALWAYS spines!
                // Left anchor spines (1-2 books)
                val leftAnchorCount = minOf(2, remaining.size)
                for (i in 0 until leftAnchorCount) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }

                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                val cover1 = pickFaceOutBook(remaining)
                val cover2 = if (remaining.size >= 5) pickFaceOutBook(remaining) else null
                val coverW = 80f

                // Cover 1
                if (cover1 != null && canAdd(coverW)) {
                    items.add(ShelfItemPlan.FaceOutCover(cover1, coverW.dp))
                    currentW += coverW
                } else if (cover1 != null) {
                    remaining.add(0, cover1)
                }

                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                // Center upright spines (3 to 5 books)
                val centerCount = if (remaining.size >= 6) 4 else (remaining.size / 2).coerceAtLeast(1)
                for (i in 0 until centerCount) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }

                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                // Cover 2
                if (cover2 != null && canAdd(coverW)) {
                    items.add(ShelfItemPlan.FaceOutCover(cover2, coverW.dp))
                    currentW += coverW
                } else if (cover2 != null) {
                    remaining.add(0, cover2)
                }

                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                // Right anchor spines (holds right edge)
                while (remaining.isNotEmpty()) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }
            }

            ShelfCompositionGrammar.LOW_STACK_TALL_SPINES -> {
                val stackW = 124f
                val stackBooks = pickStackBooks(remaining, targetCount = 4)
                val stackOnLeft = (seed % 2 == 0)

                if (stackOnLeft) {
                    // Bay ends rule: 2 anchor spines on the far left before stack!
                    val leftSpines = minOf(2, remaining.size)
                    for (i in 0 until leftSpines) {
                        val b = pickSpineBook(remaining) ?: break
                        val w = estimateSpineWidth(b).value
                        if (canAdd(w + 0.8f)) {
                            items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                            currentW += w + 0.8f
                        } else {
                            remaining.add(0, b)
                            break
                        }
                    }

                    if (canAdd(6f)) {
                        items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                        currentW += 6f
                    }

                    // Stack
                    if (stackBooks.isNotEmpty() && canAdd(stackW)) {
                        items.add(ShelfItemPlan.HorizontalStack(stackBooks, stackW.dp))
                        currentW += stackW
                    } else {
                        remaining.addAll(0, stackBooks)
                    }

                    if (canAdd(6f)) {
                        items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                        currentW += 6f
                    }

                    // Dense tall spines on Right (fills rest of shelf)
                    while (remaining.isNotEmpty()) {
                        val b = pickSpineBook(remaining) ?: break
                        val w = estimateSpineWidth(b).value
                        if (canAdd(w + 0.8f)) {
                            items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                            currentW += w + 0.8f
                        } else {
                            remaining.add(0, b)
                            break
                        }
                    }
                } else {
                    // Upright spines on Left
                    val spineTargetW = maxW - stackW - 60f
                    while (remaining.isNotEmpty() && currentW < spineTargetW) {
                        val b = pickSpineBook(remaining) ?: break
                        val w = estimateSpineWidth(b).value
                        if (canAdd(w + 0.8f)) {
                            items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                            currentW += w + 0.8f
                        } else {
                            remaining.add(0, b)
                            break
                        }
                    }

                    if (canAdd(6f)) {
                        items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                        currentW += 6f
                    }

                    // Stack
                    if (stackBooks.isNotEmpty() && canAdd(stackW)) {
                        items.add(ShelfItemPlan.HorizontalStack(stackBooks, stackW.dp))
                        currentW += stackW
                    } else {
                        remaining.addAll(0, stackBooks)
                    }

                    if (canAdd(6f)) {
                        items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                        currentW += 6f
                    }

                    // Bay ends rule: 2 anchor spines on the far right after stack!
                    while (remaining.isNotEmpty()) {
                        val b = pickSpineBook(remaining) ?: break
                        val w = estimateSpineWidth(b).value
                        if (canAdd(w + 0.8f)) {
                            items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                            currentW += w + 0.8f
                        } else {
                            remaining.add(0, b)
                            break
                        }
                    }
                }
            }

            ShelfCompositionGrammar.LONG_ARCHIVE_RUN -> {
                // Dense upright archive run: 11-12 upright spines, gap <= 1dp, filling 94-100% bay width
                while (remaining.isNotEmpty()) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    val gap = 0.8f
                    if (canAdd(w + gap)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + gap
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }
            }

            ShelfCompositionGrammar.ASYMMETRIC_COLLECTOR -> {
                // Left upright cluster (5 to 6 books)
                val leftCount = if (remaining.size >= 12) 5 else (remaining.size / 2).coerceAtLeast(2)
                for (i in 0 until leftCount) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }

                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                // Center feature: Cover or 4-book Stack
                val hasExplicitStack = remaining.any { it.shelfPosture == BookShelfPosture.HORIZONTAL_STACK }
                val hasExplicitCover = remaining.any { it.shelfPosture == BookShelfPosture.FRONT_COVER || isAutoPromotedToCover(it) }
                val preferCover = if (hasExplicitCover) true else if (hasExplicitStack) false else (seed % 2 == 0)

                if (preferCover && remaining.isNotEmpty()) {
                    val cover = pickFaceOutBook(remaining)
                    val coverW = 84f
                    if (cover != null && canAdd(coverW)) {
                        items.add(ShelfItemPlan.FaceOutCover(cover, coverW.dp))
                        currentW += coverW
                    } else if (cover != null) {
                        remaining.add(0, cover)
                    }
                } else if (remaining.isNotEmpty()) {
                    val stack = pickStackBooks(remaining, targetCount = 4)
                    val stackW = 120f
                    if (stack.isNotEmpty() && canAdd(stackW)) {
                        items.add(ShelfItemPlan.HorizontalStack(stack, stackW.dp))
                        currentW += stackW
                    } else remaining.addAll(0, stack)
                }

                if (canAdd(6f)) {
                    items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                    currentW += 6f
                }

                // Right upright spines (4-5 books)
                while (remaining.isNotEmpty()) {
                    val b = pickSpineBook(remaining) ?: break
                    val w = estimateSpineWidth(b).value
                    if (canAdd(w + 0.8f)) {
                        items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                        currentW += w + 0.8f
                    } else {
                        remaining.add(0, b)
                        break
                    }
                }
            }

            ShelfCompositionGrammar.LEANING_PAIR -> {
                // Grammar 07: Two books leaning against a bookend at one end of bay
                val leanLeft = (seed % 2 == 0)
                val leaningPairW = 54f

                if (leanLeft) {
                    // Leaning pair at left edge
                    val pairBooks = mutableListOf<BookItem>()
                    for (i in 0 until 2) {
                        val b = pickSpineBook(remaining) ?: break
                        pairBooks.add(b)
                    }
                    if (pairBooks.isNotEmpty() && canAdd(leaningPairW)) {
                        items.add(ShelfItemPlan.LeaningPair(pairBooks, leaningPairW.dp, leanLeft = true))
                        currentW += leaningPairW
                    } else {
                        remaining.addAll(0, pairBooks)
                    }

                    if (canAdd(6f)) {
                        items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                        currentW += 6f
                    }

                    // Upright spines filling remainder of the shelf (7-9 books)
                    while (remaining.isNotEmpty()) {
                        val b = pickSpineBook(remaining) ?: break
                        val w = estimateSpineWidth(b).value
                        if (canAdd(w + 0.8f)) {
                            items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                            currentW += w + 0.8f
                        } else {
                            remaining.add(0, b)
                            break
                        }
                    }
                } else {
                    // Upright spines on left (7-9 books)
                    val targetSpinesW = maxBookW - leaningPairW - 12f
                    while (remaining.isNotEmpty() && currentW < targetSpinesW) {
                        val b = pickSpineBook(remaining) ?: break
                        val w = estimateSpineWidth(b).value
                        if (canAdd(w + 0.8f)) {
                            items.add(ShelfItemPlan.VerticalSpine(b, w.dp))
                            currentW += w + 0.8f
                        } else {
                            remaining.add(0, b)
                            break
                        }
                    }

                    if (canAdd(6f)) {
                        items.add(ShelfItemPlan.OrganicSpacer(6.dp))
                        currentW += 6f
                    }

                    // Leaning pair on right edge
                    val pairBooks = mutableListOf<BookItem>()
                    for (i in 0 until 2) {
                        val b = pickSpineBook(remaining) ?: break
                        pairBooks.add(b)
                    }
                    if (pairBooks.isNotEmpty() && canAdd(leaningPairW)) {
                        items.add(ShelfItemPlan.LeaningPair(pairBooks, leaningPairW.dp, leanLeft = false))
                        currentW += leaningPairW
                    } else {
                        remaining.addAll(0, pairBooks)
                    }
                }
            }
        }

        if (items.isEmpty() && remaining.isNotEmpty()) {
            val fallback = remaining.removeAt(0)
            when (fallback.shelfPosture) {
                BookShelfPosture.FRONT_COVER -> items.add(ShelfItemPlan.FaceOutCover(fallback, 84.dp))
                BookShelfPosture.HORIZONTAL_STACK -> items.add(ShelfItemPlan.VerticalSpine(fallback, estimateSpineWidth(fallback)))
                else -> {
                    val w = estimateSpineWidth(fallback)
                    items.add(ShelfItemPlan.VerticalSpine(fallback, w))
                }
            }
        }

        if (figOnRight) {
            if (currentW + figMargin + figSlotW <= maxRowWidthDp.value) {
                items.add(ShelfItemPlan.OrganicSpacer(figMargin.dp))
                items.add(ShelfItemPlan.FigurineItem(shelfFigurine, figSlotW.dp))
                currentW += figMargin + figSlotW
            } else {
                items.add(ShelfItemPlan.FigurineItem(shelfFigurine, figSlotW.dp))
                currentW += figSlotW
            }
        }

        val placement = if (shelfFigurine != BookcaseFigurineType.NONE) {
            BookcaseObjectPlacement(
                placementId = "shelf_${shelfIdx}_object",
                objectType = shelfFigurine,
                shelfIndex = shelfIdx,
                depthLayer = shelfLayer
            )
        } else null

        return ShelfRowPlan(
            shelfIndex = shelfIdx,
            grammar = grammar,
            items = items,
            hasPlaque = hasPlaque,
            totalWidthDp = currentW.dp,
            objectPlacement = placement
        )
    }

    private fun pickFaceOutBook(pool: MutableList<BookItem>): BookItem? {
        if (pool.isEmpty()) return null
        val explicit = pool.firstOrNull { it.shelfPosture == BookShelfPosture.FRONT_COVER }
        if (explicit != null) {
            pool.remove(explicit)
            return explicit
        }
        val autoPromoted = pool.firstOrNull { isAutoPromotedToCover(it) }
        if (autoPromoted != null) {
            pool.remove(autoPromoted)
            return autoPromoted
        }
        val reading = pool.firstOrNull { it.shelfPosture == BookShelfPosture.AUTO && it.status == BookStatus.READING }
        if (reading != null) {
            pool.remove(reading)
            return reading
        }
        val rated = pool.filter { it.shelfPosture == BookShelfPosture.AUTO }.maxByOrNull { it.rating }
        if (rated != null && rated.rating >= 4) {
            pool.remove(rated)
            return rated
        }
        val auto = pool.firstOrNull { it.shelfPosture == BookShelfPosture.AUTO }
        if (auto != null) {
            pool.remove(auto)
            return auto
        }
        return null
    }

    private fun pickStackBooks(pool: MutableList<BookItem>, targetCount: Int): List<BookItem> {
        val result = mutableListOf<BookItem>()
        val explicit = pool.filter { it.shelfPosture == BookShelfPosture.HORIZONTAL_STACK }
        if (explicit.size + pool.count { it.shelfPosture == BookShelfPosture.AUTO && !isAutoPromotedToCover(it) } < 3) return result
        for (b in explicit.take(targetCount)) {
            result.add(b)
            pool.remove(b)
        }
        while (result.size < targetCount && pool.isNotEmpty()) {
            val candidate = pool.firstOrNull { it.shelfPosture == BookShelfPosture.AUTO && !isAutoPromotedToCover(it) }
            if (candidate != null) {
                result.add(candidate)
                pool.remove(candidate)
            } else break
        }
        return result
    }

    private fun pickSpineBook(pool: MutableList<BookItem>): BookItem? {
        val explicit = pool.firstOrNull { it.shelfPosture == BookShelfPosture.SPINE_VERTICAL }
        if (explicit != null) {
            pool.remove(explicit)
            return explicit
        }
        val auto = pool.firstOrNull { it.shelfPosture == BookShelfPosture.AUTO && !isAutoPromotedToCover(it) }
        if (auto != null) {
            pool.remove(auto)
            return auto
        }
        val fallback = pool.firstOrNull { it.shelfPosture == BookShelfPosture.AUTO }
        if (fallback != null) {
            pool.remove(fallback)
            return fallback
        }
        return null
    }
}
