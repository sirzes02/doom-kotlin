// Ported from linuxdoom-1.10/r_draw.c (R_DrawColumn)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Fixed
import doom.video.Screen

/** Draws in the part of the [screen] that shows the level. */
class Canvas(private val screen: Screen, private val viewport: Viewport) {
    /**
     * Draws the rows from [top] to [bottom] of the column [x].
     *
     * [middle] is the point of [source] that falls in the center of the view, and [step] what it advances in each row.
     */
    fun drawColumn(x: Int, top: Int, bottom: Int, source: ByteArray, colors: ByteArray, middle: Fixed, step: Fixed) {
        val pixels = screen.pixels
        var position = top * Screen.WIDTH + x
        var point = Fixed(middle.bits + (top - viewport.centerY) * step.bits)

        for (row in top..bottom) {
            val color = source[point.toInt() and 127].toUByte().toInt()
            pixels[position] = colors[color]
            position += Screen.WIDTH
            point += step
        }
    }
}
