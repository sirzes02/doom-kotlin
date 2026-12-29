// Ported from linuxdoom-1.10/r_main.c (R_InitTextureMapping, R_ExecuteSetViewSize, R_ScaleFromGlobalAngle)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.video.Screen

/** The rectangle of the screen that shows the level, from ([left], [top]), and which angle falls in each column. */
class Viewport(val width: Int, val height: Int, val left: Int = 0, val top: Int = 0) {
    val centerX = width / 2
    val centerY = height / 2

    /** viewangletox: the column of each angle in front of the view, from right to left. */
    private val columns = IntArray(HALF_TURN)

    /** xtoviewangle: the smallest angle that falls in each column. */
    private val angles = IntArray(width + 1)

    init {
        // A quarter of a turn has to cover the whole width
        val focalLength = centerX.toFixed() / Angle.DEG_45.tan

        for (i in columns.indices) {
            val tangent = fineAngle(i).tan
            columns[i] =
                when {
                    tangent > 2.toFixed() -> -1
                    tangent < (-2).toFixed() -> width + 1
                    else -> roundUp(centerX.toFixed() - tangent * focalLength).coerceIn(-1, width + 1)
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

    /** yslope: how far a floor is when it is seen in that row, for each unit that it is below the eyes. */
    private val distances =
        IntArray(height) { row ->
            val fromCenter = ((row - centerY).toFixed() + HALF).absoluteValue
            (centerX.toFixed() / fromCenter).bits
        }

    /** distscale: how much longer is the way to something seen in that column than if it were in the center. */
    private val stretches = IntArray(width) { (Fixed.ONE / angleAt(it).cos.absoluteValue).bits }

    fun distanceOf(row: Int): Fixed = Fixed(distances[row])

    fun stretchOf(column: Int): Fixed = Fixed(stretches[column])

    /**
     * R_ScaleFromGlobalAngle: how many pixels a unit of the map takes, on a wall at a [distance].
     *
     * The direction is given twice: [fromCenter] of the view, and [fromNormal], the shortest way to the wall.
     */
    fun scaleOf(fromCenter: Angle, fromNormal: Angle, distance: Fixed): Fixed {
        // Not cos, which reads the end of the table: a few numbers there differ in one from those of the beginning
        val numerator = centerX.toFixed() * (fromNormal + Angle.DEG_90).sin
        val denominator = distance * (fromCenter + Angle.DEG_90).sin

        if (denominator.bits <= numerator.toInt()) return MAX_SCALE

        val scale = numerator / denominator

        return when {
            scale > MAX_SCALE -> MAX_SCALE
            scale < MIN_SCALE -> MIN_SCALE
            else -> scale
        }
    }

    companion object {
        /** setblocks: how much of the screen is for the view. The last one leaves no room for the status bar. */
        val SIZES = 3..11

        /** The height of the view when there is a status bar under it. */
        private const val HEIGHT_OVER_BAR = 168

        /** The part of R_ExecuteSetViewSize and R_InitBuffer for the place of the view: in the middle. */
        fun ofSize(size: Int): Viewport {
            require(size in SIZES) { "not the size of a view: $size" }
            if (size == SIZES.last) return Viewport(Screen.WIDTH, Screen.HEIGHT)

            val width = size * 32
            // A number of rows that is a multiple of 8, as the pictures of the border
            val height = size * HEIGHT_OVER_BAR / 10 and 7.inv()
            return Viewport(width, height, (Screen.WIDTH - width) / 2, (HEIGHT_OVER_BAR - height) / 2)
        }

        /** Half of the 8192 parts in which the tables split a turn. */
        private const val HALF_TURN = 4096

        private val HALF = Fixed(Fixed.ONE.bits / 2)
        private val MAX_SCALE = 64.toFixed()
        private val MIN_SCALE = Fixed(256)

        /** The angle number [index] of those in front of the view, which start at -90 degrees. */
        private fun fineAngle(index: Int): Angle = Angle((index shl 19).toUInt()) - Angle.DEG_90

        private fun roundUp(value: Fixed): Int = (value + Fixed.ONE - Fixed(1)).toInt()
    }
}
