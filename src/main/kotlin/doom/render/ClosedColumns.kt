// Ported from linuxdoom-1.10/r_bsp.c (solidsegs, R_ClipSolidWallSegment, R_ClipPassWallSegment)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

/**
 * The columns that a wall already covers from top to bottom, as ranges in order that never touch.
 *
 * The original has room for 32 ranges and does not check it. Here there is room for as many as fit in [width] columns.
 */
internal class ClosedColumns(width: Int) {
    private val firsts = IntArray(width / 2 + 1)
    private val lasts = IntArray(width / 2 + 1)
    private var count = 0

    /** Gives [action] each run of columns from [first] to [last] that is still open. */
    inline fun forEachOpen(first: Int, last: Int, action: (first: Int, last: Int) -> Unit) {
        var open = first

        for (i in 0..<count) {
            if (firsts[i] > last) break
            if (firsts[i] > open) action(open, firsts[i] - 1)
            if (lasts[i] >= open) open = lasts[i] + 1
        }

        if (open <= last) action(open, last)
    }

    /** Closes the columns, joining in one range all those that it touches. */
    fun close(first: Int, last: Int) {
        var from = 0
        while (from < count && lasts[from] < first - 1) from++
        var to = from
        while (to < count && firsts[to] <= last + 1) to++

        val newFirst = if (from < to) minOf(first, firsts[from]) else first
        val newLast = if (from < to) maxOf(last, lasts[to - 1]) else last

        firsts.copyInto(firsts, destinationOffset = from + 1, startIndex = to, endIndex = count)
        lasts.copyInto(lasts, destinationOffset = from + 1, startIndex = to, endIndex = count)
        firsts[from] = newFirst
        lasts[from] = newLast
        count += 1 - (to - from)
    }

    fun areClosed(first: Int, last: Int): Boolean = (0..<count).any { firsts[it] <= first && last <= lasts[it] }
}
