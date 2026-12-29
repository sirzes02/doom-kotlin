// Ported from linuxdoom-1.10/v_video.c (gammatable) and i_video.c (I_SetPalette), with the table as a formula
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.video

import doom.wad.Lump
import kotlin.math.pow
import kotlin.math.roundToInt

/** The 256 colors of the screen, each one as 0xRRGGBB. */
class Palette(val colors: IntArray) {
    companion object {
        private const val COLORS = 256
        private const val BYTES = COLORS * 3

        /** usegamma: from 0 to this one, each [brightness][readAll] makes the dark colors clearer than the last one. */
        const val MAX_BRIGHTNESS = 4

        /** The palettes of the lump PLAYPAL: the normal one, and those that tint the screen with pain or items. */
        fun readAll(lump: Lump, brightness: Int = 0): List<Palette> {
            val data = lump.data()
            val levels = IntArray(COLORS) { brighten(it, brightness) }

            fun channel() = levels[data.get().toUByte().toInt()]

            return List(lump.size / BYTES) {
                Palette(IntArray(COLORS) { (channel() shl 16) or (channel() shl 8) or channel() })
            }
        }

        /** The original has these numbers in a table. The formula gives all of them, without a single difference. */
        private fun brighten(value: Int, brightness: Int): Int =
            (255 * ((value + 1) / 256.0).pow(1 - brightness / 8.0)).roundToInt()
    }
}
