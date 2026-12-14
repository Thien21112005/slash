package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.HandSample
import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.core.SlashSource
import io.github.thien21112005.slash.core.Vec2
import kotlin.math.hypot

enum class SlashState { IDLE, SLASHING, COOLDOWN }

/**
 * Turns hand samples into slash segments (PLAN §4.4). A slash starts after [minSamples]
 * fast steps in a row and covers them from where the fast run began, so a target between
 * two samples is still hit. It continues while the hand stays above
 * `speedThreshold * releaseRatio`, then a short cooldown stops one swing from turning
 * into two. Losing the hand, low confidence, time going backwards or a long gap reset
 * the detector; a repeated sample (same timestamp) is ignored.
 *
 * Speed is in play-area widths per second, like touch slashes. Pure and not thread-safe:
 * owned by the game thread.
 */
class SlashDetector(
    private val speedThreshold: Float = GameConfig.Slash.SPEED_THRESHOLD,
    private val releaseRatio: Float = GameConfig.Slash.RELEASE_RATIO,
    private val minSamples: Int = GameConfig.Slash.MIN_SAMPLES,
    private val cooldownMs: Long = GameConfig.Slash.COOLDOWN_MS,
    private val minConfidence: Float = GameConfig.Slash.MIN_CONFIDENCE,
    private val maxDtMs: Long = GameConfig.Slash.MAX_DT_MS,
    private val width: Float = GameConfig.WIDTH.toFloat(),
    private val height: Float = GameConfig.HEIGHT.toFloat(),
) {
    init {
        require(speedThreshold > 0f) { "Speed threshold must be positive" }
        require(releaseRatio > 0f && releaseRatio <= 1f) { "Release ratio must be in (0, 1]" }
        require(minSamples >= 1) { "At least one fast sample is needed" }
        require(cooldownMs >= 0L && maxDtMs > 0L) { "Durations must not be negative" }
    }

    var state: SlashState = SlashState.IDLE
        private set

    /** Speed of the last step, for the debug overlay. */
    var lastSpeed: Float = 0f
        private set

    private var hasPrev = false
    private var prevX = 0f
    private var prevY = 0f
    private var prevMs = 0L

    private var fastRun = 0
    private var runStartX = 0f
    private var runStartY = 0f
    private var cooldownUntilMs = 0L
    private var nextId = 1L

    /** Feeds the latest sample, or null when the hand is lost. Returns a slash segment or null. */
    fun update(sample: HandSample?): SlashEvent? {
        if (sample == null || sample.confidence < minConfidence) {
            reset()
            return null
        }
        val x = sample.x * width
        val y = sample.y * height
        val t = sample.timestampMs
        if (!hasPrev) {
            remember(x, y, t)
            return null
        }
        val dt = t - prevMs
        if (dt == 0L) return null
        if (dt < 0L || dt > maxDtMs) {
            reset()
            remember(x, y, t)
            return null
        }

        val speed = hypot(x - prevX, y - prevY) / width / (dt / 1000f)
        lastSpeed = speed
        if (state == SlashState.COOLDOWN && t >= cooldownUntilMs) state = SlashState.IDLE

        val event = when (state) {
            SlashState.COOLDOWN -> null
            SlashState.IDLE -> onIdle(x, y, t, speed)
            SlashState.SLASHING -> onSlashing(x, y, t, speed)
        }
        remember(x, y, t)
        return event
    }

    fun reset() {
        state = SlashState.IDLE
        hasPrev = false
        fastRun = 0
        lastSpeed = 0f
    }

    private fun onIdle(x: Float, y: Float, t: Long, speed: Float): SlashEvent? {
        if (speed <= speedThreshold) {
            fastRun = 0
            return null
        }
        if (fastRun == 0) {
            runStartX = prevX
            runStartY = prevY
        }
        fastRun++
        if (fastRun < minSamples) return null
        fastRun = 0
        state = SlashState.SLASHING
        return event(runStartX, runStartY, x, y, speed, t)
    }

    private fun onSlashing(x: Float, y: Float, t: Long, speed: Float): SlashEvent? {
        if (speed < speedThreshold * releaseRatio) {
            state = SlashState.COOLDOWN
            cooldownUntilMs = t + cooldownMs
            return null
        }
        return event(prevX, prevY, x, y, speed, t)
    }

    private fun event(fromX: Float, fromY: Float, toX: Float, toY: Float, speed: Float, t: Long) =
        SlashEvent(nextId++, Vec2(fromX, fromY), Vec2(toX, toY), speed, t, SlashSource.HAND)

    private fun remember(x: Float, y: Float, t: Long) {
        prevX = x
        prevY = y
        prevMs = t
        hasPrev = true
    }
}
