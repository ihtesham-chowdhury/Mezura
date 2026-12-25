package rocks.ndot.widgets.instruments.folio

import kotlin.math.*

/** A supported pair. Local x runs away from support. Up is positive.
 * Each tilted spine touches the floor at its support-side foot.
 * Render at Canvas (contactX + dir*x, floorY - y). All distances are px.
 * dir=1 for lean-left. Mirror geometry and reverse book order for lean-right.
 */
object ShelfContact {
    data class Pt(val x: Double, val y: Double)
    data class Shape(val width: Double, val height: Double)
    data class Placed(val footX: Double, val corners: List<Pt>)
    data class PairPlan(val degrees: Double, val books: List<Placed>, val width: Double)
    fun fit(supportHeight: Double, near: Shape, far: Shape, room: Double, headroom: Double): PairPlan? {
        if (listOf(supportHeight,near.width,near.height,far.width,far.height,room,headroom).any { !it.isFinite() || it<=0 }) return null
        for (halfDegrees in 12 downTo 4) {
            val deg = halfDegrees * .5
            val a = Math.toRadians(deg)
            val c = cos(a)
            val s = sin(a)
            val touchY = min(supportHeight,near.height*c)
            if (touchY < .65*near.height*c) continue
            fun place(book:Shape, foot:Double): Placed {
                val w=book.width
                val h=book.height
                return Placed(foot,listOf(Pt(foot,0.0),Pt(foot+w*c,w*s),
                    Pt(foot+w*c-h*s,w*s+h*c),Pt(foot-h*s,h*c)))
            }
            val p=place(near,touchY*tan(a))
            // Parallel long edges share the same line. Require actual overlap.
            val q=place(far,p.footX+near.width/c)
            val overlap=min(p.corners[2].y,q.corners[3].y)-p.corners[1].y
            if (overlap < .55*min(near.height,far.height)) continue
            val all=p.corners+q.corners
            val width=all.maxOf { it.x }
            // The upper tip may overhang a short support. Caller must check
            // adjacent silhouette, pillar, slot, and hit path before accepting.
            if(width<=room && all.maxOf { it.y }<=headroom) return PairPlan(deg,listOf(p,q),width)
        }
        return null
    }
}
