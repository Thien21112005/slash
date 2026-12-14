package io.github.thien21112005.slash.game

import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import io.github.thien21112005.slash.core.GameWorld
import io.github.thien21112005.slash.core.Viewport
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

    fun onScreenSizeChanged(width: Int, height: Int) {
        renderer.onScreenSizeChanged(width, height)
    }

    /** Called when the loop has stopped (app in background): never resume mid-swing. */
    fun onLoopStopped() {
        world.pause()
        renderer.trail.clear()
        input.clear()
    }

    override fun update(dtSeconds: Float) {
        input.drain { command ->
            when (command) {
                is InputCommand.Slash -> {
                    renderer.trail.add(command.event)
                    world.onSlash(command.event)
                }
                InputCommand.Tap -> if (world.phase == Phase.PAUSED) world.resume() else world.startOrRestart()
            }
        }
        world.update(dtSeconds)
    }

    override fun draw(canvas: Canvas) {
        renderer.draw(canvas, world, SystemClock.uptimeMillis())
    }
}
