// Ported from linuxdoom-1.10/r_main.c (R_InitTextureMapping, R_ExecuteSetViewSize, R_ScaleFromGlobalAngle)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** The rectangle of the screen that shows the level, and which angle falls in each of its columns. */
class Viewport(val width: Int, val height: Int) {
    val centerX = width / 2
    val centerY = height / 2

    /** viewangletox: the column of each angle in front of the view, from right to left. */
    private val columns = IntArray(HALF_TURN)

    /** xtoviewangle: the smallest angle that falls in each column. */
    private val angles = IntArray(width + 1)

    init {
        // A quarter of a turn has to cover the whole width
        val focalLenght = centerX.toFixed() / Angle.DEG_45.tan

        for (i in columns.indices) {
            val tangent = fineAngle(i).tan
            columns[i] =
                when {
                    tangent > 2.toFixed() -> -1
                    tangent < (-2).toFixed() -> width + 1
                    else -> roundUp(centerX.toFixed() - tangent * focalLenght).coerceIn(-1, width + 1)
                }
        }

        for (x in angles.indices) {
            angles[x] = fineAngle(columns.indexOfFirst { it <= x }).bits.toInt()
        }

        // The columns just outside were only needed to find the angles
        for (i in columns.indices) columns[i] = columns[i].coerceIn(0, width)
    }

    /** Half of what the view covers. */
    val clipAngle: Angle = angleAt(0)

    /** The column where something is seen, for an [angle] from the center of the view of up to 90 degrees. */
    fun columnAt(angle: Angle): Int = columns[(angle + Angle.DEG_90).fineIndex]

    fun angleAt(column: Int): Angle = Angle(angles[column].toUInt())

    /**
     * R_ScaleFromGlobalAngle: how many pixels a unit of the map takes, on a wall at a [distance].
     *
     * The direction is given twice: [fromCenter] of the view, and [fromNormal], the shortest way to the wall.
     */
    fun scaleOf(fromCenter: Angle, fromNormal: Angle, distance: Fixed): Fixed {
        val numerator = centerX.toFixed() * fromNormal.cos
        val denominator = distance * fromCenter.cos

        if (denominator.bits <= numerator.toInt()) return MAX_SCALE

        val scale = numerator / denominator

        return when {
            scale > MAX_SCALE -> MAX_SCALE
            scale < MIN_SCALE -> MIN_SCALE
            else -> scale
        }
    }

    private companion object {
        /** Half of the 8192 parts in which the tables split a turn. */
        const val HALF_TURN = 4096

        val MAX_SCALE = 64.toFixed()
        val MIN_SCALE = Fixed(256)

        /** The angle number [index] of those in front of the view, which start at -90 degrees. */
        fun fineAngle(index: Int): Angle = Angle((index shl 19).toUInt()) - Angle.DEG_90

        fun roundUp(value: Fixed): Int = (value + Fixed.ONE - Fixed(1)).toInt()
    }
}
