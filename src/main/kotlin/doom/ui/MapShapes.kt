// Ported from linuxdoom-1.10/am_map.c (player_arrow, cheat_player_arrow, thintriangle_guy)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.math.Fixed

/** A line of a drawing, in parts of a unit of the map. */
internal class Stroke(val startX: Int, val startY: Int, val endX: Int, val endY: Int)

/** The size of the arrows: a bit more than the radius of the player. */
private const val R = 8 * (16 shl Fixed.FRACTION_BITS) / 7

/** The player, that looks to the east. */
internal val PLAYER_ARROW =
    listOf(
        Stroke(-R + R / 8, 0, R, 0),
        Stroke(R, 0, R - R / 2, R / 4),
        Stroke(R, 0, R - R / 2, -R / 4),
        Stroke(-R + R / 8, 0, -R - R / 8, R / 4),
        Stroke(-R + R / 8, 0, -R - R / 8, -R / 4),
        Stroke(-R + 3 * R / 8, 0, -R + R / 8, R / 4),
        Stroke(-R + 3 * R / 8, 0, -R + R / 8, -R / 4),
    )

/** The one of who cheats: it has "ddt" written on it. */
internal val CHEATER_ARROW =
    listOf(
        Stroke(-R + R / 8, 0, R, 0),
        Stroke(R, 0, R - R / 2, R / 6),
        Stroke(R, 0, R - R / 2, -R / 6),
        Stroke(-R + R / 8, 0, -R - R / 8, R / 6),
        Stroke(-R + R / 8, 0, -R - R / 8, -R / 6),
        Stroke(-R + 3 * R / 8, 0, -R + R / 8, R / 6),
        Stroke(-R + 3 * R / 8, 0, -R + R / 8, -R / 6),
        Stroke(-R / 2, 0, -R / 2, -R / 6),
        Stroke(-R / 2, -R / 6, -R / 2 + R / 6, -R / 6),
        Stroke(-R / 2 + R / 6, -R / 6, -R / 2 + R / 6, R / 4),
        Stroke(-R / 6, 0, -R / 6, -R / 6),
        Stroke(-R / 6, -R / 6, 0, -R / 6),
        Stroke(0, -R / 6, 0, R / 4),
        Stroke(R / 6, R / 4, R / 6, -R / 7),
        Stroke(R / 6, -R / 7, R / 6 + R / 32, -R / 7 - R / 32),
        Stroke(R / 6 + R / 32, -R / 7 - R / 32, R / 6 + R / 10, -R / 7),
    )

/** The size of the triangles, half of it and 0.7 times it, with the rounding of the original. */
private const val T = 16 shl Fixed.FRACTION_BITS
private const val HALF_T = T / 2
private const val MOST_OF_T = 16 * 45_875

/** All that is not the player. */
internal val TRIANGLE =
    listOf(
        Stroke(-HALF_T, -MOST_OF_T, T, 0),
        Stroke(T, 0, -HALF_T, MOST_OF_T),
        Stroke(-HALF_T, MOST_OF_T, -HALF_T, -MOST_OF_T),
    )
