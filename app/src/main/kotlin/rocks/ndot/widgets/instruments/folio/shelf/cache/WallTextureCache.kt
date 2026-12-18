package rocks.ndot.widgets.instruments.folio.shelf.cache

import android.graphics.Bitmap
import android.util.LruCache
import rocks.ndot.widgets.instruments.folio.BookcaseLedgeStyle
import rocks.ndot.widgets.instruments.folio.BookcaseWallStyle

/**
 * Memory-capped cache for generated procedural wall backdrops and shelf ledges.
 * Caps at 6 MB heap memory.
 */
object WallTextureCache {

    private const val MAX_BYTES = 6 * 1024 * 1024 // 6 MB

    private val lru = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    fun makeWallKey(style: BookcaseWallStyle, widthPx: Int, heightPx: Int): String {
        return "wall_${style.name}_${widthPx}x${heightPx}"
    }

    fun makeLedgeKey(style: BookcaseLedgeStyle, widthPx: Int, heightPx: Int, isSlim: Boolean): String {
        return "ledge_${style.name}_${widthPx}x${heightPx}_slim$isSlim"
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
