package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import io.github.thien21112005.slash.R
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.GameWorld
import io.github.thien21112005.slash.core.system.Phase

/**
 * Score top-left, lives top-right (doc §05.2.C), and centered prompts for the run phases.
 * The playfield center stays clear while playing.
 */
class HudRenderer(context: Context) {

    private val scoreLabel = context.getString(R.string.hud_score)
    private val tagline = context.getString(R.string.tagline)
    private val promptStart = context.getString(R.string.prompt_start)
    private val promptPaused = context.getString(R.string.prompt_paused)
    private val promptResume = context.getString(R.string.prompt_resume)
    private val promptGameOver = context.getString(R.string.prompt_game_over)
    private val promptRestart = context.getString(R.string.prompt_restart)

    private val heart = PixelSprite(
        listOf(
            ".mm.mm.",
            "mmmmmmm",
            "mmmmmmm",
            ".mmmmm.",
            "..mmm..",
            "...m...",
        ),
        mapOf('m' to Palette.MAGENTA),
    )
    private val heartPaint = Paint().apply { isAntiAlias = false }

    private val scorePaint = text(Palette.TEXT, 12f, Paint.Align.LEFT)
    private val titlePaint = text(Palette.CYAN, 32f, Paint.Align.CENTER)
    private val taglinePaint = text(Palette.MAGENTA, 10f, Paint.Align.CENTER)
    private val headlinePaint = text(Palette.HAZARD, 24f, Paint.Align.CENTER)
    private val bodyPaint = text(Palette.TEXT, 12f, Paint.Align.CENTER)
    private val promptPaint = text(Palette.CYAN, 12f, Paint.Align.CENTER)
    private val dimPaint = Paint().apply { color = Palette.BG }

    fun draw(canvas: Canvas, world: GameWorld, nowMs: Long) {
        val w = GameConfig.WIDTH.toFloat()
        val h = GameConfig.HEIGHT.toFloat()

        if (world.phase != Phase.READY) {
            canvas.drawText("$scoreLabel ${world.score.score}", MARGIN, MARGIN + 10f, scorePaint)
            drawLives(canvas, world.lives.lives, world.lives.max, w)
        }

        val blinkOn = (nowMs / BLINK_MS) % 2 == 0L
        when (world.phase) {
            Phase.READY -> {
                canvas.drawText(TITLE, w / 2f, h / 2f - 8f, titlePaint)
                canvas.drawText(tagline, w / 2f, h / 2f + 14f, taglinePaint)
                if (blinkOn) canvas.drawText(promptStart, w / 2f, h / 2f + 52f, promptPaint)
            }
            Phase.PAUSED -> {
                dim(canvas, w, h)
                canvas.drawText(promptPaused, w / 2f, h / 2f, headlinePaint)
                if (blinkOn) canvas.drawText(promptResume, w / 2f, h / 2f + 28f, promptPaint)
            }
            Phase.OVER -> {
                dim(canvas, w, h)
                canvas.drawText(promptGameOver, w / 2f, h / 2f - 12f, headlinePaint)
                canvas.drawText("$scoreLabel ${world.score.score}", w / 2f, h / 2f + 12f, bodyPaint)
                if (blinkOn) canvas.drawText(promptRestart, w / 2f, h / 2f + 44f, promptPaint)
            }
            Phase.PLAYING -> Unit
        }
    }

    private fun drawLives(canvas: Canvas, lives: Int, max: Int, width: Float) {
        val step = heart.width + 4f
        var cx = width - MARGIN - heart.width / 2f
        for (i in max - 1 downTo 0) {
            val filled = i < lives
            heart.draw(
                canvas, cx, MARGIN + heart.height / 2f, heartPaint,
                tint = if (filled) null else Palette.GREY,
                alpha = if (filled) 255 else EMPTY_HEART_ALPHA,
            )
            cx -= step
        }
    }

    private fun dim(canvas: Canvas, w: Float, h: Float) {
        dimPaint.alpha = DIM_ALPHA
        canvas.drawRect(0f, 0f, w, h, dimPaint)
    }

    private fun text(color: Int, size: Float, align: Paint.Align) = Paint().apply {
        this.color = color
        textSize = size
        typeface = Typeface.MONOSPACE
        textAlign = align
        isAntiAlias = false
    }

    private companion object {
        const val TITLE = "SLASH.exe"
        const val MARGIN = 8f
        const val BLINK_MS = 500L
        const val DIM_ALPHA = 150
        const val EMPTY_HEART_ALPHA = 120
    }
}
