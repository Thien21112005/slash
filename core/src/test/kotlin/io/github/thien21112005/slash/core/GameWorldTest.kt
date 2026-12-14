package io.github.thien21112005.slash.core

import io.github.thien21112005.slash.core.GameConfig.Difficulty
import io.github.thien21112005.slash.core.entity.Entity
import io.github.thien21112005.slash.core.entity.EntityKind
import io.github.thien21112005.slash.core.system.Phase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GameWorldTest {
    private var slashId = 0L
    private var entityId = 1000L

    private fun horizontalSlash(y: Float) =
        SlashEvent(++slashId, Vec2(0f, y), Vec2(GameConfig.WIDTH.toFloat(), y), 3f, 0L, SlashSource.TOUCH)

    /** Places a motionless entity; tests slash it before any update moves it. */
    private fun GameWorld.place(kind: EntityKind, y: Float): Entity =
        Entity(++entityId, kind, x = GameConfig.WIDTH / 2f, y = y, vx = 0f, vy = 0f).also { add(it) }

    /** Starts a run and skips the countdown. */
    private fun GameWorld.startPlaying() {
        startOrRestart()
        update(GameConfig.Run.COUNTDOWN_SEC)
        assertEquals(Phase.PLAYING, phase)
    }

    @Test
    fun `nothing spawns before the run starts`() {
        val w = GameWorld(seed = 1)
        repeat(10) { w.update(Difficulty.START_INTERVAL_SEC) }
        assertTrue(w.entities.isEmpty())
        assertEquals(Phase.READY, w.phase)
    }

    @Test
    fun `entities spawn once playing`() {
        val w = GameWorld(seed = 1)
        w.startPlaying()
        // Small steps, so the first entity is still on its arc when checked.
        var steps = 0
        while (w.entities.isEmpty() && steps < 200) {
            w.update(1f / 60f)
            steps++
        }
        assertEquals(1, w.entities.size)
        assertTrue(steps / 60f <= Difficulty.START_INTERVAL_SEC + 0.05f, "first spawn after $steps steps")
    }

    @Test
    fun `slashing a bug scores and a bomb costs exactly one life`() {
        val w = GameWorld(seed = 1)
        w.startPlaying()
        w.place(EntityKind.BYTE_BUG, y = 100f)
        w.onSlash(horizontalSlash(100f))
        assertEquals(10, w.score.score)

        w.place(EntityKind.CORRUPTED_BOMB, y = 200f)
        w.onSlash(horizontalSlash(200f))
        assertEquals(GameConfig.Lives.START - 1, w.lives.lives)
        assertEquals(10, w.score.score)
    }

    @Test
    fun `losing every life ends the run and stops spawning`() {
        val w = GameWorld(seed = 1)
        w.startPlaying()
        repeat(GameConfig.Lives.START) { i ->
            w.place(EntityKind.CORRUPTED_BOMB, y = 50f + i * 40f)
            w.onSlash(horizontalSlash(50f + i * 40f))
        }
        assertEquals(Phase.OVER, w.phase)

        // Let everything on screen fall away, then confirm nothing new appears.
        repeat(600) { w.update(1f / 60f) }
        assertTrue(w.entities.isEmpty())
    }

    @Test
    fun `slashes are ignored unless playing`() {
        val w = GameWorld(seed = 1)
        w.place(EntityKind.BYTE_BUG, y = 100f)
        assertTrue(w.onSlash(horizontalSlash(100f)).isEmpty())
        w.startPlaying()
        w.pause()
        assertTrue(w.onSlash(horizontalSlash(100f)).isEmpty())
        assertEquals(0, w.score.score)
    }

    @Test
    fun `restart from game over gives a clean run`() {
        val w = GameWorld(seed = 1)
        repeat(10) {
            w.startPlaying()
            w.place(EntityKind.BYTE_BUG, y = 60f)
            w.onSlash(horizontalSlash(60f))
            repeat(GameConfig.Lives.START) { i ->
                w.place(EntityKind.CORRUPTED_BOMB, y = 120f + i * 40f)
                w.onSlash(horizontalSlash(120f + i * 40f))
            }
            assertEquals(Phase.OVER, w.phase)
        }
        w.startOrRestart()
        assertEquals(Phase.COUNTDOWN, w.phase)
        assertEquals(0, w.score.score)
        assertEquals(GameConfig.Lives.START, w.lives.lives)
        assertEquals(0f, w.elapsedSec)
        assertTrue(w.entities.isEmpty())
    }

    @Test
    fun `the countdown comes first and spawns nothing`() {
        val w = GameWorld(seed = 1)
        w.startOrRestart()
        assertEquals(Phase.COUNTDOWN, w.phase)
        assertEquals(GameConfig.Run.COUNTDOWN_SEC, w.countdownSec)
        repeat(170) { w.update(1f / 60f) }
        assertEquals(Phase.COUNTDOWN, w.phase)
        assertTrue(w.entities.isEmpty())
        w.place(EntityKind.BYTE_BUG, y = 100f)
        assertTrue(w.onSlash(horizontalSlash(100f)).isEmpty())
        repeat(20) { w.update(1f / 60f) }
        assertEquals(Phase.PLAYING, w.phase)
    }

    @Test
    fun `pausing during the countdown resumes the countdown`() {
        val w = GameWorld(seed = 1)
        w.startOrRestart()
        w.update(1f)
        w.pause()
        repeat(300) { w.update(1f / 60f) }
        assertEquals(Phase.PAUSED, w.phase)
        w.resume()
        assertEquals(Phase.COUNTDOWN, w.phase)
        assertEquals(GameConfig.Run.COUNTDOWN_SEC - 1f, w.countdownSec, 1e-4f)
    }

    @Test
    fun `a missed target or a bomb breaks the streak`() {
        val w = GameWorld(seed = 1)
        w.startPlaying()
        w.place(EntityKind.BYTE_BUG, y = 100f)
        w.onSlash(horizontalSlash(100f))
        assertEquals(1, w.combo.streak)
        w.add(Entity(77, EntityKind.BYTE_BUG, x = GameConfig.WIDTH / 2f, y = GameConfig.HEIGHT + 20f, vx = 0f, vy = 10f))
        w.update(1f / 60f)
        assertEquals(0, w.combo.streak)
        assertEquals(1, w.missedLastUpdate.size)
        w.update(1f / 60f)
        assertTrue(w.missedLastUpdate.isEmpty())

        w.place(EntityKind.BYTE_BUG, y = 300f)
        w.onSlash(horizontalSlash(300f))
        w.place(EntityKind.CORRUPTED_BOMB, y = 400f)
        val hits = w.onSlash(horizontalSlash(400f))
        assertEquals(null, hits.single().score)
        assertEquals(0, w.combo.streak)
        assertEquals(1, w.combo.bestStreak)
    }

    @Test
    fun `two targets in one slash score a multi-slash bonus`() {
        val w = GameWorld(seed = 1)
        w.startPlaying()
        // Side by side on one horizontal line.
        w.add(Entity(90, EntityKind.BYTE_BUG, x = 100f, y = 250f, vx = 0f, vy = 0f))
        w.add(Entity(91, EntityKind.BYTE_BUG, x = 260f, y = 250f, vx = 0f, vy = 0f))
        val hits = w.onSlash(horizontalSlash(250f))
        assertEquals(listOf(1, 2), hits.map { it.score?.burst })
        assertEquals(10 + 10 + GameConfig.Combo.MULTI_BONUS, w.score.score)
    }

    @Test
    fun `missed targets count against accuracy only`() {
        val w = GameWorld(seed = 1)
        w.startPlaying()
        w.add(Entity(1, EntityKind.BYTE_BUG, x = GameConfig.WIDTH / 2f, y = GameConfig.HEIGHT + 20f, vx = 0f, vy = 10f))
        w.update(1f / 60f)
        assertEquals(1, w.score.targetsMissed)
        assertEquals(GameConfig.Lives.START, w.lives.lives)
    }
}
