package rocks.ndot.widgets.instruments.folio

import android.graphics.*
import kotlin.math.*

/**
 * Cached recipe for one clear shelf bay. Dimensions measured in screen pixels.
 * Use the persisted style.name. Construct only for the four supported finishes.
 * Apply the app's existing label and legacy fallback handling outside this class.
 */
class ShelfWall(val key: String, val width: Float, val height: Float, density: Float, bayIndex: Int) {
    private val layers = ArrayList<Paint>(13)
    private val clamp = Shader.TileMode.CLAMP
    private fun layer(s: Shader) {
        layers.add(Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG).apply { shader = s })
    }
    private fun wash(x:Float,y:Float,r:Float,c:Int) {
        layer(RadialGradient(x,y,r,c,c and 0xffffff,clamp))
    }
    private fun shade(x0:Float,y0:Float,x1:Float,y1:Float,amount:Float) {
        layer(LinearGradient(x0,y0,x1,y1,(amount*255).roundToInt() shl 24,Color.TRANSPARENT,clamp))
    }
    init {
        require(width > 0 && height > 0 && density > 0)
        val umber = key=="PARCHMENT"
        val colors = when(key) {
            "DARK_OAK" -> intArrayOf(0x110F0E,0x1E1A17,0x0C0A09,0x383A2A1C)
            "PARCHMENT" -> intArrayOf(0x44352A,0x695341,0x4F3E30,0x4D7B644F)
            "BOTANICAL" -> intArrayOf(0x14161B,0x1F222A,0x101216,0x42262A34)
            "SAGE" -> intArrayOf(0x14261F,0x1F372E,0x0F1D18,0x4728463A)
            else -> error("Use the existing legacy wall renderer for "+key)
        }
        val base = IntArray(3) { colors[it] or Color.BLACK }
        layer(LinearGradient(0f,0f,0f,height,base,floatArrayOf(0f,.42f,1f),clamp))
        wash(.5f*width,.48f*height,.78f*max(width,height),colors[3])
        val steps = if(umber) 6 else 4
        val seed = Math.floorMod(bayIndex,4093)
        for(i in 0 until steps) {
            val cx = width*(.08f+.84f*((seed*67+37+i*113)%241)/240f)
            val cy = height*(.06f+.88f*((seed*53+19+i*97)%167)/166f)
            val rad = max(width*.20f,height*.38f)*(1f+.10f*i)
            val alpha = if(umber) 16+i*2 else 8+i
            val hue = if(i%2==0) 0x876F58 else 0x35281F
            wash(cx,cy,rad,(alpha shl 24) or hue)
        }
        val scale = min(density, min(height/80f,width/120f))
        shade(0f,0f,0f,22f*scale,if(umber) .38f else .53f)
        shade(0f,0f,14f*scale,0f,.37f)
        shade(width,0f,width-14f*scale,0f,.37f)
        shade(0f,height,0f,height-8f*scale,.30f)
    }
    fun draw(canvas: Canvas) {
        var index=0
        while(index<layers.size) {
            canvas.drawRect(0f,0f,width,height,layers[index])
            index++
        }
    }
}
