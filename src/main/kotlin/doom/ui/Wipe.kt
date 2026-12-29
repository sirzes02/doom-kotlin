// Ported from linuxdoom-1.10/f_wipe.c (wipe_initMelt, wipe_doMelt)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.math.Random
import doom.video.Screen

/** What falls together: two pixels. */
private const val STRIP_WIDTH = 2
private const val STRIPS = Screen.WIDTH / STRIP_WIDTH

/** The most that a strip waits before it falls. */
private const val LONGEST_WAIT = 15

/** While it has fallen less than this, it goes faster and faster. Then, always 8 rows. */
private const val SPEEDING_ROWS = 16
private const val FULL_SPEED = 8

/** The picture [before] melts, and what comes [after] is seen behind it. Both are the pixels of a screen. */
class Wipe(private val before: ByteArray, private val after: ByteArray, random: Random = Random()) {
    /** y: the rows that each strip has fallen, or how much it still waits if it is negative. */
    private val fallen = IntArray(STRIPS)

    init {
        // Each one begins almost when the one next to it
        fallen[0] = -(random.next() % (LONGEST_WAIT + 1))
        for (strip in 1..<STRIPS) {
            fallen[strip] = (fallen[strip - 1] + random.next() % 3 - 1).coerceIn(-LONGEST_WAIT, 0)
        }
    }

    val isOver: Boolean
        get() = fallen.all { it >= Screen.HEIGHT }

    /** wipe_doMelt, for one tic. */
    fun tick() {
        for ([strip, rows] in fallen.withIndex()) {
            fallen[strip] =
                when {
                    rows < 0 -> rows + 1
                    rows < SPEEDING_ROWS -> rows + rows + 1
                    else -> minOf(rows + FULL_SPEED, Screen.HEIGHT)
                }
        }
    }

    fun draw(screen: Screen) {
        for (y in 0..<Screen.HEIGHT) {
            for (strip in 0..<STRIPS) {
                val rows = maxOf(fallen[strip], 0)
                val position = y * Screen.WIDTH + strip * STRIP_WIDTH
                val source = if (y < rows) after else before
                val from = if (y < rows) position else position - rows * Screen.WIDTH
                source.copyInto(screen.pixels, position, from, from + STRIP_WIDTH)
            }
        }
    }
}
