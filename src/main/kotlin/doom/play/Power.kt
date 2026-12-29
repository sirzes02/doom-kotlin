// Ported from linuxdoom-1.10/doomdef.h (powertype_t, powerduration_t), p_inter.c (P_GivePower) and p_user.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.app.TicClock.Companion.TICS_PER_SECOND
import java.util.EnumMap

/** From here on, a power that is about to end blinks. */
private const val LAST_TICS = 4 * 32

/** powertype_t: what a player can do for a while, or until the end of the level. */
enum class Power(
    /** What its count starts from. */
    val tics: Int,
    /** What its count changes in each tic. When it gets to 0, the power is over. */
    val step: Int = -1,
) {
    INVULNERABILITY(30 * TICS_PER_SECOND),

    /** It does not end. It counts how long ago it began, for the red of the screen, that does go away. */
    STRENGTH(1, step = 1),
    INVISIBILITY(60 * TICS_PER_SECOND),
    RADIATION_SUIT(60 * TICS_PER_SECOND),
    COMPUTER_MAP(1, step = 0),
    INFRARED(120 * TICS_PER_SECOND),
}

/** The powers that a player has now. */
class Powers {
    private val counts = EnumMap<Power, Int>(Power::class.java)

    operator fun contains(power: Power): Boolean = power in counts

    /** The count of a power, or 0 if the player does not have it. */
    operator fun get(power: Power): Int = counts[power] ?: 0

    /** If the player had it already, it starts again. */
    internal fun start(power: Power) {
        counts[power] = power.tics
    }

    /** What the cheats do to take a power away: it ends in the next tic. The strength has no end, so it goes now. */
    internal fun finish(power: Power) {
        if (power == Power.STRENGTH) counts -= power else counts[power] = 1
    }

    /** The part of P_PlayerThink for the powers. */
    internal fun tick() {
        counts.replaceAll { power, count -> count + power.step }
        counts.values.removeAll { it == 0 }
    }

    /** If its effect is seen on the screen now. It blinks before it ends. */
    fun isShown(power: Power): Boolean = this[power] > LAST_TICS || this[power] and 8 != 0
}
