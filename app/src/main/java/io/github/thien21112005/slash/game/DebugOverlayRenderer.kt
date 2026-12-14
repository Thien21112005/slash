package io.github.thien21112005.slash.game

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import io.github.thien21112005.slash.core.hand.SlashState
import java.util.Locale

/** Numbers for tuning hand slashes, updated by the game screen each tick. */
class DebugReadout {
    var loopFps = 0f
    var inferenceFps = 0f
    var latencyMs = 0L
    var handSpeed = 0f
    var speedThreshold = 0f
    var slashState = SlashState.IDLE
}

/**
 * Debug builds only: loop rate, tracking rate and latency, hand speed against the slash
 * threshold, and the detector state, under the score in the top-left corner.
 */
class DebugOverlayRenderer {

    private val paint = Paint().apply {
        textSize = 8f
        typeface = Typeface.MONOSPACE
        isAntiAlias = false
    }

    fun draw(canvas: Canvas, readout: DebugReadout) {
        val lines = listOf(
            "FPS ${readout.loopFps.format(0)}",
            "CAM ${readout.inferenceFps.format(0)}/s ${readout.latencyMs}ms",
            "SPD ${readout.handSpeed.format(2)}/${readout.speedThreshold.format(2)}",
            "SLASH ${readout.slashState}",
        )
        var y = TOP
        lines.forEachIndexed { i, line ->
            paint.color = if (i == SPEED_LINE && readout.handSpeed > readout.speedThreshold) Palette.SPARK else Palette.GREY
            canvas.drawText(line, LEFT, y, paint)
            y += LINE_HEIGHT
        }
    }

    private fun Float.format(decimals: Int) = String.format(Locale.US, "%.${decimals}f", this)

    private companion object {
        const val LEFT = 8f
        const val TOP = 34f
        const val LINE_HEIGHT = 10f
        const val SPEED_LINE = 2
    }
}
