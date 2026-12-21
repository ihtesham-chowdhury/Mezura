package rocks.ndot.widgets.instruments.folio.sessions

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rocks.ndot.widgets.kit.Ink
import rocks.ndot.widgets.kit.NdotSheet
import rocks.ndot.widgets.instruments.folio.*
import java.time.*
import java.time.format.DateTimeFormatter

@Composable
fun SessionEditor(books: List<BookItem>, initial: ReadingSessionLog?, defaultDay: Long, onDeleted: (ReadingSessionLog) -> Unit = {}, initialBookId: String? = null, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val original = remember(initial?.id) { initial }
    val draftId = remember { java.util.UUID.randomUUID().toString() }
    var timeOnly by remember { mutableStateOf(original != null && original.durationSeconds <= 0) }
    var bookId by remember { mutableStateOf(original?.bookId ?: initialBookId) }
    var picking by remember { mutableStateOf(original == null && initialBookId == null) }
    var query by remember { mutableStateOf("") }
    val book = books.firstOrNull { it.id == bookId }
    var start by remember { mutableStateOf((original?.startPage ?: books.firstOrNull { it.id == initialBookId }?.currentPage ?: 0).toString()) }
    var end by remember { mutableStateOf((original?.endPage ?: books.firstOrNull { it.id == initialBookId }?.currentPage ?: 0).toString()) }
    val stamp = remember { original?.timestampMillis ?: LocalDate.ofEpochDay(defaultDay).atTime(LocalTime.now().withNano(0)).atZone(zone).toInstant().toEpochMilli() }
    val initialDate = remember { Instant.ofEpochMilli(stamp).atZone(zone).format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")) }
    var date by remember { mutableStateOf(initialDate) }
    var hours by remember { mutableStateOf(((original?.durationSeconds ?: 0) / 3600).toString()) }
    var minutes by remember { mutableStateOf((((original?.durationSeconds ?: 0) / 60) % 60).toString()) }
    var seconds by remember { mutableStateOf(((original?.durationSeconds ?: 0) % 60).toString()) }
    var note by remember { mutableStateOf(original?.note ?: "") }
    var error by remember { mutableStateOf("") }
    var confirmingDelete by remember { mutableStateOf(false) }
    var allowConflict by remember { mutableStateOf(false) }
    NdotSheet(onDismiss = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            BasicText(if (original == null) "Add reading session" else "Edit reading session", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 20.sp))
            if (picking) {
                EditorField("Search books", query) { query = it }
                books.filter { (it.title + " " + it.author).contains(query, true) }.forEach { b ->
                    EditorAction(b.title + " · " + b.author) {
                        bookId = b.id
                        start = b.currentPage.toString()
                        end = b.currentPage.toString()
                        picking = false
                    }
                }
                if (books.isEmpty()) BasicText("Add a book to your shelf first.", style = TextStyle(color = Ink.TEXT_MUTED_V4))
                if (book != null) EditorAction("Back to session") { picking = false }
            } else if (book != null) {
                BasicText(book.title, style = TextStyle(color = Ink.BRASS, fontSize = 16.sp))
                if (original == null) EditorAction("Change book") { picking = true }
                if (timeOnly) EditorAction("Edit all details") { timeOnly = false }
                else {
                    if (original != null) EditorAction("Edit time only") { timeOnly = true }
                    EditorField(if (book.trackMode == BookTrackMode.PERCENTAGE) "Start percent" else "Start page", start) { start = it }
                    EditorField(if (book.trackMode == BookTrackMode.PERCENTAGE) "End percent" else "End page", end) { end = it }
                }
                EditorField("Hours", hours) { hours = it }
                EditorField("Minutes (0–59)", minutes) { minutes = it }
                EditorField("Seconds (0–59)", seconds) { seconds = it }
                if (!timeOnly) {
                    EditorField("Local date and time (YYYY-MM-DDTHH:MM)", date) { date = it }
                    EditorField("Note", note) { note = it }
                }
                BasicText("This updates your reading log. Your current page will stay the same.", style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 12.sp))
                EditorAction(if (allowConflict) "Save my changes" else if (timeOnly) "Save time" else "Save session") {
                    val a = if (timeOnly) original?.startPage else start.toIntOrNull()
                    val b = if (timeOnly) original?.endPage else end.toIntOrNull()
                    val h = hours.toLongOrNull()
                    val m = minutes.toLongOrNull()
                    val s = seconds.toLongOrNull()
                    val time = if (timeOnly || date == initialDate) stamp else runCatching {
                        val local = LocalDateTime.parse(date)
                        val offsets = zone.rules.getValidOffsets(local)
                        require(offsets.size == 1) { "Choose an unambiguous local time." }
                        local.toInstant(offsets.single()).toEpochMilli()
                    }.getOrNull()
                    val limit = if (book.trackMode == BookTrackMode.PERCENTAGE) 100 else book.totalPages
                    if (a == null || b == null || (!timeOnly && (a < 0 || b < a || (limit > 0 && b > limit))) || h == null || h !in 0..100000 || m == null || m !in 0..59 || s == null || s !in 0..59 || time == null) {
                        error = "Check the positions, duration and date."
                    } else {
                        val duration = h * 3600 + m * 60 + s
                        val row = original ?: ReadingSessionLog(id = draftId, bookId = book.id, startPage = a, endPage = b, manuallyLogged = true, source = "Manual")
                        val latest = runCatching { BookStore.loadSessions(context).firstOrNull { it.id == row.id } }.getOrNull()
                        if (original == null && a == b && duration == 0L) { error = "Enter progress or a duration." }
                        else if (original != null && (latest == null || latest.updatedAtEpochMillis != original.updatedAtEpochMillis) && !allowConflict) {
                            error = "This session changed elsewhere. Review your changes before saving."
                            allowConflict = latest != null
                        } else {
                            runCatching { BookStore.saveHistorySession(context, row.copy(startPage = a, endPage = b, pagesRead = if (timeOnly) original!!.pagesRead else b-a,
                                durationMinutes = (duration / 60).toInt(), durationSeconds = duration, timestampMillis = time, note = note)) }
                                .onSuccess { onDismiss() }.onFailure { error = it.message ?: "Unable to save session." }
                        }
                    }
                }
                if (original != null) {
                    if (confirmingDelete) {
                        BasicText("${book.title} · ${readingDuration(original.durationSeconds)} · $initialDate", style = TextStyle(color = Ink.TEXT_WARM, fontSize = 14.sp))
                        EditorAction("Confirm delete") { runCatching { BookStore.deleteSession(context, original.id) }.onSuccess { onDeleted(original); onDismiss() }.onFailure { error = it.message ?: "Unable to delete session." } }
                        EditorAction("Keep session") { confirmingDelete = false }
                    } else EditorAction("Delete session") { confirmingDelete = true }
                }
            } else EditorAction("Choose book") { picking = true }
            if (error.isNotEmpty()) BasicText(error, style = TextStyle(color = Ink.BRASS, fontSize = 13.sp))
            EditorAction("Cancel", onDismiss)
        }
    }
}

@Composable private fun EditorField(label: String, value: String, update: (String) -> Unit) {
    BasicText(label, style = TextStyle(color = Ink.TEXT_MUTED_V4, fontSize = 12.sp))
    BasicTextField(value, update, Modifier.fillMaxWidth().background(Ink.SURFACE_2).padding(10.dp),
        textStyle = TextStyle(color = Ink.TEXT_WARM, fontSize = 15.sp), cursorBrush = SolidColor(Ink.BRASS))
}
@Composable private fun EditorAction(label: String, action: () -> Unit) {
    BasicText(label, Modifier.fillMaxWidth().clickable(onClick = action).padding(12.dp),
        style = TextStyle(color = Ink.BRASS, fontSize = 15.sp))
}
