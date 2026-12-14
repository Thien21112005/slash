package io.github.thien21112005.slash.game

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
class EffectRenderer(private val sprites: Sprites) {

    private class Flash(val sheet: SpriteSheet, val tag: String, val x: Float, val y: Float, val rotation: Float, val startMs: Long)

    private class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        val color: Int, val size: Float, val lifeMs: Long, val startMs: Long,
    )

    private class Popup(val text: String, val x: Float, val y: Float, val color: PixelDigits.Color, val startMs: Long)

    /** A word banner; [suffix] is drawn after it in pink digits (the combo multiplier). */
    private class Banner(val tag: String, val x: Float, val y: Float, val suffix: String?, val startMs: Long)

    private val flashes = ArrayList<Flash>()
    private val banners = ArrayList<Banner>()
    private val particles = ArrayList<Particle>()
    private val popups = ArrayList<Popup>()
    private val random = Random(System.nanoTime())

    private var clockMs = 0L
    private var shakeUntilMs = 0L
    private var whiteFlashAtMs = Long.MIN_VALUE
    private var hurtAtMs = Long.MIN_VALUE

    private val spritePaint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }
    private val pixelPaint = Paint().apply { isAntiAlias = false }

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
        banners.removeAll { clockMs - it.startMs >= sprites.banners.info.durationMs(it.tag) + BANNER_HOLD_MS }
    }

    fun clear() {
        flashes.clear()
        particles.clear()
        popups.clear()
        banners.clear()
        shakeUntilMs = 0L
        whiteFlashAtMs = Long.MIN_VALUE
        hurtAtMs = Long.MIN_VALUE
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
            whiteFlashAtMs = clockMs
            hurtAtMs = clockMs
        }
        if (entity.kind == EntityKind.DATA_CORE) {
            flashes += Flash(sprites.shockwave, "ring", entity.x, entity.y, 0f, clockMs)
        }
        if (points != null) {
            val color = if (entity.kind == EntityKind.DATA_CORE) PixelDigits.Color.PINK else PixelDigits.Color.GOLD
            popups += Popup("+$points", entity.x, entity.y - entity.radius, color, clockMs)
        }
    }

    /** Several targets cut in one swing: DOUBLE, TRIPLE, then MULTI, near the last one. */
    fun onMultiSlash(count: Int, x: Float, y: Float) {
        val tag = when (count) {
            2 -> "double"
            3 -> "triple"
            else -> "multi"
        }
        // One banner per swing: a bigger count replaces the smaller one.
        banners.removeAll { it.tag == "double" || it.tag == "triple" || it.tag == "multi" }
        banners += Banner(tag, clampX(x), (y - 44f).coerceAtLeast(BANNER_TOP), null, clockMs)
        flashes += Flash(sprites.shockwave, "ring", x, y, 0f, clockMs)
    }

    /** The multiplier went up. */
    fun onComboUp(multiplier: Int) {
        banners.removeAll { it.tag == "combo" }
        banners += Banner("combo", GameConfig.WIDTH / 2f - 14f, COMBO_Y, "x$multiplier", clockMs)
    }

    /** A regular target fell off the bottom. */
    fun onMiss(x: Float) {
        banners += Banner("miss", clampX(x), GameConfig.HEIGHT - MISS_BOTTOM, null, clockMs)
    }

    private fun clampX(x: Float): Float = x.coerceIn(BANNER_HALF_WIDTH, GameConfig.WIDTH - BANNER_HALF_WIDTH)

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

    /** Full-frame flashes, drawn over everything else in the frame. */
    fun drawOverlays(canvas: Canvas) {
        val w = GameConfig.WIDTH.toFloat()
        val h = GameConfig.HEIGHT.toFloat()
        val sinceHurt = clockMs - hurtAtMs
        if (hurtAtMs != Long.MIN_VALUE && sinceHurt < HURT_MS) {
            // A red pixel frame around the screen, three bands, fading out.
            val fade = 1f - sinceHurt.toFloat() / HURT_MS
            for ((band, alpha) in HURT_BANDS.withIndex()) {
                pixelPaint.color = HURT_RED
                pixelPaint.alpha = (alpha * fade).toInt()
                val inset = band * HURT_BAND
                canvas.drawRect(inset, inset, w - inset, inset + HURT_BAND, pixelPaint)
                canvas.drawRect(inset, h - inset - HURT_BAND, w - inset, h - inset, pixelPaint)
                canvas.drawRect(inset, inset + HURT_BAND, inset + HURT_BAND, h - inset - HURT_BAND, pixelPaint)
                canvas.drawRect(w - inset - HURT_BAND, inset + HURT_BAND, w - inset, h - inset - HURT_BAND, pixelPaint)
            }
        }
        val sinceFlash = clockMs - whiteFlashAtMs
        if (whiteFlashAtMs != Long.MIN_VALUE && sinceFlash < WHITE_FLASH_MS) {
            pixelPaint.color = Palette.WHITE
            pixelPaint.alpha = (WHITE_FLASH_ALPHA * (1f - sinceFlash.toFloat() / WHITE_FLASH_MS)).toInt()
            canvas.drawRect(0f, 0f, w, h, pixelPaint)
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
        for (b in banners) {
            val sheet = sprites.banners
            val age = clockMs - b.startMs
            val total = sheet.info.durationMs(b.tag)
            val alpha = if (age <= total) 255 else (255 * (1f - (age - total).toFloat() / BANNER_HOLD_MS)).toInt().coerceIn(0, 255)
            // Banners float up a little while they hold.
            val y = floor(b.y - (age.coerceAtMost(total + BANNER_HOLD_MS) * BANNER_RISE / (total + BANNER_HOLD_MS)))
            sheet.drawTag(canvas, b.tag, age, b.x, y, spritePaint, loop = false, alpha = alpha)
            if (b.suffix != null) {
                sprites.bigDigits.draw(canvas, b.suffix, b.x + 34f, y, PixelDigits.Color.PINK, spritePaint, PixelDigits.Align.LEFT, alpha)
            }
        }
        for (p in popups) {
            val t = (clockMs - p.startMs).toFloat() / POPUP_MS
            // Pops in at double size, then rises and fades.
            val scale = if (t < POP_FRACTION) 2 else 1
            val y = floor(p.y - POPUP_RISE * t)
            val alpha = if (t < 0.6f) 255 else (255 * (1f - (t - 0.6f) / 0.4f)).toInt().coerceIn(0, 255)
            sprites.digits.draw(canvas, p.text, p.x, y, p.color, spritePaint, alpha = alpha, scale = scale)
        }
    }

    private companion object {
        const val TWO_PI = (Math.PI * 2).toFloat()
        const val PARTICLE_GRAVITY = 420f
        const val PARTICLE_MS = 650L
        const val POPUP_MS = 700L
        const val POPUP_RISE = 28f
        const val POP_FRACTION = 0.12f
        const val BANNER_HOLD_MS = 450L
        const val WHITE_FLASH_MS = 160L
        const val WHITE_FLASH_ALPHA = 170
        const val HURT_MS = 500L
        const val HURT_BAND = 6f
        val HURT_BANDS = intArrayOf(150, 90, 40)
        const val HURT_RED = 0xFFFF2B4A.toInt()
        const val BANNER_RISE = 10f
        const val BANNER_HALF_WIDTH = 64f
        const val BANNER_TOP = 70f
        const val COMBO_Y = 96f
        const val MISS_BOTTOM = 80f
        const val SHAKE_MS = 320L
        const val SHAKE_PX = 5f

        val BUG_COLORS = intArrayOf(Palette.CYAN, 0xFF9AFBFF.toInt(), Palette.VIOLET, Palette.WHITE)
        val CORE_COLORS = intArrayOf(Palette.VIOLET, Palette.MAGENTA, Palette.CYAN, Palette.WHITE)
        val BOMB_COLORS = intArrayOf(Palette.HAZARD, Palette.SPARK, 0xFFFF2B4A.toInt(), Palette.GREY)
    }
}
