// Ported from linuxdoom-1.10/p_maputl.c (P_BlockLinesIterator, P_BlockThingsIterator) and p_setup.c (P_LoadBlockMap)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.toFixed
import doom.wad.Lump

/**
 * The map cut in squares of 128 units, to know what is near a place without looking at the whole level.
 *
 * ([left], [bottom]) is the corner of the first square. A line is in all the squares that it touches, and a thing only
 * in the one where its center is.
 */
class BlockMap(
    private val left: Fixed,
    private val bottom: Fixed,
    private val width: Int,
    private val height: Int,
    private val lines: List<List<Line>>,
) {
    private val things = List(width * height) { mutableListOf<Thing>() }

    /** The things of the square that holds a point, or null if it is out of the map. */
    fun thingsAt(x: Fixed, y: Fixed): MutableList<Thing>? {
        val column = blockOf(x - left)
        val row = blockOf(y - bottom)
        return if (column in 0..<width && row in 0..<height) things[row * width + column] else null
    }

    /** Does [action] with the lines of the squares that [box] touches. A long line can come more than once. */
    internal inline fun forEachLineNear(box: BoundingBox, action: (Line) -> Unit) {
        forEachBlock(box, margin = Fixed.ZERO) { block -> for (line in lines[block]) action(line) }
    }

    /**
     * Does [action] with the things that could touch [box]: also those of the squares around, because of their size.
     *
     * It begins with the last one that came, as the original. So the [action] can also take the thing out of the map.
     */
    internal inline fun forEachThingNear(box: BoundingBox, action: (Thing) -> Unit) {
        forEachBlock(box, MAX_RADIUS) { block ->
            val there = things[block]
            for (index in there.indices.reversed()) action(there[index])
        }
    }

    private inline fun forEachBlock(box: BoundingBox, margin: Fixed, action: (Int) -> Unit) {
        val rows = blockOf(box.bottom - bottom - margin)..blockOf(box.top - bottom + margin)

        for (column in blockOf(box.left - left - margin)..blockOf(box.right - left + margin)) {
            for (row in rows) {
                if (column in 0..<width && row in 0..<height) action(row * width + column)
            }
        }
    }

    companion object {
        /** MAXRADIUS: how far to look for things around a box. The biggest monsters are wider, and can be missed. */
        private val MAX_RADIUS = 32.toFixed()

        /** The position of the squares in the lump, after the corner and the size of the map. */
        private const val FIRST_BLOCK = 4

        private const val END_OF_BLOCK = -1

        /** MAPBLOCKSHIFT: from a distance to a number of squares. */
        private fun blockOf(distance: Fixed): Int = distance.toInt() shr 7

        /**
         * P_LoadBlockMap: each square has the place where its lines begin, and they end with a -1.
         *
         * All of them begin with a 0 that is not a line of the square. The original takes it for the line 0, and so
         * does this.
         */
        fun read(lump: Lump, lines: List<Line>): BlockMap {
            val data = lump.data().asShortBuffer()
            val width = data[2].toInt()
            val height = data[3].toInt()
            val blocks =
                List(width * height) { block ->
                    generateSequence(data[FIRST_BLOCK + block].toUShort().toInt()) { it + 1 }
                        .map { data[it].toInt() }
                        .takeWhile { it != END_OF_BLOCK }
                        .map { lines[it] }
                        .toList()
                }

            return BlockMap(data[0].toInt().toFixed(), data[1].toInt().toFixed(), width, height, blocks)
        }
    }
}
