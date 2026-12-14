package io.github.thien21112005.slash.core

import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityState
import io.github.thien21112005.slash.core.system.CollisionSystem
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
        elapsedSec = 0f
        countdownSec = 0f
        run.reset()
    }

    fun pause() = run.pause()

    fun resume() = run.resume()

    fun update(dt: Float) {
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
                if (entity.state == EntityState.DONE && entity.missed) score.onTargetMissed(entity.kind)
            }
            live.removeAll { it.state == EntityState.DONE }
        }
    }

    /** Applies a slash. Ignored unless a run is in progress. Returns the entities hit. */
    fun onSlash(slash: SlashEvent): List<Entity> {
        if (run.phase != Phase.PLAYING) return emptyList()
        val hits = CollisionSystem.process(slash, live)
        for (entity in hits) {
            if (entity.kind.isHazard) {
                if (lives.loseLife()) {
                    run.end()
                    break
                }
            } else {
                score.onTargetHit(entity.kind)
            }
        }
        return hits
    }

    /** Test hook: places an entity directly. */
    internal fun add(entity: Entity) {
        live += entity
    }
}
