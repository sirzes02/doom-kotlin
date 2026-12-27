// Ported from linuxdoom-1.10/r_defs.h (node_t, subsector_t) and r_main.c (R_PointOnSide, R_PointInSubsector)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.BoundingBox
import doom.math.Fixed

/** A piece of the map: either cut in two, or small enough to have nothing hidden inside. */
sealed interface BspPart

/** A convex piece of a sector, with the walls it has. */
class SubSector(val segs: List<Seg>) : BspPart {
    val sector: Sector = segs.first().frontSector
}

/** A cut along the line that goes through ([x], [y]) in the direction ([dx], [dy]). */
class BspNode(
    private val x: Fixed,
    private val y: Fixed,
    private val dx: Fixed,
    private val dy: Fixed,
    val right: BspPart,
    val left: BspPart,
    val rightBox: BoundingBox,
    val leftBox: BoundingBox,
) : BspPart {
    /** R_PointOnSide: the half that holds the point. */
    fun childAt(pointX: Fixed, pointY: Fixed): BspPart = if (isOnLeft(pointX, pointY)) left else right

    /** P_DivlineSide. */
    fun sideOf(pointX: Fixed, pointY: Fixed): LineSide = sideOf(pointX, pointY, x, y, dx, dy)

    /** R_PointOnSide. */
    fun isOnLeft(pointX: Fixed, pointY: Fixed): Boolean = isOnLeft(pointX, pointY, x, y, dx, dy)
}

/** R_PointInSubsector: goes down the cuts until the piece that holds the point. */
tailrec fun BspPart.subSectorAt(x: Fixed, y: Fixed): SubSector =
    when (this) {
        is SubSector -> this
        is BspNode -> childAt(x, y).subSectorAt(x, y)
    }

/** If a point is to the left of the line that goes through ([x], [y]) in the direction ([dx], [dy]). */
internal fun isOnLeft(pointX: Fixed, pointY: Fixed, x: Fixed, y: Fixed, dx: Fixed, dy: Fixed): Boolean {
    if (dx == Fixed.ZERO) return if (pointX <= x) dy > Fixed.ZERO else dy < Fixed.ZERO
    if (dy == Fixed.ZERO) return if (pointY <= y) dx < Fixed.ZERO else dx > Fixed.ZERO

    val toX = pointX - x
    val toY = pointY - y

    if ((dx.bits xor dy.bits xor toX.bits xor toY.bits) < 0) return (dy.bits xor toX.bits) < 0

    // The direction loses its fraction, so the products fit
    return toY * Fixed(dx.toInt()) >= Fixed(dy.toInt()) * toX
}

enum class LineSide {
    RIGHT,
    LEFT,
    ON,
}

/** P_DivlineSide: as [isOnLeft], but it tells when the point is on the line. It works with whole units. */
internal fun sideOf(pointX: Fixed, pointY: Fixed, x: Fixed, y: Fixed, dx: Fixed, dy: Fixed): LineSide {
    fun leftIf(isLeft: Boolean) = if (isLeft) LineSide.LEFT else LineSide.RIGHT

    if (dx == Fixed.ZERO) {
        return if (pointX == x) LineSide.ON else leftIf(if (pointX < x) dy > Fixed.ZERO else dy < Fixed.ZERO)
    }
    if (dy == Fixed.ZERO) {
        // The original compares here x with y, and so does this: some things are seen or not because of it
        return if (pointX == y) LineSide.ON else leftIf(if (pointY <= y) dx < Fixed.ZERO else dx > Fixed.ZERO)
    }

    val left = dy.toInt() * (pointX - x).toInt()
    val right = (pointY - y).toInt() * dx.toInt()
    return if (left == right) LineSide.ON else leftIf(right > left)
}
