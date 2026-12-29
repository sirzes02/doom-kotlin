// Ported from linuxdoom-1.10/wi_stuff.c (lnodes, anim_t, epsd0animinfo, epsd1animinfo, epsd2animinfo)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.game.MapName

/** TICRATE/3: how long each picture of an animation is seen. */
private const val ANIMATION_TICS = 11

/** point_t: where a level is in the map of its episode. */
internal class Place(val x: Int, val y: Int)

/**
 * anim_t: a small drawing that moves over the map of an episode.
 *
 * With a [next], it is only seen when that is the number of the level that comes, and its last picture stays.
 */
internal class Animation(
    val x: Int,
    val y: Int,
    val pictures: List<String>,
    val tics: Int = ANIMATION_TICS,
    val next: Int? = null,
    /** It is not seen while the results are counted. */
    val isLate: Boolean = false,
)

/** What is seen between two levels of an episode: its [places] by the number of the level, and what moves in it. */
internal class WorldMap(val places: Map<Int, Place>, val animations: List<Animation>)

/** The names of the [count] pictures of an animation. */
private fun frames(episode: Int, animation: Int, count: Int = 3): List<String> =
    List(count) { "WIA${episode}0${animation}0$it" }

/** The places of the nine levels, in order. */
private fun placesOf(vararg places: Place): Map<Int, Place> =
    places.withIndex().associate { [index, place] -> index + 1 to place }

/** The three episodes that have a map. That of The Ultimate DOOM does not. */
internal val WORLD_MAPS =
    listOf(
        WorldMap(
            places =
                placesOf(
                    Place(185, 164),
                    Place(148, 143),
                    Place(69, 122),
                    Place(209, 102),
                    Place(116, 89),
                    Place(166, 55),
                    Place(71, 56),
                    Place(135, 29),
                    Place(71, 24),
                ),
            animations =
                listOf(
                    Animation(224, 104, frames(0, 0)),
                    Animation(184, 160, frames(0, 1)),
                    Animation(112, 136, frames(0, 2)),
                    Animation(72, 112, frames(0, 3)),
                    Animation(88, 96, frames(0, 4)),
                    Animation(64, 48, frames(0, 5)),
                    Animation(192, 40, frames(0, 6)),
                    Animation(136, 16, frames(0, 7)),
                    Animation(80, 16, frames(0, 8)),
                    Animation(64, 24, frames(0, 9)),
                ),
        ),
        WorldMap(
            places =
                placesOf(
                    Place(254, 25),
                    Place(97, 50),
                    Place(188, 64),
                    Place(128, 78),
                    Place(214, 92),
                    Place(133, 130),
                    Place(208, 136),
                    Place(148, 140),
                    Place(235, 158),
                ),
            animations =
                listOf(
                    Animation(128, 136, frames(1, 0, count = 1), next = 2),
                    Animation(128, 136, frames(1, 1, count = 1), next = 3),
                    Animation(128, 136, frames(1, 2, count = 1), next = 4),
                    Animation(128, 136, frames(1, 3, count = 1), next = 5),
                    Animation(128, 136, frames(1, 4, count = 1), next = 6),
                    Animation(128, 136, frames(1, 5, count = 1), next = 7),
                    Animation(128, 136, frames(1, 6, count = 1), next = 8),
                    Animation(192, 144, frames(1, 7), next = 9, isLate = true),
                    // It has the same picture as another one
                    Animation(128, 136, frames(1, 4, count = 1), next = 9),
                ),
        ),
        WorldMap(
            places =
                placesOf(
                    Place(156, 168),
                    Place(48, 154),
                    Place(174, 95),
                    Place(265, 75),
                    Place(130, 48),
                    Place(279, 23),
                    Place(198, 48),
                    Place(140, 25),
                    Place(281, 136),
                ),
            animations =
                listOf(
                    Animation(104, 168, frames(2, 0)),
                    Animation(40, 136, frames(2, 1)),
                    Animation(160, 96, frames(2, 2)),
                    Animation(104, 80, frames(2, 3)),
                    Animation(120, 32, frames(2, 4)),
                    Animation(40, 0, frames(2, 5), tics = 8),
                ),
        ),
    )

/** The map of its episode, if it has one. */
internal val MapName.InEpisode.worldMap: WorldMap?
    get() = WORLD_MAPS.getOrNull(episode - 1)
