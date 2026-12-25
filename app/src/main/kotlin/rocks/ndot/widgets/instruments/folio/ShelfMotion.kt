package rocks.ndot.widgets.instruments.folio

import kotlin.math.*
import kotlin.random.Random

/** Sol kit. Standalone, no Android deps. One instance per visible cat, never per frame.
 * Geometry expressed in the original uncropped 1024 x 1024 PNG coordinates.
 * Re-use verts for android.graphics.Canvas.drawBitmapMesh(..., N, N, verts, 0, null, 0, paint).
 */
class ShelfMotion(val ginger: Boolean, seed: Int) {
    enum class Gesture(val length: Int) { BLINK(330), DOUBLE(920), TAIL(2580), LOOK(3240) }
    data class Eye(val x: Float, val y: Float, val rx: Float, val ry: Float, val degrees: Float)
    companion object { const val N = 40 }
    val eyes = if (ginger) arrayOf(Eye(427f,267f,26f,24f,25f), Eye(538f,296f,27f,23f,7f))
               else arrayOf(Eye(228f,355f,24f,20f,19f), Eye(340f,360f,25f,20f,-10f))
    val seatY = if (ginger) 947f else 682f
    val pivotX = if (ginger) 469f else 306f
    val pivotY = if (ginger) 396f else 496f
    val verts = FloatArray((N+1)*(N+1)*2)
    private val rng = Random(seed)
    private val due = LongArray(3)
    var lids = 0f
        private set
    var headRadians = 0f
        private set
    var nod = 0f
        private set
    var wave = 0f
        private set
    var event = Gesture.BLINK
        private set
    private var direction = 1f
    private var available = 0L

    init { restart(0) }

    /** Clock in active milliseconds. Stop the clock when not visible. */
    fun restart(now: Long) {
        due[0] = now + rng.nextLong(2000,4001)
        due[1] = now + rng.nextLong(7000,13001)
        due[2] = now + rng.nextLong(14500,26001)
        available = now
        rest()
    }
    fun rest() {
        lids = 0f
        headRadians = 0f
        nod = 0f
        wave = 0f
        skin()
    }
    fun nextAt(): Long = max(available, min(due[0], min(due[1],due[2])))
    /** Call only when nextAt() has arrived. No wall-clock catch-up or simultaneous gestures. */
    fun begin(now: Long): Gesture {
        val i = when (min(due[0],min(due[1],due[2]))) { due[0] -> 0; due[1] -> 1; else -> 2 }
        event = when (i) {
            0 -> if (rng.nextFloat() < .12f) Gesture.DOUBLE else Gesture.BLINK
            1 -> Gesture.TAIL
            else -> Gesture.LOOK
        }
        direction = if (rng.nextBoolean()) 1f else -1f
        due[i] = now + event.length + when (i) {
            0 -> rng.nextLong(3900,9201)
            1 -> rng.nextLong(6800,13501)
            else -> rng.nextLong(16000,37001)
        }
        available = now + event.length + 1250
        return event
    }
    private fun ramp(a:Float,b:Float,x:Float):Float {
        val t = ((x-a)/(b-a)).coerceIn(0f,1f)
        return t*t*(3f-2f*t)
    }
    private fun close(ms:Float) = ramp(0f,95f,ms) * (1f-ramp(145f,330f,ms))
    /** Explicit gesture and sign for review and deterministic tests. */
    fun sample(g:Gesture, millis:Long, sign:Float = direction) {
        val ms = millis.coerceIn(0,g.length.toLong()).toFloat()
        val t = ms/g.length
        lids = when(g) {
            Gesture.BLINK -> close(ms)
            Gesture.DOUBLE -> max(close(ms),close(ms-590f))
            else -> 0f
        }
        val look = if (g==Gesture.LOOK) ramp(0f,.29f,t)*(1f-ramp(.56f,1f,t)) else 0f
        headRadians = sign * (if(ginger) .038f else .048f) * look
        nod = 4.5f * look
        wave = if(g==Gesture.TAIL) t else 0f
        skin()
    }
    private fun skin() {
        val s = sin(headRadians)
        val c = cos(headRadians)
        var k = 0
        for(j in 0..N) for(i in 0..N) {
            val x = i * (1024f / N)
            val y = j * (1024f / N)
            val weight = if (ginger) (1f-ramp(358f,518f,y)) * (1f-ramp(677f,770f,x))
                         else (1f-ramp(420f,595f,y)) * (1f-ramp(437f,550f,x))
            val dx = x - pivotX
            val dy = y - pivotY
            var a = x + weight * ((c-1f)*dx - s*dy)
            var b = y + weight * (s*dx + (c-1f)*dy + nod)
            if (wave > 0f && wave < 1f && x > 520f) {
                // Only the fur outside the hip follows the swing. Root, paws and haunch stay fixed.
                val reach = if(ginger) ((827f-x)*.0053f+(898f-y)*.0016f).coerceIn(0f,1f)
                            else ((y-620f)*.0026f+(880f-x)*.0018f).coerceIn(0f,1f)
                val m = if (ginger) ramp(554f,638f,x) * ramp(718f,820f,y) * (1f-ramp(878f,980f,y)) * (1f-ramp(722f,817f,x))
                        else ramp(532f,618f,x) * ramp(660f,745f,y) * (1f-ramp(853f,965f,x))
                val p = ((wave - .115f*reach)/.885f).coerceIn(0f,1f)
                val swing = sin(PI.toFloat()*p)
                val pulse = swing*swing*(.78f+.33f*sin(2f*PI.toFloat()*p))
                val follow = m*reach*pulse
                a += follow * if(ginger) 44f else -72f
                b -= follow * if(ginger) 52f else 62f
            }
            verts[k++] = a
            verts[k++] = b
        }
    }
}
