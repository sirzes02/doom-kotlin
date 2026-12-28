// Ported from linuxdoom-1.10/r_things.c (R_AddSprites, R_ProjectSprite, R_DrawSprite, R_DrawMasked)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Fixed
import doom.math.toFixed
import doom.play.Sector
import doom.play.Thing
import doom.play.ThingFlag

/** vissprite_t: a sprite placed on the screen. The original has room for 128, and does not draw the rest. */
private class VisibleSprite(
    val thing: Thing,
    val view: SpriteView,
    val left: Int,
    val columns: IntRange,
    val scale: Fixed,
    /** Null for a shadow. */
    val colors: ByteArray?,
) {
    val top = thing.z + view.patch.topOffset.toFixed()
}

/** Draws the things of one picture, and the walls with holes, that can be in front of them or behind. */
internal class SpritePainter(
    private val view: View,
    private val viewport: Viewport,
    private val canvas: Canvas,
    private val sprites: Sprites,
    private val colorMaps: ColorMaps,
) {
    private val sectors = mutableSetOf<Sector>()
    private val visible = mutableListOf<VisibleSprite>()

    /** The rows that the walls take from the sprite that is being drawn, as in [Walls]. */
    private val ceilingClip = IntArray(viewport.width)
    private val floorClip = IntArray(viewport.width)

    /** R_AddSprites: a sector is seen many times, once for each of its subsectors. */
    fun add(sector: Sector) {
        if (!sectors.add(sector)) return
        for (thing in sector.things) project(thing, sector.light)?.let { visible += it }
    }

    /** R_ProjectSprite: where the thing is seen, or null if it is out of the view. */
    private fun project(thing: Thing, light: Int): VisibleSprite? {
        val dx = thing.x - view.x
        val dy = thing.y - view.y
        val depth = dx * view.angle.cos + dy * view.angle.sin
        if (depth < MIN_DEPTH) return null

        val side = dx * view.angle.sin - dy * view.angle.cos
        if (side.absoluteValue.bits > depth.bits shl 2) return null

        val spriteView = sprites[thing.state.frame].seenFrom(view.angleTo(thing.x, thing.y), thing.angle)
        val patch = spriteView.patch
        val scale = viewport.centerX.toFixed() / depth
        val start = side - patch.leftOffSet.toFixed()
        val left = columnOf(start, scale)
        val right = columnOf(start + patch.width.toFixed(), scale) - 1
        if (left > viewport.width || right < 0) return null

        return VisibleSprite(
            thing,
            spriteView,
            left,
            columns = maxOf(left, 0)..minOf(right, viewport.width - 1),
            scale,
            colors =
                when {
                    ThingFlag.SHADOW in thing.flags -> null
                    thing.state.isBright -> colorMaps.brightest
                    else -> colorMaps.forWall(light, scale, viewport.width)
                },
        )
    }

    private fun columnOf(side: Fixed, scale: Fixed): Int = (viewport.centerX.toFixed() + side * scale).toInt()

    /** R_DrawMasked: from far to near, so that what is near covers the rest. */
    fun paint(walls: Walls) {
        visible.sortBy { it.scale }
        for (sprite in visible) {
            clip(sprite, walls)
            draw(sprite)
        }

        for (wall in walls.drawn.asReversed()) walls.drawMasked(wall, wall.columns)
    }

    /**
     * The first half of R_DrawSprite: goes through the walls from far to near.
     *
     * The walls with holes that are behind the sprite are drawn now, before it.
     */
    private fun clip(sprite: VisibleSprite, walls: Walls) {
        for (x in sprite.columns) {
            ceilingClip[x] = NOT_CLIPPED
            floorClip[x] = NOT_CLIPPED
        }

        for (wall in walls.drawn.asReversed()) {
            val columns = maxOf(sprite.columns.first, wall.columns.first)..minOf(sprite.columns.last, wall.columns.last)
            if (columns.isEmpty()) continue

            if (isInFront(sprite, wall)) {
                walls.drawMasked(wall, columns)
                continue
            }

            if (sprite.top > wall.topLimit) {
                for (x in columns) if (ceilingClip[x] == NOT_CLIPPED) ceilingClip[x] = wall.ceilingClipAt(x)
            }
            if (sprite.thing.z < wall.bottomLimit) {
                for (x in columns) if (floorClip[x] == NOT_CLIPPED) floorClip[x] = wall.floorClipAt(x)
            }
        }

        for (x in sprite.columns) {
            if (ceilingClip[x] == NOT_CLIPPED) ceilingClip[x] = -1
            if (floorClip[x] == NOT_CLIPPED) floorClip[x] = viewport.height
        }
    }

    /** With one end of the wall nearer than the sprite and the other one farther, what counts is its side. */
    private fun isInFront(sprite: VisibleSprite, wall: DrawnWall): Boolean {
        if (wall.nearestScale < sprite.scale) return true
        return wall.farthestScale < sprite.scale && !wall.seg.isBehind(sprite.thing.x, sprite.thing.y)
    }

    /** R_DrawVisSprite. */
    private fun draw(sprite: VisibleSprite) {
        val patch = sprite.view.patch
        val step = Fixed.ONE / sprite.scale
        val columnStep = if (sprite.view.isFlipped) -step else step
        val start = if (sprite.view.isFlipped) patch.width.toFixed() - Fixed(1) else Fixed.ZERO
        var column = Fixed(start.bits + columnStep.bits * (sprite.columns.first - sprite.left))

        for (x in sprite.columns) {
            canvas.drawPosts(
                x,
                patch.columns[column.toInt()],
                sprite.colors,
                middle = sprite.top - view.z,
                sprite.scale,
                step,
                ceilingClip[x],
                floorClip[x],
            )
            column += columnStep
        }
    }

    private companion object {
        /** MINZ: what is nearer is not drawn. */
        val MIN_DEPTH = 4.toFixed()

        const val NOT_CLIPPED = -2
    }
}
