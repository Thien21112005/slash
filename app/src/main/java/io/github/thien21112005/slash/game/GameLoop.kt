package io.github.thien21112005.slash.game

import android.graphics.Canvas
import android.os.Build
import android.view.SurfaceHolder
import io.github.thien21112005.slash.core.GameConfig

/**
 * Fixed-timestep update with uncapped-but-paced rendering on a dedicated thread.
 * Never waits for hand-tracking inference: tracking results are read as the latest
 * available value each tick (see doc/PLAN.md section 2.5).
 */
class GameLoop(
    private val holder: SurfaceHolder,
    private val renderer: GameRenderer,
) : Thread("game-loop") {

    @Volatile
    private var running = true

    override fun run() {
        val stepNs = 1_000_000_000L / GameConfig.TICK_HZ
        val stepSeconds = stepNs / 1_000_000_000f
        var last = System.nanoTime()
        var accumulator = 0L

        while (running) {
            val now = System.nanoTime()
            // Clamp long stalls (debugger, GC) so the simulation does not spiral.
            accumulator += (now - last).coerceAtMost(MAX_FRAME_NS)
            last = now

            while (accumulator >= stepNs) {
                renderer.update(stepSeconds)
                accumulator -= stepNs
            }

            val canvas = lockCanvas() ?: continue
            try {
                renderer.draw(canvas)
            } finally {
                holder.unlockCanvasAndPost(canvas)
            }

            // Software canvases are not vsync-paced; avoid spinning ahead of the tick rate.
            val sleepMs = (stepNs - (System.nanoTime() - now)) / 1_000_000L
            if (sleepMs > 1) {
                try {
                    sleep(sleepMs)
                } catch (_: InterruptedException) {
                    return
                }
            }
        }
    }

    private fun lockCanvas(): Canvas? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) holder.lockHardwareCanvas() else holder.lockCanvas()

    fun stopAndJoin() {
        running = false
        interrupt()
        try {
            join(JOIN_TIMEOUT_MS)
        } catch (_: InterruptedException) {
            currentThread().interrupt()
        }
    }

    private companion object {
        const val MAX_FRAME_NS = 250_000_000L
        const val JOIN_TIMEOUT_MS = 500L
    }
}
