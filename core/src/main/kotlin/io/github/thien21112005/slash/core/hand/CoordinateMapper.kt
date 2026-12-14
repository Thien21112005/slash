package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Geometry.clamp
import io.github.thien21112005.slash.core.Vec2

/**
 * Maps a hand landmark to the play area (doc §06.3).
 *
 * Input: normalized (0..1) landmark of a camera frame that the tracker has already rotated
 * upright and mirrored like a selfie, so moving the hand left moves it left on screen.
 * The outer [margin] of the frame is ignored so players need not reach the border, and the
 * result is clamped into the play area.
 */
object CoordinateMapper {

    fun toPlayArea(x: Float, y: Float, margin: Float = GameConfig.Mapping.EDGE_MARGIN): Vec2 {
        require(margin >= 0f && margin < 0.5f) { "Margin must be in [0, 0.5)" }
        val span = 1f - 2f * margin
        return Vec2(
            clamp((x - margin) / span, 0f, 1f),
            clamp((y - margin) / span, 0f, 1f),
        )
    }
}
