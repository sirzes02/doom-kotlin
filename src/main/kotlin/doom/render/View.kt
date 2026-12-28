// Ported from linuxdoom-1.10/r_main.c (R_SetupFrame, R_PointToAngle, R_PointToDist)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.play.Player

/** Where a picture is seen from, and in which direction. */
class View(val x: Fixed, val y: Fixed, val z: Fixed, val angle: Angle) {
    /** What the [player] sees. */
    constructor(player: Player) : this(player.thing.x, player.thing.y, player.eyes, player.angle)

    /** The direction of a point of the map, not counting where the view looks. */
    fun angleTo(pointX: Fixed, pointY: Fixed): Angle = Angle.towards(pointX - x, pointY - y)

    fun distanceTo(pointX: Fixed, pointY: Fixed): Fixed {
        val width = (pointX - x).absoluteValue
        val height = (pointY - y).absoluteValue
        val long = if (height > width) height else width
        val short = if (height > width) width else height

        // The original divides by zero here and reads outside its table
        if (long == Fixed.ZERO) return Fixed.ZERO

        return long / Angle.ofSlope(short / long).cos
    }
}
