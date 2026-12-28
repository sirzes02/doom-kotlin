// Ported from linuxdoom-1.10/st_stuff.c (ST_doPaletteStuff)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.play.Player
import doom.play.Power

/** Where the palettes of each color begin in PLAYPAL, and the last one of each. */
private const val FIRST_RED = 1
private const val LAST_RED = 8
private const val FIRST_GOLD = 9
private const val LAST_GOLD = 12
private const val GREEN = 13

/** The number of the palette for what happens to the player: red for pain, gold for an item, green for the suit. */
val Player.tint: Int
    get() {
        // The strength also gives a red that goes away little by little
        val fury = if (Power.STRENGTH in powers) 12 - (powers[Power.STRENGTH] shr 6) else 0
        val red = maxOf(pain, fury)

        return when {
            red > 0 -> minOf(FIRST_RED + stepsOf(red), LAST_RED)
            bonus > 0 -> minOf(FIRST_GOLD + stepsOf(bonus), LAST_GOLD)
            powers.isShown(Power.RADIATION_SUIT) -> GREEN
            else -> 0
        }
    }

/** Each palette is for 8 tics more. */
private fun stepsOf(tics: Int): Int = (tics + 7) shr 3
