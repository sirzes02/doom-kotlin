// Ported from linuxdoom-1.10/r_draw.c (R_DrawColumn, R_DrawSpan) and r_things.c (R_DrawMaskedColumn)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Fixed
import doom.math.toFixed
import doom.video.Post
import doom.video.Screen

/** Draws in the part of the [screen] that shows the level. */
class Canvas(private val screen: Screen, private val viewport: Viewport) {
    /**
     * R_DrawColumn: draws the rows from [top] to [bottom] of the column [x].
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
     * R_DrawMaskedColumn: draws a column with holes at a [scale], in the rows between [ceilingClip] and [floorClip].
     *
     * [middle] is the point of the picture that falls in the center of the view.
     */
    fun drawPosts(
        x: Int,
        posts: List<Post>,
        colors: ByteArray,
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
            val top = (postTop + Fixed.ONE - Fixed(1)).toInt()
            val bottom = (postBottom - Fixed(1)).toInt()

            drawColumn(
                x,
                maxOf(top, ceilingClip + 1),
                minOf(bottom, floorClip - 1),
                post.source,
                colors,
                middle - post.top.toFixed(),
                step,
            )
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
