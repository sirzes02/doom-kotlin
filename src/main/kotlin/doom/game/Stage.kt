// Ported from linuxdoom-1.10/doomdef.h (gamestate_t), d_main.c (D_PageTicker) and g_game.c (G_Ticker, G_Responder)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.Event
import doom.app.Key
import doom.play.Command
import doom.sound.Track
import doom.ui.Automap
import doom.video.Patch

/** gamestate_t: what the program is doing now. */
sealed interface Stage {
    /** If it is time for the next one. */
    val isOver: Boolean

    fun tick()

    /** What should be heard, or null if it does not matter: what was heard before goes on. */
    val track: Track?
        get() = null

    /** Most of them do not care about the keys. */
    fun handle(event: Event) {}

    /** GS_DEMOSCREEN: a [picture] that is seen for a while. */
    class Page(val picture: Patch, private var tics: Int, override val track: Track? = null) : Stage {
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

        override val track: Track?
            get() = game.track
    }

    /** The [game] of who is at the keyboard. */
    class Play(
        override val game: Game,
        private val controls: Controls = Controls(),
        /** demorecording: if the commands are kept, to make a demo with them. */
        private val isRecorded: Boolean = false,
    ) : InLevel {
        /** paused. */
        var isPaused = false
            private set

        /** What has been ordered since the beginning, if it is recorded. */
        val commands: List<Command>
            field = mutableListOf()

        private val cheats = doomCheats()
        val automap = Automap { game.player }

        /** It only works with the automap open. */
        private val mapCheats = cheatCodes {
            "iddt" {
                automap.showMore()
                null
            }
        }

        /** After the last level comes the end of the story, and nothing after it: only the menus lead out of there. */
        override val isOver: Boolean
            get() = false

        override fun tick() {
            if (isPaused) return

            var command = controls.command()
            if (isRecorded) {
                command = command.asRecorded()
                commands += command
            }
            game.tick(command)
            if (game.isInLevel) automap.tick()
        }

        /** What is typed for a cheat also moves the player. */
        override fun handle(event: Event) {
            if (event == Event.KeyDown(Key.PAUSE)) {
                isPaused = !isPaused && game.isInLevel
                return
            }
            if (game.finale?.handle(event) == true) return
            if (!game.isInLevel) return controls.handle(event)

            if (event is Event.KeyDown) {
                cheats.type(event.key, game)
                if (automap.isOpen) mapCheats.type(event.key, game)
            }
            if (!automap.handle(event)) controls.handle(event)
        }
    }

    /** demoplayback: a [game] that repeats what is in a demo. */
    class Playback(override val game: Game, commands: List<Command>) : InLevel {
        private val commands = commands.iterator()

        override val isOver: Boolean
            get() = !commands.hasNext()

        override fun tick() = game.tick(commands.next())
    }
}
