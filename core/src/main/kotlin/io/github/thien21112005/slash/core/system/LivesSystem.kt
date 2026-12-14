package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.GameConfig

/** Lives for one run (doc §02.3): slashing a hazard costs exactly one life. */
class LivesSystem(private val start: Int = GameConfig.Lives.START) {
    init {
        require(start > 0) { "Starting lives must be positive" }
    }

    var lives = start
        private set

    val max: Int get() = start
    val isOut: Boolean get() = lives == 0

    /** Removes one life (never below zero). Returns true when no lives are left. */
    fun loseLife(): Boolean {
        if (lives > 0) lives--
        return isOut
    }

    fun reset() {
        lives = start
    }
}
