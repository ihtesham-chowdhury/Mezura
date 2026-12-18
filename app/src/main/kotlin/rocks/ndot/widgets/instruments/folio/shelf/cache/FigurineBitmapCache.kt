package rocks.ndot.widgets.instruments.folio.shelf.cache

import android.graphics.Bitmap
import android.util.LruCache
import rocks.ndot.widgets.instruments.folio.BookcaseFigurineType

/**
 * High-DPI (3x) Bitmap cache for crafted Bookcase Figurines.
 *
 * Constraints:
 * - 8 MB fixed budget.
 * - Figurines are rendered to cached bitmaps at 3x scale with painterly fur,
 *   brass specular highlights, or candle flame flicker frames.
 */
object FigurineBitmapCache {

    private const val MAX_BYTES = 8 * 1024 * 1024 // 8 MB

    private val lru = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    fun makeKey(type: BookcaseFigurineType, widthPx: Int, heightPx: Int, frameIndex: Int = 0): String {
        return "${type.name}_${widthPx}x${heightPx}_f$frameIndex"
    }

    fun get(key: String): Bitmap? {
        val b = lru.get(key)
        if (b != null && b.isRecycled) {
            lru.remove(key)
            return null
        }
        return b
    }

    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            lru.put(key, bitmap)
        }
    }

    fun clear() {
        lru.evictAll()
    }
}
