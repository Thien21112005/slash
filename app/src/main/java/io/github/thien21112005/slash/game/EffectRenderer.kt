package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityKind
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hit feedback drawn over the entities: the slash crescent turned along the swing, a spark
 * burst, square pixel debris, a floating score and, for bombs, a short screen shake.
 * Effects run on game time, so they freeze while the run is paused.
 */
class EffectRenderer(context: Context, private val sprites: Sprites) {

    private class Flash(val sheet: SpriteSheet, val tag: String, val x: Float, val y: Float, val rotation: Float, val startMs: Long)

    private class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        val color: Int, val size: Float, val lifeMs: Long, val startMs: Long,
    )

    private class Popup(val text: String, val x: Float, val y: Float, val color: Int, val startMs: Long)

    private val flashes = ArrayList<Flash>()
    private val particles = ArrayList<Particle>()
    private val popups = ArrayList<Popup>()
    private val random = Random(System.nanoTime())

    private var clockMs = 0L
    private var shakeUntilMs = 0L

    private val spritePaint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }
    private val pixelPaint = Paint().apply { isAntiAlias = false }
    private val popupPaint = PixelFont.paint(context, Palette.TEXT, align = Paint.Align.CENTER)
    private val popupShadow = PixelFont.paint(context, Palette.BG, align = Paint.Align.CENTER)

    /** Advances effect time; call only while the run is not paused. */
    fun update(dtSeconds: Float) {
        val dtMs = (dtSeconds * 1000f).toLong()
        clockMs += dtMs
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            if (clockMs - p.startMs >= p.lifeMs) {
                iter.remove()
                continue
            }
            p.vy += PARTICLE_GRAVITY * dtSeconds
            p.x += p.vx * dtSeconds
            p.y += p.vy * dtSeconds
        }
        flashes.removeAll { it.sheet.info.isFinished(it.tag, clockMs - it.startMs) }
        popups.removeAll { clockMs - it.startMs >= POPUP_MS }
    }

    fun clear() {
        flashes.clear()
        particles.clear()
        popups.clear()
        shakeUntilMs = 0L
    }

    /**
     * Spawns the effects for [entity] just cut by a slash along ([dirX], [dirY]); [points]
     * is what it scored, null for a bomb.
     */
    fun onHit(entity: Entity, dirX: Float, dirY: Float, points: Int?) {
        val angle = Math.toDegrees(atan2(dirY, dirX).toDouble()).toFloat()
        flashes += Flash(sprites.slashHit, "hit", entity.x, entity.y, angle, clockMs)
        flashes += Flash(sprites.spark, "burst", entity.x, entity.y, 0f, clockMs)
        val colors = when (entity.kind) {
            EntityKind.BYTE_BUG -> BUG_COLORS
            EntityKind.DATA_CORE -> CORE_COLORS
            EntityKind.CORRUPTED_BOMB -> BOMB_COLORS
        }
        val count = when (entity.kind) {
            EntityKind.BYTE_BUG -> 14
            EntityKind.DATA_CORE -> 22
            EntityKind.CORRUPTED_BOMB -> 30
        }
        burst(entity.x, entity.y, dirX, dirY, colors, count, if (entity.kind.isHazard) 260f else 170f)
        if (entity.kind.isHazard) {
            shakeUntilMs = clockMs + SHAKE_MS
        }
        if (points != null) {
            popups += Popup("+$points", entity.x, entity.y - entity.radius, colors[0], clockMs)
        }
    }

    private fun burst(x: Float, y: Float, dirX: Float, dirY: Float, colors: IntArray, count: Int, speed: Float) {
        repeat(count) {
            if (particles.size >= GameConfig.Caps.MAX_PARTICLES) return
            val a = random.nextFloat() * TWO_PI
            val s = speed * (0.35f + random.nextFloat() * 0.65f)
            // Debris is thrown mostly along the swing.
            particles += Particle(
                x, y,
                cos(a) * s + dirX * speed * 0.5f,
                sin(a) * s + dirY * speed * 0.5f - 60f,
                colors[random.nextInt(colors.size)],
                if (random.nextFloat() < 0.3f) 3f else 2f,
                (PARTICLE_MS * (0.6f + random.nextFloat() * 0.4f)).toLong(),
                clockMs,
            )
        }
    }

    /** Current shake offset in game pixels, for the frame blit. */
    fun shakeX(): Float = shake(0)

    fun shakeY(): Float = shake(1)

    private fun shake(axis: Int): Float {
        val left = shakeUntilMs - clockMs
        if (left <= 0) return 0f
        val strength = SHAKE_PX * left / SHAKE_MS
        val wobble = sin((clockMs / 16 + axis * 3) * 2.1f)
        return floor(wobble * strength)
    }

    fun draw(canvas: Canvas) {
        for (p in particles) {
            val t = (clockMs - p.startMs).toFloat() / p.lifeMs
            pixelPaint.color = p.color
            pixelPaint.alpha = (255 * (1f - t * t)).toInt().coerceIn(0, 255)
            val x = floor(p.x)
            val y = floor(p.y)
            canvas.drawRect(x, y, x + p.size, y + p.size, pixelPaint)
        }
        for (f in flashes) {
            f.sheet.drawTag(canvas, f.tag, clockMs - f.startMs, f.x, f.y, spritePaint, loop = false, rotationDeg = f.rotation)
        }
        for (p in popups) {
            val t = (clockMs - p.startMs).toFloat() / POPUP_MS
            val y = floor(p.y - POPUP_RISE * t)
            val alpha = if (t < 0.6f) 255 else (255 * (1f - (t - 0.6f) / 0.4f)).toInt().coerceIn(0, 255)
            popupShadow.alpha = alpha
            popupPaint.color = p.color
            popupPaint.alpha = alpha
            canvas.drawText(p.text, p.x + 1f, y + 1f, popupShadow)
            canvas.drawText(p.text, p.x, y, popupPaint)
        }
    }

    private companion object {
        const val TWO_PI = (Math.PI * 2).toFloat()
        const val PARTICLE_GRAVITY = 420f
        const val PARTICLE_MS = 650L
        const val POPUP_MS = 700L
        const val POPUP_RISE = 28f
        const val SHAKE_MS = 320L
        const val SHAKE_PX = 5f

        val BUG_COLORS = intArrayOf(Palette.CYAN, 0xFF9AFBFF.toInt(), Palette.VIOLET, Palette.WHITE)
        val CORE_COLORS = intArrayOf(Palette.VIOLET, Palette.MAGENTA, Palette.CYAN, Palette.WHITE)
        val BOMB_COLORS = intArrayOf(Palette.HAZARD, Palette.SPARK, 0xFFFF2B4A.toInt(), Palette.GREY)
    }
}
