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
private val ruby = Color(0xFFD63B40)

@Composable
private fun TimberBoard(modifier: Modifier, seed: Int, badge: Boolean = false) {
    Canvas(modifier) {
        val w=size.width; val h=size.height; val d=1.dp.toPx()
        if(w<=0 || h<=0) return@Canvas
        fun outline(): Path = Path().apply {
            moveTo(5*d,0f)
            for(i in 1..12) { val x=5*d+(w-10*d)*i/12; lineTo(x, (sin(i*1.7+seed)*.65+.7).toFloat()*d) }
            lineTo(w,5*d); lineTo(w,h-5*d); lineTo(w-5*d,h)
            for(i in 11 downTo 0) { val x=5*d+(w-10*d)*i/12; lineTo(x,h-(sin(i*1.3+seed)*.6+.7).toFloat()*d) }
            lineTo(0f,h-5*d); lineTo(0f,5*d); close()
        }
        val board=outline()
        drawPath(board,Color(0x990D0906),style=Stroke(2*d))
        clipPath(board) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF966644),Color(0xFF795033),Color(0xFF603B25))))
            if(!badge) {
                for(frac in listOf(.32f,.69f)) {
                    val y=h*frac
                    val seam=Path().apply { moveTo(0f,y); cubicTo(w*.25f,y+2*d,w*.67f,y-2*d,w,y+d) }
                    drawPath(seam,Color(0x66402314),style=Stroke(1.2f*d))
                }
            }
            val kx=w*(.64f+(Math.floorMod(seed,7)/35f)); val ky=h*.52f
            var y=2*d; var n=0
            while(y<h) {
                val yy=y
                val path=Path().apply {
                    for(i in 0..40) {
                        val x=w*i/40
                        val u=(x-kx)/(20*d); val v=(yy-ky)/(7*d)
                        val bend=sign(v)*5*d*exp((-u*u-v*v*.4f).toDouble()).toFloat()
                        val py=yy+sin(x/(37*d)+n*.71+seed).toFloat()*.9f*d+bend
                        if(i==0) moveTo(x,py) else lineTo(x,py)
                    }
                }
                drawPath(path,if(n%4==0) Color(0x44D5A16C) else Color(0x44341B10),style=Stroke((if(n%3==0) .9f else .55f)*d))
                y+=(2.5f+Math.floorMod(seed+n*13,5)*.45f)*d; n++
            }
            if(!badge) {
                for(j in 1..3) drawOval(Color(0x55391E12),Offset(kx-j*4*d,ky-j*1.1f*d),Size(j*8*d,j*2.2f*d),style=Stroke(.8f*d))
            }
            drawLine(Color(0x77D7A979),Offset(5*d,d),Offset(w-5*d,d),d)
            drawLine(Color(0xAA382114),Offset(0f,h-d),Offset(w,h-d),2*d)
            if(!badge) {
                for(right in listOf(false,true)) for(bottom in listOf(false,true)) {
                    fun pt(x:Float,y:Float)=Offset(if(right) w-x*d else x*d,if(bottom) h-y*d else y*d)
                    val p=Path().apply {
                        val a=pt(0f,4f); moveTo(a.x,a.y)
                        for((x,y) in listOf(4f to 0f,17f to 0f,15f to 4f,8f to 9f,4f to 17f,0f to 17f)) { val b=pt(x,y); lineTo(b.x,b.y) }; close()
                    }
                    drawPath(p,Color(0xFF554B41))
                    drawPath(p,Color(0xFF9C8C77),style=Stroke(.8f*d))
                    val c=pt(5f,5f)
                    drawCircle(Color(0xFF302A24),2.6f*d,c)
                    drawCircle(Color(0xFF998A76),1.9f*d,c)
                    drawCircle(Color(0xFFDBBE98),.65f*d,c-Offset(.6f*d,.6f*d))
                }
            }
        }
    }
}

@Composable
fun SessionCard(row: HistoryRow, style: SessionsStyle, active: Boolean, light: Boolean, onSelect: () -> Unit, onEdit: () -> Unit) {
    val timber=style==SessionsStyle.TIMBER_SIGNPOST
    val ink=if(light && !timber) Color(0xFF28251F) else Color(0xFFFFF0D6)
    val muted=if(light && !timber) Color(0xFF625B53) else Color(0xFFD2BDA4)
    val rail=if(active) Color(0xFFD63B40) else brass
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.width(42.dp).fillMaxHeight()) {

            BasicText(row.time.toString().take(5),Modifier.align(Alignment.CenterStart).offset(y=15.dp),
                style=TextStyle(color=if(light && !timber) Color.DarkGray else if(active) rail else Color(0xFFBFB6A8),fontSize=10.sp))
            Canvas(Modifier.fillMaxSize()) {
                val x=size.width-9.dp.toPx(); val y=size.height/2
                if(timber) {
                    var p=0f
                    while(p<size.height) { drawLine(Color(0xFF776349),Offset(x,p),Offset(x,min(p+3.dp.toPx(),size.height)),1.dp.toPx()); p+=7.dp.toPx() }
                } else drawLine(Color(0xFF776349),Offset(x,0f),Offset(x,size.height),1.dp.toPx())
                drawLine(rail,Offset(x,y),Offset(size.width,y),1.dp.toPx())
                drawCircle(if(light && !timber) Color(0xFFF7F4ED) else Color(0xFF111314),8.dp.toPx(),Offset(x,y))
                drawCircle(rail,7.dp.toPx(),Offset(x,y),style=Stroke(1.5.dp.toPx()))
                drawCircle(rail,4.dp.toPx(),Offset(x,y))
            }
        }
        Box(Modifier.weight(1f).padding(vertical=7.dp)) {
            if(timber) {
                Canvas(Modifier.matchParentSize()) {
                    val w=size.width; val h=size.height
                    for(x in listOf(w*.13f,w*.87f)) {
                        drawRect(Brush.horizontalGradient(listOf(Color(0xFF49301E),Color(0xFF805638),Color(0xFF49301E)),x-8.dp.toPx(),x+8.dp.toPx()),
                            Offset(x-8.dp.toPx(),-8.dp.toPx()),Size(16.dp.toPx(),h+16.dp.toPx()))
                    }
                }
            }
            val shape=RoundedCornerShape(if(timber) 5.dp else 10.dp)
            Box(Modifier.fillMaxWidth().clip(shape).clickable(onClick=onSelect).semantics { selected=active }) {
                if(timber) TimberBoard(Modifier.matchParentSize(),row.log.id.hashCode())
                else Box(Modifier.matchParentSize().background(if(light) Color(0xFFFFFDF8) else Color(0xFF18191B),shape)
                    .border(1.dp,if(light) Color(0xFFCEC3B0) else Color(0xFF50483B),shape))
                Row(Modifier.fillMaxWidth().heightIn(min=100.dp).padding(horizontal=12.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically) {
                    CoverImage(row.book,Modifier.size(42.dp,63.dp),cornerRadius=3.dp,showProgressBar=false)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        BasicText(String.format(java.util.Locale.ROOT,"No. %05d",row.ordinal),style=TextStyle(color=muted,fontSize=10.sp))
                        BasicText(row.book.title,maxLines=2,overflow=TextOverflow.Ellipsis,
                            style=TextStyle(color=ink,fontSize=17.sp,fontFamily=FontFamily.Serif,fontWeight=FontWeight.Bold))
                        val delta=row.log.endPage-row.log.startPage
                        val pos=position(row)+if(row.book.trackMode!=BookTrackMode.PERCENTAGE && delta>=0) " ($delta pgs)" else ""
                        BasicText(pos,style=TextStyle(color=muted,fontSize=12.sp))
                        if(timber) Row(verticalAlignment=Alignment.CenterVertically) {
                            DurationEdit(row,light=false,timber=true,onEdit=onEdit)
                        }
                    }
                    if(!timber) DurationEdit(row,light,false,onEdit)
                }
            }
        }
    }
}

@Composable
private fun DurationEdit(row: HistoryRow, light: Boolean, timber: Boolean, onEdit: () -> Unit) {
    val c=if(light) Color(0xFF805013) else brass
    Row(Modifier.clickable(onClick=onEdit).semantics { contentDescription="Edit session, "+badge(row.log.durationSeconds) }.heightIn(min=40.dp),
        verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.clip(RoundedCornerShape(4.dp))) {
            if(timber) TimberBoard(Modifier.matchParentSize(),7,true)
            BasicText(badge(row.log.durationSeconds),Modifier.border(1.dp,c.copy(alpha=.6f),RoundedCornerShape(4.dp)).padding(5.dp),
                style=TextStyle(color=c,fontSize=11.sp,fontWeight=FontWeight.Bold))
        }
        Canvas(Modifier.size(30.dp).padding(7.dp)) {
            val w=size.width; val h=size.height
            val p=Path().apply { moveTo(0f,h); lineTo(w*.12f,h*.66f); lineTo(w*.74f,0f); lineTo(w,h*.25f); lineTo(w*.34f,h*.9f); close() }
            drawPath(p,c)
            drawLine(Color(0xFF65472A),Offset(w*.65f,h*.12f),Offset(w*.88f,h*.36f),1.dp.toPx())
        }
    }
}



