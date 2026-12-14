package io.github.thien21112005.slash.core.sprite

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Picks one of 16 pre-drawn sprite directions for a vector in screen space (y down).
 * Direction k points k * 22.5 degrees clockwise from straight up.
 */
object Direction16 {
    const val COUNT = 16
    private const val STEP = 2 * PI.toFloat() / COUNT

    /** Clockwise angle from straight up, in radians, 0 until 2 pi. */
    fun angleOf(dx: Float, dy: Float): Float {
        val a = atan2(dx, -dy)
        return if (a < 0f) a + 2 * PI.toFloat() else a
    }

    /** The nearest direction to ([dx], [dy]). */
    fun nearest(dx: Float, dy: Float): Int = (angleOf(dx, dy) / STEP).roundToInt() % COUNT

    /**
     * Like [nearest], but keeps [previous] until the vector is clearly closer to another
     * direction, so a vector hovering on a boundary does not flicker between two frames.
     * [hysteresis] is the extra share of a step needed to switch (0 = none).
     */
    fun stable(dx: Float, dy: Float, previous: Int, hysteresis: Float = 0.2f): Int {
        if (previous !in 0 until COUNT) return nearest(dx, dy)
        var diff = angleOf(dx, dy) - previous * STEP
        while (diff > PI) diff -= 2 * PI.toFloat()
        while (diff < -PI) diff += 2 * PI.toFloat()
        return if (abs(diff) <= STEP * (0.5f + hysteresis)) previous else nearest(dx, dy)
    }

    /** Unit vector x of direction [k]. */
    fun unitX(k: Int): Float = sin(k * STEP)

    /** Unit vector y of direction [k] (screen space, y down). */
    fun unitY(k: Int): Float = -cos(k * STEP)
}
