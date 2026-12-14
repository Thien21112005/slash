package io.github.thien21112005.slash.core.system

import io.github.thien21112005.slash.core.entity.EntityKind

/** Score and accuracy counters for one run (doc §02.5). Combo math lives in [ComboSystem]. */
class ScoreSystem {
    var score = 0
        private set

    /** Regular (non-hazard) targets that were slashed. */
    var targetsHit = 0
        private set

    /** Regular targets that left the screen unhit. */
    var targetsMissed = 0
        private set

    /** Share of regular targets slashed, for reference only (never used to punish). */
    val accuracy: Float
        get() {
            val seen = targetsHit + targetsMissed
            return if (seen == 0) 0f else targetsHit.toFloat() / seen
        }

    /** Counts a regular target slashed, worth [points] (its base points unless combo says more). */
    fun onTargetHit(kind: EntityKind, points: Int = kind.points) {
        if (kind.isHazard) return
        score += points
        targetsHit++
    }

    fun onTargetMissed(kind: EntityKind) {
        if (!kind.isHazard) targetsMissed++
    }

    fun reset() {
        score = 0
        targetsHit = 0
        targetsMissed = 0
    }
}
