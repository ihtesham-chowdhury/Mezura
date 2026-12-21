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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.*
import java.time.LocalDate
import kotlin.math.*

private data class TapeItem(val row: HistoryRow, val left: Float, val right: Float,
    val labelLeft: Float, val labelRight: Float, val lane: Int, val overflow: Boolean)

@Composable
fun SessionRibbon(rows: List<HistoryRow>, selected: String?, onDay: (LocalDate) -> Unit, onSelect: (String) -> Unit, day: LocalDate) {
    var showOverflow by remember(day, rows) { mutableStateOf(false) }
    val currentDay by rememberUpdatedState(day)
    val changeDay by rememberUpdatedState(onDay)
    val from = if(rows.any { it.time.hour < 6 }) 0 else 21600
    val span = (86400 - from).toFloat()
    val brass = Color(0xFFE8B25C)
    Column(Modifier.fillMaxWidth().padding(horizontal=16.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val plotWidth = maxWidth
            val chips = remember(rows, from, plotWidth) {
                val minWidth = (36f / plotWidth.value.coerceAtLeast(1f)).coerceAtMost(1f)
                val ends = floatArrayOf(-1f,-1f)
                rows.sortedWith(compareBy<HistoryRow> { it.time }.thenBy { it.log.id }).map { row ->
                    val left = ((row.time.toSecondOfDay()-from)/span).coerceIn(0f,1f)
                    val right = (left + row.log.durationSeconds.coerceAtLeast(0)/span).coerceAtMost(1f)
                    val labelLeft = ((left+right)/2-minWidth/2).coerceIn(0f,1f-minWidth)
                    val labelRight = max(labelLeft+minWidth, right).coerceAtMost(1f)
                    val lane = ends.indexOfFirst { it < labelLeft }
                    if(lane >= 0) ends[lane] = labelRight + .005f
                    TapeItem(row,left,right,labelLeft,labelRight,lane.coerceAtLeast(0),lane < 0)
                }
            }
            Column {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    (if(from==0) listOf("00:00","06:00","12:00","18:00","24:00") else listOf("06:00","12:00","18:00","24:00")).forEach {
                        BasicText(it,style=TextStyle(color=Color(0xFFABA498),fontSize=10.sp,fontFamily=FontFamily.Monospace))
                    }
                }
                val lanes = if(chips.any { !it.overflow && it.lane==1 }) 2 else 1
                Box(Modifier.fillMaxWidth().height((lanes*34+10).dp).clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF121316)).border(1.dp,Color(0xFF3A3D44),RoundedCornerShape(8.dp))
                    .pointerInput(Unit) {
                        var dx=0f
                        detectHorizontalDragGestures(onDragStart={ dx=0f }, onDragEnd={
                            if(abs(dx)>32.dp.toPx()) changeDay(currentDay.plusDays(if(dx<0) 1 else -1))
                        },onHorizontalDrag={ _, amount -> dx+=amount })
                    }) {
                    Canvas(Modifier.fillMaxSize()) {
                        val firstHour = from/3600
                        for(h in firstHour..24) {
                            val x=(h*3600-from)/span*size.width
                            drawLine(Color(0xFF363940),Offset(x,0f),Offset(x,size.height),1.dp.toPx())
                            if(h<24) for(q in 1..3) {
                                val sx=((h*3600+q*900-from)/span)*size.width
                                drawLine(Color(0xFF24262B),Offset(sx,0f),Offset(sx,size.height),.6.dp.toPx())
                            }
                        }
                    }
                    chips.filterNot { it.overflow }.forEach { chip ->
                        val active = selected == chip.row.log.id
                        val y = (5+chip.lane*34).dp
                        val actualWidth = (plotWidth * (chip.right-chip.left)).coerceAtLeast(1.dp)
                        Box(Modifier.offset(x=plotWidth*chip.left,y=y+24.dp).size(actualWidth,3.dp)
                            .background(if(active) Color(0xFFD71921) else brass))
                        Box(Modifier.offset(x=plotWidth*chip.labelLeft,y=y).size(plotWidth*(chip.labelRight-chip.labelLeft),24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if(active) Color(0xFF5A171A) else if(chip.row.log.durationSeconds<=0) Color(0xFF242321)
                                else if(chip.row.log.durationSeconds==rows.maxOfOrNull { it.log.durationSeconds }) Color(0xFFB8943A) else Color(0xFFE89B2D))
                            .drawBehind {
                                if(active) {
                                    var x=-size.height
                                    while(x<size.width) {
                                        drawLine(Color(0x44FF6B6B),Offset(x,size.height),Offset(x+size.height,0f),1.dp.toPx())
                                        x+=5.dp.toPx()
                                    }
                                }
                            }.border(1.dp,if(active) Color(0xFFD71921) else brass,RoundedCornerShape(4.dp))
                            .semantics { contentDescription = "${chip.row.book.title}, logged ${chip.row.time}, ${badge(chip.row.log.durationSeconds)}" }
                            .clickable { onSelect(chip.row.log.id) },contentAlignment=Alignment.Center) {
                            BasicText(if(chip.row.log.durationSeconds<=0) "?" else "${chip.row.log.durationSeconds/60}m",
                                style=TextStyle(color=if(active || chip.row.log.durationSeconds<=0) Color.White else Color(0xFF1A150E),fontSize=10.sp),maxLines=1)
                        }
                    }
                }
                val overflow = chips.filter { it.overflow }
                if(overflow.isNotEmpty()) {
                    BasicText("+${overflow.size} overlapping sessions",Modifier.clickable { showOverflow=!showOverflow }.padding(6.dp),
                        style=TextStyle(color=brass,fontSize=12.sp))
                    if(showOverflow) overflow.forEach {
                        BasicText("${it.row.time.toString().take(5)} · ${it.row.book.title}",Modifier.clickable {
                            onSelect(it.row.log.id); showOverflow=false
                        }.padding(8.dp),style=TextStyle(color=brass,fontSize=13.sp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            BasicText("‹ Previous day",Modifier.clickable { onDay(day.minusDays(1)) }.padding(vertical=6.dp),
                style=TextStyle(color=brass,fontSize=11.sp))
            BasicText("Next day ›",Modifier.clickable { onDay(day.plusDays(1)) }.padding(vertical=6.dp),
                style=TextStyle(color=brass,fontSize=11.sp))
        }
    }
}
