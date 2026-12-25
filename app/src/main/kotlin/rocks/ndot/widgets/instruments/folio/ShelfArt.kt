package rocks.ndot.widgets.instruments.folio

import android.graphics.*
import kotlin.math.*

/**
 * Standalone drawing adapter. One per visible slot. Supply an ARGB_8888,
 * density-neutral Bitmap from assets, loaded once off the UI thread.
 * Canvas origin is the shelf row's top left. All inputs below are physical pixels.
 */
class ShelfArt(private val kind: Kind, private val bitmap: Bitmap) {
    enum class Kind { CREAM, GINGER, EDISON }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val path = Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val srcBox = RectF(0f,0f,1024f,1024f)
    private val seat = when(kind) { Kind.CREAM -> 682f; Kind.GINGER -> 947f; Kind.EDISON -> 959f }
    private val center = when(kind) { Kind.CREAM -> 520f; Kind.GINGER -> 570f; Kind.EDISON -> 512f }
    private val bulb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(512f,390f,535f,intArrayOf(0x43FFD286,0x1AFF9C36,0x00FF9C36),
            floatArrayOf(0f,.55f,1f),Shader.TileMode.CLAMP)
    }
    private fun fur(light:Int,dim:Int) = RadialGradient(0f,0f,if(kind==Kind.GINGER) 38f else 35f,
        intArrayOf(dim,dim,light,light and 0xffffff),floatArrayOf(0f,.47f,.72f,1f),Shader.TileMode.CLAMP)
    private val lids = if(kind==Kind.GINGER)
        arrayOf(fur(0xFFCC8044.toInt(),0xFFF3CB93.toInt()),fur(0xFFBB6F34.toInt(),0xFFE9AE67.toInt()))
        else arrayOf(fur(0xFFE6CBAB.toInt(),0xFFEDD5BA.toInt()),fur(0xFFAB8862.toInt(),0xFFC19E72.toInt()))

    /** Outer light pool only. Call after the wall, before books and figures. */
    fun light(c:Canvas, x:Float, baseY:Float, boxPx:Float) {
        if (kind!=Kind.EDISON) return
        val save=c.save()
        c.translate(x,baseY)
        c.scale(boxPx/1024f,boxPx/1024f)
        c.translate(-center,-seat)
        c.drawCircle(512f,390f,535f,bulb)
        c.restoreToCount(save)
    }
    /** Clip the contact to the physical top strip. The tail may pass over its front edge. */
    fun draw(c:Canvas, x:Float, baseY:Float, boxPx:Float, topY:Float, fasciaY:Float,
             shadows:Boolean, motion:ShelfMotion?=null, mirror:Boolean=false) {
        if(boxPx<=0f || bitmap.isRecycled) return
        val save=c.save()
        val scale=boxPx/1024f
        c.translate(x,baseY)
        c.scale(if(mirror && kind!=Kind.EDISON) -scale else scale,scale)
        c.translate(-center,-seat)
        if(shadows) {
            val clip=c.save()
            c.clipRect(-32f,seat+(topY-baseY)/scale,1056f,seat+(fasciaY-baseY)/scale)
            val left=when(kind){ Kind.CREAM->96f; Kind.GINGER->334f; Kind.EDISON->341f }
            val right=when(kind){ Kind.CREAM->647f; Kind.GINGER->648f; Kind.EDISON->686f }
            paint.color=0x3B110C08
            c.drawOval(left-26,seat-16,right+26,seat+16,paint)
            paint.color=0x75110804
            c.drawOval(left,seat-6,right,seat+7,paint)
            c.restoreToCount(clip)
        }
        if(kind==Kind.EDISON || motion==null) {
            c.drawBitmap(bitmap,null,srcBox,ink)
        } else {
            require(motion.ginger == (kind==Kind.GINGER))
            if (motion.headRadians==0f && motion.wave==0f) c.drawBitmap(bitmap,null,srcBox,ink)
            else c.drawBitmapMesh(bitmap,ShelfMotion.N,ShelfMotion.N,motion.verts,0,null,0,ink)
            if(motion.lids>0f) {
                c.translate(0f,motion.nod)
                c.rotate(motion.headRadians*180f/PI.toFloat(),motion.pivotX,motion.pivotY)
                for(i in motion.eyes.indices) blink(c,motion.eyes[i],i,motion.lids)
            }
        }
        c.restoreToCount(save)
    }
    private fun blink(c:Canvas,e:ShelfMotion.Eye,i:Int,t:Float) {
        val save=c.save()
        c.translate(e.x,e.y)
        c.rotate(e.degrees)
        val w=e.rx+11f
        val h=e.ry+10f
        val upper=(-1.37f+1.62f*t)*h
        val lower=(1.37f-1.12f*t)*h
        path.rewind(); path.addOval(-w,-h,w,h,Path.Direction.CW); c.clipPath(path)
        line.style=Paint.Style.FILL
        line.shader=lids[i]; line.alpha=(255f*(t/.21f).coerceIn(0f,1f)).toInt()
        path.rewind()
        path.moveTo(-w,-h)
        path.lineTo(w,-h)
        path.lineTo(w,upper*.35f)
        path.quadTo(0f,upper*1.65f,-w,upper*.35f)
        path.close()
        c.drawPath(path,line)
        path.rewind()
        path.moveTo(-w,h)
        path.lineTo(w,h)
        path.lineTo(w,lower*.35f)
        path.quadTo(0f,lower*1.65f,-w,lower*.35f)
        path.close()
        c.drawPath(path,line)
        line.shader=null
        line.style=Paint.Style.FILL
        line.strokeWidth=3.5f
        line.color=0xFF60351F.toInt(); line.alpha=(255f*(t/.21f).coerceIn(0f,1f)).toInt()
        path.rewind()
        path.moveTo(-e.rx,upper*.32f)
        path.quadTo(0f,upper*1.64f+4,e.rx,upper*.32f); path.quadTo(0f,upper*1.64f-4,-e.rx,upper*.32f)
        c.drawPath(path,line)
        c.restoreToCount(save)
    }
}
