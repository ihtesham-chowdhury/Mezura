package rocks.ndot.widgets.instruments.folio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import rocks.ndot.widgets.instruments.folio.sync.DriveSyncCoordinator
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import rocks.ndot.widgets.kit.Ink
import rocks.ndot.widgets.kit.NdotSheet
import java.text.DateFormat
import java.util.Date

fun readingDay(millis: Long): Long = java.time.Instant.ofEpochMilli(millis)
    .atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()

fun readingDuration(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    return when {
        s == 0L -> "Time missing"
        s < 60 -> "$s s"
        s < 3600 -> "${s / 60}m ${s % 60}s"
        else -> "${s / 3600}h ${s % 3600 / 60}m ${s % 60}s"
    }
}

@Composable
fun ReadingSessionsSheet(
    books: List<BookItem>, sessions: List<ReadingSessionLog>,
    bookId: String? = null, day: Long? = null, onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<ReadingSessionLog?>(null) }
    var deleting by remember { mutableStateOf<ReadingSessionLog?>(null) }
    var selectedBook by remember(bookId) { mutableStateOf(bookId) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var timeFilter by remember { mutableStateOf("All") }
    var dateFilter by remember { mutableStateOf("All dates") }
    var sourceFilter by remember { mutableStateOf("All sources") }
    var undo by remember { mutableStateOf<ReadingSessionLog?>(null) }
    var message by remember { mutableStateOf("") }
    val liveIds = books.map { it.id }.toSet()
    val rows = sessions.filter {
        val date = java.time.LocalDate.ofEpochDay(readingDay(it.timestampMillis))
        val today = java.time.LocalDate.now()
        val inDate = when (dateFilter) {
            "Today" -> date == today
            "7 days" -> !date.isBefore(today.minusDays(6)) && !date.isAfter(today)
            "30 days" -> !date.isBefore(today.minusDays(29)) && !date.isAfter(today)
            "Year" -> date.year == today.year
            else -> true
        }
        inDate && (sourceFilter == "All sources" || it.source == sourceFilter) && it.bookId in liveIds && (selectedBook == null || it.bookId == selectedBook) &&
        (day == null || readingDay(it.timestampMillis) == day) &&
        (timeFilter != "Missing" || it.durationSeconds <= 0) &&
        (timeFilter != "Timed" || it.durationSeconds > 0) &&
        (filter == "All" || (books.firstOrNull { b -> b.id == it.bookId }?.isCompletedBook == (filter == "Done"))) &&
        (query.isBlank() || (books.firstOrNull { b -> b.id == it.bookId }?.title.orEmpty() + " " + books.firstOrNull { b -> b.id == it.bookId }?.author.orEmpty() + " " + it.note).contains(query, true))
    }.sortedWith(compareByDescending<ReadingSessionLog> { it.timestampMillis }.thenBy { it.id })
    NdotSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            BasicText("Reading sessions", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 20.sp))
            if (editing != null) {
                val item = editing!!
                var start by remember(item.id) { mutableStateOf(item.startPage.toString()) }
                var end by remember(item.id) { mutableStateOf(item.endPage.toString()) }
                var mins by remember(item.id) { mutableStateOf((item.durationSeconds / 60).toString()) }
                var secs by remember(item.id) { mutableStateOf((item.durationSeconds % 60).toString()) }
                var date by remember(item.id) { mutableStateOf(java.time.Instant.ofEpochMilli(item.timestampMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime().toString().substring(0,16)) }
                var note by remember(item.id) { mutableStateOf(item.note) }
                BasicText(books.firstOrNull { it.id == item.bookId }?.title ?: "Book", style = TextStyle(color = Ink.BRASS))
                SessionField("Start position", start) { start = it }
                SessionField("End position", end) { end = it }
                SessionField("Minutes", mins) { mins = it }
                SessionField("Seconds", secs) { secs = it }
                SessionField("Local date and time (YYYY-MM-DDTHH:MM)", date) { date = it }
                SessionField("Note", note) { note = it }
                SessionAction("Save session") {
                    val a = start.toIntOrNull()
                    val b = end.toIntOrNull()
                    val book = books.firstOrNull { it.id == item.bookId }
                    val stamp = runCatching { java.time.LocalDateTime.parse(date).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
                    val m = mins.toLongOrNull()
                    val sec = secs.toLongOrNull()
                    val limit = if (book?.trackMode == BookTrackMode.PERCENTAGE) 100 else book?.totalPages ?: 0
                    if (a == null || b == null || a < 0 || b < a || (limit > 0 && b > limit) || m == null || m !in 0..100000 || sec == null || sec !in 0..59 || stamp == null) {
                        message = "Check positions, duration and date."
                    } else {
                        val duration = m * 60 + sec
                        BookStore.saveHistorySession(context, item.copy(startPage = a, endPage = b, pagesRead = b-a,
                            timestampMillis = stamp, durationMinutes = (duration / 60).toInt(), durationSeconds = duration, note = note))
                        editing = null
                        message = "Session saved"
                    }
                }
                SessionAction("Cancel") { editing = null; message = "" }
            } else if (deleting != null) {
                BasicText("Delete this reading session?", style = TextStyle(color = Ink.TEXT_WARM))
                SessionAction("Delete session") { val row = deleting!!; BookStore.deleteSession(context, row.id); undo = row; deleting = null; message = "Session deleted" }
                SessionAction("Cancel") { deleting = null }
            } else {
                if (bookId == null) {
                    SessionField("Search books or notes", query) { query = it }
                    Row { listOf("All", "Reading", "Done").forEach { SessionAction(if (filter == it) "✓ $it" else it) { filter = it } } }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) { listOf("All dates", "Today", "7 days", "30 days", "Year").forEach { SessionAction(if (dateFilter == it) "✓ $it" else it) { dateFilter = it } } }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) { listOf("All sources", "Focus", "Counter", "Manual", "Legacy").forEach { SessionAction(if (sourceFilter == it) "✓ $it" else it) { sourceFilter = it } } }
                    Row { listOf("All", "Timed", "Missing").forEach { SessionAction(if (timeFilter == it) "✓ $it" else it) { timeFilter = it } } }
                    SessionAction("Choose book / add session") { message = "Select a book below" }
                    if (message == "Select a book below") books.forEach { b -> SessionAction(b.title) { selectedBook = b.id; message = ""; editing = ReadingSessionLog(bookId = b.id, startPage = b.currentPage, endPage = b.currentPage) } }
                    if (selectedBook != null) SessionAction("All books") { selectedBook = null }
                } else SessionAction("Add session") {
                    val b = books.firstOrNull { it.id == bookId }
                    if (b != null) editing = ReadingSessionLog(bookId = b.id, startPage = b.currentPage, endPage = b.currentPage)
                }
                BasicText("${rows.size} sessions · ${readingDuration(rows.sumOf { it.durationSeconds })}", style = TextStyle(color = Ink.BRASS, fontSize = 13.sp))
                rows.groupBy { readingDay(it.timestampMillis) }.forEach { (_, group) ->
                    BasicText(DateFormat.getDateInstance().format(Date(group.first().timestampMillis)), style = TextStyle(color = Ink.BRASS, fontSize = 14.sp))
                    group.forEach { row ->
                        BasicText("${books.firstOrNull { it.id == row.bookId }?.title ?: "Book"}\n${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(row.timestampMillis))} · ${row.startPage} → ${row.endPage} · +${row.pagesRead} · ${readingDuration(row.durationSeconds)}",
                            style = TextStyle(color = Ink.TEXT_WARM, fontSize = 14.sp))
                        Row { SessionAction("Edit / add time") { editing = row; message = "" }; SessionAction("Delete") { deleting = row } }
                    }
                }
                if (rows.isEmpty()) BasicText("No sessions found", style = TextStyle(color = Ink.TEXT_MUTED_V4))
            }
            if (undo != null) SessionAction("Undo deletion") { BookStore.saveHistorySession(context, undo!!); undo = null; message = "Session restored" }
            if (message.isNotEmpty()) BasicText(message, style = TextStyle(color = Ink.BRASS))
            SessionAction("Close") { onDismiss() }
        }
    }
}

@Composable internal fun SessionAction(label: String, action: () -> Unit) {
    BasicText(label, Modifier.clickable(onClick = action).padding(10.dp), style = TextStyle(color = Ink.BRASS, fontSize = 13.sp))
}
@Composable private fun SessionField(label: String, value: String, change: (String) -> Unit) {
    BasicText(label, style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 12.sp))
    BasicTextField(value, change, Modifier.fillMaxWidth().background(Ink.SURFACE_2).padding(10.dp),
        textStyle = TextStyle(color = Ink.TEXT_WARM, fontSize = 15.sp))
}

@Composable
fun ReadingDriveSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(DriveSyncCoordinator.lastStatus(context) ?: "") }
    var busy by remember { mutableStateOf(false) }
    var connected by remember { mutableStateOf(DriveSyncCoordinator.connected(context)) }
    var automatic by remember { mutableStateOf(DriveSyncCoordinator.periodicEnabled(context)) }
    fun sync() {
        if (busy) return
        busy = true
        scope.launch {
            try { status = DriveSyncCoordinator.syncDocument(context) }
            catch (e: Exception) { status = e.message ?: "Sync failed" }
            finally { busy = false }
        }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { DriveSyncCoordinator.connectDocument(context, uri) }
                .onSuccess { connected = true; sync() }
                .onFailure { status = it.message ?: "Cannot access file" }
        }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching { DriveSyncCoordinator.connectDocument(context, uri) }
                .onSuccess { connected = true; sync() }
                .onFailure { status = it.message ?: "Cannot access file" }
        }
    }
    NdotSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            BasicText("Google Drive sync", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 20.sp))
            BasicText("Choose the same JSON document in Google Drive in both apps.", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 14.sp))
            if (status.isNotBlank()) BasicText(status, style = TextStyle(color = Ink.BRASS, fontSize = 13.sp))
            if (connected) {
                SessionAction("Sync now") { if (!busy) sync() }
                SessionAction("Automatic sync · " + if (automatic) "On" else "Off") {
                    automatic = !automatic
                    DriveSyncCoordinator.setPeriodicEnabled(context, automatic)
                }
                SessionAction("Disconnect") {
                    if (!busy) { DriveSyncCoordinator.disconnect(context); connected = false; automatic = false; status = "Disconnected" }
                }
            }
            SessionAction("Open existing sync file") { if (!busy) open.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }
            SessionAction("Create sync file") { if (!busy && !connected) create.launch("PageTrace_Mezura_Sync.json") }
            SessionAction("Close") { if (!busy) onDismiss() }
        }
    }
}
