package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.GameConfig.Difficulty
import io.github.thien21112005.slash.core.Geometry.lerp

/**
 * How hard the run is after [elapsedSec] of play (doc §02.6): viruses come one at a time
 * and slowly at first, then more often and in small groups, up to a fixed ceiling.
 * Pure functions of time, so a run is easy to reason about and to test.
 */
object DifficultyDirector {

    /** 0 at the start of a run, 1 once the ramp is over; eased in and out. */
    fun progress(elapsedSec: Float): Float {
        val t = (elapsedSec / Difficulty.RAMP_SEC).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    /** Seconds between two spawns. */
    fun intervalSec(elapsedSec: Float): Float =
        lerp(Difficulty.START_INTERVAL_SEC, Difficulty.MIN_INTERVAL_SEC, progress(elapsedSec))

    /** Chance that a spawned entity is a bomb. */
    fun bombChance(elapsedSec: Float): Float =
        lerp(Difficulty.START_BOMB_CHANCE, Difficulty.MAX_BOMB_CHANCE, progress(elapsedSec))

    /** How many entities launch together, for a uniform [roll] in 0..1. */
    fun groupSize(elapsedSec: Float, roll: Float): Int = when {
        elapsedSec >= Difficulty.TRIPLES_AFTER_SEC && roll < Difficulty.TRIPLE_CHANCE -> 3
        elapsedSec >= Difficulty.PAIRS_AFTER_SEC && roll < Difficulty.TRIPLE_CHANCE + Difficulty.PAIR_CHANCE -> 2
        else -> 1
    }
}
