package rocks.ndot.widgets.instruments.folio.shelf.plan

import android.content.Context
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rocks.ndot.widgets.instruments.folio.BookItem
import rocks.ndot.widgets.instruments.folio.BookcasePrefs
import rocks.ndot.widgets.instruments.folio.ShelfCompositionEngine
import rocks.ndot.widgets.instruments.folio.shelf.cache.ShelfTypography
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure Kotlin planner that computes and caches the complete Bookcase Shelf Plan.
 * Executes on Dispatchers.Default, moving all shelf row planning, layout grammar
 * distribution, and book placement out of the main thread and Compose draw passes.
 */
object ShelfPlanner {

    private val planCache = ConcurrentHashMap<String, ShelfPlan>()

    fun makePlanKey(
        booksHash: Int,
        viewportWidthDp: Float,
        prefs: BookcasePrefs,
        revision: Int
    ): String {
        return "plan_${booksHash}_${viewportWidthDp.toInt()}_${prefs.layoutPreset.name}_${prefs.wallStyle.name}_${prefs.shelf1Figurine.name}_${prefs.shelf2Figurine.name}_rev$revision"
    }

    suspend fun computePlan(
        context: Context,
        books: List<BookItem>,
        viewportWidthDp: Dp,
        prefs: BookcasePrefs,
        revision: Int
    ): ShelfPlan = withContext(Dispatchers.Default) {
        val booksHash = books.fold(1) { acc, b -> 31 * acc + b.id.hashCode() + b.title.hashCode() + b.shelfPosture.hashCode() }
        val key = makePlanKey(booksHash, viewportWidthDp.value, prefs, revision)

        planCache[key]?.let { return@withContext it }

        // Pack shelves using ShelfCompositionEngine
        val rowPlans = ShelfCompositionEngine.packShelves(
            books = books,
            behavior = prefs.layoutPreset,
            shelf1Figurine = prefs.shelf1Figurine,
            shelf1Layer = prefs.shelf1Layer,
            shelf2Figurine = prefs.shelf2Figurine,
            shelf2Layer = prefs.shelf2Layer,
            plaqueText = if (prefs.showPlaque) prefs.plaqueText else "",
            maxRowWidthDp = viewportWidthDp,
            leaningPairEnabled = prefs.leaningPair
        )

        val totalHeightDp = (rowPlans.size * 224).dp
        val plan = ShelfPlan(
            rows = rowPlans,
            viewportWidthDp = viewportWidthDp,
            totalHeightDp = totalHeightDp,
            revision = revision
        )

        planCache[key] = plan
        plan
    }

    fun clearCache() {
        planCache.clear()
    }
}
