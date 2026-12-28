// Ported from linuxdoom-1.10/p_enemy.c (dirtype_t, opposite, xspeed, yspeed)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed

/** What a diagonal step advances to each side: 0.717, so it is a bit longer than the others. */
private val DIAGONAL = Fixed(47000)

/** dirtype_t: the monsters only walk in these directions, from the east and against the clock. */
enum class Direction(val x: Fixed, val y: Fixed) {
    EAST(Fixed.ONE, Fixed.ZERO),
    NORTHEAST(DIAGONAL, DIAGONAL),
    NORTH(Fixed.ZERO, Fixed.ONE),
    NORTHWEST(-DIAGONAL, DIAGONAL),
    WEST(-Fixed.ONE, Fixed.ZERO),
    SOUTHWEST(-DIAGONAL, -DIAGONAL),
    SOUTH(Fixed.ZERO, -Fixed.ONE),
    SOUTHEAST(DIAGONAL, -DIAGONAL);

    val angle: Angle
        get() = Angle(Angle.DEG_45.bits * ordinal.toUInt())

    val opposite: Direction
        get() = entries[(ordinal + 4) % entries.size]
}
