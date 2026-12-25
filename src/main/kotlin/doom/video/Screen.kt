// Ported from linuxdoom-1.10/v_video.h and v_video.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.video

/** The picture the game draws, by rows. Each pixel is the number of a color of the [Palette]. */
class Screen {
    val pixels = ByteArray(WIDTH * HEIGHT)

    /** `screen[x, y]`: the number of the color, from 0 to 255. */
    operator fun get(x: Int, y: Int): Int = pixels[y * WIDTH + x].toUByte().toInt()

    operator fun set(x: Int, y: Int, color: Int) {
        pixels[y * WIDTH + x] = color.toByte()
    }

    /**
     * V_DrawPatch and V_DrawPatchFlipped: draws the picture with its origin at ([x], [y]).
     *
     * A picture that does not fit is reported and not drawn. The original stops the game if it was flipped.
     */
    fun draw(patch: Patch, x: Int = 0, y: Int = 0, flipped: Boolean = false) {
        val left = x - patch.leftOffSet
        val top = y - patch.topOffset

        if (left < 0 || left + patch.width > WIDTH || top < 0 || top + patch.height > HEIGHT) {
            System.err.println("Patch at $left,$top does not fit in the screen (ignored)")
            return
        }

        for ([index, column] in patch.columns.withIndex()) {
            val screenX = left + if (flipped) patch.width - 1 - index else index

            for (post in column) {
                var position = (top + post.top) * WIDTH + screenX

                for (pixel in post.pixels) {
                    pixels[position] = pixel
                    position += WIDTH
                }
            }
        }
    }

    companion object {
        const val WIDTH = 320
        const val HEIGHT = 200
    }
}
