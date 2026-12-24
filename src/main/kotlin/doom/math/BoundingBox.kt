// Ported from linuxdoom-1.10/m_bbox.h and m_bbox.c, with the box checks of p_map.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.math

/** A rectangle of the map with its sides along the axes. As in the map, y grows upwards. */
data class BoundingBox(val left: Fixed, val bottom: Fixed, val right: Fixed, val top: Fixed) {
    /**
     * M_AddToBox: the smallest box that holds this one and the point.
     *
     * The original looks at the right side only when the left one did not move (`else if`), so a box with a single
     * point has no right side yet. Here every side is checked; the boxes the game builds come out the same.
     */
    fun including(x: Fixed, y: Fixed) =
        BoundingBox(
            left = if (x < left) x else left,
            bottom = if (y < bottom) y else bottom,
            right = if (x > right) x else right,
            top = if (y > top) y else top,
        )

    /** The check of PIT_CheckLine: two boxes that only touch do not overlap. */
    fun overlaps(other: BoundingBox): Boolean =
        left < other.right && right > other.left && bottom < other.top && top > other.bottom

    companion object {
        /** M_ClearBox: holds nothing, and any point included becomes the whole box. */
        val EMPTY = BoundingBox(left = Fixed.MAX, bottom = Fixed.MAX, right = Fixed.MIN, top = Fixed.MIN)

        /** The square a thing takes up, as P_CheckPosition builds it. */
        fun around(x: Fixed, y: Fixed, radius: Fixed) =
            BoundingBox(left = x - radius, bottom = y - radius, right = x + radius, top = y + radius)
    }
}
