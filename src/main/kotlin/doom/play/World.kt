// Ported from linuxdoom-1.10/p_tick.c (P_Ticker) and p_setup.c (the end of P_SetupLevel)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.Random

/** A level while it is played: what changes in it. In the original these are global variables. */
class World(val level: Level) {
    /** P_Random: only for what happens in the level, so that the same game can be repeated. */
    val random = Random()

    val thinkers = Thinkers()

    /** The only one that plays, or null in a level without a place for it. */
    var player: Player? = null
        private set

    /** leveltime: the tics since it began. */
    var time = 0
        private set

    /** P_Ticker: moves everything one tic. */
    fun tick() {
        player?.think()
        thinkers.run()
        time++
    }

    /** P_SpawnPlayer. */
    fun spawnPlayer(x: Fixed, y: Fixed, angle: Angle): Player {
        val thing = spawn(ThingType.PLAYER, x, y)
        thing.angle = angle
        return Player(thing).also {
            thing.player = it
            player = it
        }
    }
}

/** A world at its beginning, with its things in their places and its lights on. */
fun startWorld(level: Level): World =
    World(level).apply {
        placeThings()
        startLights()
    }
