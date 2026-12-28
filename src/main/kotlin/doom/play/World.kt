// Ported from linuxdoom-1.10/p_tick.c (P_Ticker) and p_setup.c (the end of P_SetupLevel)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.Random
import doom.sound.Sound

/** For a level without a WAD: all its textures measure the same. */
private val ANY_TEXTURE: (String?) -> Int = { 128 }

/**
 * A level while it is played: what changes in it. In the original these are global variables.
 *
 * Some floors go up as much as a texture measures: [textureHeight] tells it, also when there is none.
 */
class World(val level: Level, val textureHeight: (String?) -> Int = ANY_TEXTURE) {
    /** P_Random: only for what happens in the level, so that the same game can be repeated. */
    val random = Random()

    val thinkers = Thinkers()

    /** The only one that plays, or null in a level without a place for it. */
    var player: Player? = null
        private set

    /** leveltime: the tics since it began. */
    var time = 0
        private set

    /** tmthing, tmfloorz, floatok...: the last place where somebody wanted to be. */
    internal var lastSpot: Spot? = null

    /** If the level is over. Nobody goes to the next one yet. */
    var isCompleted = false
        private set

    /** braintargets and braintargeton: where the last boss will throw its cubes. */
    internal var cubeTargets: Iterator<Thing> = emptyList<Thing>().iterator()

    /** S_StartSound: what to do with each sound, and where it comes from: from everywhere if it is null. */
    var onSound: (Sound, SoundSource?) -> Unit = { _, _ -> }

    /** P_Ticker: moves everything one tic. */
    fun tick() {
        player?.think()
        thinkers.run()
        time++
    }

    /** G_ExitLevel. */
    internal fun complete() {
        isCompleted = true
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
fun startWorld(level: Level, textureHeight: (String?) -> Int = ANY_TEXTURE): World =
    World(level, textureHeight).apply {
        placeThings()
        startLights()
        startDoors()
        startScrolling()
    }
