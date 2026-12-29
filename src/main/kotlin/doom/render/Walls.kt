// Ported from linuxdoom-1.10/r_segs.c (R_StoreWallRange, R_RenderSegLoop, R_RenderMaskedSegRange)
// and r_bsp.c (R_Subsector)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.play.LineFlag
import doom.play.Sector
import doom.play.Seg

/** Draws the walls of one picture, and leaves in [planes] what is seen of the floors and ceilings. */
internal class Walls(
    private val view: View,
    private val viewport: Viewport,
    private val canvas: Canvas,
    private val textures: Textures,
    private val colorMaps: ColorMaps,
    private val planes: Planes,
    private val time: Int,
) : WallPainter {
    /** In each column, the last row that is taken from above and the first one that is taken from below. */
    private val ceilingClip = IntArray(viewport.width) { -1 }
    private val floorClip = IntArray(viewport.width) { viewport.height }

    /** Those of the current subsector. They are null when they are seen from behind. */
    private var ceiling: Plane? = null
    private var floor: Plane? = null

    /** The walls that can hide a sprite, from near to far. */
    val drawn: List<DrawnWall>
        field = mutableListOf()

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
        line.markAsMapped()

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

        val firstScale = surface.scaleAt(first)
        val lastScale = surface.scaleAt(last)
        val scaleStep = if (last > first) Fixed((lastScale - firstScale).bits / (last - first)) else Fixed.ZERO
        var scale = firstScale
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

        val masked = if (back == null) null else maskedTexture(surface, seg, back, width = last - first + 1)
        val topLimit = topLimit(front, back, masked != null)
        val bottomLimit = bottomLimit(front, back, masked != null)
        if (topLimit == Fixed.MAX && bottomLimit == Fixed.MIN) return

        val topClip = ceilingClip.copyOfRange(first, last + 1)
        val bottomClip = floorClip.copyOfRange(first, last + 1)
        // A closed door hides everything, although its texture does not cover all the rows
        if (back != null && back.floorHeight >= front.ceilingHeight) topClip.fill(viewport.height)
        if (back != null && back.ceilingHeight <= front.floorHeight) bottomClip.fill(-1)

        drawn +=
            DrawnWall(
                seg,
                first..last,
                firstScale,
                scaleStep,
                lastScale,
                topLimit,
                bottomLimit,
                topClip,
                bottomClip,
                masked,
            )
    }

    /** The height from which the wall hides the sprites: [Fixed.MIN] if it hides all, and [Fixed.MAX] if none. */
    private fun topLimit(front: Sector, back: Sector?, isMasked: Boolean): Fixed =
        when {
            back == null || back.floorHeight >= front.ceilingHeight -> Fixed.MIN
            front.ceilingHeight < back.ceilingHeight -> front.ceilingHeight
            back.ceilingHeight < view.z || isMasked -> Fixed.MIN
            else -> Fixed.MAX
        }

    /** The same below: [Fixed.MAX] if it hides all the sprites, and [Fixed.MIN] if none. */
    private fun bottomLimit(front: Sector, back: Sector?, isMasked: Boolean): Fixed =
        when {
            back == null || back.ceilingHeight <= front.floorHeight -> Fixed.MAX
            front.floorHeight > back.floorHeight -> front.floorHeight
            back.floorHeight > view.z || isMasked -> Fixed.MAX
            else -> Fixed.MIN
        }

    private fun maskedTexture(surface: Surface, seg: Seg, back: Sector, width: Int): MaskedTexture? {
        val front = seg.frontSector
        val placed =
            surface.texture(seg.side.middleTexture) { height ->
                if (seg.line.has(LineFlag.DONT_PEG_BOTTOM)) {
                    maxOf(front.floorHeight, back.floorHeight) + height - view.z
                } else {
                    minOf(front.ceilingHeight, back.ceilingHeight) - view.z
                }
            }
        return placed?.let { MaskedTexture(surface, it, width) }
    }

    /** R_RenderMaskedSegRange: draws the texture with holes of [wall], if it has one, in the columns that are left. */
    fun drawMasked(wall: DrawnWall, columns: IntRange) {
        val masked = wall.masked ?: return

        for (x in columns) {
            val index = x - wall.columns.first
            if (masked.isDrawn[index]) continue
            masked.isDrawn[index] = true

            val scale = Fixed(wall.firstScale.bits + index * wall.scaleStep.bits)
            masked.surface.drawPosts(masked.placed, x, scale, wall.ceilingClipAt(x), wall.floorClipAt(x))
        }
    }

    /** A texture, and the point of it that falls at the height of the eyes. */
    class PlacedTexture(val texture: Texture, val middle: Fixed)

    /** The plane where a wall is: what does not change from its floor to its ceiling. */
    inner class Surface(private val seg: Seg) {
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
            val texture = textures[name ?: return null, time]
            return PlacedTexture(texture, middleOf(texture.height.toFixed()) + seg.side.rowOffset)
        }

        fun draw(placed: PlacedTexture, x: Int, top: Int, bottom: Int, scale: Fixed) {
            if (top > bottom) return
            val source = placed.texture.column(textureColumn(x))
            canvas.drawColumn(x, top, bottom, source, colorsAt(scale), placed.middle, stepAt(scale))
        }

        fun drawPosts(placed: PlacedTexture, x: Int, scale: Fixed, ceilingClip: Int, floorClip: Int) {
            val posts = placed.texture.posts(textureColumn(x))
            canvas.drawPosts(x, posts, colorsAt(scale), placed.middle, scale, stepAt(scale), ceilingClip, floorClip)
        }

        private fun textureColumn(x: Int): Int {
            val fromNormal = view.angle + viewport.angleAt(x) - normal
            return (offset - fromNormal.tan * distance).toInt()
        }

        private fun colorsAt(scale: Fixed): ByteArray = colorMaps.forWall(light, scale, viewport.width)

        /** What the texture advances in each row: 1 / [scale]. */
        private fun stepAt(scale: Fixed) = Fixed((UInt.MAX_VALUE / scale.bits.toUInt()).toInt())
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
