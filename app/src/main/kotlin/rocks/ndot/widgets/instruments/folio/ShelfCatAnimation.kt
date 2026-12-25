package rocks.ndot.widgets.instruments.folio

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

@Composable
internal fun rememberShelfCatMotion(type: BookcaseFigurineType): Pair<ShelfMotion?, State<Int>> {
    val context = LocalContext.current
    val animator = remember(type, context) {
        val enabled = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        when {
            !enabled -> null
            type == BookcaseFigurineType.CARAMEL_OWLET || type == BookcaseFigurineType.OWL_BOOKENDS -> VisibleCat(ShelfMotion(false,type.ordinal))
            type == BookcaseFigurineType.GINGER_CAT -> VisibleCat(ShelfMotion(true, type.ordinal))
            type == BookcaseFigurineType.CALICO_CAT || type == BookcaseFigurineType.SITTING_CAT ->
                VisibleCat(ShelfMotion(false, type.ordinal))
            else -> null
        }
    }
    val revision = remember(animator) { mutableIntStateOf(0) }
    LaunchedEffect(animator) {
        if (animator == null) return@LaunchedEffect
        var elapsed = 0L
        while (true) {
            val wait = animator.step(elapsed)
            revision.intValue++
            if (wait > 0) {
                delay(wait)
                elapsed += wait
            } else {
                val start = android.os.SystemClock.uptimeMillis()
                withFrameNanos { }
                elapsed += (android.os.SystemClock.uptimeMillis()-start).coerceIn(1L, 50L)
            }
        }
    }
    return remember(animator, revision) { animator?.motion to revision }
}
