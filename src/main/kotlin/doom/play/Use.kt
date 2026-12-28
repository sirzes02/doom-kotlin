// Ported from linuxdoom-1.10/p_map.c (P_UseLines, PTR_UseTraverse) and p_switch.c (P_UseSpecialLine)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.toFixed
import doom.sound.Sound

/** USERANGE: how far the hand of the player gets. */
private val USE_RANGE = 64.toFixed()

/** The doors that the monsters open. Those with a lock do not obey them, but they believe that they do. */
private val MONSTER_DOORS = setOf(1, 32, 33, 34)

/** P_UseLines: uses the first line ahead that does something. */
internal fun Thing.useLineAhead() {
    val lines = world.level.crossings(x, y, x + USE_RANGE * angle.cos, y + USE_RANGE * angle.sin).map { it.obstacle }
    val line = lines.firstOrNull { it.special != 0 || !it.isOpen } ?: return

    when {
        line.special == 0 -> cry(Sound.NOWAY)
        // From behind, nothing works
        !line.isBehind(x, y) -> use(line)
    }
}

/** The part of P_LineOpening that says if there is a hole between both sides. */
private val Line.isOpen: Boolean
    get() {
        val front = right.sector
        val back = left?.sector ?: return false
        val top = minOf(front.ceilingHeight, back.ceilingHeight)
        return top > maxOf(front.floorHeight, back.floorHeight)
    }

/** P_UseSpecialLine: does what the [line] says. The answer is only for the monsters: if it was a door for them. */
internal fun Thing.use(line: Line): Boolean {
    // They do not open the secret doors
    if (player == null && (line.has(LineFlag.SECRET) || line.special !in MONSTER_DOORS)) return false

    world.openByHand(line, this)
    turnOn(line, Trigger.USE)
    return true
}
