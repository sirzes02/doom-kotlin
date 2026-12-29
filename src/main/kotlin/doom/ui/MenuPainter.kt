// Ported from linuxdoom-1.10/m_menu.c (M_Drawer, M_Ticker, M_DrawThermo, M_DrawSaveLoadBorder)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.video.Pictures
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

/** What each piece of a gauge or of a box measures, and the pieces of the inside of a box. */
private const val PIECE = 8
private const val BOX_PIECES = 24
private val GAUGE = listOf("M_THERML", "M_THERMM", "M_THERMR")
private val BOX = listOf("M_LSLEFT", "M_LSCNTR", "M_LSRGHT")

/** Draws the menus over what is on the screen. */
class MenuPainter(wad: Wad) {
    private val font = Font(wad)
    private val pictures = Pictures(wad)

    /** M_Drawer: the [time] is only for the eyes of the skull. */
    fun draw(panel: MenuPanel, screen: Screen, time: Int) {
        val message = panel.message
        val menu = panel.current
        when {
            message != null -> drawMessage(message.text, screen)
            menu != null -> drawMenu(menu, panel.writing, screen, time)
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

    private fun drawMenu(menu: Menu, writing: MenuPanel.Writing?, screen: Screen, time: Int) {
        for (decoration in menu.decorations) screen.draw(pictures[decoration.picture], decoration.x, decoration.y)
        for ([index, item] in menu.items.withIndex()) {
            val y = menu.y + index * LINE_HEIGHT
            item.picture?.let { screen.draw(pictures[it], menu.x, y) }
            // While its text is being written, it is seen there
            val written = writing?.takeIf { index == menu.cursor }?.let { Readout.Box(it.text + "_") }
            (written ?: item.readout?.invoke())?.let { drawReadout(it, screen, menu.x, y) }
        }

        val skull = SKULLS[time / SKULL_TICS % SKULLS.size]
        screen.draw(pictures[skull], menu.x + SKULL_X, menu.y + SKULL_Y + menu.cursor * LINE_HEIGHT)
    }

    private fun drawReadout(readout: Readout, screen: Screen, x: Int, y: Int) {
        when (readout) {
            is Readout.Word -> screen.draw(pictures[readout.picture], x + readout.x, y)
            is Readout.Gauge -> {
                val below = y + LINE_HEIGHT
                drawRow(GAUGE, readout.width, screen, x, below)
                screen.draw(pictures["M_THERMO"], x + PIECE + readout.mark * PIECE, below)
            }

            is Readout.Box -> {
                // It begins before the text, and lower
                drawRow(BOX, BOX_PIECES, screen, x - PIECE, y + PIECE - 1)
                font.write(screen, readout.text, x, y)
            }
        }
    }

    /** A picture at each end, and another one [count] times between them. */
    private fun drawRow(names: List<String>, count: Int, screen: Screen, x: Int, y: Int) {
        val [first, middle, last] = names.map { pictures[it] }
        screen.draw(first, x, y)
        for (index in 1..count) screen.draw(middle, x + index * PIECE, y)
        screen.draw(last, x + (count + 1) * PIECE, y)
    }
}
