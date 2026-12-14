package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import io.github.thien21112005.slash.R
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Viewport

/**
 * Draws the game into a fixed 640x360 bitmap, then scales it to the screen with
 * nearest-neighbor filtering so pixel art stays crisp.
 *
 * M0: draws the empty playfield only, to verify scaling and letterboxing.
 */
class GameRenderer(context: Context) {

    private val frame: Bitmap = createBitmap(GameConfig.WIDTH, GameConfig.HEIGHT)
    private val frameCanvas = Canvas(frame)
    private val tagline = context.getString(R.string.tagline)

    @Volatile
    private var viewport: Viewport? = null
    private val destination = RectF()

    private val blitPaint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
        isDither = false
    }
    private val gridPaint = Paint().apply {
        color = Palette.CYAN
        alpha = 30
        strokeWidth = 1f
    }
    private val borderPaint = Paint().apply {
        color = Palette.MAGENTA
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val titlePaint = textPaint(Palette.CYAN, 32f)
    private val taglinePaint = textPaint(Palette.MAGENTA, 10f)

    fun onScreenSizeChanged(width: Int, height: Int) {
        viewport = Viewport.fit(width, height)
    }

    fun update(dtSeconds: Float) {
        // Gameplay systems are ticked here from M1 onward.
    }

    fun draw(screen: Canvas) {
        drawPlayfield(frameCanvas)

        screen.drawColor(Palette.BG)
        val vp = viewport ?: return
        destination.set(vp.offsetX, vp.offsetY, vp.offsetX + vp.width, vp.offsetY + vp.height)
        screen.drawBitmap(frame, null, destination, blitPaint)
    }

    private fun drawPlayfield(c: Canvas) {
        val w = GameConfig.WIDTH.toFloat()
        val h = GameConfig.HEIGHT.toFloat()
        c.drawColor(Palette.BG)

        var x = 0f
        while (x <= w) {
            c.drawLine(x, 0f, x, h, gridPaint)
            x += GRID_STEP
        }
        var y = 0f
        while (y <= h) {
            c.drawLine(0f, y, w, y, gridPaint)
            y += GRID_STEP
        }
        c.drawRect(1f, 1f, w - 1f, h - 1f, borderPaint)

        c.drawText(TITLE, w / 2f, h / 2f, titlePaint)
        c.drawText(tagline, w / 2f, h / 2f + 24f, taglinePaint)
    }

    private fun textPaint(color: Int, size: Float) = Paint().apply {
        this.color = color
        textSize = size
        typeface = Typeface.MONOSPACE
        textAlign = Paint.Align.CENTER
        isAntiAlias = false
    }

    private companion object {
        const val GRID_STEP = 32f
        const val TITLE = "SLASH.exe"
    }
}
