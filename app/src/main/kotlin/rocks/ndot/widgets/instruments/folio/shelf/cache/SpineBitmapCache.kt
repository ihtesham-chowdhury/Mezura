package rocks.ndot.widgets.instruments.folio.shelf.cache

import android.graphics.Bitmap
import android.util.LruCache

/**
 * Byte-budgeted LRU cache for pre-rendered Book Spines and Stacks.
 *
 * Constraints:
 * - 24 MB maximum heap budget.
 * - Keyed by bookId + widthPx + heightPx + paletteHash + revision.
 * - Ensures that during rapid 60 fps scrolling, spines are blitted directly
 *   from cached raster surfaces without text measurement or font rendering.
 */
object SpineBitmapCache {

    private const val MAX_BYTES = 24 * 1024 * 1024 // 24 MB

    private val lru = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    fun makeKey(
        bookId: String,
        widthPx: Int,
        heightPx: Int,
        paletteHash: Int,
        revision: Int
    ): String {
        return "${bookId}_${widthPx}x${heightPx}_${paletteHash}_rev$revision"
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
