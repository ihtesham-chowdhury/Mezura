package rocks.ndot.widgets.instruments.folio.sessions

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import java.time.LocalDate
import kotlin.math.*

private data class TapeItem(
    val row: HistoryRow,
    val left: Float,
    val right: Float,
    val labelLeft: Float,
    val labelRight: Float,
    val lane: Int,
    val overflow: Boolean
)

@Composable
fun SessionRibbon(
    rows: List<HistoryRow>,
    selected: String?,
    onDay: (LocalDate) -> Unit,
    onSelect: (String) -> Unit,
    day: LocalDate,
    light: Boolean = false
) {
    var showOverflow by remember(day, rows) { mutableStateOf(false) }
    val currentDay by rememberUpdatedState(day)
    val changeDay by rememberUpdatedState(onDay)
    val from = if (rows.any { it.time.hour < 6 }) 0 else 21600
    val span = (86400 - from).toFloat()

    val accent = if (light) Color(0xFF80500E) else Color(0xFFE8B25C)
    val axisInk = if (light) Color(0xFF625B51) else Color(0xFFABA498)
    val bedBg = if (light) Color(0xFFEEE8DD) else Color(0xFF121316)
    val bedBorder = if (light) Color(0xFFD2C8B9) else Color(0xFF3A3D44)
    val hourGrid = if (light) Color(0xFFD8D0C2) else Color(0xFF363940)
    val quarterGrid = if (light) Color(0xFFE5DFD4) else Color(0xFF24262B)

    // Pick longest *other* timed row so red (selected), ochre (longest other), amber (rest) stay distinct.
    val longestOtherId = remember(rows, selected) {
        rows.filter { it.log.id != selected && it.log.durationSeconds > 0 }
            .maxWithOrNull(compareBy<HistoryRow> { it.log.durationSeconds }.thenBy { it.log.id })
            ?.log?.id
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val plotWidth = maxWidth
            val chips = remember(rows, from, plotWidth) {
                val minWidth = (36f / plotWidth.value.coerceAtLeast(1f)).coerceAtMost(1f)
                val ends = floatArrayOf(-1f, -1f)
                rows.sortedWith(compareBy<HistoryRow> { it.time }.thenBy { it.log.id }).map { row ->
                    val left = ((row.time.toSecondOfDay() - from) / span).coerceIn(0f, 1f)
                    val right = (left + row.log.durationSeconds.coerceAtLeast(0) / span).coerceAtMost(1f)
                    val labelLeft = ((left + right) / 2 - minWidth / 2).coerceIn(0f, 1f - minWidth)
                    val labelRight = max(labelLeft + minWidth, right).coerceAtMost(1f)
                    val lane = ends.indexOfFirst { it < labelLeft }
                    if (lane >= 0) ends[lane] = labelRight + .005f
                    TapeItem(row, left, right, labelLeft, labelRight, lane.coerceAtLeast(0), lane < 0)
                }
            }
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (if (from == 0) listOf("00:00", "06:00", "12:00", "18:00", "24:00")
                    else listOf("06:00", "12:00", "18:00", "24:00")).forEach {
                        BasicText(
                            it,
                            style = TextStyle(color = axisInk, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                        )
                    }
                }
                val lanes = if (chips.any { !it.overflow && it.lane == 1 }) 2 else 1
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((lanes * 34 + 10).dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(bedBg)
                        .border(1.dp, bedBorder, RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            var dx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dx = 0f },
                                onDragEnd = {
                                    if (abs(dx) > 32.dp.toPx()) changeDay(currentDay.plusDays(if (dx < 0) 1 else -1))
                                },
                                onHorizontalDrag = { _, amount -> dx += amount }
                            )
                        }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val firstHour = from / 3600
                        for (h in firstHour..24) {
                            val x = (h * 3600 - from) / span * size.width
                            drawLine(hourGrid, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                            if (h < 24) for (q in 1..3) {
                                val sx = ((h * 3600 + q * 900 - from) / span) * size.width
                                drawLine(quarterGrid, Offset(sx, 0f), Offset(sx, size.height), .6.dp.toPx())
                            }
                        }
                    }
                    chips.filterNot { it.overflow }.forEach { chip ->
                        val active = selected == chip.row.log.id
                        val isMissing = chip.row.log.durationSeconds <= 0
                        val isLongestOther = chip.row.log.id == longestOtherId
                        val y = (5 + chip.lane * 34).dp
                        val actualWidth = (plotWidth * (chip.right - chip.left)).coerceAtLeast(1.dp)

                        val fillColor = when {
                            active -> Color(0xFF7A2023)
                            isMissing -> if (light) Color(0xFFE6DFD3) else Color(0xFF242321)
                            isLongestOther -> Color(0xFFC59A3B)
                            else -> Color(0xFFF2A532)
                        }
                        val borderColor = if (active) Color(0xFFD71921) else accent
                        val labelColor = if (active) Color.White else if (isMissing && light) Color(0xFF29251F) else if (isMissing) Color.White else Color(0xFF1A150E)

                        Box(
                            Modifier
                                .offset(x = plotWidth * chip.left, y = y + 24.dp)
                                .size(actualWidth, 2.dp)
                                .background(if (active) Color(0xFFD71921) else accent)
                        )
                        Box(
                            Modifier
                                .offset(x = plotWidth * chip.labelLeft, y = y)
                                .size(plotWidth * (chip.labelRight - chip.labelLeft), 24.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(fillColor)
                                .drawBehind {
                                    if (active) {
                                        var x = -size.height
                                        while (x < size.width) {
                                            drawLine(
                                                Color(0x44FF6B6B),
                                                Offset(x, size.height),
                                                Offset(x + size.height, 0f),
                                                1.dp.toPx()
                                            )
                                            x += 5.dp.toPx()
                                        }
                                    }
                                }
                                .border(1.dp, borderColor, RoundedCornerShape(4.dp))
                                .semantics {
                                    contentDescription = "${chip.row.book.title}, logged ${chip.row.time}, ${badge(chip.row.log.durationSeconds)}"
                                }
                                .clickable { onSelect(chip.row.log.id) },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                text = when {
                                    isMissing -> "?"
                                    chip.row.log.durationSeconds < 60 -> "${chip.row.log.durationSeconds}s"
                                    else -> "${chip.row.log.durationSeconds / 60}m"
                                },
                                style = TextStyle(color = labelColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1
                            )
                        }
                    }
                }
                val overflow = chips.filter { it.overflow }
                if (overflow.isNotEmpty()) {
                    BasicText(
                        "+${overflow.size} overlapping sessions",
                        Modifier.clickable { showOverflow = !showOverflow }.padding(6.dp),
                        style = TextStyle(color = accent, fontSize = 12.sp)
                    )
                    if (showOverflow) overflow.forEach {
                        BasicText(
                            "${it.row.time.toString().take(5)} · ${it.row.book.title}",
                            Modifier.clickable {
                                onSelect(it.row.log.id); showOverflow = false
                            }.padding(8.dp),
                            style = TextStyle(color = accent, fontSize = 13.sp)
                        )
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(
                "‹ Previous day",
                Modifier.clickable { onDay(day.minusDays(1)) }.padding(vertical = 6.dp),
                style = TextStyle(color = accent, fontSize = 11.sp)
            )
            BasicText(
                "Next day ›",
                Modifier.clickable { onDay(day.plusDays(1)) }.padding(vertical = 6.dp),
                style = TextStyle(color = accent, fontSize = 11.sp)
            )
        }
    }
}
