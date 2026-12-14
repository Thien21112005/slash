package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import androidx.core.graphics.createBitmap
import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.GameWorld
import io.github.thien21112005.slash.core.TrackingStatus
import io.github.thien21112005.slash.core.Vec2
import io.github.thien21112005.slash.core.Viewport
import io.github.thien21112005.slash.core.hand.CameraFit

/**
 * Draws the game into a fixed 360x640 bitmap, then scales it to the screen with
 * nearest-neighbor filtering so pixel art stays crisp. With the camera on, the camera
 * image covers the whole screen under a dark tint and the game frame is transparent.
 * Layer order: camera or backdrop, entities, effects, trail, HUD, blade.
 */
class GameRenderer(context: Context, buttons: HudButtons) {

    private val frame: Bitmap = createBitmap(GameConfig.WIDTH, GameConfig.HEIGHT)
    private val frameCanvas = Canvas(frame)

    /** Where the frame sits on screen. Written on the UI thread, read by input and the loop. */
    @Volatile
    var viewport: Viewport? = null
        private set
    private val destination = RectF()
    private val cameraDestination = RectF()
    private var screenWidth = 0
    private var screenHeight = 0

    private val sprites = Sprites(context.assets)
    val trail = TrailRenderer(sprites)
    private val entities = EntityRenderer(sprites)
    val effects = EffectRenderer(sprites)
    private val hud = HudRenderer(context, sprites, buttons)
    val blade = BladeRenderer(context, sprites)
    private val debugOverlay = DebugOverlayRenderer(context)

    private val blitPaint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
        isDither = false
    }
    private val gridPaint = Paint().apply {
        color = Palette.CYAN
        alpha = CAMERA_GRID_ALPHA
        strokeWidth = 1f
    }
    private val tintPaint = Paint().apply {
        color = Palette.BG
        alpha = CAMERA_TINT_ALPHA
    }
    private val borderPaint = Paint().apply {
        color = Palette.MAGENTA
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }

    fun onScreenSizeChanged(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        viewport = Viewport.fit(width, height)
    }

    /** How a camera image of this size is placed to cover the screen, or null before layout. */
    fun cameraFit(imageWidth: Int, imageHeight: Int): CameraFit? =
        if (screenWidth == 0 || screenHeight == 0) {
            null
        } else {
            CameraFit.cover(imageWidth, imageHeight, screenWidth, screenHeight)
        }

    fun draw(
        screen: Canvas,
        world: GameWorld,
        nowMs: Long,
        handStatus: TrackingStatus,
        handTip: Vec2?,
        handGrip: Vec2?,
        debug: DebugReadout?,
        camera: Bitmap?,
    ) {
        if (camera != null) {
            frameCanvas.drawColor(0, PorterDuff.Mode.CLEAR)
            drawCameraGrid(frameCanvas)
        } else {
            drawBackground(frameCanvas)
        }
        entities.draw(frameCanvas, world.entities)
        effects.draw(frameCanvas)
        trail.draw(frameCanvas, nowMs)
        hud.draw(frameCanvas, world, nowMs)
        blade.draw(frameCanvas, handStatus, handTip, handGrip, nowMs)
        effects.drawOverlays(frameCanvas)
        if (debug != null) debugOverlay.draw(frameCanvas, debug)

        screen.drawColor(Palette.BG)
        if (camera != null) drawCamera(screen, camera)
        val vp = viewport ?: return
        val dx = vp.offsetX + effects.shakeX() * vp.scale
        val dy = vp.offsetY + effects.shakeY() * vp.scale
        destination.set(dx, dy, dx + vp.width, dy + vp.height)
        screen.drawBitmap(frame, null, destination, blitPaint)
    }

    private fun drawCamera(screen: Canvas, camera: Bitmap) {
        val fit = cameraFit(camera.width, camera.height) ?: return
        cameraDestination.set(fit.offsetX, fit.offsetY, fit.offsetX + fit.width, fit.offsetY + fit.height)
        screen.drawBitmap(camera, null, cameraDestination, blitPaint)
        screen.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), tintPaint)
    }

    /** A faint grid and border over the camera keep the play area readable. */
    private fun drawCameraGrid(c: Canvas) {
        drawGrid(c)
    }

    /** Without the camera, the drawn cyberspace backdrop fills the frame. */
    private fun drawBackground(c: Canvas) {
        c.drawColor(Palette.BG)
        sprites.background.draw(c, 0, GameConfig.WIDTH / 2f, GameConfig.HEIGHT / 2f, blitPaint)
    }

    private fun drawGrid(c: Canvas) {
        val w = GameConfig.WIDTH.toFloat()
        val h = GameConfig.HEIGHT.toFloat()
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
        const val CAMERA_GRID_ALPHA = 16
        const val CAMERA_TINT_ALPHA = 110
    }
}
