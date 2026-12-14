package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Vec2
import kotlin.math.PI
import kotlin.math.sqrt

/**
 * One Euro filter (Casiez, Roussel and Vogel, CHI 2012) for 2D hand positions. A low-pass
 * filter whose cutoff rises with speed: a still hand is smoothed hard so it does not
 * jitter, a moving hand is followed closely so it does not lag. Both axes share the
 * cutoff, computed from the filtered speed, so diagonal moves stay straight.
 *
 * After a gap longer than [resetAfterMs] or when time goes backwards, the next sample is
 * taken as-is. Not thread-safe; owned by the tracking thread.
 */
class OneEuroFilter(
    private val minCutoff: Float = GameConfig.Smoothing.MIN_CUTOFF,
    private val beta: Float = GameConfig.Smoothing.BETA,
    private val dCutoff: Float = GameConfig.Smoothing.D_CUTOFF,
    private val resetAfterMs: Long = GameConfig.Smoothing.RESET_AFTER_MS,
) {
    init {
        require(minCutoff > 0f && dCutoff > 0f) { "Cutoffs must be positive" }
        require(beta >= 0f) { "Beta must not be negative" }
        require(resetAfterMs >= 0L) { "Reset gap must not be negative" }
    }

    private var hasValue = false
    private var x = 0f
    private var y = 0f
    private var dx = 0f
    private var dy = 0f
    private var lastMs = 0L

    fun filter(rawX: Float, rawY: Float, timestampMs: Long): Vec2 {
        val gapMs = timestampMs - lastMs
        if (!hasValue || gapMs > resetAfterMs || gapMs < 0L) {
            x = rawX
            y = rawY
            dx = 0f
            dy = 0f
            hasValue = true
            lastMs = timestampMs
            return Vec2(x, y)
        }
        if (gapMs == 0L) return Vec2(x, y)

        val dt = gapMs / 1000f
        val aD = alpha(dCutoff, dt)
        dx += aD * ((rawX - x) / dt - dx)
        dy += aD * ((rawY - y) / dt - dy)

        val cutoff = minCutoff + beta * sqrt(dx * dx + dy * dy)
        val a = alpha(cutoff, dt)
        x += a * (rawX - x)
        y += a * (rawY - y)
        lastMs = timestampMs
        return Vec2(x, y)
    }

    fun reset() {
        hasValue = false
    }

    private fun alpha(cutoff: Float, dt: Float): Float {
        val tau = 1f / (2f * PI.toFloat() * cutoff)
        return 1f / (1f + tau / dt)
    }
}
