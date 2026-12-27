// Ported from linuxdoom-1.10/p_maputl.c (P_PathTraverse and what it uses, P_AproxDistance)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed

/** divline_t: a straight way that begins in ([x], [y]) and advances ([dx], [dy]). */
class Path(val x: Fixed, val y: Fixed, val dx: Fixed, val dy: Fixed) {
    private val isLong = dx.absoluteValue > LONG || dy.absoluteValue > LONG

    /** PIT_AddLineIntercepts: how far the [line] is, from 0 to 1 and beyond, or null if the path does not cross it. */
    fun distanceTo(line: Line): Fixed? {
        // Each one is exact where the other one is not
        val isCrossed =
            if (isLong) {
                isOnLeft(line.start.x, line.start.y) != isOnLeft(line.end.x, line.end.y)
            } else {
                line.isBehind(x, y) != line.isBehind(x + dx, y + dy)
            }

        return if (isCrossed) cut(line).takeIf { it >= Fixed.ZERO } else null
    }

    /** P_PointOnDivlineSide: as the [isOnLeft] of the cuts of the map, but it loses other bits in the products. */
    private fun isOnLeft(pointX: Fixed, pointY: Fixed): Boolean {
        if (dx == Fixed.ZERO) return if (pointX <= x) dy > Fixed.ZERO else dy < Fixed.ZERO
        if (dy == Fixed.ZERO) return if (pointY <= y) dx < Fixed.ZERO else dx > Fixed.ZERO

        val toX = pointX - x
        val toY = pointY - y

        if ((dx.bits xor dy.bits xor toX.bits xor toY.bits) < 0) return (dy.bits xor toX.bits) < 0

        return (toY shr 8) * (dx shr 8) >= (dy shr 8) * (toX shr 8)
    }

    /** P_InterceptVector: the part of the path that is before the [line]. */
    private fun cut(line: Line): Fixed {
        val divisor = (line.dy shr 8) * dx - (line.dx shr 8) * dy
        if (divisor == Fixed.ZERO) return Fixed.ZERO

        return (((line.start.x - x) shr 8) * line.dy + ((y - line.start.y) shr 8) * line.dx) / divisor
    }

    private companion object {
        val LONG = 16.toFixed()
    }
}

/** intercept_t: a [line] that a path crosses, and the part of the path that is before it. */
class Crossing(val line: Line, val distance: Fixed)

/** P_PathTraverse: the lines between two points, from the nearest one. */
fun Level.crossings(fromX: Fixed, fromY: Fixed, toX: Fixed, toY: Fixed): List<Crossing> {
    val x = blockMap.awayFromEdgeX(fromX)
    val y = blockMap.awayFromEdgeY(fromY)
    val path = Path(x, y, toX - x, toY - y)

    return blockMap
        .linesAlong(path)
        .distinct()
        .mapNotNull { line -> path.distanceTo(line)?.let { Crossing(line, it) } }
        .filter { it.distance <= Fixed.ONE }
        .sortedBy { it.distance }
        .toList()
}

/** P_AproxDistance: the length of a move, more or less. */
fun approximateLength(dx: Fixed, dy: Fixed): Fixed {
    val width = dx.absoluteValue
    val height = dy.absoluteValue
    return width + height - (minOf(width, height) shr 1)
}
