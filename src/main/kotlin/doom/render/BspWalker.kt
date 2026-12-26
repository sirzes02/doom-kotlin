// Ported from linuxdoom-1.10/r_bsp.c (R_RenderBSPNode, R_Subsector, R_AddLine, R_CheckBBox)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.math.BoundingBox
import doom.play.BspNode
import doom.play.BspPart
import doom.play.Sector
import doom.play.Seg
import doom.play.SubSector

/** Receives the walls that are seen, from near to far. */
fun interface WallPainter {
    /** R_StoreWallRange: [seg] is seen from the column [first] to [last]. */
    fun paint(seg: Seg, first: Int, last: Int)

    /** R_Subsector: the walls that come next are around a piece of [sector]. */
    fun enter(sector: Sector) {}
}

/** Finds what is seen in one picture: a new picture needs a new walker. */
class BspWalker(private val view: View, private val viewport: Viewport, private val painter: WallPainter) {
    private val closed = ClosedColumns(viewport.width)

    /** Goes first to the half where the view is: what is there hides the other half, and never the other way round. */
    fun walk(part: BspPart) {
        when (part) {
            is SubSector -> {
                painter.enter(part.sector)
                for (seg in part.segs) add(seg, part.sector)
            }

            is BspNode -> {
                val onLeft = part.isOnLeft(view.x, view.y)
                walk(if (onLeft) part.left else part.right)
                if (canSee(if (onLeft) part.rightBox else part.leftBox))
                    walk(if (onLeft) part.right else part.left)
            }
        }
    }

    private fun add(seg: Seg, front: Sector) {
        val start = view.angleTo(seg.start.x, seg.start.y)
        val end = view.angleTo(seg.end.x, seg.end.y)

        // It is seen from behind
        if (start - end >= Angle.DEG_180) return

        val back = seg.backSector

        if (back != null && !isClosed(front, back) && isInvisible(seg, front, back)) return

        inColumns(start, end) { first, last ->
            closed.forEachOpen(first, last) { openFirst, openLast -> painter.paint(seg, openFirst, openLast) }

            if (back == null || isClosed(front, back)) closed.close(first, last)
        }
    }

    /** False when everything inside the box is out of the view or behind closed columns. */
    private fun canSee(box: BoundingBox): Boolean {
        val west = view.x <= box.left
        val east = !west && view.x >= box.right
        val north = view.y >= box.top
        val south = !north && view.y <= box.bottom

        if (!west && !east && !north && !south) return true

        // The two corners at the ends of what is seen of the box: checkcoord in the original
        val startX = if (north || (east && !south)) box.right else box.left
        val startY = if (west || (north && !east)) box.top else box.bottom
        val endX = if (north || (west && !south)) box.left else box.right
        val endY = if (east || (north && !west)) box.top else box.bottom

        val start = view.angleTo(startX, startY)
        val end = view.angleTo(endX, endY)

        if (start - end >= Angle.DEG_180) return true

        inColumns(start, end) { first, last -> return !closed.areClosed(first, last) }

        return false
    }

    /** Gives [action] the columns between two directions, if there are any in the view. */
    private inline fun inColumns(start: Angle, end: Angle, action: (first: Int, last: Int) -> Unit) {
        val span = start - end
        val clip = viewport.clipAngle
        var left = start - view.angle
        var right = end - view.angle

        if (left + clip > clip + clip) {
            if (left - clip >= span) return
            left = clip
        }

        if (clip - right > clip + clip) {
            if (-clip - right >= span) return
            right = -clip
        }

        val first = viewport.columnAt(left)
        val next = viewport.columnAt(right)

        if (first != next) action(first, next - 1)
    }
}

/** There is no gap between the two sectors, as in a door that is down. */
internal fun isClosed(front: Sector, back: Sector): Boolean =
    back.ceilingHeight <= front.floorHeight || back.floorHeight >= front.ceilingHeight

/** A line that only marks a place: both sides look the same and there is nothing in the middle. */
private fun isInvisible(seg: Seg, front: Sector, back: Sector): Boolean =
    back.ceilingHeight == front.ceilingHeight &&
        back.floorHeight == front.floorHeight &&
        back.ceilingFlat == front.ceilingFlat &&
        back.floorFlat == front.floorFlat &&
        back.light == front.light &&
        seg.side.middleTexture == null
