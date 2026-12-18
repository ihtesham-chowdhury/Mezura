package rocks.ndot.widgets.instruments.folio.shelf.plan

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import rocks.ndot.widgets.instruments.folio.BookItem
import rocks.ndot.widgets.instruments.folio.BookShelfPosture
import rocks.ndot.widgets.instruments.folio.BookcaseObjectPlacement
import rocks.ndot.widgets.instruments.folio.ShelfRowPlan
import rocks.ndot.widgets.instruments.folio.SpineTextLayoutResult

/**
 * Immutable shelf layout plan produced by ShelfPlanner on Dispatchers.Default.
 * Caches all layout coordinates and fitted text structures so that Compose onDraw
 * does zero layout math, zero font metrics measurement, and zero text sizing.
 */
data class ShelfPlan(
    val rows: List<ShelfRowPlan>,
    val viewportWidthDp: Dp,
    val totalHeightDp: Dp,
    val revision: Int
)
