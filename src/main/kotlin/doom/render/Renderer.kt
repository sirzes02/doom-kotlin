// Ported from linuxdoom-1.10/r_main.c (R_Init, R_RenderPlayerView)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.play.Level
import doom.play.Player
import doom.play.Power
import doom.play.Sector
import doom.video.Screen
import doom.wad.Wad

/** Draws a level as it is seen from a point of it. */
class Renderer(wad: Wad, private val viewport: Viewport) {
    val textures = Textures.read(wad)
    private val flats = Flats(wad)
    private val sprites = Sprites.read(wad)
    private val colorMaps = ColorMaps.read(wad["COLORMAP"])
    private val fuzz = Fuzz(colorMaps.shadow)

    /** R_RenderPlayerView: what the [player] sees, with its weapon. */
    fun draw(player: Player, screen: Screen) {
        val thing = player.thing
        val colorMaps = colorMapsFor(player)

        // The original chooses the pictures that move before the time advances
        draw(thing.world.level, View(player), screen, colorMaps, thing.world.time - 1)
        WeaponPainter(viewport, Canvas(screen, viewport, fuzz), sprites, colorMaps)
            .paint(player.arsenal, thing.sector.light, isShadow = player.powers.isShown(Power.INVISIBILITY))
    }

    /** The end of P_PlayerThink. The original sees a new power one tic later. */
    private fun colorMapsFor(player: Player): ColorMaps {
        val powers = player.powers

        return when {
            powers.isShown(Power.INVULNERABILITY) -> colorMaps.only(ColorMaps.INVERSE)
            // While the other one blinks, the goggles are not seen either
            Power.INVULNERABILITY !in powers && powers.isShown(Power.INFRARED) ->
                colorMaps.only(ColorMaps.ALMOST_BRIGHT)

            else -> colorMaps.withExtraLight(player.arsenal.extraLight)
        }
    }

    fun draw(level: Level, view: View, screen: Screen, colorMaps: ColorMaps = this.colorMaps, time: Int = 0) {
        val canvas = Canvas(screen, viewport, fuzz)
        val planes = Planes(viewport.width)
        val walls = Walls(view, viewport, canvas, textures, colorMaps, planes, time)
        val spritePainter = SpritePainter(view, viewport, canvas, sprites, colorMaps)
        val painter =
            object : WallPainter by walls {
                override fun enter(sector: Sector) {
                    walls.enter(sector)
                    spritePainter.add(sector)
                }
            }
        BspWalker(view, viewport, painter).walk(level.bsp)

        val planePainter = PlanePainter(view, viewport, canvas, flats, colorMaps, time)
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
