package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.HandSample
import io.github.thien21112005.slash.core.TrackingStatus

/**
 * What gameplay may know about hand tracking (doc §04.3): the latest sample and a status.
 * Implementations are written by the tracking thread and read by the game loop, so both
 * members must be safe to call from any thread and must never block.
 */
interface HandFeed {
    val status: TrackingStatus

    /**
     * The most recent smoothed sample, or null while no hand is tracked. Positions are
     * normalized (0..1) to the upright, mirrored camera image; the game maps them to the
     * play area with [CameraFit].
     */
    fun latestSample(): HandSample?

    /** How fast tracking runs, for the debug overlay. */
    val stats: TrackingStats get() = TrackingStats.NONE
}

/**
 * Tracking performance: results per second and the time from receiving a camera frame
 * to having its result, in milliseconds.
 */
data class TrackingStats(val inferenceFps: Float, val latencyMs: Long) {
    companion object {
        val NONE = TrackingStats(0f, 0L)
    }
}

/** Feed used when hand tracking is unavailable or switched off. */
object NoHandFeed : HandFeed {
    override val status: TrackingStatus = TrackingStatus.OFF

    override fun latestSample(): HandSample? = null
}
