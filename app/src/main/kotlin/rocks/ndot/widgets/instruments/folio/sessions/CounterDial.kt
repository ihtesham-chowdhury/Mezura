package rocks.ndot.widgets.instruments.folio.sessions

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import kotlin.math.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CounterDial(active: Boolean,onClick: () -> Unit,onLongClick: () -> Unit) {
    Canvas(Modifier.size(38.dp).semantics { contentDescription="Counter"; selected=active }
        .combinedClickable(onClick=onClick,onLongClick=onLongClick)) {
        val c=Offset(size.width/2,size.height/2)
        val gold=Color(0xFFE8B25C)
        val ink=if(active) gold else Color(0xFFCDC6B9)
        val r=size.minDimension*.46f
        drawCircle(Color(0xFF17191B),r,c)
        drawCircle(ink,r,c,style=Stroke(1.dp.toPx()))
        drawCircle(ink,r*.78f,c,style=Stroke(.6.dp.toPx()))
        for(i in 0 until 12) {
            val a=i*Math.PI/6
            val v=Offset(cos(a).toFloat(),sin(a).toFloat())
            drawLine(ink,c+v*(r*.59f),c+v*(r*.72f),.8.dp.toPx())
        }
        for(i in 0..2) {
            val x=c.x+(-.28f+i*.22f)*r
            drawLine(ink,Offset(x,c.y-r*.24f),Offset(x,c.y+r*.24f),1.2.dp.toPx())
        }
    }
}

