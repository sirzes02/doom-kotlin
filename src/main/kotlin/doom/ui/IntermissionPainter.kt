// Ported from linuxdoom-1.10/wi_stuff.c (WI_Drawer, WI_drawStats, WI_drawShowNextLoc, WI_drawNum...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.game.MapName
import doom.video.Patch
import doom.video.Pictures
import doom.video.Screen
import doom.wad.Wad

/** WI_TITLEY. */
private const val TITLE_Y = 2

/** SP_STATSX and SP_STATSY: the margin of the three first results, and their first row. */
private const val RESULTS_X = 50
private const val RESULTS_Y = 50

/** SP_TIMEX and SP_TIMEY. */
private const val TIME_X = 16
private const val TIME_Y = Screen.HEIGHT - 32

/** With more than this, it only says that it was a lot. */
private const val LONGEST_TIME = 61 * 59

/** The picture of a level that is over, and the two of the arrow: the second one is for those next to the edge. */
private val SPLAT = listOf("WISPLAT")
private val POINTERS = listOf("WIURH0", "WIURH1")

/** Draws what is seen between two levels. */
class IntermissionPainter(wad: Wad) {
    private val pictures = Pictures(wad)

    /** WI_Drawer. The animations are over the map, and all the rest over them. */
    fun draw(intermission: Intermission, screen: Screen) {
        context(screen) {
            draw(backgroundOf(intermission.results.map), 0, 0)
            for (decoration in intermission.decorations) draw(decoration.picture, decoration.x, decoration.y)
            if (intermission.isShowingNext) drawNext(intermission) else drawResults(intermission)
        }
    }

    /** The part of WI_loadData for bg. */
    private fun backgroundOf(map: MapName): String =
        if (map is MapName.InEpisode && map.worldMap != null) "WIMAP${map.episode - 1}" else "INTERPIC"

    /** lnames: the name of a map, as a picture. */
    private fun titleOf(map: MapName): Patch =
        pictures[
            when (map) {
                is MapName.InEpisode -> "WILV${map.episode - 1}${map.number - 1}"
                is MapName.Numbered -> "CWILV${(map.number - 1).toString().padStart(2, '0')}"
            },
        ]

    context(screen: Screen)
    private fun draw(name: String, x: Int, y: Int) = screen.draw(pictures[name], x, y)

    /** WI_drawLF and WI_drawEL: two pictures in the middle. The [title] says how far the second one is. */
    context(screen: Screen)
    private fun drawHeading(first: Patch, second: Patch, title: Patch) {
        screen.draw(first, (Screen.WIDTH - first.width) / 2, TITLE_Y)
        screen.draw(second, (Screen.WIDTH - second.width) / 2, TITLE_Y + 5 * title.height / 4)
    }

    /** WI_drawStats. */
    context(_: Screen)
    private fun drawResults(intermission: Intermission) {
        val title = titleOf(intermission.results.map)
        drawHeading(title, pictures["WIF"], title)

        val rows =
            mapOf("WIOSTK" to intermission.kills, "WIOSTI" to intermission.items, "WISCRT2" to intermission.secrets)
        var y = RESULTS_Y
        for ([name, tally] in rows) {
            draw(name, RESULTS_X, y)
            tally.value?.let { drawPercent(Screen.WIDTH - RESULTS_X, y, it) }
            y += 3 * pictures["WINUM0"].height / 2
        }

        draw("WITIME", TIME_X, TIME_Y)
        intermission.seconds.value?.let { drawTime(Screen.WIDTH / 2 - TIME_X, TIME_Y, it) }
        if (intermission.results.par != null) {
            draw("WIPAR", Screen.WIDTH / 2 + TIME_X, TIME_Y)
            intermission.par.value?.let { drawTime(Screen.WIDTH - TIME_X, TIME_Y, it) }
        }
    }

    /** WI_drawNum: a number that ends before the column [right], with zeros on the left. Returns where it begins. */
    context(_: Screen)
    private fun drawNumber(right: Int, y: Int, number: Int, digits: Int = 1): Int {
        val width = pictures["WINUM0"].width
        val text = number.toString().padStart(digits, '0')
        val left = right - text.length * width
        for ([index, digit] in text.withIndex()) draw("WINUM$digit", left + index * width, y)
        return left
    }

    /** WI_drawPercent. */
    context(_: Screen)
    private fun drawPercent(x: Int, y: Int, percent: Int) {
        draw("WIPCNT", x, y)
        drawNumber(x, y, percent)
    }

    /** WI_drawTime: the minutes, if there are any, and the seconds. */
    context(_: Screen)
    private fun drawTime(right: Int, y: Int, seconds: Int) {
        if (seconds > LONGEST_TIME) return draw("WISUCKS", right - pictures["WISUCKS"].width, y)

        val colon = drawNumber(right, y, seconds % 60, digits = 2) - pictures["WICOLON"].width
        draw("WICOLON", colon, y)
        if (seconds >= 60) drawNumber(colon, y, seconds / 60, digits = 2)
    }

    /** WI_drawShowNextLoc. */
    context(_: Screen)
    private fun drawNext(intermission: Intermission) {
        val map = intermission.results.map
        // After the last map there is nowhere to go
        val next = intermission.results.next ?: return

        if (map is MapName.InEpisode && next is MapName.InEpisode) drawPlaces(map, next, intermission)
        val title = titleOf(next)
        drawHeading(pictures["WIENTER"], title, title)
    }

    /** The part of WI_drawShowNextLoc for the map: what is over, and the arrow. */
    context(_: Screen)
    private fun drawPlaces(map: MapName.InEpisode, next: MapName.InEpisode, intermission: Intermission) {
        val places = map.worldMap?.places ?: return
        // From the hidden map one goes back to the middle of the episode
        val last = if (map.isHidden) next.number - 1 else map.number

        for ([number, place] in places) {
            val isOver = number <= last || (map.copy(number = number).isHidden && intermission.results.knowsHidden)
            if (isOver) drawOn(place, SPLAT)
        }
        if (intermission.isPointerOn) places[next.number]?.let { drawOn(it, POINTERS) }
    }

    /** WI_drawOnLnode: the first of those pictures that fits in the screen. */
    context(screen: Screen)
    private fun drawOn(place: Place, names: List<String>) {
        names.map { pictures[it] }.firstOrNull { it.fitsAt(place) }?.let { screen.draw(it, place.x, place.y) }
    }

    private fun Patch.fitsAt(place: Place): Boolean {
        val left = place.x - leftOffSet
        val top = place.y - topOffset
        return left >= 0 && left + width < Screen.WIDTH && top >= 0 && top + height < Screen.HEIGHT
    }
}
