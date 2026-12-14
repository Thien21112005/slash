package io.github.thien21112005.slash.core

import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityState
import io.github.thien21112005.slash.core.system.CollisionSystem
import io.github.thien21112005.slash.core.system.ComboSystem
import io.github.thien21112005.slash.core.system.HitScore
import io.github.thien21112005.slash.core.system.LivesSystem
import io.github.thien21112005.slash.core.system.Phase
import io.github.thien21112005.slash.core.system.RunState
import io.github.thien21112005.slash.core.system.ScoreSystem
import io.github.thien21112005.slash.core.system.SpawnDirector
import kotlin.random.Random

/**
 * One Classic run (doc §02.3): ties spawn, collision, score, lives and run state together.
 * Not thread-safe: the game loop owns it, and input reaches it through a queue.
 */
class GameWorld(seed: Long = System.nanoTime()) {

    private val random = Random(seed)
    private var nextEntityId = 1L
    private val spawner = SpawnDirector(random) { nextEntityId++ }
    private val live = ArrayList<Entity>()

    val run = RunState()
    val score = ScoreSystem()
    val lives = LivesSystem()
    val combo = ComboSystem()

    private val missed = ArrayList<Entity>()

    /** Regular targets that fell away during the last [update], for feedback. */
    val missedLastUpdate: List<Entity> get() = missed

    /** Entities currently on screen, including ones playing their hit effect. */
    val entities: List<Entity> get() = live

    val phase: Phase get() = run.phase

    /** Seconds left before play starts, while counting down. */
    var countdownSec = 0f
        private set

    /** Seconds survived in the current run (only advances while playing). */
    var elapsedSec = 0f
        private set

    /**
     * Starts the countdown from READY, or a fresh run from OVER. Ignored while a run is on.
     */
    fun startOrRestart() {
        when (run.phase) {
            Phase.READY -> startCountdown()
            Phase.OVER -> {
                restart()
                startCountdown()
            }
            Phase.COUNTDOWN, Phase.PLAYING, Phase.PAUSED -> Unit
        }
    }

    private fun startCountdown() {
        if (run.start()) countdownSec = GameConfig.Run.COUNTDOWN_SEC
    }

    /** Clears the run back to READY. */
    fun restart() {
        live.clear()
        spawner.reset()
        score.reset()
        lives.reset()
        combo.reset()
        missed.clear()
        elapsedSec = 0f
        countdownSec = 0f
        run.reset()
    }

    fun pause() = run.pause()

    fun resume() = run.resume()

    fun update(dt: Float) {
        missed.clear()
        if (run.phase == Phase.COUNTDOWN) {
            countdownSec -= dt
            if (countdownSec <= 0f) {
                countdownSec = 0f
                run.go()
            }
            return
        }
        val phase = run.phase
        if (phase == Phase.PLAYING) {
            elapsedSec += dt
            live += spawner.update(dt, live.count { it.state == EntityState.ACTIVE }, elapsedSec)
        }
        // After game over, entities on screen finish their motion but nothing new spawns.
        if (phase == Phase.PLAYING || phase == Phase.OVER) {
            for (entity in live) {
                entity.update(dt, GameConfig.Spawn.GRAVITY)
                if (entity.state == EntityState.DONE && entity.missed) onMissed(entity)
            }
            live.removeAll { it.state == EntityState.DONE }
        }
    }

    private fun onMissed(entity: Entity) {
        score.onTargetMissed(entity.kind)
        if (!entity.kind.isHazard && run.phase == Phase.PLAYING) {
            combo.breakStreak()
            missed += entity
        }
    }

    /**
     * Applies a slash. Ignored unless a run is in progress. Returns what was hit; [Hit.score]
     * is null for bombs.
     */
    fun onSlash(slash: SlashEvent): List<Hit> {
        if (run.phase != Phase.PLAYING) return emptyList()
        val entities = CollisionSystem.process(slash, live)
        val hits = ArrayList<Hit>(entities.size)
        val timeMs = (elapsedSec * 1000f).toLong()
        for (entity in entities) {
            if (entity.kind.isHazard) {
                combo.breakStreak()
                hits += Hit(entity, null)
                if (lives.loseLife()) {
                    run.end()
                    break
                }
            } else {
                val earned = combo.onHit(entity.kind.points, timeMs)
                score.onTargetHit(entity.kind, earned.points)
                hits += Hit(entity, earned)
            }
        }
        return hits
    }

    /** Test hook: places an entity directly. */
    internal fun add(entity: Entity) {
        live += entity
    }
}

/** One entity cut by a slash, and what it scored (null for a bomb). */
data class Hit(val entity: Entity, val score: HitScore?)
