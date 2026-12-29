// Ported from linuxdoom-1.10/sounds.c (S_music), s_sound.c (S_Start), wi_stuff.c (WI_Ticker) and st_stuff.c (idmus)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.sound.Track

/** The maps of an episode. */
private const val EPISODE_MAPS = 9

/** Those of DOOM: first the 27 maps, and then those of the rest of the game, that idmus can also choose. */
private val EPISODE_TRACKS =
    (1..3).flatMap { episode -> (1..EPISODE_MAPS).map { "E${episode}M$it" } } +
        listOf("INTER", "INTRO", "BUNNY", "VICTOR")

/** spmus: the fourth episode has no music of its own. */
private val FOURTH_EPISODE_TRACKS = listOf("E3M4", "E3M2", "E3M3", "E1M5", "E2M7", "E2M4", "E2M6", "E2M5", "E1M9")

/** Those of the 32 maps of DOOM II, and three more. */
private val NUMBERED_TRACKS =
    listOf(
        "RUNNIN", "STALKS", "COUNTD", "BETWEE", "DOOM", "THE_DA", "SHAWN", "DDTBLU", "IN_CIT", "DEAD",
        "STLKS2", "THEDA2", "DOOM2", "DDTBL2", "RUNNI2", "DEAD2", "STLKS3", "ROMERO", "SHAWN2", "MESSAG",
        "COUNT2", "DDTBL3", "AMPIE", "THEDA3", "ADRIAN", "MESSG2", "ROMER2", "TENSE", "SHAWN3", "OPENIN",
        "EVIL", "ULTIMA", "READ_M", "DM2TTL", "DM2INT",
    )

/** What is heard in a map. */
internal val MapName.track: Track?
    get() =
        when (this) {
            is MapName.InEpisode -> trackOf(episode, number)
            is MapName.Numbered -> NUMBERED_TRACKS.getOrNull(number - 1)
        }?.let { Track(it) }

private fun trackOf(episode: Int, number: Int): String? {
    // Between the maps of an episode, no other number is good
    if (number !in 1..EPISODE_MAPS) return null
    if (episode == 4) return FOURTH_EPISODE_TRACKS[number - 1]
    return EPISODE_TRACKS.getOrNull((episode - 1) * EPISODE_MAPS + number - 1)
}

internal val Edition.titleTrack: Track
    get() = Track(if (this == Edition.COMMERCIAL) "DM2TTL" else "INTRO", isLooping = false)

internal val Edition.intermissionTrack: Track
    get() = Track(if (this == Edition.COMMERCIAL) "DM2INT" else "INTER")

/** idmus: the music for the two digits that were [typed], an episode and a map or a number, or null. */
internal fun Edition.trackFor(typed: String): Track? {
    val number = typed.toIntOrNull() ?: return null
    val name =
        if (this == Edition.COMMERCIAL) {
            NUMBERED_TRACKS.getOrNull(number - 1)
        } else {
            // 41 is INTER: the list goes on after the third episode
            EPISODE_TRACKS.getOrNull((number / 10 - 1) * EPISODE_MAPS + number % 10 - 1)
        }
    return name?.let { Track(it) }
}
