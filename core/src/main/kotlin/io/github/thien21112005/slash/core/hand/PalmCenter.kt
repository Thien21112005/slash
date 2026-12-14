package io.github.thien21112005.slash.core.hand

import io.github.thien21112005.slash.core.Vec2

/**
 * The point the game follows on a hand: the mean of the wrist and the four finger base
 * knuckles. It sits in the middle of the palm, so it stays inside the camera frame more
 * often than the wrist and moves less erratically than a fingertip.
 */
object PalmCenter {
    /** Hand landmark indices: wrist, then index, middle, ring and pinky MCP. */
    val LANDMARKS = intArrayOf(0, 5, 9, 13, 17)

    /** [landmark] returns the normalized position of a hand landmark by index. */
    inline fun of(landmark: (Int) -> Vec2): Vec2 {
        var x = 0f
        var y = 0f
        for (index in LANDMARKS) {
            val p = landmark(index)
            x += p.x
            y += p.y
        }
        return Vec2(x / LANDMARKS.size, y / LANDMARKS.size)
    }
}
