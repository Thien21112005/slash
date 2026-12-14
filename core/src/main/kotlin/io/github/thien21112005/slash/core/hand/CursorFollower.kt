package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Vec2
import kotlin.math.exp

/**
 * Where to draw the hand cursor. Samples arrive at the camera rate (about 25 Hz) but the
 * game draws at 60 Hz, so the cursor eases toward the latest sample every frame instead of
 * jumping. Only the drawing uses this; slashes use the real samples.
 */
class CursorFollower(private val timeConstantMs: Float = GameConfig.Smoothing.CURSOR_TIME_CONSTANT_MS) {
    init {
        require(timeConstantMs > 0f) { "Time constant must be positive" }
    }

    private var shown: Vec2? = null
    private var lastMs = 0L

    /** [target] is the latest sample position, or null when there is no hand. */
    fun update(target: Vec2?, nowMs: Long): Vec2? {
        val current = shown
        if (target == null) {
            shown = null
        } else if (current == null) {
            shown = target
        } else {
            val dt = (nowMs - lastMs).coerceAtLeast(0L)
            val k = 1f - exp(-dt / timeConstantMs)
            shown = Vec2(current.x + (target.x - current.x) * k, current.y + (target.y - current.y) * k)
        }
        lastMs = nowMs
        return shown
    }
}
