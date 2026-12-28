// Ported from linuxdoom-1.10/p_maputl.c (P_BlockLinesIterator, P_BlockThingsIterator) and p_setup.c (P_LoadBlockMap)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.toFixed
import doom.wad.Lump
import kotlin.math.sign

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

    /**
     * The things of the squares that [box] touches, row by row.
     *
     * If one goes to another square meanwhile, this goes on from there, as the original: some can come twice, or never.
     */
    fun thingsAround(box: BoundingBox): Sequence<Thing> = sequence {
        val columns = blockOf(box.left - left)..blockOf(box.right - left)

        for (row in blockOf(box.bottom - bottom)..blockOf(box.top - bottom)) {
            for (column in columns) {
                if (column in 0..<width && row in 0..<height) yieldAll(thingsOf(row * width + column))
            }
        }
    }

    /** The same things as [forEachThingNear], for an action that can also move them or take away others. */
    fun thingsNear(box: BoundingBox): Sequence<Thing> = sequence {
        forEachBlock(box, MAX_RADIUS) { block -> yieldAll(thingsOf(block)) }
    }

    private fun thingsOf(block: Int): Sequence<Thing> = generateSequence(things[block].lastOrNull()) { it.nextInBlock }

    /** The lines of the squares that a [path] goes through, in order. A long line can come more than once. */
    fun linesAlong(path: Path): Sequence<Line> = blocksAlong(path).flatMap { lines[it] }

    /** The same with the things of each square, that come after its lines. */
    fun obstaclesAlong(path: Path): Sequence<Obstacle> =
        blocksAlong(path).flatMap { lines[it] + things[it].asReversed() }

    /** The end of P_PathTraverse: from square to square, through the side where the path leaves each one. */
    private fun blocksAlong(path: Path): Sequence<Int> = sequence {
        val fromX = path.x - left
        val fromY = path.y - bottom
        val columns = Steps(fromX, path.dx, fromY, path.dy)
        val rows = Steps(fromY, path.dy, fromX, path.dx)

        // The original has this limit too, because with the rounding it can miss the last square
        repeat(MAX_BLOCKS) {
            if (columns.block in 0..<width && rows.block in 0..<height) yield(rows.block * width + columns.block)
            if (columns.isLast && rows.isLast) return@sequence

            if (columns.crossing.toInt() == rows.block) {
                columns.advance()
            } else if (rows.crossing.toInt() == columns.block) {
                rows.advance()
            }
        }
    }

    /** The original moves one unit the paths that begin exactly in the edge of a square. */
    fun awayFromEdgeX(x: Fixed): Fixed = if (isEdge(x - left)) x + Fixed.ONE else x

    fun awayFromEdgeY(y: Fixed): Fixed = if (isEdge(y - bottom)) y + Fixed.ONE else y

    /**
     * The columns that a path goes through, or the rows.
     *
     * It begins in [from] and advances [length], while in the other direction it does it in [acrossFrom] and
     * [acrossLength].
     */
    private class Steps(from: Fixed, length: Fixed, acrossFrom: Fixed, acrossLength: Fixed) {
        var block = blockOf(from)
            private set

        private val last = blockOf(from + length)
        private val direction = (last - block).sign

        /** What the path advances across in each square. If it never leaves the first one, more than any map has. */
        private val slope = if (direction == 0) 256.toFixed() else acrossLength / length.absoluteValue

        /** Where the path leaves the square, across, in squares. */
        var crossing = (acrossFrom shr BLOCK_BITS) + toEdge(from shr BLOCK_BITS) * slope
            private set

        val isLast: Boolean
            get() = block == last

        fun advance() {
            block += direction
            crossing += slope
        }

        private fun toEdge(position: Fixed): Fixed {
            val fraction = position - position.toInt().toFixed()
            return when (direction) {
                -1 -> fraction
                1 -> Fixed.ONE - fraction
                else -> Fixed.ONE
            }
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

        private const val MAX_BLOCKS = 64

        /** MAPBTOFRAC: a square has 128 units. */
        private const val BLOCK_BITS = 7

        /** MAPBLOCKSHIFT: from a distance to a number of squares. */
        private fun blockOf(distance: Fixed): Int = (distance shr BLOCK_BITS).toInt()

        private fun isEdge(distance: Fixed): Boolean = distance.bits % (1 shl BLOCK_BITS + Fixed.FRACTION_BITS) == 0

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
