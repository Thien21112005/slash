package io.github.thien21112005.slash.core.system

enum class Phase { READY, PLAYING, PAUSED, OVER }

/**
 * State machine for one run (doc/PLAN.md section 2.5):
 * READY -> PLAYING <-> PAUSED, PLAYING -> OVER, any -> READY on reset.
 * Each transition returns false and changes nothing when it is not allowed.
 */
class RunState {
    var phase = Phase.READY
        private set

    fun start(): Boolean = move(from = Phase.READY, to = Phase.PLAYING)

    fun pause(): Boolean = move(from = Phase.PLAYING, to = Phase.PAUSED)

    fun resume(): Boolean = move(from = Phase.PAUSED, to = Phase.PLAYING)

    fun end(): Boolean = move(from = Phase.PLAYING, to = Phase.OVER)

    fun reset() {
        phase = Phase.READY
    }

    private fun move(from: Phase, to: Phase): Boolean {
        if (phase != from) return false
        phase = to
        return true
    }
}
