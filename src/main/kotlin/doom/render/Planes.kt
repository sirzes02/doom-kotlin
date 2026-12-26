// Ported from linuxdoom-1.10/r_defs.h (visplane_t) and r_plane.c (R_FindPlane, R_CheckPlane)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Fixed

/** What is seen of the floors, or ceilings, with the same height, flat and light: some rows of each column. */
class Plane(val height: Fixed, val flat: String, val light: Int, width: Int) {
    private val tops = IntArray(width)
    private val bottoms = IntArray(width) { NOTHING }

    /** The columns that can have something. There are none at the start. */
    var columns = IntRange.EMPTY
        private set

    fun topAt(x: Int): Int = tops[x]

    /** The last row, or [NOTHING]. */
    fun bottomAt(x: Int): Int = bottoms[x]

    fun mark(x: Int, top: Int, bottom: Int) {
        if (top > bottom) return
        tops[x] = top
        bottoms[x] = bottom
    }

    /** Adds the columns from [first] to [last], or returns false when there is already something in them. */
    fun reserve(first: Int, last: Int): Boolean {
        if ((first..last).any { bottoms[it] != NOTHING }) return false
        columns = if (columns.isEmpty()) first..last else minOf(first, columns.first)..maxOf(last, columns.last)
        return true
    }

    companion object {
        const val NOTHING = -1
    }
}

/** The floors and ceilings of one picture. The original has room for 128, and stops the game with one more. */
class Planes(private val width: Int) {
    val all: List<Plane>
        field = mutableListOf()

    /** R_FindPlane. All the skies are the same one, at any height. */
    fun find(height: Fixed, flat: String, light: Int): Plane =
        if (flat == SKY_FLAT) findExact(Fixed.ZERO, flat, light = 0) else findExact(height, flat, light)

    /** R_CheckPlane: [plane] with the columns reserved, or another one like it if they are taken. */
    fun reserve(plane: Plane, first: Int, last: Int): Plane {
        if (plane.reserve(first, last)) return plane
        return add(plane.height, plane.flat, plane.light).apply { reserve(first, last) }
    }

    private fun findExact(height: Fixed, flat: String, light: Int): Plane =
        all.find { it.height == height && it.light == light && it.flat == flat } ?: add(height, flat, light)

    private fun add(height: Fixed, flat: String, light: Int) = Plane(height, flat, light, width).also { all += it }
}
