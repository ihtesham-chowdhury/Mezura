package rocks.ndot.widgets.instruments.folio.shelf.cache

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import rocks.ndot.widgets.instruments.folio.AndroidPaintSpineTextMeasurer
import rocks.ndot.widgets.instruments.folio.DeterministicSpineTextMeasurer
import rocks.ndot.widgets.instruments.folio.SpineScriptClass
import rocks.ndot.widgets.instruments.folio.SpineTextMeasurer

/**
 * Singleton typography registry for the physical bookcase.
 * Pre-warms and caches Typefaces and SpineTextMeasurer so that NO Typeface.create,
 * Font loading, or onDraw Paint allocations occur during rendering.
 */
object ShelfTypography {

    @Volatile
    private var cachedBengaliTypeface: Typeface? = null

    val latinBoldTypeface: Typeface by lazy {
        Typeface.create("sans-serif", Typeface.BOLD)
    }

    val latinMediumTypeface: Typeface by lazy {
        Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    val latinRegularTypeface: Typeface by lazy {
        Typeface.create("sans-serif", Typeface.NORMAL)
    }

    val serifBoldTypeface: Typeface by lazy {
        Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }

    private val measurePaint by lazy {
        Paint().apply {
            isAntiAlias = true
            isSubpixelText = true
        }
    }

    @Volatile
    private var cachedMeasurer: SpineTextMeasurer? = null

    fun getBengaliTypeface(context: Context): Typeface {
        cachedBengaliTypeface?.let { return it }
        return synchronized(this) {
            cachedBengaliTypeface ?: try {
                Typeface.createFromAsset(context.assets, "fonts/noto_sans_bengali.ttf").also {
                    cachedBengaliTypeface = it
                }
            } catch (_: Exception) {
                Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
        }
    }

    fun getSpineTextMeasurer(context: Context): SpineTextMeasurer {
        cachedMeasurer?.let { return it }
        return synchronized(this) {
            cachedMeasurer ?: run {
                val bengali = getBengaliTypeface(context)
                AndroidPaintSpineTextMeasurer(
                    measurePaint,
                    typefaceBengali = bengali,
                    typefaceDefault = latinBoldTypeface
                ).also {
                    cachedMeasurer = it
                }
            }
        }
    }

    fun getDeterministicMeasurer(): SpineTextMeasurer {
        return DeterministicSpineTextMeasurer()
    }
}
