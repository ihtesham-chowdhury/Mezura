package rocks.ndot.widgets.instruments.folio.sessions

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import rocks.ndot.widgets.instruments.folio.*
import kotlin.math.*

private val brass = Color(0xFFE8B25C)

@Composable
private fun TimberBoard(modifier: Modifier, seed: Int, badge: Boolean = false) {
    Canvas(modifier) {
        val w = size.width; val h = size.height; val d = 1.dp.toPx()
        if (w <= 0 || h <= 0) return@Canvas
        fun outline(): Path = Path().apply {
            moveTo(5 * d, 0f)
            for (i in 1..12) {
                val x = 5 * d + (w - 10 * d) * i / 12
                lineTo(x, (sin(i * 1.7 + seed) * .65 + .7).toFloat() * d)
            }
            lineTo(w, 5 * d); lineTo(w, h - 5 * d); lineTo(w - 5 * d, h)
            for (i in 11 downTo 0) {
                val x = 5 * d + (w - 10 * d) * i / 12
                lineTo(x, h - (sin(i * 1.3 + seed) * .6 + .7).toFloat() * d)
            }
            lineTo(0f, h - 5 * d); lineTo(0f, 5 * d); close()
        }
        val board = outline()
        drawPath(board, Color(0x990D0906), style = Stroke(2 * d))
        clipPath(board) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF996F50), Color(0xFF805A3E), Color(0xFF67442D))))
            if (!badge) {
                for (frac in listOf(.30f, .66f)) {
                    val y = h * frac
                    val seam = Path().apply { moveTo(0f, y); cubicTo(w * .25f, y + 1.5f * d, w * .67f, y - 1.5f * d, w, y + d) }
                    drawPath(seam, Color(0x77361E11), style = Stroke(1.1f * d))
                    drawLine(Color(0x33D7A979), Offset(0f, y + 1.1f * d), Offset(w, y + 1.1f * d), .6f * d)
                }
            }
            val normSeed = Math.floorMod(seed, 4093)
            val kx = w * (.62f + (normSeed % 7) / 35f); val ky = h * .52f
            var y = 3 * d; var n = 0
            while (y < h) {
                val yy = y
                val path = Path().apply {
                    for (i in 0..32) {
                        val x = w * i / 32
                        val u = (x - kx) / (18 * d); val v = (yy - ky) / (7 * d)
                        val bend = sign(v) * 2.2f * d * exp((-u * u - v * v * .4f).toDouble()).toFloat()
                        val phase = (normSeed / 4093f) * (2f * PI.toFloat()) + n * 0.73f
                        val py = yy + (0.65f * sin(8f * (x / w) + phase) + 0.33f * sin(17f * (x / w) + phase * 0.61f)) * d + bend
                        if (i == 0) moveTo(x, py) else lineTo(x, py)
                    }
                }
                drawPath(
                    path,
                    if (n % 4 == 0) Color(0x28D5A16C) else Color(0x2E341B10),
                    style = Stroke((if (n % 3 == 0) .7f else .45f) * d)
                )
                y += (3.8f + Math.floorMod(normSeed + n * 13, 5) * .6f) * d; n++
            }
            // Feathered umber wash behind text so ivory titles keep high contrast.
            if (!badge) {
                drawRect(Color(0x0C26160D))
            }
            drawLine(Color(0x66D7A979), Offset(5 * d, d), Offset(w - 5 * d, d), d)
            drawLine(Color(0xAA382114), Offset(0f, h - d), Offset(w, h - d), 1.8f * d)
            if (!badge) {
                for (right in listOf(false, true)) for (bottom in listOf(false, true)) {
                    fun pt(x: Float, y: Float) = Offset(if (right) w - x * d else x * d, if (bottom) h - y * d else y * d)
                    val p = Path().apply {
                        val a = pt(1f, 4f); moveTo(a.x, a.y)
                        for ((x, y) in listOf(4f to 1f, 17f to 1f, 14f to 5f, 8f to 6f, 6f to 8f, 5f to 14f, 1f to 17f)) {
                            val b = pt(x, y); lineTo(b.x, b.y)
                        }
                        close()
                    }
                    drawPath(p, Color(0xFF4D423A))
                    drawPath(p, Color(0xFF8F7E6B), style = Stroke(.7f * d))
                    val c = pt(4.5f, 4.5f)
                    drawCircle(Color(0xFF28221D), 2.3f * d, c)
                    drawCircle(Color(0xFF8E7E6C), 1.6f * d, c)
                    drawCircle(Color(0xFFD5B792), .55f * d, c - Offset(.5f * d, .5f * d))
                }
            }
        }
    }
}

@Composable
fun SessionCard(
    row: HistoryRow,
    style: SessionsStyle,
    active: Boolean,
    light: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit
) {
    val timber = style == SessionsStyle.TIMBER_SIGNPOST
    val ink = if (light && !timber) Color(0xFF28241F) else Color(0xFFFFF1D7)
    val muted = if (light && !timber) Color(0xFF625B51) else Color(0xFFEAD7BE)
    val rail = if (active) Color(0xFFD63B40) else if (light && !timber) Color(0xFF80500E) else brass
    val timeColor = when {
        active && light && !timber -> Color(0xFFA52222)
        active -> Color(0xFFFF7774)
        light && !timber -> Color(0xFF625B51)
        else -> Color(0xFFBFB6A8)
    }

    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(with(androidx.compose.ui.platform.LocalDensity.current) { 40.sp.toDp() } + 20.dp).fillMaxHeight()) {
            BasicText(
                row.time.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm", java.util.Locale.ROOT)),
                Modifier.align(Alignment.CenterEnd).padding(end = 19.dp),
                maxLines = 1, softWrap = false, style = TextStyle(color = timeColor, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            )
            Canvas(Modifier.fillMaxSize()) {
                val x = size.width - 9.dp.toPx(); val y = size.height / 2
                if (timber) {
                    var p = 0f
                    while (p < size.height) {
                        drawLine(
                            Color(0xFF776349),
                            Offset(x, p),
                            Offset(x, min(p + 3.dp.toPx(), size.height)),
                            1.dp.toPx()
                        )
                        p += 6.dp.toPx()
                    }
                } else {
                    drawLine(
                        if (light) Color(0xFFCEC2B1) else Color(0xFF5A4E3F),
                        Offset(x, 0f),
                        Offset(x, size.height),
                        1.dp.toPx()
                    )
                }
                drawLine(rail, Offset(x, y), Offset(size.width, y), 1.dp.toPx())
                drawCircle(if (light) Color(0xFFF6F3ED) else Color(0xFF0C0E11), 7.dp.toPx(), Offset(x, y))
                drawCircle(rail, 6.dp.toPx(), Offset(x, y), style = Stroke(1.4.dp.toPx()))
                drawCircle(rail, 3.2.dp.toPx(), Offset(x, y))
            }
        }
        Box(Modifier.weight(1f).padding(vertical = 6.dp)) {
            if (timber) {
                Canvas(Modifier.matchParentSize()) {
                    val w = size.width; val h = size.height
                    for (x in listOf(w * .12f, w * .88f)) {
                        drawRect(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF422A1A), Color(0xFF7A5236), Color(0xFF422A1A)),
                                x - 7.5.dp.toPx(),
                                x + 7.5.dp.toPx()
                            ),
                            Offset(x - 7.5.dp.toPx(), -7.dp.toPx()),
                            Size(15.dp.toPx(), h + 14.dp.toPx())
                        )
                    }
                }
            }
            val shape = RoundedCornerShape(if (timber) 5.dp else 8.dp)
            Box(Modifier.fillMaxWidth().clip(shape).clickable(onClick = onSelect).semantics { selected = active }) {
                if (timber) {
                    TimberBoard(Modifier.matchParentSize(), row.log.id.hashCode())
                } else {
                    Box(
                        Modifier.matchParentSize()
                            .background(if (light) Color(0xFFFFFEFA) else Color(0xFF191A19), shape)
                            .border(1.dp, if (light) Color(0xFFCEC2B1) else Color(0xFF544B3D), shape)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp).padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CoverImage(row.book, Modifier.size(43.dp, 64.dp), cornerRadius = 3.dp, showProgressBar = false)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        val serialText = String.format(java.util.Locale.ROOT, "No. %05d", row.ordinal)
                        if (timber) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0x4421140C))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                BasicText(serialText, style = TextStyle(color = Color(0xFFEAD7BE), fontSize = 10.sp))
                            }
                        } else {
                            BasicText(serialText, style = TextStyle(color = muted, fontSize = 10.sp))
                        }
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            row.book.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                color = ink,
                                fontSize = 16.sp,
                                lineHeight = 20.sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(position(row), style = TextStyle(color = muted, fontSize = 12.sp), maxLines = 1)
                    }
                    Spacer(Modifier.width(8.dp))
                    DurationEdit(row = row, light = light && !timber, timber = timber, onEdit = onEdit)
                }
            }
        }
    }
}

@Composable
private fun DurationEdit(row: HistoryRow, light: Boolean, timber: Boolean, onEdit: () -> Unit) {
    val c = if (light) Color(0xFF81510F) else brass
    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(onClick = onEdit)
            .semantics { contentDescription = "Edit session, " + badge(row.log.durationSeconds) },
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.clip(RoundedCornerShape(4.dp))) {
            if (timber) TimberBoard(Modifier.matchParentSize(), 7, true)
            BasicText(
                badge(row.log.durationSeconds),
                Modifier
                    .border(1.dp, c.copy(alpha = if (timber) .75f else .65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                style = TextStyle(color = c, fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1
            )
        }
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.size(16.dp).padding(1.dp)) {
            val w = size.width; val h = size.height
            val body = Path().apply {
                moveTo(0f, h)
                lineTo(w * .16f, h * .64f)
                lineTo(w * .74f, w * .06f)
                lineTo(w * .94f, h * .26f)
                lineTo(w * .36f, h * .84f)
                close()
            }
            drawPath(body, c, style = Stroke(width = 1.2.dp.toPx(), join = StrokeJoin.Round))
            drawLine(c, Offset(w * .62f, h * .18f), Offset(w * .82f, h * .38f), 1.dp.toPx())
        }
    }
}
