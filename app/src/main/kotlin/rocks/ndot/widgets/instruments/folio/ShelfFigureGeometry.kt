package rocks.ndot.widgets.instruments.folio

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

data class FigureSpec(val width: Float, val height: Float, val clearance: Float) {
    val footprint: Dp get() = (width + clearance * 2).dp
}
fun figureSpec(type: BookcaseFigurineType): FigureSpec = when(type) {
    BookcaseFigurineType.CALICO_CAT, BookcaseFigurineType.SITTING_CAT -> FigureSpec(79f,85f,7f)
    BookcaseFigurineType.GINGER_CAT -> FigureSpec(69f,85f,7f)
    BookcaseFigurineType.OWL_BOOKENDS, BookcaseFigurineType.CARAMEL_OWLET -> FigureSpec(46f,66f,7f)
    BookcaseFigurineType.BANKERS_LAMP -> FigureSpec(59f,72f,8f)
    BookcaseFigurineType.PILLAR_CANDLE -> FigureSpec(44f,48f,6f)
    BookcaseFigurineType.BRASS_HOURGLASS, BookcaseFigurineType.CRESCENT_MOON -> FigureSpec(38f,64f,6f)
    BookcaseFigurineType.POCKET_WATCH -> FigureSpec(52f,47f,6f)
    BookcaseFigurineType.POTTED_POTHOS -> FigureSpec(58f,56f,7f)
    else -> FigureSpec(0f,0f,0f)
}
const val LEDGE_TOP_RATIO = .22f
fun shelfContactY(rowHeight: Float, shadow: Float, ledge: Float, front: Boolean): Float {
    val top = rowHeight - shadow - ledge
    val depth = ledge * LEDGE_TOP_RATIO
    return (top + depth * if(front) .78f else .22f).roundToInt().toFloat().coerceAtMost(top + depth)
}

data class GalleryMetrics(val inset: Dp, val gap: Dp, val width: Dp, val height: Dp,
    val head: Dp, val ledge: Dp, val shadow: Dp) {
    val pitch: Dp get() = head + height + ledge + shadow
    fun left(column: Int): Dp = inset + (width + gap) * column.toFloat()
}
fun galleryMetrics(fullWidth: Dp): GalleryMetrics {
    val bay = minOf(fullWidth.value.coerceAtLeast(1f), 540f)
    val margin = bay * .046f
    val gap = bay * .045f
    val width = (bay - 2 * margin - 2 * gap) / 3
    val height = width * 1.5f
    return GalleryMetrics(((fullWidth.value - bay)/2 + margin).dp, gap.dp, width.dp, height.dp,
        (height * .105f).coerceIn(10f,24f).dp, 9.dp, 7.dp)
}

fun positionFigure(plan: ShelfRowPlan, slot: FigurineHorizontalSlot): ShelfRowPlan {
    val figure = plan.items.filterIsInstance<ShelfItemPlan.FigurineItem>().firstOrNull() ?: return plan
    val items = plan.items.filterNot { it is ShelfItemPlan.FigurineItem }.toMutableList()
    fun width(item: ShelfItemPlan): Float = when(item) {
        is ShelfItemPlan.VerticalSpine -> item.widthDp.value
        is ShelfItemPlan.FaceOutCover -> item.widthDp.value
        is ShelfItemPlan.HorizontalStack -> item.widthDp.value
        is ShelfItemPlan.LeaningPair -> item.widthDp.value
        is ShelfItemPlan.OrganicSpacer -> item.widthDp.value
        is ShelfItemPlan.FigurineItem -> item.widthDp.value
    }
    val index = when(slot) {
        FigurineHorizontalSlot.LEFT_END -> 0
        FigurineHorizontalSlot.RIGHT_END -> items.size
        FigurineHorizontalSlot.MIDDLE -> {
            val center = items.sumOf { width(it).toDouble() }.toFloat() / 2
            var x = 0f
            var best = Float.MAX_VALUE
            var result = 0
            for(i in 0..items.size) {
                val distance = kotlin.math.abs(x - center)
                if(distance < best) { best = distance; result = i }
                if(i < items.size) x += width(items[i])
            }
            result
        }
    }
    items.add(index, figure.copy(widthDp = figureSpec(figure.type).footprint))
    return plan.copy(items = items)
}
