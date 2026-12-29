// Ported from linuxdoom-1.10/g_game.c (pars, cpars)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

/** The seconds of each level of DOOM, by episodes. The fourth one has none. */
private val EPISODE_PARS =
    listOf(
        listOf(30, 75, 120, 90, 165, 180, 180, 30, 165),
        listOf(90, 90, 90, 120, 90, 360, 240, 30, 170),
        listOf(90, 45, 90, 150, 90, 90, 165, 30, 135),
    )

/** Those of DOOM II. */
// @formatter:off
private val NUMBERED_PARS =
    listOf(
        30, 90, 120, 120, 90, 150, 120, 120, 270, 90,
        210, 150, 150, 150, 210, 150, 420, 150, 210, 150,
        240, 150, 180, 150, 150, 300, 330, 420, 300, 180,
        120, 30,
    )
// @formatter:on

/** The seconds in which its authors finished the map, or null if they did not say it. */
internal val MapName.par: Int?
    get() =
        when (this) {
            is MapName.InEpisode -> EPISODE_PARS.getOrNull(episode - 1)?.getOrNull(number - 1)
            is MapName.Numbered -> NUMBERED_PARS.getOrNull(number - 1)
        }
