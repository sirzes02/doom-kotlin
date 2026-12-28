// Ported from linuxdoom-1.10/r_data.c (R_InitColormaps) and r_main.c (scalelight)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Fixed
import doom.math.toFixed
import doom.wad.Lump

/** Tables that change each color for a darker one: the first changes nothing, the number 31 is almost black. */
class ColorMaps(private val maps: List<ByteArray>, private val extraLight: Int = 0) {
    /** The same tables for a moment with more light, such as that of a shot. */
    fun withExtraLight(extraLight: Int) = ColorMaps(maps, extraLight)

    private fun levelOf(light: Int): Int = ((light shr 4) + extraLight).coerceIn(0, 15)

    /**
     * The table for a wall in a sector with that [light], from 0 to 255: the bigger the [scale], the nearer it is.
     *
     * The original keeps the results in a table, scalelight. Today the calculation costs the same as reading it.
     */
    fun forWall(light: Int, scale: Fixed, viewWidth: Int): ByteArray {
        val level = levelOf(light)
        val nearness = (scale.bits shr 12).coerceAtMost(47)
        val map = (15 - level) * 4 - nearness * 320 / viewWidth / 2

        return maps[map.coerceIn(0, 31)]
    }

    /** The same for a floor or ceiling, by its [distance]. The original has another table for this: zlight. */
    fun forPlane(light: Int, distance: Fixed): ByteArray {
        val level = levelOf(light)
        // Without sign, as a floor that is too far does not fit in a Fixed and gives a negative distance
        val farness = (distance.bits ushr 20).coerceAtMost(127)
        val scale = 160.toFixed() / Fixed((farness + 1) shl 20)
        val map = (15 - level) * 4 - (scale.bits shr 12) / 2

        return maps[map.coerceIn(0, 31)]
    }

    /** The table that changes nothing. */
    val brightest: ByteArray
        get() = maps.first()

    /** The one of the shadows: a bit darker than the light of the day. */
    val shadow: ByteArray
        get() = maps[6]

    companion object {
        private const val SIZE = 256

        fun read(lump: Lump): ColorMaps {
            val data = lump.data()
            return ColorMaps(List(lump.size / SIZE) { ByteArray(SIZE).also { data.get(it) } })
        }
    }
}
