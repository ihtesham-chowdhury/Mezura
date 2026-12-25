package rocks.ndot.widgets

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import rocks.ndot.widgets.app.InstrumentsApp
import rocks.ndot.widgets.common.Foreground
import rocks.ndot.widgets.instruments.folio.BookStore
import rocks.ndot.widgets.kit.Feedback

/**
 * The instruments app: one activity, drawn edge to edge, with every instrument inside it.
 * Widgets, notifications and the widget settings screen open a specific instrument through
 * [openIntent].
 */
open class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN = "rocks.ndot.widgets.extra.OPEN"

        /** An intent that brings the app forward on [tool] (a Tool id, e.g. "pomodoro"). */
        fun openIntent(context: Context, tool: String): Intent =
            (if (BuildConfig.IS_PAGE_TRACE) context.packageManager.getLaunchIntentForPackage(context.packageName)
                else null).let { it ?: Intent(context, MainActivity::class.java) }
                .putExtra(EXTRA_OPEN, tool)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }

    private val requested = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) requested.value = intent?.getStringExtra(EXTRA_OPEN)
        rocks.ndot.widgets.kit.Ink.activeTheme.value = rocks.ndot.widgets.kit.ColorTheme.byId(
            rocks.ndot.widgets.app.AppPrefs.getDefault(this,rocks.ndot.widgets.app.AppPrefs.KEY_DEFAULT_COLOR_THEME,"classic"))
        Feedback.prewarm(this)
        BookStore.warmUpCache(this)
        setContent { AppContent(requested) }
    }

    @androidx.compose.runtime.Composable
    protected open fun AppContent(request: androidx.compose.runtime.MutableState<String?>) {
        InstrumentsApp(request)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_OPEN)?.let { requested.value = it }
    }

    override fun onStart() {
        super.onStart()
        Foreground.appVisible = true
    }

    override fun onStop() {
        Foreground.appVisible = false
        super.onStop()
    }
}
