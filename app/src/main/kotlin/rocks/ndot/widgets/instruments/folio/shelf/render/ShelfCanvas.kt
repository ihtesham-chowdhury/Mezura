package rocks.ndot.widgets.instruments.folio.shelf.render

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import rocks.ndot.widgets.instruments.folio.BookItem
import rocks.ndot.widgets.instruments.folio.BookSpineVisualSpec
import rocks.ndot.widgets.instruments.folio.SpineScriptClass
import rocks.ndot.widgets.instruments.folio.DynamicSpineTextEngine

/**
 * Pure draw utilities for the physical bookcase.
 * Enforces the strict Phase 4 performance invariant:
 * ZERO measureText, ZERO Typeface.create, ZERO BitmapFactory.decode inside onDraw.
 */
object ShelfCanvas {

    // Pre-allocated reusable Paint objects
    private val textPaint = Paint().apply {
        isAntiAlias = true
        isSubpixelText = true
        isLinearText = true
    }

    private val srcRect = Rect()
    private val dstRect = Rect()

    /**
     * Blits a cached cover bitmap or renders a crisp procedural generated cover jacket fallback.
     * Never draws blurred or ghosted placeholders.
     */
    fun drawCover(
        drawScope: DrawScope,
        coverBitmap: Bitmap?,
        book: BookItem,
        palette: BookSpineVisualSpec,
        destRect: ComposeRect,
        bengaliTypeface: Typeface?,
        latinTypeface: Typeface?
    ) {
        if (coverBitmap != null && !coverBitmap.isRecycled) {
            val canvas = drawScope.drawContext.canvas.nativeCanvas
            srcRect.set(0, 0, coverBitmap.width, coverBitmap.height)
            dstRect.set(
                destRect.left.toInt(),
                destRect.top.toInt(),
                destRect.right.toInt(),
                destRect.bottom.toInt()
            )
            canvas.drawBitmap(coverBitmap, srcRect, dstRect, null)
        } else {
            drawGeneratedCover(
                drawScope = drawScope,
                book = book,
                palette = palette,
                destRect = destRect,
                bengaliTypeface = bengaliTypeface,
                latinTypeface = latinTypeface
            )
        }
    }

    /**
     * T8.4: Procedural generated hardcover jacket fallback.
     * Paper-tone background from book's palette, crisp title, author, and gilt divider rule.
     */
    fun drawGeneratedCover(
        drawScope: DrawScope,
        book: BookItem,
        palette: BookSpineVisualSpec,
        destRect: ComposeRect,
        bengaliTypeface: Typeface?,
        latinTypeface: Typeface?
    ) {
        val w = destRect.width
        val h = destRect.height
        val left = destRect.left
        val top = destRect.top

        // Base cover jacket background with subtle vertical texture gradient
        val jacketGradient = Brush.verticalGradient(
            colors = listOf(
                palette.baseColor,
                palette.shadowColor
            ),
            startY = top,
            endY = top + h
        )
        drawScope.drawRoundRect(
            brush = jacketGradient,
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = CornerRadius(4f, 4f)
        )

        // 1dp gold foil framing rule
        drawScope.drawRoundRect(
            color = palette.accentColor.copy(alpha = 0.55f),
            topLeft = Offset(left + 6f, top + 6f),
            size = Size(w - 12f, h - 12f),
            cornerRadius = CornerRadius(2f, 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f)
        )

        val canvas = drawScope.drawContext.canvas.nativeCanvas
        val isBengali = DynamicSpineTextEngine.detectScriptClass(book.title) != SpineScriptClass.LATIN

        synchronized(textPaint) {
            textPaint.reset()
            textPaint.isAntiAlias = true
            textPaint.isSubpixelText = true
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.color = palette.titleColor.toArgb()
            textPaint.typeface = if (isBengali) (bengaliTypeface ?: Typeface.DEFAULT) else (latinTypeface ?: Typeface.SERIF)

            // Scaled title based on character metrics - zero runtime measurement inside draw pass
            val maxTitleW = w - 24f
            val words = book.title.split(" ")
            val line1 = if (words.size > 3) words.take(words.size / 2).joinToString(" ") else book.title
            val line2 = if (words.size > 3) words.drop(words.size / 2).joinToString(" ") else null

            val longestLineLen = maxOf(1, maxOf(line1.length, line2?.length ?: 0))
            val charWidthRatio = if (isBengali) 0.65f else 0.52f
            val fittedSize = (maxTitleW / (longestLineLen * charWidthRatio)).coerceIn(12f, (h * 0.082f).coerceIn(16f, 30f))
            textPaint.textSize = fittedSize

            val titleCenterY = top + (h * 0.38f)
            if (line2 != null) {
                canvas.drawText(line1, left + w / 2f, titleCenterY - (fittedSize * 0.6f), textPaint)
                canvas.drawText(line2, left + w / 2f, titleCenterY + (fittedSize * 0.7f), textPaint)
            } else {
                canvas.drawText(line1, left + w / 2f, titleCenterY, textPaint)
            }

            // Gilt decorative divider rule
            val dividerY = top + (h * 0.54f)
            drawScope.drawLine(
                color = palette.accentColor,
                start = Offset(left + w * 0.28f, dividerY),
                end = Offset(left + w * 0.72f, dividerY),
                strokeWidth = 1.5f
            )

            // Author name at foot
            if (book.author.isNotBlank()) {
                val authorIsBengali = DynamicSpineTextEngine.detectScriptClass(book.author) != SpineScriptClass.LATIN
                textPaint.typeface = if (authorIsBengali) (bengaliTypeface ?: Typeface.DEFAULT) else Typeface.DEFAULT
                val authorLen = maxOf(1, book.author.length)
                val authorSize = (maxTitleW / (authorLen * charWidthRatio)).coerceIn(10f, (fittedSize * 0.7f).coerceIn(10f, 16f))
                textPaint.textSize = authorSize
                textPaint.color = palette.authorColor.toArgb()
                canvas.drawText(book.author, left + w / 2f, top + h - 18f, textPaint)
            }
        }
    }
}
