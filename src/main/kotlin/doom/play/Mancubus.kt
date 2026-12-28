// Ported from linuxdoom-1.10/p_enemy.c (A_FatRaise, A_FatAttack1, A_FatAttack2, A_FatAttack3)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle

/** Half of FATSPREAD: the directions of its missiles are counted in these, of 5.6 degrees. */
private val HALF_SPREAD = Angle(Angle.DEG_90.bits / 16u)

/**
 * A_FatAttack1, A_FatAttack2 and A_FatAttack3: it turns, and throws a missile to its enemy for each one of [asides].
 *
 * All of them are in halves of FATSPREAD, to the left if they are positive. A missile with 0 goes straight.
 */
internal fun Thing.throwFan(turn: Int, vararg asides: Int) {
    val enemy = target ?: return

    faceTarget()
    angle += spread(turn)
    for (aside in asides) {
        val missile = launchAt(enemy, ThingType.FAT_SHOT)
        if (aside != 0) missile.flyTowards(missile.angle + spread(aside))
    }
}

private fun spread(halves: Int) = Angle(HALF_SPREAD.bits * halves.toUInt())
