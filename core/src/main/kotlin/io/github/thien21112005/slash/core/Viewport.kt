package io.github.thien21112005.slash.core

import kotlin.math.floor
import kotlin.math.min

/**
 * Where the logical game frame is drawn on the physical screen (letterboxed, centered).
 * With [Viewport.fit]'s `pixelPerfect`, the scale is rounded down to a whole number when
 * possible so every game pixel maps to the same number of screen pixels.
 */
data class Viewport(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val width: Float,
    val height: Float,
) {
    /** Converts a screen position (for example a touch) to game coordinates. */
    fun toGame(screenX: Float, screenY: Float): Vec2 =
        Vec2((screenX - offsetX) / scale, (screenY - offsetY) / scale)

    companion object {
        fun fit(
            screenWidth: Int,
            screenHeight: Int,
            gameWidth: Int = GameConfig.WIDTH,
            gameHeight: Int = GameConfig.HEIGHT,
            pixelPerfect: Boolean = true,
        ): Viewport {
            require(screenWidth > 0 && screenHeight > 0) { "Screen size must be positive" }
            val raw = min(screenWidth / gameWidth.toFloat(), screenHeight / gameHeight.toFloat())
            val scale = if (pixelPerfect && raw >= 1f) floor(raw) else raw
            val w = gameWidth * scale
            val h = gameHeight * scale
            return Viewport(scale, (screenWidth - w) / 2f, (screenHeight - h) / 2f, w, h)
        }
    }
}
