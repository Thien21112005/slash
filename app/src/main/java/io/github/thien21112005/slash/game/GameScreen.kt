package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import io.github.thien21112005.slash.core.GameWorld
import io.github.thien21112005.slash.core.HandSample
import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.core.TrackingStatus
import io.github.thien21112005.slash.core.Viewport
import io.github.thien21112005.slash.core.hand.HandFeed
import io.github.thien21112005.slash.core.hand.NoHandFeed
import io.github.thien21112005.slash.core.hand.SlashDetector
import io.github.thien21112005.slash.core.system.Phase
import io.github.thien21112005.slash.input.InputCommand
import io.github.thien21112005.slash.input.InputQueue

/** What the game loop drives each frame. */
interface LoopTarget {
    fun update(dtSeconds: Float)
    fun draw(canvas: Canvas)
}

/**
 * The playing screen: applies queued input to the [GameWorld] and draws it.
 * [update] and [draw] run on the game loop thread only; input arrives through [input].
 */
class GameScreen(context: Context, private val input: InputQueue) : LoopTarget {

    private val world = GameWorld()
    private val renderer = GameRenderer(context)

    val viewport: Viewport? get() = renderer.viewport

    /** Set from the UI thread; read once per tick by the loop. */
    @Volatile
    var handFeed: HandFeed = NoHandFeed

    // Hand state for this tick, read in update and reused by draw (same thread).
    private var handStatus = TrackingStatus.OFF
    private var hand: HandSample? = null
    private val slashDetector = SlashDetector()

    fun onScreenSizeChanged(width: Int, height: Int) {
        renderer.onScreenSizeChanged(width, height)
    }

    /** Called when the loop has stopped (app in background): never resume mid-swing. */
    fun onLoopStopped() {
        world.pause()
        renderer.trail.clear()
        input.clear()
        slashDetector.reset()
    }

    override fun update(dtSeconds: Float) {
        val feed = handFeed
        handStatus = feed.status
        val previous = hand
        hand = feed.latestSample()
        updateHandSlash(previous, hand)

        input.drain { command ->
            when (command) {
                is InputCommand.Slash -> slash(command.event)
                InputCommand.Tap -> if (world.phase == Phase.PAUSED) world.resume() else world.startOrRestart()
            }
        }
        world.update(dtSeconds)
    }

    /** Hand slashes go through the same path as touch slashes. */
    private fun updateHandSlash(previous: HandSample?, current: HandSample?) {
        if (current == null) {
            slashDetector.reset()
            return
        }
        // The camera is slower than the loop, so the same sample is often read twice.
        if (current.timestampMs == previous?.timestampMs) return
        slashDetector.update(current)?.let(::slash)
    }

    private fun slash(event: SlashEvent) {
        renderer.trail.add(event)
        world.onSlash(event)
    }

    override fun draw(canvas: Canvas) {
        renderer.draw(canvas, world, SystemClock.uptimeMillis(), handStatus, hand)
    }
}
