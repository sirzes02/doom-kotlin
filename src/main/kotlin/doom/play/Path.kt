// Ported from linuxdoom-1.10/p_maputl.c (P_PathTraverse and what it uses, P_AproxDistance)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed

/** What can be in the way of a path. */
sealed interface Obstacle

/** divline_t: a straight way that begins in ([x], [y]) and advances ([dx], [dy]). */
class Path(val x: Fixed, val y: Fixed, val dx: Fixed, val dy: Fixed) {
    private val isLong = dx.absoluteValue > LONG || dy.absoluteValue > LONG

    /** How far the [obstacle] is, from 0 to 1 and beyond, or null if the path does not cross it. */
    fun distanceTo(obstacle: Obstacle): Fixed? =
        when (obstacle) {
            is Line -> distanceToLine(obstacle)
            is Thing -> distanceToThing(obstacle)
        }?.takeIf { it >= Fixed.ZERO }

    /** PIT_AddLineIntercepts. */
    private fun distanceToLine(line: Line): Fixed? {
        // Each one is exact where the other one is not
        val isCrossed =
            if (isLong) {
                isOnLeft(line.start.x, line.start.y) != isOnLeft(line.end.x, line.end.y)
            } else {
                line.isBehind(x, y) != line.isBehind(x + dx, y + dy)
            }

        return if (isCrossed) cut(line.start.x, line.start.y, line.dx, line.dy) else null
    }

    /** PIT_AddThingIntercepts: a thing is the diagonal of its square that is more across the path. */
    private fun distanceToThing(thing: Thing): Fixed? {
        val radius = thing.type.radius
        val height = if ((dx.bits xor dy.bits) > 0) -radius else radius
        val startX = thing.x - radius
        val startY = thing.y - height

        val isCrossed = isOnLeft(startX, startY) != isOnLeft(thing.x + radius, thing.y + height)
        return if (isCrossed) cut(startX, startY, radius + radius, height + height) else null
    }

    /** P_DivlineSide. */
    fun sideOf(pointX: Fixed, pointY: Fixed): LineSide = sideOf(pointX, pointY, x, y, dx, dy)

    /** P_PointOnDivlineSide: as the [isOnLeft] of the cuts of the map, but it loses other bits in the products. */
    private fun isOnLeft(pointX: Fixed, pointY: Fixed): Boolean {
        if (dx == Fixed.ZERO) return if (pointX <= x) dy > Fixed.ZERO else dy < Fixed.ZERO
        if (dy == Fixed.ZERO) return if (pointY <= y) dx < Fixed.ZERO else dx > Fixed.ZERO

        val toX = pointX - x
        val toY = pointY - y

        if ((dx.bits xor dy.bits xor toX.bits xor toY.bits) < 0) return (dy.bits xor toX.bits) < 0

        return (toY shr 8) * (dx shr 8) >= (dy shr 8) * (toX shr 8)
    }

    /** P_InterceptVector: the part of the path that is before a line from ([fromX], [fromY]). */
    internal fun cut(fromX: Fixed, fromY: Fixed, lineDx: Fixed, lineDy: Fixed): Fixed {
        val divisor = (lineDy shr 8) * dx - (lineDx shr 8) * dy
        if (divisor == Fixed.ZERO) return Fixed.ZERO

        return (((fromX - x) shr 8) * lineDy + ((y - fromY) shr 8) * lineDx) / divisor
    }

    private companion object {
        val LONG = 16.toFixed()
    }
}

/** intercept_t: an [obstacle] that a path crosses, and the part of the path that is before it. */
class Crossing<out T : Obstacle>(val obstacle: T, val distance: Fixed)

/** The beginning of P_PathTraverse: the path between two points. */
fun Level.pathBetween(fromX: Fixed, fromY: Fixed, toX: Fixed, toY: Fixed): Path {
    val x = blockMap.awayFromEdgeX(fromX)
    val y = blockMap.awayFromEdgeY(fromY)
    return Path(x, y, toX - x, toY - y)
}

/** P_PathTraverse: the lines between two points, from the nearest one. */
fun Level.crossings(fromX: Fixed, fromY: Fixed, toX: Fixed, toY: Fixed): List<Crossing<Line>> {
    val path = pathBetween(fromX, fromY, toX, toY)
    return path.crossingsOf(blockMap.linesAlong(path))
}

/** P_PathTraverse with PT_ADDTHINGS: the lines and the things, from the nearest one. */
fun Level.obstacles(path: Path): List<Crossing<Obstacle>> = path.crossingsOf(blockMap.obstaclesAlong(path))

/** P_TraverseIntercepts. */
private fun <T : Obstacle> Path.crossingsOf(obstacles: Sequence<T>): List<Crossing<T>> =
    obstacles
        .distinct()
        .mapNotNull { obstacle -> distanceTo(obstacle)?.let { Crossing(obstacle, it) } }
        .filter { it.distance <= Fixed.ONE }
        .sortedBy { it.distance }
        .toList()

/** P_AproxDistance: the length of a move, more or less. */
fun approximateLength(dx: Fixed, dy: Fixed): Fixed {
    val width = dx.absoluteValue
    val height = dy.absoluteValue
    return width + height - (minOf(width, height) shr 1)
}
