package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Geometry
import io.github.thien21112005.slash.core.Vec2

/** One detected hand: its anchor in normalized frame coordinates and its detection score. */
data class HandCandidate(val position: Vec2, val score: Float)

/**
 * Picks which hand to follow when the camera sees more than one, so the cursor does not
 * jump between them. It keeps the hand nearest to the one followed last; when that hand
 * is gone (nothing within [maxJump]) or nothing was followed yet, it takes the hand with
 * the best score. Not thread-safe; owned by the tracking thread.
 */
class HandSelector(private val maxJump: Float = GameConfig.Tracking.MAX_HAND_JUMP) {
    init {
        require(maxJump > 0f) { "Max jump must be positive" }
    }

    private var last: Vec2? = null

    /** Returns the index of the hand to follow, or null when there is none. */
    fun select(candidates: List<HandCandidate>): Int? {
        if (candidates.isEmpty()) {
            last = null
            return null
        }
        val chosen = nearestTo(last, candidates) ?: candidates.indices.maxBy { candidates[it].score }
        last = candidates[chosen].position
        return chosen
    }

    fun reset() {
        last = null
    }

    private fun nearestTo(previous: Vec2?, candidates: List<HandCandidate>): Int? {
        if (previous == null) return null
        val nearest = candidates.indices.minBy { Geometry.distanceSq(previous, candidates[it].position) }
        val distanceSq = Geometry.distanceSq(previous, candidates[nearest].position)
        return if (distanceSq <= maxJump * maxJump) nearest else null
    }
}
