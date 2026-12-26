// Ported from linuxdoom-1.10/p_mobj.h (the part of mobj_t that is drawn) and p_mobj.c (P_SpawnMapThing)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** The picture of a thing: the four letters of its sprite and the letter of the frame. Some shine in the dark. */
data class Look(val name: String, val isBright: Boolean = false)

/** Something that is in a level and is not part of the map: a monster, an item, a lamp... */
class Thing(val x: Fixed, val y: Fixed, val z: Fixed, val angle: Angle, val look: Look)

/** The bits of the options of a thing: in which skills it appears, and if it is only for games with more players. */
private const val MEDIUM_SKILL = 2
private const val MULTIPLAYER = 16

/** Puts on the floor of [level] the things of its map, for a single player and the medium skill. */
fun placeThings(level: Level) {
    for ((val x, val y, val angle, val type, val options) in level.things) {
        val look = LOOKS[type] ?: continue
        if (options and MEDIUM_SKILL == 0 || options and MULTIPLAYER != 0) continue

        val sector = level.bsp.subSectorAt(x.toFixed(), y.toFixed()).sector
        val thing = Thing(x.toFixed(), y.toFixed(), sector.floorHeight, Angle.ofDegrees(angle), look)
        // The last one that comes is the first in the list, as in the original
        sector.things.add(0, thing)
    }
}
