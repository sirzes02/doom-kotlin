// Ported from linuxdoom-1.10/am_map.c (fpoint_t, AM_clipMline, AM_drawFline)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.video

/** A place of the screen, or out of it. As a point of the map, it is only a number. */
@JvmInline
value class Pixel private constructor(private val packed: Long) {
    constructor(x: Int, y: Int) : this((x.toLong() shl 32) or y.toUInt().toLong())

    operator fun component1(): Int = (packed shr 32).toInt()

    operator fun component2(): Int = packed.toInt()
}

/** The sides by which a pixel is out. It can be two of them at once: they are bits because there are a lot of lines. */
private const val LEFT = 1
private const val RIGHT = 2
private const val BOTTOM = 4
private const val TOP = 8

/** Draws the part of a line that falls in the first [height] rows. It cuts it by the sides, one after another. */
tailrec fun Screen.drawLine(start: Pixel, end: Pixel, color: Int, height: Int = Screen.HEIGHT) {
    val startSides = sidesOf(start, height)
    val endSides = sidesOf(end, height)

    when {
        startSides and endSides != 0 -> return
        startSides != 0 -> drawLine(cut(start, end, startSides, height), end, color, height)
        endSides != 0 -> drawLine(start, cut(start, end, endSides, height), color, height)
        else -> drawWholeLine(start, end, color)
    }
}

/** DOOUTCODE. */
private fun sidesOf(pixel: Pixel, height: Int): Int {
    val [x, y] = pixel
    val vertical = if (y < 0) TOP else if (y >= height) BOTTOM else 0
    val horizontal = if (x < 0) LEFT else if (x >= Screen.WIDTH) RIGHT else 0
    return vertical or horizontal
}

/** Where the line goes through one of those [sides]. In 64 bits: with a lot of zoom, the original overflows. */
private fun cut(start: Pixel, end: Pixel, sides: Int, height: Int): Pixel {
    val [x, y] = start
    val [endX, endY] = end
    val dx = (endX - x).toLong()
    val dy = (endY - y).toLong()

    return when {
        sides and TOP != 0 -> Pixel(x + (dx * y / -dy).toInt(), 0)
        sides and BOTTOM != 0 -> Pixel(x + (dx * (y - height) / -dy).toInt(), height - 1)
        sides and RIGHT != 0 -> Pixel(Screen.WIDTH - 1, y + (dy * (Screen.WIDTH - 1 - x) / dx).toInt())
        else -> Pixel(0, y + (dy * -x / dx).toInt())
    }
}

/** Bresenham: goes one pixel at a time along the longest side, and sometimes also along the other one. */
private fun Screen.drawWholeLine(start: Pixel, end: Pixel, color: Int) {
    var [x, y] = start
    val [endX, endY] = end
    val stepX = if (endX < x) -1 else 1
    val stepY = if (endY < y) -1 else 1
    val width = 2 * (endX - x) * stepX
    val height = 2 * (endY - y) * stepY
    val isWide = width > height

    // How far it is from needing a step to the side
    var error = if (isWide) height - width / 2 else width - height / 2
    while (true) {
        this[x, y] = color
        if (if (isWide) x == endX else y == endY) return

        if (error >= 0) {
            if (isWide) y += stepY else x += stepX
            error -= if (isWide) width else height
        }
        if (isWide) x += stepX else y += stepY
        error += if (isWide) height else width
    }
}
