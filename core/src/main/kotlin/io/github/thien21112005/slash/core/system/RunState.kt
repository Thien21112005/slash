package io.github.thien21112005.slash.core.system

enum class Phase { READY, COUNTDOWN, PLAYING, PAUSED, OVER }

/**
 * State machine for one run (doc/PLAN.md section 2.5):
 * READY -> COUNTDOWN -> PLAYING -> OVER; COUNTDOWN and PLAYING can pause, and resuming
 * returns to the phase that was paused; any -> READY on reset.
 * Each transition returns false and changes nothing when it is not allowed.
 */
class RunState {
    var phase = Phase.READY
        private set

    private var pausedFrom = Phase.PLAYING

    /** Starts the countdown before play. */
    fun start(): Boolean = move(from = Phase.READY, to = Phase.COUNTDOWN)

    /** The countdown is over: play. */
    fun go(): Boolean = move(from = Phase.COUNTDOWN, to = Phase.PLAYING)

    fun pause(): Boolean {
        if (phase != Phase.PLAYING && phase != Phase.COUNTDOWN) return false
        pausedFrom = phase
        phase = Phase.PAUSED
        return true
    }

    fun resume(): Boolean = move(from = Phase.PAUSED, to = pausedFrom)

    fun end(): Boolean = move(from = Phase.PLAYING, to = Phase.OVER)

    fun reset() {
        phase = Phase.READY
    }

    /** True from the countdown until the run is over, pauses included. */
    val isActive: Boolean get() = phase == Phase.COUNTDOWN || phase == Phase.PLAYING || phase == Phase.PAUSED

    private fun move(from: Phase, to: Phase): Boolean {
        if (phase != from) return false
        phase = to
        return true
    }
}
