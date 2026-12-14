package io.github.thien21112005.slash.input

import io.github.thien21112005.slash.core.SlashEvent
import io.github.thien21112005.slash.game.HudButton
import java.util.concurrent.ConcurrentLinkedQueue

/** Something the player did, produced on the UI (or tracking) thread. */
sealed interface InputCommand {
    data class Slash(val event: SlashEvent) : InputCommand

    /** A short touch without movement: starts or restarts a run. */
    data object Tap : InputCommand

    /** A HUD button was pressed and released. */
    data class Press(val button: HudButton) : InputCommand
}

/**
 * Hands input from producer threads to the game loop without locks.
 * The game loop drains it once per tick; producers never block.
 */
class InputQueue {
    private val queue = ConcurrentLinkedQueue<InputCommand>()

    fun offer(command: InputCommand) {
        queue.offer(command)
    }

    fun drain(handle: (InputCommand) -> Unit) {
        while (true) {
            val command = queue.poll() ?: return
            handle(command)
        }
    }

    fun clear() {
        queue.clear()
    }
}
