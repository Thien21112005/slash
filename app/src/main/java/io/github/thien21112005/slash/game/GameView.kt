package io.github.thien21112005.slash.game

import android.content.Context
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.view.SurfaceView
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
}
