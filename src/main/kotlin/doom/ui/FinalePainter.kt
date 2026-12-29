// Ported from linuxdoom-1.10/f_finale.c (F_Drawer, F_TextWrite, F_BunnyScroll, F_CastDrawer, F_CastPrint)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.math.Angle
import doom.render.Flats
import doom.render.Sprites
import doom.video.Pictures
import doom.video.Screen
import doom.wad.Wad

/** Where the text begins, and how far each line is from the last one. */
private const val TEXT_MARGIN = 10
private const val LINE_HEIGHT = 11

/** The word at the end of the third episode. */
private const val END_X = (Screen.WIDTH - 13 * 8) / 2
private const val END_Y = (Screen.HEIGHT - 8 * 8) / 2

/** The feet of each one, and its name. */
private const val CAST_X = 160
private const val CAST_Y = 170
private const val NAME_Y = 180

/** Draws the end of the game. */
class FinalePainter(wad: Wad, private val font: Font) {
    private val pictures = Pictures(wad)
    private val flats = Flats(wad)

    /** Only DOOM II needs them here. */
    private val sprites by lazy { Sprites.read(wad) }

    fun draw(scene: Finale.Scene, screen: Screen) {
        when (scene) {
            is Finale.Scene.Story -> drawStory(scene, screen)
            is Finale.Scene.Page -> screen.draw(pictures[scene.picture])
            is Finale.Scene.Panorama -> drawPanorama(scene, screen)
            is Finale.Scene.Parade -> drawCast(scene.cast, screen)
        }
    }

    private fun drawStory(story: Finale.Scene.Story, screen: Screen) {
        screen.fill(flats[story.flat])
        for ([index, line] in story.text.lines().withIndex()) {
            font.write(screen, line, TEXT_MARGIN, TEXT_MARGIN + index * LINE_HEIGHT)
        }
    }

    private fun drawPanorama(panorama: Finale.Scene.Panorama, screen: Screen) {
        val first = pictures["PFUB2"]
        val second = pictures["PFUB1"]
        for (x in 0..<Screen.WIDTH) {
            val column = x + panorama.scrolled
            if (column < Screen.WIDTH) {
                screen.drawColumn(first, column, x)
            } else {
                screen.drawColumn(second, column - Screen.WIDTH, x)
            }
        }
        panorama.end?.let { screen.draw(pictures[it], END_X, END_Y) }
    }

    private fun drawCast(cast: Cast, screen: Screen) {
        screen.draw(pictures["BOSSBACK"])
        font.write(screen, cast.name, CAST_X - font.widthOf(cast.name) / 2, NAME_Y)

        // From the front
        val view = sprites[cast.state.frame].seenFrom(toThing = Angle.DEG_180, facing = Angle.ZERO)
        screen.draw(view.patch, CAST_X, CAST_Y, view.isFlipped)
    }
}
