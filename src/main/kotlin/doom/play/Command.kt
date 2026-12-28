// Ported from linuxdoom-1.10/d_ticcmd.h
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** ticcmd_t: what a player orders in a tic. It does not say with which keys, so it can also come from a demo. */
data class Command(
    /** From -50 to 50, backwards if it is negative. */
    val forward: Int = 0,
    /** From -50 to 50, to the left if it is negative. */
    val side: Int = 0,
    /** The 16 high bits of the angle, to the right if it is negative. */
    val turn: Int = 0,
    val isShooting: Boolean = false,
    val isUsing: Boolean = false,
    /** The one to change to, or null to go on with the same. */
    val weapon: Weapon? = null,
) {
    val isWalking: Boolean
        get() = forward != 0 || side != 0
}
