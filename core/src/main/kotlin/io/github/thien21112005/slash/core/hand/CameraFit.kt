package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Geometry.clamp
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.Viewport
import kotlin.math.max

/**
 * Where the upright camera image sits on the screen when it covers the whole screen
 * (scaled up until both sides are filled, centered, the overflow cropped). Mapping a hand
 * through the same placement puts the cursor exactly over the hand seen in the image.
 */
data class CameraFit(
    val scale: Float,
    val offsetX: Float,
    val offsetY: Float,
    val width: Float,
    val height: Float,
) {
    /** Normalized image position (0..1) to screen pixels. */
    fun toScreen(u: Float, v: Float): Vec2 = Vec2(offsetX + u * width, offsetY + v * height)

    /**
     * Normalized image position to normalized play-area position (0..1), clamped, given
     * where the game frame is drawn ([viewport]).
     */
    fun toPlayArea(
        u: Float,
        v: Float,
        viewport: Viewport,
        gameWidth: Int = GameConfig.WIDTH,
        gameHeight: Int = GameConfig.HEIGHT,
    ): Vec2 {
        val screen = toScreen(u, v)
        val game = viewport.toGame(screen.x, screen.y)
        return Vec2(clamp(game.x / gameWidth, 0f, 1f), clamp(game.y / gameHeight, 0f, 1f))
    }

    companion object {
        fun cover(imageWidth: Int, imageHeight: Int, screenWidth: Int, screenHeight: Int): CameraFit {
            require(imageWidth > 0 && imageHeight > 0) { "Image size must be positive" }
            require(screenWidth > 0 && screenHeight > 0) { "Screen size must be positive" }
            val scale = max(screenWidth / imageWidth.toFloat(), screenHeight / imageHeight.toFloat())
            val w = imageWidth * scale
            val h = imageHeight * scale
            return CameraFit(scale, (screenWidth - w) / 2f, (screenHeight - h) / 2f, w, h)
        }
    }
}
