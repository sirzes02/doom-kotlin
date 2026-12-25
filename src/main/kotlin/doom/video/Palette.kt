// Ported from linuxdoom-1.10/v_video.c (gammatable) and i_video.c (I_SetPalette)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.video

import doom.wad.Lump

/** The 256 colors of the screen, each one as 0xRRGGBB. */
class Palette(val colors: IntArray) {
    companion object {
        private const val COLORS = 256
        private const val BYTES = COLORS * 3

        /** The palettes of the lump PLAYPAL: the normal one, and those that tint the screen with pain or items. */
        fun readAll(lump: Lump): List<Palette> {
            val data = lump.data()

            fun channel() = brighten(data.get().toUByte().toInt())

            return List(lump.size / BYTES) {
                Palette(IntArray(COLORS) { (channel() shl 16) or (channel() shl 8) or channel() })
            }
        }

        private fun brighten(value: Int): Int = if (value < 128) value + 1 else value
    }
}
