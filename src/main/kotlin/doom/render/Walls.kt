// Ported from linuxdoom-1.10/r_segs.c (R_StoreWallRange, R_RenderSegLoop) and r_bsp.c (R_Subsector)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.play.LineFlag
import doom.play.Sector
import doom.play.Seg

/** Draws the walls of one picture, and leaves in [planes] what is seen of the floors and ceilings. */
class Walls(
    private val view: View,
    private val viewport: Viewport,
    private val canvas: Canvas,
    private val textures: Textures,
    private val colorMaps: ColorMaps,
    private val planes: Planes,
) : WallPainter {
    /** In each column, the last row that is taken from above and the first one that is taken from below. */
    private val ceilingClip = IntArray(viewport.width) { -1 }
    private val floorClip = IntArray(viewport.width) { viewport.height }

    /** Those of the current subsector. They are null when they are seen from behind. */
    private var ceiling: Plane? = null
    private var floor: Plane? = null

    override fun enter(sector: Sector) {
        val seesFloor = sector.floorHeight < view.z
        val seesCeiling = sector.ceilingHeight > view.z || sector.ceilingFlat == SKY_FLAT

        floor = if (seesFloor) planes.find(sector.floorHeight, sector.floorFlat, sector.light) else null
        ceiling = if (seesCeiling) planes.find(sector.ceilingHeight, sector.ceilingFlat, sector.light) else null
    }

    override fun paint(seg: Seg, first: Int, last: Int) {
        val front = seg.frontSector
        val back = seg.backSector
        val line = seg.line
        val surface = Surface(seg)

        val frontBottom = front.floorHeight - view.z
        val backTop = if (back == null) Fixed.ZERO else back.ceilingHeight - view.z
        val backBottom = if (back == null) Fixed.ZERO else back.floorHeight - view.z
        // Between two sectors with sky the wall is not seen, so that the buildings can have different heights
        val bothSky = front.ceilingFlat == SKY_FLAT && back?.ceilingFlat == SKY_FLAT
        val frontTop = if (bothSky) backTop else front.ceilingHeight - view.z

        val middle =
            if (back != null) null
            else
                surface.texture(seg.side.middleTexture) { height ->
                    if (line.has(LineFlag.DONT_PEG_BOTTOM)) frontBottom + height else frontTop
                }
        val upper =
            if (back == null || backTop >= frontTop) null
            else
                surface.texture(seg.side.topTexture) { height ->
                    if (line.has(LineFlag.DONT_PEG_TOP)) frontTop else backTop + height
                }
        val lower =
            if (back == null || backBottom <= frontBottom) null
            else
                surface.texture(seg.side.bottomTexture) {
                    if (line.has(LineFlag.DONT_PEG_BOTTOM)) frontTop else backBottom
                }

        val separate = back == null || isClosed(front, back) || back.light != front.light
        val showsCeiling = separate || backTop != frontTop || back.ceilingFlat != front.ceilingFlat
        val showsFloor = separate || backBottom != frontBottom || back.floorFlat != front.floorFlat

        val ceiling = if (showsCeiling) ceiling?.let { planes.reserve(it, first, last) } else null
        val floor = if (showsFloor) floor?.let { planes.reserve(it, first, last) } else null
        if (ceiling != null) this.ceiling = ceiling
        if (floor != null) this.floor = floor

        var scale = surface.scaleAt(first)
        val scaleStep = if (last > first) Fixed((surface.scaleAt(last) - scale).bits / (last - first)) else Fixed.ZERO
        val topEdge = Edge(frontTop, scale, scaleStep)
        val bottomEdge = Edge(frontBottom, scale, scaleStep)
        val upperEdge = Edge(backTop, scale, scaleStep)
        val lowerEdge = Edge(backBottom, scale, scaleStep)

        for (x in first..last) {
            val firstFree = ceilingClip[x] + 1
            val lastFree = floorClip[x] - 1
            val top = maxOf(topEdge.rowBelow, firstFree)
            val bottom = minOf(bottomEdge.rowAbove, lastFree)

            ceiling?.mark(x, firstFree, minOf(top - 1, lastFree))
            floor?.mark(x, maxOf(bottom + 1, firstFree), lastFree)

            if (middle != null) {
                surface.draw(middle, x, top, bottom, scale)
                ceilingClip[x] = viewport.height
                floorClip[x] = -1
            } else {
                if (upper != null) {
                    val end = minOf(upperEdge.rowAbove, lastFree)
                    surface.draw(upper, x, top, end, scale)
                    ceilingClip[x] = maxOf(end, top - 1)
                } else if (ceiling != null) {
                    ceilingClip[x] = top - 1
                }

                if (lower != null) {
                    val start = maxOf(lowerEdge.rowBelow, ceilingClip[x] + 1)
                    surface.draw(lower, x, start, bottom, scale)
                    floorClip[x] = minOf(start, bottom + 1)
                } else if (floor != null) {
                    floorClip[x] = bottom + 1
                }
            }

            scale += scaleStep
            topEdge.advance()
            bottomEdge.advance()
            upperEdge.advance()
            lowerEdge.advance()
        }
    }

    /** A texture, and the point of it that falls at the height of the eyes. */
    private class PlacedTexture(val texture: Texture, val middle: Fixed)

    /** The plane where a wall is: what does not change from its floor to its ceiling. */
    private inner class Surface(private val seg: Seg) {
        private val normal = seg.angle + Angle.DEG_90
        private val distance: Fixed
        private val offset: Fixed

        /** Walls in different directions get different light, so that the corners are seen. */
        private val light =
            seg.frontSector.light +
                when {
                    seg.start.y == seg.end.y -> -16
                    seg.start.x == seg.end.x -> 16
                    else -> 0
                }

        init {
            val toStart = normal - view.angleTo(seg.start.x, seg.start.y)
            val isLeft = toStart > Angle.DEG_180
            val turn = if (isLeft) -toStart else toStart
            val angle = if (turn > Angle.DEG_90) Angle.DEG_90 else turn
            val startDistance = view.distanceTo(seg.start.x, seg.start.y)
            val toFoot = startDistance * angle.sin

            distance = startDistance * (Angle.DEG_90 - angle).sin
            offset = seg.side.textureOffset + seg.offset + if (isLeft) toFoot else -toFoot
        }

        fun scaleAt(x: Int): Fixed {
            val fromCenter = viewport.angleAt(x)
            return viewport.scaleOf(fromCenter, view.angle + fromCenter - normal, distance)
        }

        /** [middleOf] receives the height of the texture. Without a name there is nothing to draw. */
        inline fun texture(name: String?, middleOf: (height: Fixed) -> Fixed): PlacedTexture? {
            val texture = textures[name ?: return null]
            return PlacedTexture(texture, middleOf(texture.height.toFixed()) + seg.side.rowOffset)
        }

        fun draw(placed: PlacedTexture, x: Int, top: Int, bottom: Int, scale: Fixed) {
            if (top > bottom) return
            val fromNormal = view.angle + viewport.angleAt(x) - normal

            canvas.drawColumn(
                x,
                top,
                bottom,
                source = placed.texture.column((offset - fromNormal.tan * distance).toInt()),
                colors = colorMaps.forWall(light, scale, viewport.width),
                middle = placed.middle,
                step = Fixed((UInt.MAX_VALUE / scale.bits.toUInt()).toInt()),
            )
        }
    }

    /**
     * Follows a horizontal edge of a wall through the columns of the screen.
     *
     * The rows have 12 bits of fraction and not 16: near a wall they are far out of the screen, and have to fit.
     */
    private inner class Edge(height: Fixed, scale: Fixed, scaleStep: Fixed) {
        private val shortHeight = Fixed(height.bits shr 4)
        private var row = (viewport.centerY shl 12) - (shortHeight * scale).bits
        private val step = -(shortHeight * scaleStep).bits

        /** The first whole row below the edge, and the last one that it touches above. */
        val rowBelow: Int
            get() = (row + 4095) shr 12

        val rowAbove: Int
            get() = row shr 12

        fun advance() {
            row += step
        }
    }
}
