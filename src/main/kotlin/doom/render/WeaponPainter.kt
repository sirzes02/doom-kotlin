// Ported from linuxdoom-1.10/r_things.c (R_DrawPSprite, R_DrawPlayerSprites)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.play.Arsenal
import doom.play.State
import doom.video.Screen

/** Draws the weapon of the player, over all the rest. */
internal class WeaponPainter(
    private val viewport: Viewport,
    private val canvas: Canvas,
    private val sprites: Sprites,
    private val colorMaps: ColorMaps,
) {
    /** pspritescale: the weapon is as wide as in a view of the whole screen, only smaller. */
    private val scale = Fixed(Fixed.ONE.bits * viewport.width / Screen.WIDTH)

    /** pspriteiscale. */
    private val step = Fixed(Fixed.ONE.bits * Screen.WIDTH / viewport.width)

    /** R_DrawPlayerSprites: with the [light] of the sector where the player is, or as a shadow if it is invisible. */
    fun paint(arsenal: Arsenal, light: Int, isShadow: Boolean) {
        for (overlay in arsenal.overlays) overlay.state?.let { paintOverlay(overlay, it, light, isShadow) }
    }

    /** R_DrawPSprite. */
    private fun paintOverlay(overlay: Arsenal.Overlay, state: State, light: Int, isShadow: Boolean) {
        val view = sprites[state.frame].seenFrom(Angle.ZERO, Angle.ZERO)
        val patch = view.patch
        val start = overlay.x - CENTER_X - patch.leftOffSet.toFixed()
        val left = columnOf(start)
        val right = columnOf(start + patch.width.toFixed()) - 1

        val columnStep = if (view.isFlipped) -step else step
        val first = if (view.isFlipped) patch.width.toFixed() - Fixed(1) else Fixed.ZERO
        val colors =
            when {
                isShadow -> null
                state.isBright -> colorMaps.brightest
                // Nothing is as near as the weapon
                else -> colorMaps.forWall(light, Fixed.MAX, viewport.width)
            }

        for (x in maxOf(left, 0)..minOf(right, viewport.width - 1)) {
            val column = Fixed(first.bits + columnStep.bits * (x - left))
            canvas.drawPosts(
                x,
                patch.columns[column.toInt()],
                colors,
                middle = CENTER_Y - overlay.y + patch.topOffset.toFixed(),
                scale,
                step,
                ceilingClip = -1,
                floorClip = viewport.height,
            )
        }
    }

    private fun columnOf(side: Fixed): Int = (viewport.centerX.toFixed() + side * scale).toInt()

    private companion object {
        val CENTER_X = 160.toFixed()

        /** BASEYCENTER, and half a pixel. */
        val CENTER_Y = 100.toFixed() + Fixed(Fixed.ONE.bits / 2)
    }
}
