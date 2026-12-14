package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Vec2

/**
 * Exponential moving average over hand positions (doc §06.4):
 * `smoothed = alpha * current + (1 - alpha) * previous`.
 * Higher [alpha] follows faster but jitters more. After a gap longer than [resetAfterMs]
 * (hand lost), the next sample is taken as-is so the cursor does not drag across the screen.
 * Not thread-safe; owned by the tracking thread.
 */
class HandSmoother(
    private val alpha: Float = GameConfig.Smoothing.ALPHA,
    private val resetAfterMs: Long = GameConfig.Smoothing.RESET_AFTER_MS,
) {
    init {
        require(alpha > 0f && alpha <= 1f) { "Alpha must be in (0, 1]" }
        require(resetAfterMs >= 0L) { "Reset gap must not be negative" }
    }

    private var hasValue = false
    private var x = 0f
    private var y = 0f
    private var lastMs = 0L

    fun smooth(rawX: Float, rawY: Float, timestampMs: Long): Vec2 {
        val gap = timestampMs - lastMs
        if (!hasValue || gap > resetAfterMs || gap < 0L) {
            x = rawX
            y = rawY
            hasValue = true
        } else {
            x = alpha * rawX + (1f - alpha) * x
            y = alpha * rawY + (1f - alpha) * y
        }
        lastMs = timestampMs
        return Vec2(x, y)
    }

    fun reset() {
        hasValue = false
    }
}
