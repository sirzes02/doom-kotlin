// Ported from linuxdoom-1.10/m_menu.c (M_Drawer, M_Ticker)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.video.Patch
import doom.video.Screen
import doom.wad.Wad

/** LINEHEIGHT: from an item to the next one. */
private const val LINE_HEIGHT = 16

/** SKULLXOFF: where the skull is, from the item that it points at. */
private const val SKULL_X = -32
private const val SKULL_Y = -5

/** The two pictures of the skull, and how long each one is seen. */
private val SKULLS = listOf("M_SKULL1", "M_SKULL2")
private const val SKULL_TICS = 8

/** Draws the menus over what is on the screen. */
class MenuPainter(private val wad: Wad) {
    private val font = Font(wad)
    private val patches = mutableMapOf<String, Patch>()

    /** M_Drawer: the [time] is only for the eyes of the skull. */
    fun draw(panel: MenuPanel, screen: Screen, time: Int) {
        val message = panel.message
        val menu = panel.current
        when {
            message != null -> drawMessage(message.text, screen)
            menu != null -> drawMenu(menu, screen, time)
        }
    }

    /** Each line is in the middle, and all of them too. */
    private fun drawMessage(text: String, screen: Screen) {
        val lines = text.lines()
        val top = Screen.HEIGHT / 2 - lines.size * font.height / 2
        for ([index, line] in lines.withIndex()) {
            font.write(screen, line, Screen.WIDTH / 2 - font.widthOf(line) / 2, top + index * font.height)
        }
    }

    private fun drawMenu(menu: Menu, screen: Screen, time: Int) {
        for (decoration in menu.decorations) screen.draw(patch(decoration.picture), decoration.x, decoration.y)
        for ([index, item] in menu.items.withIndex()) {
            item.picture?.let { screen.draw(patch(it), menu.x, menu.y + index * LINE_HEIGHT) }
        }

        val skull = SKULLS[time / SKULL_TICS % SKULLS.size]
        screen.draw(patch(skull), menu.x + SKULL_X, menu.y + SKULL_Y + menu.cursor * LINE_HEIGHT)
    }

    private fun patch(name: String): Patch = patches.getOrPut(name) { Patch.read(wad[name]) }
}
