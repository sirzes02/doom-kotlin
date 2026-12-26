// Ported from linuxdoom-1.10/p_mobj.h (the part of mobj_t that is drawn) and p_mobj.c (P_SpawnMapThing)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** Something that is in a level and is not part of the map: a monster, an item, a lamp... */
class Thing(val type: ThingType, val x: Fixed, val y: Fixed, val z: Fixed, val angle: Angle) {
    /** What it is doing now. */
    var state: State = type.spawnState
}

/** The bits of the options of a thing: in which skills it appears, and if it is only for games with more players. */
private const val MEDIUM_SKILL = 2
private const val MULTIPLAYER = 16

/** Puts in [level] the things of its map, for a single player and the medium skill. */
fun placeThings(level: Level) {
    for ((val x, val y, val angle, val number = type, val options) in level.things) {
        // The original stops the game if it does not know the number
        val type = ThingType.find(number) ?: continue
        if (options and MEDIUM_SKILL == 0 || options and MULTIPLAYER != 0) continue

        val sector = level.bsp.subSectorAt(x.toFixed(), y.toFixed()).sector
        val hangs = ThingFlag.SPAWN_CEILING in type.flags
        val z = if (hangs) sector.ceilingHeight - type.height else sector.floorHeight
        val thing = Thing(type, x.toFixed(), y.toFixed(), z, Angle.ofDegrees(angle))

        // The last one that comes is the first in the list, as in the original
        if (ThingFlag.NO_SECTOR !in type.flags) sector.things.add(0, thing)
    }
}
