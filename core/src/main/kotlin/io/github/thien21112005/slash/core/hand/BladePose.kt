package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.Vec2

/**
 * The hand seen as a blade: the tip is the index fingertip, which is what the player points
 * with, and the grip is the palm center, which only gives the blade its direction.
 */
data class BladePose(val tip: Vec2, val grip: Vec2) {
    companion object {
        /** Hand landmark index of the index fingertip. */
        const val TIP = 8

        /** [landmark] returns the normalized position of a hand landmark by index. */
        inline fun of(landmark: (Int) -> Vec2): BladePose = BladePose(landmark(TIP), PalmCenter.of(landmark))
    }
}
