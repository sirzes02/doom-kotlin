// Ported from linuxdoom-1.10/r_draw.c (fuzzoffset, R_DrawFuzzColumn)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.video.Screen

/** Where each pixel of a shadow takes its color from: the row below (+) or the one above (-). */
private const val PATTERN = "+-+-++-++-+++-+++----+--++++-+-++--++----++++-++-+"

/** The shadows: what is behind them, a bit [darker] and out of its place. */
class Fuzz(private val darker: ByteArray) {
    private val offsets = IntArray(PATTERN.length) { if (PATTERN[it] == '+') Screen.WIDTH else -Screen.WIDTH }

    /** fuzzpos. It goes on from one picture to the next, and that is why the shadows tremble. */
    private var next = 0

    /** The color for the pixel at a [position] of the screen. */
    fun colorAt(position: Int, pixels: ByteArray): Byte {
        val color = pixels[position + offsets[next]].toUByte().toInt()
        next = if (next == offsets.lastIndex) 0 else next + 1
        return darker[color]
    }
}
