// Ported from linuxdoom-1.10/r_draw.c (R_FillBackScreen, R_DrawViewBorder)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.render.Flats
import doom.render.Viewport
import doom.video.Pictures
import doom.video.Screen
import doom.wad.Wad

/** What each picture of the frame measures. */
private const val TILE = 8

/** What there is around a view that does not fill the screen. */
class ViewBorder(wad: Wad) {
    private val pictures = Pictures(wad)
    private val flats = Flats(wad)

    /** That of DOOM II, if this is it. */
    private val flat = if ("GRNROCK" in wad) "GRNROCK" else "FLOOR7_2"

    /** It is drawn before the view. The original keeps a copy of it, to repaint only what a menu has covered. */
    fun draw(viewport: Viewport, screen: Screen) {
        if (viewport.width == Screen.WIDTH) return

        screen.fill(flats[flat], StatusBar.TOP)

        val left = viewport.left - TILE
        val top = viewport.top - TILE
        val right = viewport.left + viewport.width
        val bottom = viewport.top + viewport.height
        for (x in viewport.left..<right step TILE) {
            screen.draw(pictures["BRDR_T"], x, top)
            screen.draw(pictures["BRDR_B"], x, bottom)
        }
        for (y in viewport.top..<bottom step TILE) {
            screen.draw(pictures["BRDR_L"], left, y)
            screen.draw(pictures["BRDR_R"], right, y)
        }
        screen.draw(pictures["BRDR_TL"], left, top)
        screen.draw(pictures["BRDR_TR"], right, top)
        screen.draw(pictures["BRDR_BL"], left, bottom)
        screen.draw(pictures["BRDR_BR"], right, bottom)
    }
}
