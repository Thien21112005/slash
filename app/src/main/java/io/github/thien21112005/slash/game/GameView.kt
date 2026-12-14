package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.core.view.ViewCompat
import io.github.thien21112005.slash.core.hand.HandFeed
import io.github.thien21112005.slash.frame.FrameExchange
import io.github.thien21112005.slash.input.InputQueue
import io.github.thien21112005.slash.input.TouchSlashInput

/**
 * Hosts the game loop. The loop runs only while the surface exists, so it stops
 * automatically when the app goes to the background; the run is paused then.
 */
class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    private val input = InputQueue()
    private val buttons = HudButtons()
    private val screen = GameScreen(context, input, buttons)
    private var loop: GameLoop? = null

    init {
        holder.addCallback(this)
        isFocusable = true
        setOnTouchListener(TouchSlashInput(input, buttons) { screen.viewport })
    }

    /** Where hand positions come from; [io.github.thien21112005.slash.core.hand.NoHandFeed] when off. */
    var handFeed: HandFeed
        get() = screen.handFeed
        set(value) {
            screen.handFeed = value
        }

    /** Camera frames drawn full screen behind the game while the camera is on. */
    var cameraFrames: FrameExchange?
        get() = screen.cameraFrames
        set(value) {
            screen.cameraFrames = value
        }

    /** Receives the camera and lens buttons; called on the game loop thread. */
    var cameraControls: CameraControls?
        get() = screen.cameraControls
        set(value) {
            screen.cameraControls = value
        }

    override fun performClick(): Boolean = super.performClick()

    /**
     * Swipes that start at a screen edge would trigger the system back gesture and leave
     * the game. Android lets an app take back at most 200 dp of each edge, so keep the band
     * around the middle of the screen, where most slashes cross the edges.
     */
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (!changed) return
        val band = (EDGE_EXCLUSION_DP * resources.displayMetrics.density).toInt()
        val centerY = (bottom - top) / 2
        val rect = Rect(0, centerY - band / 2, right - left, centerY + band / 2)
        ViewCompat.setSystemGestureExclusionRects(this, listOf(rect))
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        loop = GameLoop(holder, screen).also { it.start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        screen.onScreenSizeChanged(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        loop?.stopAndJoin()
        loop = null
        // The loop thread has stopped, so touching the world from here is safe.
        screen.onLoopStopped()
    }

    private companion object {
        const val EDGE_EXCLUSION_DP = 200
    }
}
