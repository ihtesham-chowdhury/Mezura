package rocks.ndot.widgets.instruments.folio.sessions

import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CounterDial(active: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics {
                contentDescription = "Counter"
                role = Role.Tab
                selected = active
            }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .size(40.dp)
                .drawWithCache {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.47f
                    val gold = Color(0xFFE8B25C)
                    val ringColor = if (active) gold else Color(0xFFCDC6B9)
                    val fillColor = if (active) Color(0xFF282014) else Color(0xFF17191B)
                    val textArgb = ringColor.toArgb()

                    val topR = r * 0.68f
                    val bottomR = r * 0.86f
                    val topOval = RectF(cx - topR, cy - topR, cx + topR, cy + topR)
                    val bottomOval = RectF(cx - bottomR, cy - bottomR, cx + bottomR, cy + bottomR)

                    val topPath = Path().apply {
                        addArc(topOval, 204f, 132f)
                    }
                    val bottomPath = Path().apply {
                        addArc(bottomOval, 156f, -132f)
                    }
                    val topLen = PathMeasure(topPath, false).length
                    val bottomLen = PathMeasure(bottomPath, false).length

                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = textArgb
                        typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
                        textSize = 4.4.dp.toPx()
                        letterSpacing = 0.04f
                        textAlign = Paint.Align.LEFT
                    }
                    val topWord = "MEZURA"
                    val bottomWord = "PAGETRACE"
                    val topOffset = (topLen - textPaint.measureText(topWord)) / 2f
                    val bottomOffset = (bottomLen - textPaint.measureText(bottomWord)) / 2f
                    val vOffset = abs(textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) * 0.1f

                    val outerStroke = 1.dp.toPx()
                    val innerStroke = 0.65.dp.toPx()
                    val barStroke = 1.3.dp.toPx()
                    val dividerHalf = r * 0.11f

                    onDrawBehind {
                        drawCircle(fillColor, r, Offset(cx, cy))
                        drawCircle(ringColor, r, Offset(cx, cy), style = Stroke(outerStroke))
                        drawCircle(ringColor, r * 0.56f, Offset(cx, cy), style = Stroke(innerStroke))

                        // Subtle side dividers at 3 and 9 o'clock
                        drawLine(
                            color = ringColor.copy(alpha = 0.7f),
                            start = Offset(cx - r * 0.92f, cy),
                            end = Offset(cx - r * 0.92f + dividerHalf, cy),
                            strokeWidth = innerStroke
                        )
                        drawLine(
                            color = ringColor.copy(alpha = 0.7f),
                            start = Offset(cx + r * 0.92f - dividerHalf, cy),
                            end = Offset(cx + r * 0.92f, cy),
                            strokeWidth = innerStroke
                        )

                        // Center 3-book tally symbol
                        for (i in 0..2) {
                            val bx = cx + (-0.20f + i * 0.20f) * r
                            val bh = if (i == 1) r * 0.28f else r * 0.22f
                            drawLine(
                                color = ringColor,
                                start = Offset(bx, cy - bh),
                                end = Offset(bx, cy + r * 0.24f),
                                strokeWidth = barStroke
                            )
                        }

                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            nc.drawTextOnPath(topWord, topPath, topOffset, vOffset, textPaint)
                            nc.drawTextOnPath(bottomWord, bottomPath, bottomOffset, -vOffset, textPaint)
                        }
                    }
                }
        )
    }
}
