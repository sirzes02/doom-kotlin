// Ported from linuxdoom-1.10/r_plane.c (R_DrawPlanes, R_MakeSpans, R_MapPlane)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** Draws the floors, the ceilings and the sky of one picture. */
class PlanePainter(
    private val view: View,
    private val viewport: Viewport,
    private val canvas: Canvas,
    private val flats: Flats,
    private val colorMaps: ColorMaps,
    private val time: Int,
) {
    /** What the point of the flat advances to the right, in each column, at a distance of 1. */
    private val stepX = (view.angle - Angle.DEG_90).cos / viewport.centerX.toFixed()
    private val stepY = -((view.angle - Angle.DEG_90).sin / viewport.centerX.toFixed())

    /** Where the span of each row began. */
    private val starts = IntArray(viewport.height)

    /** A wall is drawn by columns and a floor by rows: only the points of a row are at the same distance. */
    fun paint(plane: Plane) {
        val flat = flats[plane.flat, time]
        val height = (plane.height - view.z).absoluteValue
        var above = IntRange.EMPTY

        for (x in plane.columns.first..plane.columns.last + 1) {
            val rows = if (x in plane.columns) plane.topAt(x)..plane.bottomAt(x) else IntRange.EMPTY
            for (row in above) if (row !in rows) paintSpan(row, starts[row], x - 1, height, flat, plane.light)
            for (row in rows) if (row !in above) starts[row] = x
            above = rows
        }
    }

    private fun paintSpan(row: Int, first: Int, last: Int, height: Fixed, flat: ByteArray, light: Int) {
        val distance = height * viewport.distanceOf(row)
        val length = distance * viewport.stretchOf(first)
        val angle = view.angle + viewport.angleAt(first)

        canvas.drawSpan(
            row,
            first,
            last,
            source = flat,
            colors = colorMaps.forPlane(light, distance),
            x = view.x + angle.cos * length,
            y = -view.y - angle.sin * length,
            stepX = distance * stepX,
            stepY = distance * stepY,
        )
    }

    /** The sky is a wall that turns with the view, always at the same distance and with all its light. */
    fun paintSky(plane: Plane, texture: Texture) {
        for (x in plane.columns) {
            val angle = view.angle + viewport.angleAt(x)
            canvas.drawColumn(
                x,
                plane.topAt(x),
                plane.bottomAt(x),
                source = texture.column((angle.bits shr 22).toInt()),
                colors = colorMaps.sky,
                middle = 100.toFixed(),
                step = Fixed(Fixed.ONE.bits * 320 / viewport.width),
            )
        }
    }
}
