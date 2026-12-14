package io.github.thien21112005.slash.game

import android.graphics.Canvas
import android.graphics.Paint
import io.github.thien21112005.slash.core.GameConfig.Trail
import io.github.thien21112005.slash.core.RingBuffer
import io.github.thien21112005.slash.core.SlashEvent

/**
 * Short-lived blade trail (doc §06.6): a wide magenta glow under a thin bright core,
 * both thinning and fading with age. Timestamps use the uptime clock, like MotionEvent.
 * Owned by the game loop thread.
 */
class TrailRenderer {

    private class Point(val x: Float, val y: Float, val timeMs: Long, val startsStroke: Boolean)

    private val points = RingBuffer<Point>(Trail.MAX_POINTS)
    private var lastX = Float.NaN
    private var lastY = Float.NaN
    private var lastTimeMs = 0L

    private val glow = Paint().apply {
        color = Palette.MAGENTA
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = false
    }
    private val core = Paint().apply {
        color = Palette.WHITE
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = false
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
        for (i in 1 until list.size) {
            val b = list[i]
            if (b.startsStroke) continue
            val a = list[i - 1]
            val life = (1f - (nowMs - b.timeMs).toFloat() / Trail.MAX_AGE_MS).coerceIn(0f, 1f)
            if (life <= 0f) continue

            glow.strokeWidth = 1f + GLOW_WIDTH * life
            glow.alpha = (GLOW_ALPHA * life).toInt()
            canvas.drawLine(a.x, a.y, b.x, b.y, glow)

            core.strokeWidth = 1f + CORE_WIDTH * life
            core.alpha = (255 * life).toInt()
            canvas.drawLine(a.x, a.y, b.x, b.y, core)
        }
    }

    private companion object {
        const val GLOW_WIDTH = 5f
        const val GLOW_ALPHA = 150
        const val CORE_WIDTH = 1.5f
    }
}
