package rocks.ndot.widgets.instruments.folio.sessions

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import rocks.ndot.widgets.instruments.folio.*
import java.time.*
import java.util.Locale

private val gold = Color(0xFFE8B25C)
private val red = Color(0xFFD71921)
private val dark = Color(0xFF0E1014)
private val ivory = Color(0xFFF4EFE6)
private val muted = Color(0xFFBFB6A8)
@Composable private fun Label(s: String, color: Color = ivory, size: Int = 13, serif: Boolean = false, modifier: Modifier = Modifier) {
    BasicText(s, modifier, style = TextStyle(color = color, fontSize = size.sp,
        fontFamily = if (serif) FontFamily.Serif else FontFamily.Monospace,
        fontWeight = if (serif) FontWeight.Bold else FontWeight.Normal), maxLines = 2, overflow = TextOverflow.Ellipsis)
}
@Composable
fun SessionsScreen(books: List<BookItem>, logs: List<ReadingSessionLog>, light: Boolean,
                   styleKey: String, onStyle: (String) -> Unit, onEdit: (ReadingSessionLog) -> Unit,
                   onAdd: (Long) -> Unit, listState: LazyListState, undo: ReadingSessionLog? = null, onUndo: () -> Unit = {}) {
    var range by rememberSaveable { mutableStateOf(SessionsRange.SEVEN_DAYS.name) }
    val mode = SessionsRange.valueOf(range)
    val style = if (styleKey == "minimal") SessionsStyle.OBSIDIAN_MINIMAL else SessionsStyle.TIMBER_SIGNPOST
    val calendar by produceState(ZoneId.systemDefault() to LocalDate.now()) {
        while (true) {
            val currentZone = ZoneId.systemDefault()
            value = currentZone to LocalDate.now(currentZone)
            kotlinx.coroutines.delay(30_000L)
        }
    }
    val zone = calendar.first
    val today = calendar.second
    var endDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var day by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    val rows = remember(books, logs, zone) { historyRows(books, logs, zone) }
    val end = LocalDate.ofEpochDay(endDay)
    val filtered = remember(rows, mode, today, end) {
        rows.filter { inRange(it.day, today, mode, end) }
    }
    LaunchedEffect(filtered) {
        if (!initialized && rows.isNotEmpty()) {
            selected = filtered.firstOrNull()?.log?.id
            day = filtered.firstOrNull()?.day?.toEpochDay() ?: today.toEpochDay()
            initialized = true
        } else if (selected != null && filtered.none { it.log.id == selected }) {
            selected = filtered.firstOrNull { it.day.toEpochDay() == day }?.log?.id
        }
    }
    val chosenDay = LocalDate.ofEpochDay(day)
    val dayRows = filtered.filter { it.day == chosenDay }
    val entries = remember(filtered) {
        buildList<Any> {
            filtered.groupBy { it.day }.forEach { (d, group) -> add(d); addAll(group) }
        }
    }
    val scope = rememberCoroutineScope()
    var navigating by remember { mutableStateOf(false) }
    fun reveal(index: Int) {
        scope.launch {
            navigating = true
            try { listState.animateScrollToItem(index) } finally { navigating = false }
        }
    }
    LaunchedEffect(listState, entries) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.isScrollInProgress }
            .collect { (index, scrolling) ->
                if (scrolling && !navigating) {
                    val row = entries.getOrNull(index - 1) as? HistoryRow
                    if (row != null && row.day.toEpochDay() != day) {
                        day = row.day.toEpochDay()
                        selected = row.log.id
                    }
                }
            }
    }
    fun selectDay(d: LocalDate) {
        day = d.toEpochDay()
        selected = filtered.firstOrNull { it.day == d }?.log?.id
        val index = entries.indexOfFirst { it == d }
        if (index >= 0) reveal(index + 1)
    }
    fun chooseRange(r: SessionsRange) {
        range = r.name
        endDay = today.toEpochDay()
        day = today.toEpochDay()
        selected = rows.firstOrNull { inRange(it.day,today,r,today) }?.log?.id
        scope.launch { listState.scrollToItem(0) }
    }
    val ink = if (light) Color(0xFF28251F) else ivory
    val timber = style == SessionsStyle.TIMBER_SIGNPOST
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(),state=listState,
            contentPadding=PaddingValues(start=12.dp,end=16.dp,top=4.dp,bottom=96.dp)) {
            item(key="controls") {
            Column {
            BoxWithConstraints(Modifier.fillMaxWidth().height(48.dp).padding(horizontal=12.dp)) {
                Row(Modifier.align(Alignment.Center).padding(end=0.dp)
                    .widthIn(max=(maxWidth-96.dp).coerceAtLeast(160.dp)).height(32.dp)
                    .clip(RoundedCornerShape(20.dp)).background(if(light) Color(0xFFE9E3D8) else Color(0xFF242321))
                    .border(1.dp,if(light) Color(0xFFCEC3B0) else Color(0xFF393A3B),RoundedCornerShape(20.dp))
                    .padding(2.dp), verticalAlignment=Alignment.CenterVertically) {
                    SessionsRange.values().forEach { r ->
                        val active=mode==r
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                            .background(if(active) gold else Color.Transparent).clickable { chooseRange(r) },
                            contentAlignment=Alignment.Center) {
                            Label(if(r==SessionsRange.SEVEN_DAYS) "7D" else r.name, if(active) dark else if(light) ink else muted, 12)
                        }
                    }
                }
                Box(Modifier.align(Alignment.CenterEnd).size(48.dp)
                    .semantics { contentDescription = "Timber design"; stateDescription=if(timber) "Timber" else "Minimal" }
                    .clickable { onStyle(if(timber) "minimal" else "timber") }, contentAlignment=Alignment.Center) {
                    Canvas(Modifier.size(40.dp,24.dp)) {
                        val r=CornerRadius(size.height/2)
                        drawRoundRect(Brush.verticalGradient(if(timber) listOf(Color(0xFF956641),Color(0xFF51321E)) else listOf(Color(0xFF363637),Color(0xFF1A1A1B))),cornerRadius=r)
                        if(timber) for(i in 1..4) {
                            val y=size.height*i/5
                            drawLine(Color(0x44623418),Offset(3.dp.toPx(),y),Offset(size.width-3.dp.toPx(),y),.7.dp.toPx())
                        }
                        val x=if(timber) size.height/2 else size.width-size.height/2
                        drawCircle(Color(0xFF3B2719),size.height*.43f,Offset(x,size.height/2))
                        drawCircle(Brush.verticalGradient(listOf(Color(0xFFE3B782),Color(0xFFB17B48))),size.height*.36f,Offset(x,size.height/2))
                    }
                }
            }
            if(!timber && mode==SessionsRange.SEVEN_DAYS) {
                Row(Modifier.fillMaxWidth().height(38.dp).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(26.dp).clickable { val d=end.minusDays(7); endDay=d.toEpochDay(); selectDay(d) },contentAlignment=Alignment.Center) { Label("‹",gold,20) }
                    for(n in 6 downTo 0) {
                        val d=end.minusDays(n.toLong())
                        Column(Modifier.weight(1f).fillMaxHeight().background(if(d==chosenDay) Color(0xFF493922) else Color.Transparent)
                            .clickable { selectDay(d) },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                            Label(d.dayOfWeek.name.take(3),if(d==chosenDay) gold else if(light) ink else muted,9)
                            Label(d.dayOfMonth.toString(),if(d==chosenDay) gold else if(light) ink else ivory,12)
                        }
                    }
                    Box(Modifier.size(26.dp).clickable(enabled=end<today) { val d=end.plusDays(7).coerceAtMost(today); endDay=d.toEpochDay(); selectDay(d) },contentAlignment=Alignment.Center) { Label("›",gold,20) }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 4.dp)) {
            SessionRibbon(dayRows, selected, onDay = { d ->
                val min = when(mode) {
                    SessionsRange.TODAY -> today
                    SessionsRange.SEVEN_DAYS -> end.minusDays(6)
                    SessionsRange.YEAR -> today.withDayOfYear(1)
                    SessionsRange.ALL -> rows.lastOrNull()?.day ?: today
                }
                selectDay(d.coerceIn(min.coerceAtMost(today),today))
            }, onSelect = { id ->
                selected=id
                val index=entries.indexOfFirst { it is HistoryRow && it.log.id==id }
                if(index>=0) reveal(index + 1)
            }, day=chosenDay, light=light)
            }
            Label("‹  Scroll days  ·  Tap a card to view its timeline  ›", if (light) ink else muted, 10,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 5.dp))
            }
            }
                items(entries,key={ if(it is HistoryRow) "s:${it.log.id}" else "d:$it" }) { item ->
                    if(item is LocalDate) {
                        val group=filtered.filter { it.day==item }
                        val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
                        val countLabel = if (group.size == 1) "1 session" else "${group.size} sessions"
                        if(filtered.map { it.day }.distinct().size>1) Label("${item.format(fmt)} · $countLabel",
                            if(light) Color(0xFF625B51) else gold,12, modifier=Modifier.padding(top=8.dp, bottom=4.dp))
                    } else if(item is HistoryRow) SessionCard(item,style,selected==item.log.id,light,
                        onSelect={ selected=item.log.id; day=item.day.toEpochDay() },onEdit={ onEdit(item.log) })
                }
                if(entries.isEmpty()) item { Label("No sessions in this range",if(light) ink else muted,14,modifier=Modifier.padding(16.dp)) }
        }
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
            .clip(RoundedCornerShape(8.dp)).background(if (light) Color(0xFFFFFEFA) else Color(0xFF211C15))
            .border(1.5.dp, if (light) Color(0xFF925707) else gold, RoundedCornerShape(8.dp))
            .clickable { onAdd(day) }.padding(horizontal = 17.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center) {
            Label("+  Add session", if (light) Color(0xFF80500E) else gold, 15)
        }
        if(undo!=null) Box(
            modifier=Modifier.align(Alignment.BottomStart).padding(start=16.dp, bottom=16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(if(light) Color(0xFFFFFEFA) else Color(0xFF1D1F22))
                .border(1.dp, if(light) Color(0xFF925707) else gold, RoundedCornerShape(20.dp))
                .clickable(onClick=onUndo)
                .padding(horizontal=14.dp, vertical=10.dp)
        ) {
            Label("Session deleted · Undo", if(light) Color(0xFF80500E) else gold, 13)
        }
    }
}

