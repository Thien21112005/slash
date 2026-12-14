package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.GameWorld
import io.github.thien21112005.slash.core.TrackingStatus
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.Viewport

/**
 * Draws the game into a fixed 360x640 bitmap, then scales it to the screen with
 * nearest-neighbor filtering so pixel art stays crisp. Layer order: background,
 * entities, trail, HUD, hand cursor.
 */
class GameRenderer(context: Context) {

    private val frame: Bitmap = createBitmap(GameConfig.WIDTH, GameConfig.HEIGHT)
    private val frameCanvas = Canvas(frame)

    /** Where the frame sits on screen. Written on the UI thread, read by input and the loop. */
    @Volatile
    var viewport: Viewport? = null
        private set
    private val destination = RectF()

    val trail = TrailRenderer()
    private val entities = EntityRenderer()
    private val hud = HudRenderer(context)
    private val cursorRenderer = HandCursorRenderer(context)
    private val debugOverlay = DebugOverlayRenderer()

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

    fun onScreenSizeChanged(width: Int, height: Int) {
        viewport = Viewport.fit(width, height)
    }

    fun draw(
        screen: Canvas,
        world: GameWorld,
        nowMs: Long,
        handStatus: TrackingStatus,
        handCursor: Vec2?,
        debug: DebugReadout?,
    ) {
        drawBackground(frameCanvas)
        entities.draw(frameCanvas, world.entities)
        trail.draw(frameCanvas, nowMs)
        hud.draw(frameCanvas, world, nowMs)
        cursorRenderer.draw(frameCanvas, handStatus, handCursor)
        if (debug != null) debugOverlay.draw(frameCanvas, debug)

        screen.drawColor(Palette.BG)
        val vp = viewport ?: return
        destination.set(vp.offsetX, vp.offsetY, vp.offsetX + vp.width, vp.offsetY + vp.height)
        screen.drawBitmap(frame, null, destination, blitPaint)
    }

    private fun drawBackground(c: Canvas) {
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
    }

    private companion object {
        const val GRID_STEP = 32f
    }
}
