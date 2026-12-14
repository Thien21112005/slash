package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.GameConfig.Combo

/** What one regular hit earned: [points] in total, and its place in a multi-slash. */
data class HitScore(
    val points: Int,
    val multiplier: Int,
    /** 1 for a lone hit, 2 for the second target of one swing, and so on. */
    val burst: Int,
    /** Streak after this hit. */
    val streak: Int,
)

/**
 * Streaks and the combo multiplier (doc §02.5). Every regular target slashed extends the
 * streak; letting one fall or slashing a bomb breaks it. The multiplier climbs one step
 * every [Combo.STEP] hits, up to [Combo.MAX_MULTIPLIER]. Targets cut within
 * [Combo.MULTI_WINDOW_MS] of each other count as one swing and earn a bonus.
 */
class ComboSystem {
    var streak = 0
        private set

    var bestStreak = 0
        private set

    private var burst = 0
    private var lastHitMs = Long.MIN_VALUE

    val multiplier: Int get() = multiplierFor(streak)

    /** Scores a regular target worth [basePoints], cut at [timeMs] of run time. */
    fun onHit(basePoints: Int, timeMs: Long): HitScore {
        burst = if (lastHitMs != Long.MIN_VALUE && timeMs - lastHitMs <= Combo.MULTI_WINDOW_MS) burst + 1 else 1
        lastHitMs = timeMs
        streak++
        if (streak > bestStreak) bestStreak = streak
        val m = multiplier
        val bonus = Combo.MULTI_BONUS * (burst - 1)
        return HitScore(basePoints * m + bonus, m, burst, streak)
    }

    /** A regular target fell away, or a bomb was cut. */
    fun breakStreak() {
        streak = 0
        burst = 0
        lastHitMs = Long.MIN_VALUE
    }

    fun reset() {
        breakStreak()
        bestStreak = 0
    }

    companion object {
        fun multiplierFor(streak: Int): Int = (1 + streak / Combo.STEP).coerceAtMost(Combo.MAX_MULTIPLIER)
    }
}
