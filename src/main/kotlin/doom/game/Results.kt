// Ported from linuxdoom-1.10/d_player.h (wbstartstruct_t) and g_game.c (the end of G_DoCompleted)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.TicClock.Companion.TICS_PER_SECOND
import doom.play.World

/** wbstartstruct_t: how a level ended. The [kills], the [items] and the [secrets] are so many of each 100. */
class Results(
    val map: MapName,
    /** The one that comes after, or null if this was the last one. */
    val next: MapName?,
    val kills: Int,
    val items: Int,
    val secrets: Int,
    val seconds: Int,
    /** partime, or null if the map has none. */
    val par: Int? = map.par,
    /** didsecret: if the player has already been in the hidden map of the episode. */
    val knowsHidden: Boolean = false,
)

/** Counts what the player did in this level, that is over. */
internal fun World.resultsOf(map: MapName, next: MapName?): Results {
    val player = checkNotNull(player) { "$map has no place for the player" }

    return Results(
        map = map,
        next = next,
        kills = percent(player.kills, totals.kills),
        items = percent(player.items, totals.items),
        secrets = percent(player.secrets, totals.secrets),
        seconds = time / TICS_PER_SECOND,
        knowsHidden = player.knowsHidden,
    )
}

/** As in the original, of nothing there is a 0. It can be more than 100: the dead that come back die twice. */
private fun percent(count: Int, total: Int): Int = count * 100 / total.coerceAtLeast(1)
