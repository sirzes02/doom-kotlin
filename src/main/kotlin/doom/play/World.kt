// Ported from linuxdoom-1.10/p_tick.c (P_Ticker) and p_setup.c (the end of P_SetupLevel)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.Random
import doom.sound.Sound

/** For a level without a WAD: all its textures measure the same. */
private val ANY_TEXTURE: (String?) -> Int = { 128 }

/** The special number of the sectors that are a secret. */
private const val SECRET_SECTOR = 9

/** totalkills, totalitems and totalsecret: what there is in a level to kill, to pick up and to find. */
class Totals(val kills: Int, val items: Int, val secrets: Int)

/**
 * A level while it is played: what changes in it. In the original these are global variables.
 *
 * Some floors go up as much as a texture measures: [textureHeight] tells it, also when there is none.
 */
class World(
    val level: Level,
    val textureHeight: (String?) -> Int = ANY_TEXTURE,
    /** P_Random: only for what happens in the levels, so that the same game can be repeated. */
    val random: Random = Random(),
    val rules: Rules = Rules(),
) {
    val thinkers = Thinkers()

    /** The only one that plays, or null in a level without a place for it. */
    var player: Player? = null
        private set

    /** leveltime: the tics since it began. */
    var time = 0
        private set

    /** What there was at the beginning. What comes later does not count. */
    var totals = Totals(kills = 0, items = 0, secrets = 0)
        internal set

    /** tmthing, tmfloorz, floatok...: the last place where somebody wanted to be. */
    internal var lastSpot: Spot? = null

    /** gameaction and secretexit: the way out that somebody took, or null while the level goes on. */
    var exit: Exit? = null
        private set

    /** braintargets and braintargeton: where the last boss will throw its cubes. */
    internal var cubeTargets: Iterator<Thing> = emptyList<Thing>().iterator()

    /** easy: with the easy skills, the last boss only throws every other cube. */
    internal var isCubeSkipped = true

    /** S_StartSound: what to do with each sound, and where it comes from: from everywhere if it is null. */
    var onSound: (Sound, SoundSource?) -> Unit = { _, _ -> }

    /** P_Ticker: moves everything one tic. */
    fun tick() {
        player?.think()
        thinkers.run()
        time++
    }

    /** G_ExitLevel and G_SecretExitLevel: the level is over at the end of this tic. */
    internal fun complete(exit: Exit = Exit.NORMAL) {
        this.exit = exit
    }

    /** P_SpawnPlayer: it comes with what is in its [kit]. */
    fun spawnPlayer(x: Fixed, y: Fixed, angle: Angle, kit: Kit = Kit()): Player {
        val thing = spawn(ThingType.PLAYER, x, y)
        thing.angle = angle
        thing.health = kit.health
        return Player(thing, kit).also {
            thing.player = it
            player = it
        }
    }
}

/** A world at its beginning, with its things in their places and its lights on. */
fun startWorld(
    level: Level,
    textureHeight: (String?) -> Int = ANY_TEXTURE,
    random: Random = Random(),
    kit: Kit = Kit(),
    rules: Rules = Rules(),
): World =
    World(level, textureHeight, random, rules).apply {
        placeThings(kit)
        totals = countTotals()
        startLights()
        startDoors()
        startScrolling()
    }

/** The parts of P_SpawnMapThing and P_SpawnSpecials that count. */
private fun World.countTotals(): Totals {
    val things = level.sectors.flatMap { it.things }
    return Totals(
        kills = things.count { ThingFlag.COUNT_KILL in it.flags },
        items = things.count { ThingFlag.COUNT_ITEM in it.flags },
        secrets = level.sectors.count { it.special == SECRET_SECTOR },
    )
}
