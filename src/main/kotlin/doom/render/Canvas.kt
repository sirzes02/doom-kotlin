// Ported from linuxdoom-1.10/r_draw.c (R_DrawColumn, R_DrawFuzzColumn, R_DrawSpan) and r_things.c (R_DrawMaskedColumn)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Fixed
import doom.math.toFixed
import doom.video.Post
import doom.video.Screen

/** Draws in the part of the [screen] that shows the level. */
class Canvas(private val screen: Screen, private val viewport: Viewport, private val fuzz: Fuzz) {
    /** columnofs and ylookup: where a pixel of the view is in the screen. */
    private fun positionOf(x: Int, row: Int): Int = (viewport.top + row) * Screen.WIDTH + viewport.left + x

    /**
     * R_DrawColumn: draws the rows from [top] to [bottom] of the column [x].
     *
     * [middle] is the point of [source] that falls in the center of the view, and [step] what it advances in each row.
     */
    fun drawColumn(x: Int, top: Int, bottom: Int, source: ByteArray, colors: ByteArray, middle: Fixed, step: Fixed) {
        val pixels = screen.pixels
        var position = positionOf(x, top)
        var point = Fixed(middle.bits + (top - viewport.centerY) * step.bits)

        for (row in top..bottom) {
            val color = source[point.toInt() and 127].toUByte().toInt()
            pixels[position] = colors[color]
            position += Screen.WIDTH
            point += step
        }
    }

    /** R_DrawFuzzColumn: the same rows, but only their shadow. */
    fun drawShadow(x: Int, top: Int, bottom: Int) {
        val pixels = screen.pixels

        // The first and the last row do not have another one at both sides
        for (row in maxOf(top, 1)..minOf(bottom, viewport.height - 2)) {
            val position = positionOf(x, row)
            pixels[position] = fuzz.colorAt(position, pixels)
        }
    }

    /**
     * R_DrawMaskedColumn: draws a column with holes at a [scale], in the rows between [ceilingClip] and [floorClip].
     *
     * [middle] is the point of the picture that falls in the center of the view. Without [colors], it is a shadow.
     */
    fun drawPosts(
        x: Int,
        posts: List<Post>,
        colors: ByteArray?,
        middle: Fixed,
        scale: Fixed,
        step: Fixed,
        ceilingClip: Int,
        floorClip: Int,
    ) {
        val pictureTop = viewport.centerY.toFixed() - middle * scale

        for (post in posts) {
            val postTop = pictureTop + Fixed(scale.bits * post.top)
            val postBottom = postTop + Fixed(scale.bits * post.pixels.size)
            val top = maxOf((postTop + Fixed.ONE - Fixed(1)).toInt(), ceilingClip + 1)
            val bottom = minOf((postBottom - Fixed(1)).toInt(), floorClip - 1)

            if (colors == null) {
                drawShadow(x, top, bottom)
            } else {
                drawColumn(x, top, bottom, post.source, colors, middle - post.top.toFixed(), step)
            }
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
        val rowStart = positionOf(x = 0, row)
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
