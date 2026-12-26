package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.play.LineFlag
import doom.play.Seg
import doom.play.Slope
import doom.video.Screen

/** Not in the original: paints only the walls with nothing behind, until r_segs.c is ported. */
class SolidWalls(
    private val screen: Screen,
    private val view: View,
    private val viewport: Viewport,
    private val textures: Textures,
    private val colorMaps: ColorMaps,
) : WallPainter {
    private val canvas = Canvas(screen, viewport)

    override fun paint(seg: Seg, first: Int, last: Int) {
        val front = seg.frontSector
        val back = seg.backSector
        if (back != null && !isClosed(front, back)) return

        val side = seg.side
        val texture = textures[(if (back == null) side.middleTexture else side.topTexture) ?: return]
        val textureTop =
            when {
                back == null && seg.line.has(LineFlag.DONT_PEG_BOTTOM) -> front.floorHeight + texture.height.toFixed()
                back == null || seg.line.has(LineFlag.DONT_PEG_TOP) -> front.ceilingHeight
                else -> back.ceilingHeight + texture.height.toFixed()
            }

        val normal = seg.angle + Angle.DEG_90
        val toStart = view.angleTo(seg.start.x, seg.start.y)
        val toStartDistance = view.distanceTo(seg.start.x, seg.start.y)
        val distance = toStartDistance * (normal - toStart).cos
        val offset = side.textureOffset + seg.offset - toStartDistance * (normal - toStart).sin

        // Walls in different directions get different light, so that the corners are seen
        val contrast =
            when (seg.line.slope) {
                Slope.HORIZONTAL -> -16
                Slope.VERTICAL -> 16
                else -> 0
            }

        for (x in first..last) {
            val fromCenter = viewport.angleAt(x)
            val fromNormal = view.angle + fromCenter - normal
            val scale = viewport.scaleOf(fromCenter, fromNormal, distance)
            val top = rowOf(front.ceilingHeight, scale).coerceIn(0, viewport.height)
            val bottom = rowOf(front.floorHeight, scale).coerceIn(0, viewport.height)

            for (y in 0..<top) screen[x, y] = CEILING
            canvas.drawColumn(
                x,
                top,
                bottom - 1,
                source = texture.column((offset - fromNormal.tan * distance).toInt()),
                colors = colorMaps.forWall(front.light + contrast, scale, viewport.width),
                middle = textureTop - view.z + side.rowOffset,
                step = Fixed((UInt.MAX_VALUE / scale.bits.toUInt()).toInt()),
            )
            for (y in bottom..<viewport.height) screen[x, y] = FLOOR
        }
    }

    private fun rowOf(height: Fixed, scale: Fixed): Int =
        (viewport.centerY.toFixed() - (height - view.z) * scale).toInt()

    private companion object {
        /** Two browns of the palette of the game. */
        const val CEILING = 2
        const val FLOOR = 79
    }
}
