package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import io.github.thien21112005.slash.R
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.GameWorld
import io.github.thien21112005.slash.core.system.Phase
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Pixel-art HUD (doc §05.2.C): score top-left, hearts top-right, buttons on the bottom
 * row, and framed panels for the title, pause and game over screens. The playfield
 * center stays clear while playing.
 */
class HudRenderer(context: Context, private val sprites: Sprites, private val buttons: HudButtons) {

    private val scoreLabel = context.getString(R.string.hud_score)
    private val accuracyLabel = context.getString(R.string.hud_accuracy)
    private val streakLabel = context.getString(R.string.hud_streak)
    private val bestStreakLabel = context.getString(R.string.hud_best_streak)
    private val tagline = context.getString(R.string.tagline)
    private val promptStart = context.getString(R.string.prompt_start)
    private val promptPaused = context.getString(R.string.prompt_paused)
    private val promptResume = context.getString(R.string.prompt_resume)
    private val promptGameOver = context.getString(R.string.prompt_game_over)
    private val promptRestart = context.getString(R.string.prompt_restart)
    private val cameraHint = context.getString(R.string.hint_camera)

    private val spritePaint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
    }
    private val labelPaint = PixelFont.paint(context, Palette.GREY)
    private val centerLabelPaint = PixelFont.paint(context, Palette.GREY, align = Paint.Align.CENTER)
    private val taglinePaint = PixelFont.paint(context, Palette.MAGENTA, align = Paint.Align.CENTER)
    private val headlinePaint = PixelFont.paint(context, Palette.HAZARD, PixelFont.LARGE, Paint.Align.CENTER)
    private val bodyPaint = PixelFont.paint(context, Palette.TEXT, align = Paint.Align.CENTER)
    private val promptPaint = PixelFont.paint(context, Palette.CYAN, align = Paint.Align.CENTER)
    private val hintPaint = PixelFont.paint(context, Palette.GREY, align = Paint.Align.CENTER)
    private val fillPaint = Paint().apply { isAntiAlias = false }

    // Heart break animation: when each heart was lost, or -1 while it is full.
    private val heartLostAt = LongArray(GameConfig.Lives.START) { -1L }
    private var shownLives = GameConfig.Lives.START

    fun draw(canvas: Canvas, world: GameWorld, nowMs: Long) {
        val w = GameConfig.WIDTH.toFloat()
        val h = GameConfig.HEIGHT.toFloat()

        trackHearts(world.lives.lives, nowMs)
        if (world.phase != Phase.READY) {
            drawScore(canvas, world.score.score)
            drawHearts(canvas, world.lives.max, nowMs)
            drawStreak(canvas, world.combo.streak, world.combo.multiplier)
        }

        val blinkOn = (nowMs / BLINK_MS) % 2 == 0L
        when (world.phase) {
            Phase.READY -> {
                sprites.logo.drawTag(canvas, "glitch", nowMs, w / 2f, h * 0.36f, spritePaint)
                canvas.drawText(tagline, w / 2f, h * 0.36f + 52f, taglinePaint)
                if (blinkOn) canvas.drawText(promptStart, w / 2f, h * 0.58f, promptPaint)
                if (!buttons.cameraOn) canvas.drawText(cameraHint, w / 2f, buttons.top - 16f, hintPaint)
            }
            Phase.PAUSED -> {
                dim(canvas, w, h)
                panel(canvas, w / 2f, h / 2f, PANEL_WIDTH, 120f, Palette.CYAN)
                canvas.drawText(promptPaused, w / 2f, h / 2f - 4f, headlinePaint)
                if (blinkOn) canvas.drawText(promptResume, w / 2f, h / 2f + 32f, promptPaint)
            }
            Phase.OVER -> {
                dim(canvas, w, h)
                panel(canvas, w / 2f, h / 2f, PANEL_WIDTH, 200f, Palette.HAZARD)
                canvas.drawText(promptGameOver, w / 2f, h / 2f - 56f, headlinePaint)
                canvas.drawText(scoreLabel, w / 2f, h / 2f - 30f, bodyPaint)
                sprites.bigDigits.draw(canvas, world.score.score.toString(), w / 2f, h / 2f - 10f, PixelDigits.Color.GOLD, spritePaint)
                val accuracy = (world.score.accuracy * 100f).roundToInt()
                canvas.drawText("$accuracyLabel $accuracy%", w / 2f, h / 2f + 22f, bodyPaint)
                canvas.drawText("$bestStreakLabel ${world.combo.bestStreak}", w / 2f, h / 2f + 44f, bodyPaint)
                if (blinkOn) canvas.drawText(promptRestart, w / 2f, h / 2f + 80f, promptPaint)
            }
            Phase.COUNTDOWN -> {
                // 3, 2, 1: each number plays through its second.
                val left = world.countdownSec
                val number = ceil(left).toInt().coerceIn(1, 3)
                val intoSecond = ((number - left) * 1000f).toLong()
                sprites.countdown.drawTag(canvas, number.toString(), intoSecond, w / 2f, h * 0.42f, spritePaint, loop = false)
            }
            Phase.PLAYING -> {
                val sinceGo = (world.elapsedSec * 1000f).toLong()
                if (!sprites.countdown.info.isFinished("go", sinceGo)) {
                    sprites.countdown.drawTag(canvas, "go", sinceGo, w / 2f, h * 0.42f, spritePaint, loop = false)
                }
            }
        }
        drawButtons(canvas)
    }

    private fun drawScore(canvas: Canvas, score: Int) {
        canvas.drawText(scoreLabel, MARGIN, 20f, labelPaint)
        sprites.bigDigits.draw(canvas, score.toString(), MARGIN, 40f, PixelDigits.Color.GOLD, spritePaint, PixelDigits.Align.LEFT)
    }

    /** Streak top center once it reaches 2, with the multiplier beside it. */
    private fun drawStreak(canvas: Canvas, streak: Int, multiplier: Int) {
        if (streak < 2) return
        val cx = GameConfig.WIDTH / 2f
        canvas.drawText(streakLabel, cx, 20f, centerLabelPaint)
        val digits = streak.toString()
        sprites.bigDigits.draw(canvas, digits, cx, 40f, PixelDigits.Color.ICE, spritePaint)
        if (multiplier > 1) {
            val right = cx + sprites.bigDigits.width(digits) / 2f + 3f
            sprites.digits.draw(canvas, "x$multiplier", right, 46f, PixelDigits.Color.PINK, spritePaint, PixelDigits.Align.LEFT)
        }
    }

    private fun trackHearts(lives: Int, nowMs: Long) {
        if (lives > shownLives) heartLostAt.fill(-1L)
        for (i in lives until shownLives) if (i in heartLostAt.indices) heartLostAt[i] = nowMs
        shownLives = lives
    }

    private fun drawHearts(canvas: Canvas, max: Int, nowMs: Long) {
        val sheet = sprites.heart
        val size = sheet.frameWidth * HEART_SCALE
        var cx = GameConfig.WIDTH - MARGIN - size / 2f
        val cy = MARGIN + sheet.frameHeight * HEART_SCALE / 2f
        for (i in max - 1 downTo 0) {
            val lostAt = heartLostAt.getOrElse(i) { -1L }
            when {
                lostAt < 0 -> sheet.drawTag(canvas, "full", nowMs + i * 120L, cx, cy, spritePaint, scale = HEART_SCALE)
                sheet.info.isFinished("break", nowMs - lostAt) ->
                    sheet.drawTag(canvas, "empty", 0, cx, cy, spritePaint, scale = HEART_SCALE)
                else -> sheet.drawTag(canvas, "break", nowMs - lostAt, cx, cy, spritePaint, loop = false, scale = HEART_SCALE)
            }
            cx -= size + 4f
        }
    }

    private fun drawButtons(canvas: Canvas) {
        for (button in HudButton.entries) {
            if (!buttons.isVisible(button)) continue
            val size = HudButtons.SIZE
            val left = buttons.left(button)
            val top = buttons.top
            val pressed = buttons.pressed == button
            frame(canvas, left, top, size, size, if (pressed) Palette.MAGENTA else Palette.CYAN, pressed)
            val icon = when (button) {
                HudButton.CAMERA -> if (buttons.cameraOn) "camera-on" else "camera-off"
                HudButton.SWITCH_LENS -> "switch"
                HudButton.PAUSE -> if (buttons.paused) "play" else "pause"
            }
            val shift = if (pressed) 1f else 0f
            sprites.icons.drawTag(canvas, icon, 0, left + size / 2f + shift, top + size / 2f + shift, spritePaint, scale = 2f)
        }
    }

    /** A centered framed panel. */
    private fun panel(canvas: Canvas, cx: Float, cy: Float, width: Float, height: Float, accent: Int) {
        frame(canvas, cx - width / 2f, cy - height / 2f, width, height, accent, pressed = false)
    }

    /** A dark box with a 2 px border whose corners are notched, like a pixel window. */
    private fun frame(canvas: Canvas, left: Float, top: Float, width: Float, height: Float, accent: Int, pressed: Boolean) {
        val right = left + width
        val bottom = top + height
        fillPaint.color = if (pressed) Palette.PANEL_PRESSED else Palette.BG
        fillPaint.alpha = PANEL_ALPHA
        canvas.drawRect(left + 2f, top + 2f, right - 2f, bottom - 2f, fillPaint)
        fillPaint.color = accent
        fillPaint.alpha = 255
        canvas.drawRect(left + 4f, top, right - 4f, top + 2f, fillPaint)
        canvas.drawRect(left + 4f, bottom - 2f, right - 4f, bottom, fillPaint)
        canvas.drawRect(left, top + 4f, left + 2f, bottom - 4f, fillPaint)
        canvas.drawRect(right - 2f, top + 4f, right, bottom - 4f, fillPaint)
        canvas.drawRect(left + 2f, top + 2f, left + 4f, top + 4f, fillPaint)
        canvas.drawRect(right - 4f, top + 2f, right - 2f, top + 4f, fillPaint)
        canvas.drawRect(left + 2f, bottom - 4f, left + 4f, bottom - 2f, fillPaint)
        canvas.drawRect(right - 4f, bottom - 4f, right - 2f, bottom - 2f, fillPaint)
        // A darker inner line gives the border some depth.
        fillPaint.color = Palette.VIOLET
        fillPaint.alpha = INNER_ALPHA
        canvas.drawRect(left + 4f, top + 4f, right - 4f, top + 5f, fillPaint)
        canvas.drawRect(left + 4f, top + 5f, left + 5f, bottom - 4f, fillPaint)
    }

    private fun dim(canvas: Canvas, w: Float, h: Float) {
        fillPaint.color = Palette.BG
        fillPaint.alpha = DIM_ALPHA
        canvas.drawRect(0f, 0f, w, h, fillPaint)
    }

    private companion object {
        const val MARGIN = 8f
        const val BLINK_MS = 500L
        const val DIM_ALPHA = 140
        const val PANEL_ALPHA = 225
        const val INNER_ALPHA = 140
        const val PANEL_WIDTH = 260f
        const val HEART_SCALE = 2f
    }
}
