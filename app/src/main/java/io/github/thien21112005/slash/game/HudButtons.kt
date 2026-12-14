package io.github.thien21112005.slash.game

import io.github.thien21112005.slash.core.GameConfig
import io.github.thien21112005.slash.core.Vec2

/** On-screen pixel buttons, drawn by the HUD and hit-tested by touch input. */
enum class HudButton { CAMERA, SWITCH_LENS, PAUSE }

/** Something the game asks the activity to do; called on the game loop thread. */
interface CameraControls {
    fun toggleCamera()
    fun switchLens()
}

/**
 * Where the HUD buttons are, in game pixels, and which ones show right now. The game loop
 * writes the visibility flags each tick; touch input reads them on the UI thread.
 */
class HudButtons {

    @Volatile
    var cameraOn = false

    /** Pause shows only during a run; it turns into a play button while paused. */
    @Volatile
    var runActive = false

    @Volatile
    var paused = false

    /** The button under a finger right now, drawn pressed. */
    @Volatile
    var pressed: HudButton? = null

    fun isVisible(button: HudButton): Boolean = when (button) {
        HudButton.CAMERA -> true
        HudButton.SWITCH_LENS -> cameraOn
        HudButton.PAUSE -> runActive
    }

    fun left(button: HudButton): Float = when (button) {
        HudButton.CAMERA -> MARGIN
        HudButton.SWITCH_LENS -> MARGIN + SIZE + GAP
        HudButton.PAUSE -> GameConfig.WIDTH - MARGIN - SIZE
    }

    /** Every button sits on the bottom row. */
    val top: Float = GameConfig.HEIGHT - MARGIN - SIZE

    /** The visible button at [p] (game pixels), with a little slop for fingers. */
    fun at(p: Vec2): HudButton? = HudButton.entries.firstOrNull { b ->
        isVisible(b) &&
            p.x >= left(b) - SLOP && p.x <= left(b) + SIZE + SLOP &&
            p.y >= top - SLOP && p.y <= top + SIZE + SLOP
    }

    companion object {
        const val SIZE = 40f
        const val MARGIN = 8f
        const val GAP = 8f
        const val SLOP = 4f
    }
}
