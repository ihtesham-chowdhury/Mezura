package rocks.ndot.widgets.instruments.folio

import org.junit.Assert.*
import org.junit.Test
import rocks.ndot.widgets.instruments.folio.sessions.*
import androidx.compose.ui.unit.dp
import java.time.*

class SessionShelfGeometryTest {
    @Test fun galleryFitsThreeTallCoversAtPhoneAndTabletWidths() {
        for (width in listOf(320, 360, 412, 600)) {
            val m = galleryMetrics(width.dp)
            assertEquals(1.5f, m.height.value / m.width.value, .001f)
            assertEquals(width.toFloat(), m.left(2).value + m.width.value + m.inset.value, .01f)
            assertTrue(m.pitch > m.height)
        }
        assertEquals(87.25f, galleryMetrics(320.dp).width.value, .05f)
        assertEquals(galleryMetrics(540.dp).width.value, galleryMetrics(600.dp).width.value, .01f)
    }

    @Test fun contactRemainsOnLedge() {
        assertEquals(161f, shelfContactY(200f, 16f, 24f, false), .01f)
        assertEquals(164f, shelfContactY(200f, 16f, 24f, true), .01f)
    }

    @Test fun sessionsKeepDistinctIdsAndReverseChronologicalOrder() {
        val book = BookItem(id="b", title="Book", author="Author", totalPages=100)
        val date = LocalDate.of(2026,12,20)
        fun log(id:String, hour:Int, minute:Int, seconds:Long, start:Int, end:Int) =
            ReadingSessionLog(id=id,bookId="b",timestampMillis=date.atTime(hour,minute).toInstant(ZoneOffset.UTC).toEpochMilli(),
                startPage=start,endPage=end,durationSeconds=seconds)
        val logs = listOf(log("a",9,20,5400,21,43),log("b",13,15,2220,42,55),log("c",18,0,2700,78,93))
        val rows = historyRows(listOf(book), logs, ZoneOffset.UTC)
        assertEquals(listOf("c","b","a"), rows.map { it.log.id })
        assertEquals(listOf(3,2,1), rows.map { it.ordinal })
        assertEquals(10320L, rows.sumOf { it.log.durationSeconds })
        assertEquals(50, rows.sumOf { it.log.endPage-it.log.startPage })
        val (from, blocks) = planRibbon(rows)
        assertEquals(21600,from)
        assertEquals(2f/3f,blocks.first { it.id=="c" }.start,.0001f)
        assertEquals("2H 05M",badge(7500))
        assertEquals("Add time",badge(0))
    }
}
