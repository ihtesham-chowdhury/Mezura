package rocks.ndot.widgets.instruments.folio.shelf.cache

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rocks.ndot.widgets.instruments.folio.BookItem
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * High-performance, byte-budgeted LRU cache for Book Covers.
 *
 * Constraints:
 * - 48 MB maximum heap budget.
 * - Keyed by (bookId, targetPx, variant).
 * - Opaque covers decoded using Bitmap.Config.RGB_565 (2 bytes/px vs 4 bytes/px in ARGB_8888).
 * - Target resolution = displayedPx * 2 (capped at 900px on the longest edge).
 * - Background async decode on Dispatchers.IO with inFlight guard.
 */
object CoverBitmapCache {

    private const val MAX_BYTES = 48 * 1024 * 1024 // 48 MB
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    private val lru = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    fun makeKey(bookId: String, targetPx: Int, variant: String = "std"): String {
        return "${bookId}_${targetPx}_$variant"
    }

    fun get(key: String): Bitmap? {
        return lru.get(key)
    }

    fun put(key: String, bitmap: Bitmap) {
        lru.put(key, bitmap)
    }

    fun clear() {
        lru.evictAll()
        inFlight.clear()
    }

    fun getOrRequest(
        context: Context,
        book: BookItem,
        targetWidthPx: Int,
        targetHeightPx: Int,
        onLoaded: (Bitmap) -> Unit
    ): Bitmap? {
        val targetPx = min(900, max(targetWidthPx, targetHeightPx) * 2)
        val key = makeKey(book.id, targetPx, "${book.customCoverPath ?: book.coverLocalPath}:${book.updatedAtEpochMillis}")

        val cached = lru.get(key)
        if (cached != null && !cached.isRecycled) {
            return cached
        }

        if (inFlight.add(key)) {
            scope.launch {
                try {
                    val coverFile = book.resolveCoverFile(context)
                    val bitmap = if (coverFile != null && coverFile.exists() && coverFile.length() > 0) {
                        decodeSampledBitmap(coverFile, targetPx)
                    } else {
                        null
                    }

                    if (bitmap != null) {
                        lru.put(key, bitmap)
                        withContext(Dispatchers.Main) {
                            onLoaded(bitmap)
                        }
                    }
                } catch (_: Exception) {
                    // Ignored - fallback generated cover will display
                } finally {
                    inFlight.remove(key)
                }
            }
        }

        return null
    }

    private fun decodeSampledBitmap(file: File, targetMaxPx: Int): Bitmap? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(file.absolutePath, boundsOptions)

            val rawW = boundsOptions.outWidth
            val rawH = boundsOptions.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            var sampleSize = 1
            val maxRaw = max(rawW, rawH)
            while ((maxRaw / (sampleSize * 2)) >= targetMaxPx) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565 // 50% memory saving on opaque covers
                inDither = true
            }

            BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
        } catch (_: OutOfMemoryError) {
            lru.trimToSize(MAX_BYTES / 2)
            null
        } catch (_: Exception) {
            null
        }
    }
}
