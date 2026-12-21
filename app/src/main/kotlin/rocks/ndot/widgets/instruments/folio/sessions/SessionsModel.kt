package rocks.ndot.widgets.instruments.folio.sessions

import rocks.ndot.widgets.instruments.folio.*
import java.time.*
import java.util.Locale

enum class SessionsStyle(val key: String) { TIMBER_SIGNPOST("timber"), OBSIDIAN_MINIMAL("minimal") }
enum class SessionsRange { TODAY, SEVEN_DAYS, YEAR, ALL }
data class HistoryRow(val log: ReadingSessionLog, val book: BookItem, val day: LocalDate, val time: LocalTime, val ordinal: Int)

fun historyRows(books: List<BookItem>, logs: List<ReadingSessionLog>, zone: ZoneId): List<HistoryRow> {
    val byId = books.associateBy { it.id }
    return logs.filter { it.bookId in byId }.sortedWith(compareBy<ReadingSessionLog> { it.timestampMillis }.thenBy { it.id })
        .mapIndexed { i, log ->
            val t = Instant.ofEpochMilli(log.timestampMillis).atZone(zone)
            HistoryRow(log, byId.getValue(log.bookId), t.toLocalDate(), t.toLocalTime(), i + 1)
        }.asReversed()
}

fun inRange(day: LocalDate, today: LocalDate, range: SessionsRange, end: LocalDate): Boolean = when (range) {
    SessionsRange.TODAY -> day == today
    SessionsRange.SEVEN_DAYS -> !day.isBefore(end.minusDays(6)) && !day.isAfter(end)
    SessionsRange.YEAR -> day.year == today.year && !day.isAfter(today)
    SessionsRange.ALL -> true
}
fun badge(seconds: Long): String {
    if (seconds <= 0) return "Add time"
    if (seconds < 60) return "${seconds} S"
    val m = seconds / 60
    return if (m < 120) "${m} MIN" else String.format(Locale.ROOT, "%dH %02dM", m / 60, m % 60)
}
fun position(row: HistoryRow): String = if (row.book.trackMode == BookTrackMode.PERCENTAGE)
    "${row.log.startPage}% → ${row.log.endPage}%" else "pp. ${row.log.startPage}–${row.log.endPage}"

data class RibbonBlock(val id: String, val start: Float, val end: Float, val lane: Int)
fun planRibbon(rows: List<HistoryRow>): Pair<Int, List<RibbonBlock>> {
    val from = if (rows.any { it.time.hour < 6 }) 0 else 21600
    val span = (86400 - from).toFloat()
    val lanes = mutableListOf<Float>()
    val blocks = rows.sortedWith(compareBy<HistoryRow> { it.time }.thenBy { it.log.id }).map { row ->
        val start = ((row.time.toSecondOfDay() - from) / span).coerceIn(0f, 1f)
        val end = (start + row.log.durationSeconds.coerceAtLeast(0).coerceAtMost(86400L) / span).coerceAtMost(1f)
        var lane = lanes.indexOfFirst { it <= start - .045f }
        if (lane < 0) { lane = lanes.size; lanes.add(end) } else lanes[lane] = end
        RibbonBlock(row.log.id, start, end, lane)
    }
    return from to blocks
}
