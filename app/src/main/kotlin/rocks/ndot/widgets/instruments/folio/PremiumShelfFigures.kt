package rocks.ndot.widgets.instruments.folio

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.*

/** Small, reusable illustrations. All coordinates are in the object’s own art space.
 * Contact shadows are drawn at the destination, so they remain on the shelf plane. */
object PremiumShelfFigures {
    private data class Art(val w: Int, val h: Int, val image: ImageBitmap)
    private val cache = mutableMapOf<BookcaseFigurineType, Art>()
    private fun path(block: Path.() -> Unit) = Path().apply(block)
    private fun c(rgb: Long) = Color(rgb)
    private fun DrawScope.fill(p: Path, colors: List<Color>, top: Float, bottom: Float) =
        drawPath(p, Brush.verticalGradient(colors, startY=top, endY=bottom))
    private fun DrawScope.line(p: Path, color: Color, width: Float) = drawPath(p,color,style=Stroke(width, cap=StrokeCap.Round, join=StrokeJoin.Round))
    private fun DrawScope.oval(x: Float,y: Float,w: Float,h: Float,color: Color) =
        drawOval(color,Offset(x,y),Size(w,h))

    fun draw(scope: DrawScope, type: BookcaseFigurineType, x: Float, y: Float, w: Float, h: Float, shadow: Boolean): Boolean {
        val kind = when(type) {
            BookcaseFigurineType.CALICO_CAT, BookcaseFigurineType.SITTING_CAT -> BookcaseFigurineType.CALICO_CAT
            BookcaseFigurineType.OWL_BOOKENDS -> type
            BookcaseFigurineType.BANKERS_LAMP -> type
            else -> return false
        }
        val art = synchronized(cache) {
            cache.getOrPut(kind) {
                val (aw,ah) = when(kind) {
                    BookcaseFigurineType.CALICO_CAT -> 100 to 160
                    BookcaseFigurineType.OWL_BOOKENDS -> 100 to 144
                    else -> 120 to 146
                }
                val image = ImageBitmap(aw*3,ah*3)
                CanvasDrawScope().draw(Density(1f),LayoutDirection.Ltr,Canvas(image),Size(aw*3f,ah*3f)) {
                    withTransform({ scale(3f,3f,Offset.Zero) }) {
                        when(kind) {
                            BookcaseFigurineType.CALICO_CAT -> cat()
                            BookcaseFigurineType.OWL_BOOKENDS -> owl()
                            else -> lamp()
                        }
                    }
                }
                Art(aw,ah,image)
            }
        }
        with(scope) {
            if(shadow) {
                drawOval(Brush.radialGradient(listOf(c(0x800B0805),c(0x280B0805),Color.Transparent),
                    center=Offset(x+w*.52f,y+h*.985f),radius=w*.5f),
                    Offset(x+w*.04f,y+h*.96f),Size(w*.94f,h*.06f))
            }
            drawImage(art.image,dstOffset=androidx.compose.ui.unit.IntOffset(x.roundToInt(),y.roundToInt()),
                dstSize=androidx.compose.ui.unit.IntSize(w.roundToInt().coerceAtLeast(1),h.roundToInt().coerceAtLeast(1)),
                filterQuality=FilterQuality.High)
        }
        return true
    }

    private fun DrawScope.cat() {
        val tail = path {
            moveTo(67f,132f); cubicTo(86f,143f,99f,137f,95f,126f)
            cubicTo(92f,119f,86f,124f,87f,130f); cubicTo(89f,134f,91f,128f,90f,127f)
        }
        drawPath(tail,c(0xFF34251D),style=Stroke(6f,cap=StrokeCap.Round))
        line(tail,c(0xFF765236),1.5f)
        val body=path {
            moveTo(24f,144f); cubicTo(13f,126f,18f,93f,32f,72f)
            cubicTo(38f,60f,62f,59f,70f,76f); cubicTo(84f,98f,84f,126f,75f,145f)
            cubicTo(61f,154f,39f,155f,24f,144f); close()
        }
        fill(body,listOf(c(0xFFFFF4DF),c(0xFFE8D8BF),c(0xFF9A8069)),65f,154f)
        clipPath(body) {
            val ginger=path { moveTo(23f,74f); cubicTo(49f,76f,48f,98f,42f,113f)
                cubicTo(34f,125f,29f,135f,21f,143f); lineTo(8f,113f); close() }
            fill(ginger,listOf(c(0xFFF5AC59),c(0xFFC96D30),c(0xFF86411E)),73f,144f)
            val dark=path { moveTo(61f,64f); cubicTo(91f,77f,89f,104f,79f,130f)
                cubicTo(68f,120f,65f,102f,56f,92f); close() }
            fill(dark,listOf(c(0xFF624632),c(0xFF2B211B),c(0xFF170F0B)),68f,131f)
        }
        oval(32f,72f,34f,12f,c(0x507C5134))
        val chest=path { moveTo(38f,77f); cubicTo(28f,89f,36f,110f,43f,126f)
            cubicTo(49f,116f,60f,101f,63f,81f); cubicTo(57f,75f,46f,73f,38f,77f); close() }
        fill(chest,listOf(c(0xFFFFF7E6),c(0xFFEADDC5),c(0xFFB9A087)),76f,127f)
        val head=path {
            moveTo(17f,43f); quadraticTo(15f,20f,20f,12f); quadraticTo(23f,9f,39f,26f)
            quadraticTo(49f,21f,60f,26f); quadraticTo(77f,7f,80f,13f); quadraticTo(86f,24f,81f,43f)
            cubicTo(92f,60f,70f,77f,49f,78f); cubicTo(25f,77f,9f,60f,17f,43f); close()
        }
        fill(head,listOf(c(0xFFFFF4DD),c(0xFFE9D8BB),c(0xFFAB8D72)),15f,77f)
        clipPath(head) {
            val patch=path { moveTo(18f,10f); lineTo(49f,14f); cubicTo(48f,34f,43f,44f,34f,54f); lineTo(17f,55f); close() }
            fill(patch,listOf(c(0xFFE79B52),c(0xFFBA632B),c(0xFF81421F)),12f,55f)
            val ink=path { moveTo(59f,15f); lineTo(80f,8f); lineTo(80f,52f); quadraticTo(67f,49f,60f,36f); close() }
            fill(ink,listOf(c(0xFF5C4334),c(0xFF241A15)),15f,52f)
        }
        val ear=path { moveTo(21f,18f); quadraticTo(24f,17f,35f,31f); quadraticTo(28f,31f,21f,37f); close() }
        fill(ear,listOf(c(0xFFD9876F),c(0xFF9F574B)),20f,36f)
        val ear2=path { moveTo(78f,19f); lineTo(66f,31f); quadraticTo(73f,29f,78f,37f); close() }
        fill(ear2,listOf(c(0xFFCD8D79),c(0xFF895449)),19f,37f)
        for(ex in listOf(33f,65f)) {
            val eye=path { moveTo(ex-6f,48f); quadraticTo(ex,42f,ex+6f,47f); quadraticTo(ex,53f,ex-6f,48f); close() }
            drawPath(eye,c(0xFF49372A))
            val iris=path { moveTo(ex-4.7f,48f); quadraticTo(ex,44f,ex+4.7f,47f); quadraticTo(ex,51f,ex-4.7f,48f); close() }
            drawPath(iris,c(0xFF82944C)); oval(ex-.8f,45.5f,1.6f,4.8f,c(0xFF241B12))
            oval(ex-1.8f,45.6f,1.5f,1.5f,c(0xFFFFEBC6))
        }
        oval(36f,54f,15f,11f,c(0xFFF4E6CF)); oval(49f,54f,15f,11f,c(0xFFEBD9BD))
        val nose=path { moveTo(45f,54f); quadraticTo(50f,52f,54f,54f); lineTo(50f,58f); close() }
        drawPath(nose,c(0xFFA76557))
        val smile=path { moveTo(50f,58f); lineTo(50f,61f); quadraticTo(47f,65f,43f,62f) }
        line(smile,c(0xFF9C6D59),.8f)
        line(path { moveTo(50f,61f); quadraticTo(54f,65f,58f,62f) },c(0xFF9C6D59),.8f)
        for(i in 0..2) {
            drawLine(c(0x88745840),Offset(37f,58f+i*2f),Offset(18f-i*2f,56f+i*4f),.65f)
            drawLine(c(0x88745840),Offset(62f,58f+i*2f),Offset(81f+i*2f,56f+i*4f),.65f)
        }
        for(px in listOf(32f,56f)) {
            val paw=path { moveTo(px,123f); quadraticTo(px-2f,137f,px-3f,148f)
                quadraticTo(px+5f,155f,px+15f,148f); quadraticTo(px+14f,136f,px+10f,123f); close() }
            fill(paw,listOf(c(0xFFF9ECD6),c(0xFFE3D0B3),c(0xFFB39A7C)),123f,153f)
            for(i in 0..1) drawLine(c(0x887C614C),Offset(px+3+i*4f,145f),Offset(px+2+i*4f,149f),.8f)
        }
    }

    private fun DrawScope.owl() {
        val base=path { moveTo(10f,130f); lineTo(86f,130f); lineTo(93f,135f); lineTo(93f,141f); lineTo(10f,141f); close() }
        fill(base,listOf(c(0xFF896343),c(0xFF513521),c(0xFF2C1C10)),130f,142f)
        drawLine(c(0xFFC3975C),Offset(12f,134f),Offset(90f,134f),1.5f)
        val body=path { moveTo(27f,53f); cubicTo(13f,76f,19f,111f,32f,128f)
            quadraticTo(51f,136f,73f,128f); cubicTo(89f,103f,88f,75f,72f,51f); close() }
        fill(body,listOf(c(0xFF9B7046),c(0xFF694527),c(0xFF382316)),51f,133f)
        for(side in listOf(-1f,1f)) {
            val wing=path { moveTo(50f+side*22f,59f); cubicTo(50f+side*39f,72f,50f+side*38f,110f,50f+side*23f,126f)
                quadraticTo(50f+side*12f,102f,50f+side*17f,77f); close() }
            fill(wing,listOf(c(0xFF805536),c(0xFF4C301D),c(0xFF302015)),60f,128f)
            line(wing,c(0x66512F1D),1f)
        }
        for(r in 0..2) for(i in 0..2) {
            val xx=34f+i*10f+(r%2)*3f; val yy=79f+r*13f
            val feather=path { moveTo(xx,yy); quadraticTo(xx+4f,yy+8f,xx+8f,yy); }
            line(feather,c(0xFFB68A57),1.2f)
        }
        val head=path { moveTo(23f,37f); lineTo(20f,17f); lineTo(34f,26f)
            quadraticTo(50f,17f,66f,26f); lineTo(80f,17f); lineTo(77f,39f)
            cubicTo(81f,57f,68f,70f,50f,71f); cubicTo(29f,69f,20f,55f,23f,37f); close() }
        fill(head,listOf(c(0xFFB58A58),c(0xFF795130),c(0xFF3E2818)),19f,71f)
        for(ex in listOf(37f,63f)) {
            oval(ex-11f,33f,22f,26f,c(0xFF4C301D)); oval(ex-9f,35f,18f,21f,c(0xFFB18651))
            oval(ex-5f,38f,10f,14f,c(0xFF573B21)); oval(ex-3f,40f,6f,10f,c(0xFF251810))
            oval(ex-2f,40f,2f,2f,c(0xFFE6C996))
            val brow=path { moveTo(ex-10f,34f); quadraticTo(ex,28f,ex+10f,34f) }
            line(brow,c(0xFFC39760),2f)
        }
        val beak=path { moveTo(46f,50f); lineTo(54f,50f); lineTo(50f,59f); close() }
        fill(beak,listOf(c(0xFFD3A35D),c(0xFF65421F)),50f,59f)
        for(px in listOf(32f,57f)) for(i in 0..2)
            drawRoundRect(c(0xFFAC7C46),Offset(px+i*4f,125f),Size(3f,7f),CornerRadius(1.5f))
    }

    private fun DrawScope.lamp() {
        val foot=path { moveTo(19f,132f); quadraticTo(25f,124f,42f,122f); lineTo(77f,122f)
            quadraticTo(95f,124f,101f,132f); lineTo(101f,139f); quadraticTo(60f,145f,19f,139f); close() }
        fill(foot,listOf(c(0xFFF2D28B),c(0xFFAD7743),c(0xFF59351F)),122f,142f)
        drawOval(c(0xFF59351F),Offset(19f,135f),Size(82f,7f))
        drawOval(c(0xFFC99A56),Offset(21f,133f),Size(78f,6f))
        drawOval(c(0xFFDBB77B),Offset(29f,125f),Size(62f,10f))
        val stem=path { moveTo(60f,127f); lineTo(60f,96f); quadraticTo(52f,86f,57f,81f)
            lineTo(57f,56f); lineTo(63f,56f); lineTo(63f,81f); quadraticTo(68f,86f,63f,96f); lineTo(64f,127f); close() }
        fill(stem,listOf(c(0xFF68441C),c(0xFFE3BF78),c(0xFF805023)),55f,127f)
        line(stem,c(0xFF9B713B),1.2f)
        for(y in listOf(82f,94f,120f)) drawOval(c(0xFFDBB77B),Offset(54f,y),Size(12f,3f))
        val yoke=path { moveTo(20f,53f); quadraticTo(24f,75f,60f,77f); quadraticTo(97f,75f,100f,53f) }
        line(yoke,c(0xFF805023),3f)
        val shade=path { moveTo(8f,54f); cubicTo(8f,19f,25f,11f,60f,11f)
            cubicTo(95f,11f,112f,23f,112f,54f); quadraticTo(60f,65f,8f,54f); close() }
        fill(shade,listOf(c(0xFF448A63),c(0xFF216440),c(0xFF123D2B),c(0xFF0D291E)),18f,69f)
        clipPath(shade) {
            val reflection=path { moveTo(22f,50f); cubicTo(30f,29f,44f,25f,60f,25f)
                quadraticTo(39f,30f,31f,52f); close() }
            fill(reflection,listOf(c(0x887EB989),c(0x2286AD7B)),24f,53f)
        }
        val rim=path { moveTo(8f,54f); quadraticTo(60f,65f,112f,54f); lineTo(108f,61f)
            quadraticTo(60f,72f,12f,61f); close() }
        fill(rim,listOf(c(0xFFD9C58C),c(0xFF806335),c(0xFF50351D)),61f,75f)
        drawOval(c(0xFFD9C58C),Offset(23f,60f),Size(74f,4f))
        for(x in listOf(19f,97f)) {
            oval(x,51f,5f,5f,c(0xFF59351F))
            oval(x+1f,51f,3f,3f,c(0xFFF2D296))
        }
        for(i in 0..5) oval(89f,70f+i*3f,2f,2.5f,c(0xFFBC934C))
        oval(87.5f,87f,5f,6f,c(0xFFE5C279))
    }
}
