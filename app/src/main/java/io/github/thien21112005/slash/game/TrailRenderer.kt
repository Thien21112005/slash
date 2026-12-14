package io.github.thien21112005.slash.game

import android.graphics.Canvas
import android.graphics.Paint
import io.github.thien21112005.slash.core.GameConfig.Trail
import io.github.thien21112005.slash.core.RingBuffer
import io.github.thien21112005.slash.core.SlashEvent
import kotlin.math.hypot

/**
 * Short-lived blade trail (doc §06.6) made of pixel art: the `trail` brush is stamped every
 * few pixels along the slash, and each stamp shows the brush frame for its age, so the
 * trail runs from a white-hot head through magenta to scattered violet embers.
 * Timestamps use the uptime clock, like MotionEvent. Owned by the game loop thread.
 */
class TrailRenderer(private val sprites: Sprites) {

    private class Point(val x: Float, val y: Float, val timeMs: Long, val startsStroke: Boolean)

    private val points = RingBuffer<Point>(Trail.MAX_POINTS)
    private var lastX = Float.NaN
    private var lastY = Float.NaN
    private var lastTimeMs = 0L

    private val paint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }

    fun add(slash: SlashEvent) {
        val continues = points.size > 0 &&
            slash.from.x == lastX && slash.from.y == lastY &&
            slash.timestampMs - lastTimeMs <= Trail.MAX_AGE_MS
        if (!continues) points.push(Point(slash.from.x, slash.from.y, slash.timestampMs, startsStroke = true))
        points.push(Point(slash.to.x, slash.to.y, slash.timestampMs, startsStroke = false))
        lastX = slash.to.x
        lastY = slash.to.y
        lastTimeMs = slash.timestampMs
    }

    fun clear() {
        points.clear()
        lastX = Float.NaN
        lastY = Float.NaN
    }

    fun draw(canvas: Canvas, nowMs: Long) {
        points.dropWhile { nowMs - it.timeMs > Trail.MAX_AGE_MS }
        val list = points.toList()
        val brush = sprites.trail
        val frames = brush.info.frames.size
        // Oldest first, so the hot head is drawn on top.
        for (i in 1 until list.size) {
            val b = list[i]
            if (b.startsStroke) continue
            val a = list[i - 1]
            val length = hypot(b.x - a.x, b.y - a.y)
            val steps = (length / STAMP_STEP).toInt().coerceAtLeast(1)
            for (s in 0 until steps) {
                val t = s.toFloat() / steps
                val time = a.timeMs + (b.timeMs - a.timeMs) * t
                val age = (nowMs - time) / Trail.MAX_AGE_MS
                if (age >= 1f) continue
                val frame = (age.coerceAtLeast(0f) * frames).toInt().coerceAtMost(frames - 1)
                brush.draw(canvas, frame, a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, paint)
            }
        }
    }

    private companion object {
        /** Game pixels between two brush stamps. */
        const val STAMP_STEP = 3f
    }
}
