// Ported from linuxdoom-1.10/p_sight.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed

/**
 * The slopes at which something can be seen from a height [z]: topslope and bottomslope.
 *
 * It begins open, and each hole that the look goes through can close it a little more.
 */
class SlopeRange(private val z: Fixed, bottom: Fixed, top: Fixed) {
    var bottom = bottom
        private set

    var top = top
        private set

    /** Goes through the hole between two sectors. False if nothing can be seen after it. */
    fun narrow(front: Sector, back: Sector, distance: Fixed): Boolean {
        val floor = maxOf(front.floorHeight, back.floorHeight)
        val ceiling = minOf(front.ceilingHeight, back.ceilingHeight)
        if (floor >= ceiling) return false

        if (front.floorHeight != back.floorHeight) bottom = maxOf(bottom, (floor - z) / distance)
        if (front.ceilingHeight != back.ceilingHeight) top = minOf(top, (ceiling - z) / distance)
        return top > bottom
    }
}

/** P_CheckSight: if there is a straight line from its eyes to some part of the [other]. */
fun Thing.sees(other: Thing): Boolean {
    val level = world.level
    if (level.reject[sector, other.sector]) return false

    val eyes = z + type.height - (type.height shr 2)
    val slopes = SlopeRange(eyes, bottom = other.z - eyes, top = other.z + other.type.height - eyes)
    return Look(Path(x, y, other.x - x, other.y - y), slopes).crosses(level.bsp)
}

/** A look on its way through the level. Here the slopes are for the whole path, and the distance goes from 0 to 1. */
private class Look(private val path: Path, private val slopes: SlopeRange) {
    private val endX = path.x + path.dx
    private val endY = path.y + path.dy

    /** P_CrossBSPNode and P_CrossSubsector: goes through the pieces from the nearest one, until something stops it. */
    fun crosses(part: BspPart): Boolean =
        when (part) {
            is SubSector -> part.segs.all { crosses(it) }
            is BspNode -> {
                val start = part.sideOf(path.x, path.y)
                val [near, far] = if (start == LineSide.LEFT) part.left to part.right else part.right to part.left

                // If it begins on the cut itself, it counts as the right side
                val isWhole = part.sideOf(endX, endY) == if (start == LineSide.ON) LineSide.RIGHT else start
                crosses(near) && (isWhole || crosses(far))
            }
        }

    private fun crosses(seg: Seg): Boolean {
        val line = seg.line
        if (path.sideOf(line.start.x, line.start.y) == path.sideOf(line.end.x, line.end.y)) return true
        if (line.sideOf(path.x, path.y) == line.sideOf(endX, endY)) return true

        val front = seg.frontSector
        val back = seg.backSector ?: return false
        val isOpen = front.floorHeight == back.floorHeight && front.ceilingHeight == back.ceilingHeight
        return isOpen || slopes.narrow(front, back, path.cut(line.start.x, line.start.y, line.dx, line.dy))
    }
}
