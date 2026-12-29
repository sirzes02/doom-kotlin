// Ported from linuxdoom-1.10/hu_stuff.h (HU_FONT...) and m_menu.c (M_StringWidth, M_WriteText)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.video.Patch
import doom.video.Screen
import doom.wad.Wad

/** What a letter without a picture takes up, such as the space. */
private const val SPACE_WIDTH = 4

/** hu_font: the small red letters. There are only capital ones. */
class Font(wad: Wad) {
    private val letters = ('!'..'_').associateWith { Patch.read(wad["STCFN" + it.code.toString().padStart(3, '0')]) }

    val height = letters.getValue('!').height

    private fun letterOf(char: Char): Patch? = letters[char.uppercaseChar()]

    fun widthOf(text: String): Int = text.sumOf { letterOf(it)?.width ?: SPACE_WIDTH }

    /** Writes a line. What does not fit in the screen is left out. */
    fun write(screen: Screen, text: String, x: Int, y: Int) {
        var letterX = x
        for (char in text) {
            val letter = letterOf(char)
            val end = letterX + (letter?.width ?: SPACE_WIDTH)
            if (end > Screen.WIDTH) return

            letter?.let { screen.draw(it, letterX, y) }
            letterX = end
        }
    }
}
