// Ported from linuxdoom-1.10/r_main.c (R_Init, R_RenderPlayerView)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.play.Level
import doom.play.Sector
import doom.video.Screen
import doom.wad.Wad

/** Draws a level as it is seen from a point of it. */
class Renderer(wad: Wad, private val viewport: Viewport) {
    private val textures = Textures.read(wad)
    private val flats = Flats(wad)
    private val sprites = Sprites.read(wad)
    private val colorMaps = ColorMaps.read(wad["COLORMAP"])

    fun draw(level: Level, view: View, screen: Screen) {
        val canvas = Canvas(screen, viewport)
        val planes = Planes(viewport.width)
        val walls = Walls(view, viewport, canvas, textures, colorMaps, planes)
        val spritePainter = SpritePainter(view, viewport, canvas, sprites, colorMaps)
        val painter =
            object : WallPainter by walls {
                override fun enter(sector: Sector) {
                    walls.enter(sector)
                    spritePainter.add(sector)
                }
            }
        BspWalker(view, viewport, painter).walk(level.bsp)

        val planePainter = PlanePainter(view, viewport, canvas, flats, colorMaps)
        for (plane in planes.all) {
            if (plane.flat == SKY_FLAT) {
                planePainter.paintSky(plane, textures[skyTextureOf(level.name)])
            } else {
                planePainter.paint(plane)
            }
        }

        spritePainter.paint(walls)
    }
}
