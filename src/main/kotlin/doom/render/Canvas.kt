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

    /**
     * R_DrawSpan: draws the columns from [first] to [last] of a row, with a flat of 64 x 64.
     *
     * ([x], [y]) is the point of [source] for the first column, and ([stepX], [stepY]) what it advances in each one.
     */
    fun drawSpan(
        row: Int,
        first: Int,
        last: Int,
        source: ByteArray,
        colors: ByteArray,
        x: Fixed,
        y: Fixed,
        stepX: Fixed,
        stepY: Fixed,
    ) {
        val pixels = screen.pixels
        val rowStart = row * Screen.WIDTH
        var sourceX = x
        var sourceY = y

        for (column in first..last) {
            val color = source[(sourceY.toInt() and 63) * 64 + (sourceX.toInt() and 63)].toUByte().toInt()
            pixels[rowStart + column] = colors[color]
            sourceX += stepX
            sourceY += stepY
        }
    }
}
