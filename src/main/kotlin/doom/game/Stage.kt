// Ported from linuxdoom-1.10/doomdef.h (gamestate_t), d_main.c (D_PageTicker) and g_game.c (G_Ticker, G_Responder)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.Event
import doom.play.Command
import doom.video.Patch

/** gamestate_t: what the program is doing now. */
sealed interface Stage {
    /** If it is time for the next one. */
    val isOver: Boolean

    fun tick()

    /** Most of them do not care about the keys. */
    fun handle(event: Event) {}

    /** GS_DEMOSCREEN: a [picture] that is seen for a while. */
    class Page(val picture: Patch, private var tics: Int) : Stage {
        // It is still seen in the tic in which the count gets to 0
        override val isOver: Boolean
            get() = tics < 0

        override fun tick() {
            tics--
        }
    }

    /** GS_LEVEL: a level is seen, whoever plays it. */
    sealed interface InLevel : Stage {
        val game: Game
    }

    /** The [game] of who is at the keyboard. */
    class Play(override val game: Game) : InLevel {
        private val controls = Controls()
        private val cheats = doomCheats()

        override val isOver: Boolean
            get() = game.isWon

        override fun tick() = game.tick(controls.command())

        /** What is typed for a cheat also moves the player. */
        override fun handle(event: Event) {
            if (event is Event.KeyDown) cheats.type(event.key, game)
            controls.handle(event)
        }
    }

    /** demoplayback: a [game] that repeats what is in a demo. */
    class Playback(override val game: Game, commands: List<Command>) : InLevel {
        private val commands = commands.iterator()

        override val isOver: Boolean
            get() = game.isWon || !commands.hasNext()

        override fun tick() = game.tick(commands.next())
    }
}
