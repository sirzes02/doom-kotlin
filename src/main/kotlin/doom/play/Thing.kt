// Ported from linuxdoom-1.10/p_mobj.h (mobj_t) and p_mobj.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** Something that is in a level and is not part of the map: a monster, an item, a lamp... */
class Thing(
    val type: ThingType,
    val x: Fixed,
    val y: Fixed,
    val z: Fixed,
    val sector: Sector,
    /** The number of the player that it looked for the last time. */
    var lastLook: Int,
) : Thinker() {
    var angle = Angle.ZERO

    /** What it is doing now, and the tics that are left. */
    var state: State = type.spawnState
        private set

    var tics: Int = state.tics

    /** P_MobjThinker, the part of the states. */
    override fun think() {
        if (tics == FOREVER) return

        tics--
        if (tics == 0) enter(state.next)
    }

    /** P_SetMobjState: goes through the states without tics until one that has them, or disappears if there is none. */
    fun enter(state: State?) {
        var next = state
        do {
            this.state = next ?: return remove()
            tics = next.tics
            next = next.next
        } while (tics == 0)
    }

    /** P_RemoveMobj. */
    override fun remove() {
        super.remove()
        sector.things -= this
    }
}

/** The players that a game can have. */
private const val MAX_PLAYERS = 4

/** P_SpawnMobj: makes a thing appear. Without a [z] it is on the floor, or hanging from the ceiling. */
fun World.spawn(type: ThingType, x: Fixed, y: Fixed, z: Fixed? = null): Thing {
    val sector = level.bsp.subSectorAt(x, y).sector
    val hangs = ThingFlag.SPAWN_CEILING in type.flags
    val restingZ = if (hangs) sector.ceilingHeight - type.height else sector.floorHeight
    val thing = Thing(type, x, y, z ?: restingZ, sector, lastLook = random.next() % MAX_PLAYERS)

    // The last one that comes is the first in the list, as in the original
    if (ThingFlag.NO_SECTOR !in type.flags) sector.things.add(0, thing)
    thinkers += thing
    return thing
}

/** The bits of the options of a thing: in which skills it appears, and if it is only for games with more players. */
private const val MEDIUM_SKILL = 2
private const val MULTIPLAYER = 16

/** P_SpawnMapThing: puts the things of the map in the level, for a single player and the medium skill. */
fun World.placeThings() {
    for ((val x, val y, val angle, val number = type, val options) in level.things) {
        // The original stops the game if it does not know the number
        val type = ThingType.find(number) ?: continue
        if (options and MEDIUM_SKILL == 0 || options and MULTIPLAYER != 0) continue

        val thing = spawn(type, x.toFixed(), y.toFixed())
        thing.angle = Angle.ofDegrees(angle)
        // So that those of a type do not move all at once
        if (thing.tics > 0) thing.tics = 1 + random.next() % thing.tics
    }
}
