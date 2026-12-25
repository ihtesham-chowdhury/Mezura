package rocks.ndot.widgets.instruments.folio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import rocks.ndot.widgets.kit.Ink

@Composable
fun FigureControls(
    f1: BookcaseFigurineType, f2: BookcaseFigurineType,
    l1: FigurineLayerMode, l2: FigurineLayerMode,
    s1: FigurineHorizontalSlot, s2: FigurineHorizontalSlot,
    ledge: BookcaseLedgeStyle, gallery: Boolean, shadows: Boolean,
    onFigure: (Int, BookcaseFigurineType) -> Unit,
    onLayer: (Int, FigurineLayerMode) -> Unit,
    onSlot: (Int, FigurineHorizontalSlot) -> Unit
) {
    val context = LocalContext.current
    var editing by rememberSaveable { mutableIntStateOf(0) }
    val fig = if(editing == 0) f1 else f2
    val layer = if(editing == 0) l1 else l2
    val slot = if(editing == 0) s1 else s2
    val choices = listOf(BookcaseFigurineType.NONE to "None", BookcaseFigurineType.CALICO_CAT to "White Cat",
        BookcaseFigurineType.PILLAR_CANDLE to "Candle", BookcaseFigurineType.BRASS_HOURGLASS to "Hourglass",
        BookcaseFigurineType.POCKET_WATCH to "Clock", BookcaseFigurineType.BANKERS_LAMP to "Lamp",
        BookcaseFigurineType.OWL_BOOKENDS to "Tawny Owl",
        BookcaseFigurineType.CARAMEL_OWLET to "Caramel Owl",
        BookcaseFigurineType.GINGER_CAT to "Ginger Cat", BookcaseFigurineType.POTTED_POTHOS to "Plant")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if(gallery) {
            BasicText("Figures appear in the other shelf layouts.", style = TextStyle(color=Ink.TEXT_MUTED_V4,fontSize=13.sp))
        } else {
            for(i in 0..1) {
                val f = if(i==0) f1 else f2
                val s = if(i==0) s1 else s2
                val l = if(i==0) l1 else l2
                val selected = editing == i
                Box(Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(6.dp))
                    .border(if(selected) 2.dp else 1.dp, if(selected) Ink.BRASS else Ink.HAIRLINE_V4, RoundedCornerShape(6.dp))
                    .clickable { editing=i }) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Color(0xFF39291E))
                        val ledgeH = size.height * 24f / 200f
                        val shadow = size.height * 16f / 200f
                        val base = size.height - shadow - ledgeH
                        val scale = size.height / 200f
                        val spec = figureSpec(f)
                        val reserve = if(f == BookcaseFigurineType.NONE) 0f else spec.footprint.value * scale
                        val center = when(s) {
                            FigurineHorizontalSlot.LEFT_END -> 8.dp.toPx() + reserve/2
                            FigurineHorizontalSlot.RIGHT_END -> size.width - 8.dp.toPx() - reserve/2
                            FigurineHorizontalSlot.MIDDLE -> size.width/2
                        }
                        val left = 8.dp.toPx()
                        val right = size.width - left
                        val bw = (right-left)/12
                        for(n in 0..11) {
                            val x = left + n*bw
                            if(reserve > 0 && x+bw > center-reserve/2 && x < center+reserve/2) continue
                            val h = base * (.70f + (n%3)*.07f)
                            drawRoundRect(Color(listOf(0xFF896038,0xFF617B6C,0xFF985D43,0xFF746047)[n%4]),
                                Offset(x,base-h),Size((bw-2.dp.toPx()).coerceAtLeast(1f),h),CornerRadius(1.dp.toPx()))
                        }
                        BookcaseThemeEngine.drawWoodenLedge(this, ledge, base, ledgeH, size.width, shadows)
                        if(f != BookcaseFigurineType.NONE) {
                            val w=spec.width*scale; val h=spec.height*scale
                            val y=shelfContactY(size.height,shadow,ledgeH,l==FigurineLayerMode.IN_FRONT_OF_BOOKS)
                            BookcaseFigurinesRenderer.drawFigurine(this,f,center-w/2,y-h,w,h,shadows,context=context)
                        }
                    }
                }
                BasicText("Shelf ${i+1} · ${choices.firstOrNull { it.first == f }?.second ?: "Figure"} · ${when(s) {
                    FigurineHorizontalSlot.LEFT_END -> "Left"; FigurineHorizontalSlot.MIDDLE -> "Middle"; FigurineHorizontalSlot.RIGHT_END -> "Right"
                }}", Modifier.padding(start=4.dp), style=TextStyle(color=if(selected) Ink.BRASS else Ink.TEXT_MUTED_V4,fontSize=12.sp))
            }
            choices.chunked(2).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    group.forEach { (type,label) ->
                        val selected = fig == type
                        Box(Modifier.weight(1f).heightIn(min=48.dp).clip(RoundedCornerShape(6.dp))
                            .background(Ink.SURFACE_2).border(1.dp,if(selected) Ink.BRASS else Ink.HAIRLINE_V4,RoundedCornerShape(6.dp))
                            .clickable { onFigure(editing,type) },contentAlignment=Alignment.Center) {
                            BasicText(label,Modifier.padding(6.dp),style=TextStyle(textAlign=androidx.compose.ui.text.style.TextAlign.Center,color=if(selected) Ink.BRASS else Ink.TEXT_WARM,fontSize=11.sp))
                        }
                    }
                }
            }
            BasicText("Position",style=TextStyle(color=Ink.TEXT_MUTED_V4,fontSize=12.sp))
            Row(Modifier.fillMaxWidth()) {
                listOf(FigurineHorizontalSlot.LEFT_END to "Left", FigurineHorizontalSlot.MIDDLE to "Middle", FigurineHorizontalSlot.RIGHT_END to "Right").forEach { (v,label) ->
                    Box(Modifier.weight(1f).clickable(enabled=fig!=BookcaseFigurineType.NONE) { onSlot(editing,v) }.padding(10.dp),contentAlignment=Alignment.Center) {
                        BasicText(label,style=TextStyle(color=if(slot==v) Ink.BRASS else Ink.TEXT_MUTED_V4,fontSize=13.sp))
                    }
                }
            }
            BasicText("Depth",style=TextStyle(color=Ink.TEXT_MUTED_V4,fontSize=12.sp))
            Row(Modifier.fillMaxWidth()) {
                listOf(FigurineLayerMode.BETWEEN_BOOKS to "Between", FigurineLayerMode.IN_FRONT_OF_BOOKS to "In front").forEach { (v,label) ->
                    Box(Modifier.weight(1f).clickable(enabled=fig!=BookcaseFigurineType.NONE) { onLayer(editing,v) }.padding(10.dp),contentAlignment=Alignment.Center) {
                        BasicText(label,style=TextStyle(color=if(layer==v) Ink.BRASS else Ink.TEXT_MUTED_V4,fontSize=13.sp))
                    }
                }
            }
            if(layer == FigurineLayerMode.IN_FRONT_OF_BOOKS && fig != BookcaseFigurineType.NONE)
                BasicText("Front placement reserves space on the ledge to keep book titles visible.",style=TextStyle(color=Ink.TEXT_MUTED_V4,fontSize=12.sp))
        }
    }
}

@Composable
fun GalleryShelfPreview(wall: BookcaseWallStyle, ledge: BookcaseLedgeStyle, shadows: Boolean) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(176.dp).clip(RoundedCornerShape(14.dp))
        .border(1.dp, Ink.HAIRLINE_V4, RoundedCornerShape(14.dp))) {
        val fullWidth = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            BookcaseThemeEngine.drawShelfWall(this, wall, size, true)
            val m = galleryMetrics(fullWidth)
            val w = fullWidth.toPx()
            val h = m.pitch.toPx()
            val factor = minOf(size.width / w, size.height / h)
            val dx = (size.width - w * factor) / 2
            val dy = (size.height - h * factor) / 2
            withTransform({ translate(dx, dy); scale(factor, factor, Offset.Zero) }) {
                val top = m.head.toPx()
                val bottom = top + m.height.toPx()
                val colors = listOf(Color(0xFF284855),Color(0xFF863C2B),Color(0xFF385C44))
                for (i in 0..2) {
                    val x = m.left(i).toPx()
                    val cw = m.width.toPx()
                    val ch = m.height.toPx()
                    drawRoundRect(Color(0x50000000),Offset(x+2.dp.toPx(),top+3.dp.toPx()),Size(cw,ch),CornerRadius(2.dp.toPx()))
                    drawRoundRect(Brush.verticalGradient(listOf(colors[i].copy(alpha=1f),colors[i].copy(alpha=.8f)),
                        startY=top,endY=bottom),Offset(x,top),Size(cw,ch),CornerRadius(2.dp.toPx()))
                    drawRect(Color(0x66F6DFAC),Offset(x+cw*.08f,top+ch*.19f),Size(cw*.76f,1.dp.toPx()))
                    drawRect(Color(0x44000000),Offset(x+cw*.035f,top),Size(cw*.025f,ch))
                }
                BookcaseThemeEngine.drawWoodenLedge(this,ledge,bottom,m.ledge.toPx(),w,shadows,true)
            }
        }
    }
}