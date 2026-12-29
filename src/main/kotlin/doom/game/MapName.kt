// Ported from linuxdoom-1.10/g_game.c (the next map in G_DoCompleted) and p_setup.c (the name of the lump)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.play.Exit

/** E1M1, or MAP01. */
private val EPISODE_MAP = Regex("""E(\d)M(\d)""", RegexOption.IGNORE_CASE)
private val NUMBERED_MAP = Regex("""MAP(\d\d)""", RegexOption.IGNORE_CASE)

/** The last map of an episode, and the hidden one. */
private const val LAST_OF_EPISODE = 8
private const val SECRET_OF_EPISODE = 9

/** The last map of DOOM II. The two after it are the hidden ones. */
private const val LAST_MAP = 30

/** Which map it is, in a game with episodes or in one without them. Its text is the name of its lump. */
sealed interface MapName {
    /** The map to which an [exit] leads, or null if this was the last one. */
    fun after(exit: Exit): MapName?

    val isLast: Boolean
        get() = after(Exit.NORMAL) == null

    /** Those of DOOM: E1M1, E1M2... */
    data class InEpisode(val episode: Int, val number: Int) : MapName {
        override fun after(exit: Exit): MapName? =
            when (number) {
                LAST_OF_EPISODE -> null
                SECRET_OF_EPISODE if exit == Exit.NORMAL -> copy(number = afterSecret())
                else -> copy(number = if (exit == Exit.SECRET) SECRET_OF_EPISODE else number + 1)
            }

        /** The hidden map gives back to the one that follows the map where its exit is. */
        private fun afterSecret(): Int =
            when (episode) {
                1 -> 4
                2 -> 6
                3 -> 7
                else -> 3
            }

        override fun toString() = "E${episode}M$number"

        val isHidden: Boolean
            get() = number == SECRET_OF_EPISODE
    }

    /** Those of DOOM II: MAP01, MAP02... */
    data class Numbered(val number: Int) : MapName {
        override fun after(exit: Exit): MapName? =
            when (number) {
                15 if exit == Exit.SECRET -> Numbered(31)
                31 if exit == Exit.SECRET -> Numbered(32)
                31, 32 -> Numbered(16)
                LAST_MAP -> null
                // Only two maps have a secret exit. In another one, the original would repeat the map
                else -> Numbered(number + 1)
            }

        override fun toString() = "MAP${number.toString().padStart(2, '0')}"
    }

    companion object {
        /** The map with that name, in upper or lower case, or null if it is not the name of a map. */
        fun parse(text: String): MapName? {
            EPISODE_MAP.matchEntire(text)?.let { match ->
                val [episode, number] = match.destructured
                return InEpisode(episode.toInt(), number.toInt())
            }
            return NUMBERED_MAP.matchEntire(text)?.let { Numbered(it.groupValues[1].toInt()) }
        }
    }
}
