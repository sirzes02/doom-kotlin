package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.play.Seg
import doom.play.Slope
import doom.video.Screen

/** Not in the original: paints in gray the walls with nothing behind, until r_segs.c and its textures are ported. */
class SolidWalls(private val screen: Screen, private val view: View, private val viewport: Viewport) : WallPainter {
    override fun paint(seg: Seg, first: Int, last: Int) {
        val front = seg.frontSector
        val back = seg.backSector
        if (back != null && !isClosed(front, back)) return

        val normal = seg.angle + Angle.DEG_90
        val toStart = view.angleTo(seg.start.x, seg.start.y)
        val distance = view.distanceTo(seg.start.x, seg.start.y) * (normal - toStart).cos
        val color = GRAYS + (255 - front.light) / 8 + if (seg.line.slope == Slope.HORIZONTAL) 2 else 0

        for (x in first..last) {
            val fromCenter = viewport.angleAt(x)
            val scale = viewport.scaleOf(fromCenter, view.angle + fromCenter - normal, distance)
            val top = rowOf(front.ceilingHeight, scale)
            val bottom = rowOf(front.floorHeight, scale)

            for (y in 0..<viewport.height) {
                screen[x, y] =
                    when {
                        y < top -> CEILING
                        y < bottom -> color
                        else -> FLOOR
                    }
            }
        }
    }

    private fun rowOf(height: Fixed, scale: Fixed): Int =
        (viewport.centerY.toFixed() - (height - view.z) * scale).toInt()

    private companion object {
        /** Numbers of colors in the palette of the game: 32 grays from here, from light to dark, and two browns. */
        const val GRAYS = 80
        const val CEILING = 2
        const val FLOOR = 79
    }
}
