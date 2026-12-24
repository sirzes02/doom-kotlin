// Ported from linuxdoom-1.10/m_argv.h and m_argv.c, with the ways d_main.c reads the values
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.app

/** The command line of the game, such as `-skill 4 -file one.wad two.wad`. */
class Arguments(private val words: List<String>) {
    /** `"-fast" in arguments`: whether the parameter was given. */
    operator fun contains(name: String): Boolean = position(name) != null

    /** `arguments["-playdemo"]`: the word after the parameter, or null without the parameter or the word. */
    operator fun get(name: String): String? = position(name)?.let { words.getOrNull(it + 1) }

    /** The number after the parameter. Unlike the original's atoi, a word that is not a number gives null, not 0. */
    fun number(name: String): Int? = get(name)?.toIntOrNull()

    /** Every word after the parameter, up to the next one that starts with a dash. */
    fun list(name: String): List<String> {
        val start = position(name) ?: return emptyList()
        return words.drop(start + 1).takeWhile { !it.startsWith("-") }
    }

    /** M_CheckParm: where the parameter is, in upper or lower case. The original gives 0 when it is missing. */
    private fun position(name: String): Int? =
        words.indexOfFirst { it.equals(name, ignoreCase = true) }.takeIf { it >= 0 }
}
