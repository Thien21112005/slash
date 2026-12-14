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

    /** The most recent mapped and smoothed sample, or null while no hand is tracked. */
    fun latestSample(): HandSample?
}

/** Feed used when hand tracking is unavailable or switched off. */
object NoHandFeed : HandFeed {
    override val status: TrackingStatus = TrackingStatus.OFF

    override fun latestSample(): HandSample? = null
}
