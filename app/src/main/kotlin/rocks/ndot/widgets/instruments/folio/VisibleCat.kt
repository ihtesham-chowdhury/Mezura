package rocks.ndot.widgets.instruments.folio

/** Reuse one instance per cat. Invoke only on the drawing thread.
 * Input is the monotonically accumulated *visible* time for this visit.
 * Return 0 for a frame, otherwise sleep until the next cue (ms).
 * The Compose host supplies lifecycle, visibility, reduced motion and invalidation.
 */
class VisibleCat(val motion: ShelfMotion) {
    private val cues = listOf(
        100L to ShelfMotion.Gesture.BLINK,
        470L to ShelfMotion.Gesture.TAIL,
        3200L to ShelfMotion.Gesture.LOOK
    )
    private var intro = true
    private var playing: ShelfMotion.Gesture? = null
    private var began = 0L
    private var last = -1L
    fun step(now: Long): Long {
        require(now >= 0L && now >= last)
        last = now
        if (intro) {
            for ((start, gesture) in cues) {
                if (now < start) {
                    motion.rest()
                    return start-now
                }
                if (now < start + gesture.length) {
                    motion.sample(gesture, now-start, 1f)
                    return 0L
                }
            }
            intro = false
            motion.restart(now)
        }
        playing?.let { g ->
            if (now-began < g.length) {
                motion.sample(g, now-began)
                return 0L
            }
            motion.rest()
            playing = null
        }
        val delay = motion.nextAt()-now
        if (delay > 0) return delay
        began = now
        val g = motion.begin(now)
        playing = g
        motion.sample(g, 0)
        return 0L
    }
}
