// Ported from linuxdoom-1.10/am_map.c (AM_Drawer)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.math.Fixed
import doom.math.Point
import doom.play.Level
import doom.play.Line
import doom.play.LineFlag
import doom.play.Player
import doom.play.Power
import doom.play.Thing
import doom.video.Pictures
import doom.video.Screen
import doom.video.drawLine
import doom.wad.Wad

/** The numbers of the colors. */
private const val RED = 176
private const val LIGHT_RED = 184
private const val BROWN = 64
private const val YELLOW = 231
private const val GREEN = 112
private const val GRAY = 96
private const val DARK_GRAY = 99
private const val GRID_GRAY = 104
private const val WHITE = 209

/** The special number of the lines that teleport. */
private const val TELEPORTER = 39

/** MAPBLOCKUNITS: the grid is that of the block map. */
private const val GRID_STEP = 128 shl Fixed.FRACTION_BITS

/** What a number of a mark takes up. */
private const val MARK_WIDTH = 5
private const val MARK_HEIGHT = 6

private val Stroke.start: Point
    get() = Point(Fixed(startX), Fixed(startY))

private val Stroke.end: Point
    get() = Point(Fixed(endX), Fixed(endY))

/** Draws the automap. */
class AutomapPainter(wad: Wad) {
    private val pictures = Pictures(wad)

    /** AM_Drawer. */
    fun draw(automap: Automap, player: Player, screen: Screen) {
        val level = player.thing.world.level
        screen.pixels.fill(0, toIndex = Automap.HEIGHT * Screen.WIDTH)

        context(automap, screen) {
            if (automap.hasGrid) drawGrid(level)
            for (line in level.lines) {
                val color = colorOf(line, automap.detail, hasMap = Power.COMPUTER_MAP in player.powers) ?: continue
                drawLine(Point(line.start.x, line.start.y), Point(line.end.x, line.end.y), color)
            }

            drawShape(if (automap.detail == Automap.Detail.KNOWN) PLAYER_ARROW else CHEATER_ARROW, player.thing, WHITE)
            if (automap.detail == Automap.Detail.THINGS) {
                for (sector in level.sectors) for (thing in sector.things) drawShape(TRIANGLE, thing, GREEN)
            }
            screen[Screen.WIDTH / 2, Automap.HEIGHT / 2] = GRAY
            drawMarks()
        }
    }

    /** The part of AM_drawWalls that chooses the color of a line, or null if it is not seen. */
    private fun colorOf(line: Line, detail: Automap.Detail, hasMap: Boolean): Int? {
        val seesAll = detail != Automap.Detail.KNOWN
        if (line.has(LineFlag.DONT_DRAW) && !seesAll) return null
        if (!line.has(LineFlag.MAPPED) && !seesAll) return if (hasMap) DARK_GRAY else null

        val front = line.right.sector
        val back = line.left?.sector ?: return RED
        return when {
            line.special == TELEPORTER -> LIGHT_RED
            line.has(LineFlag.SECRET) -> RED
            back.floorHeight != front.floorHeight -> BROWN
            back.ceilingHeight != front.ceilingHeight -> YELLOW
            seesAll -> GRAY
            else -> null
        }
    }

    /** AM_drawGrid. */
    context(automap: Automap, _: Screen)
    private fun drawGrid(level: Level) {
        val [left, bottom, right, top] = automap.window
        for (x in firstStep(left, level.blockMap.left)..<right.bits step GRID_STEP) {
            drawLine(Point(Fixed(x), bottom), Point(Fixed(x), top), GRID_GRAY)
        }
        for (y in firstStep(bottom, level.blockMap.bottom)..<top.bits step GRID_STEP) {
            drawLine(Point(left, Fixed(y)), Point(right, Fixed(y)), GRID_GRAY)
        }
    }

    /** As in the original, one is missing if the window begins before the [origin]. */
    private fun firstStep(edge: Fixed, origin: Fixed): Int {
        val rest = (edge - origin).bits % GRID_STEP
        return if (rest == 0) edge.bits else edge.bits + GRID_STEP - rest
    }

    /** AM_drawLineCharacter. */
    context(_: Automap, _: Screen)
    private fun drawShape(shape: List<Stroke>, thing: Thing, color: Int) {
        val place = Point(thing.x, thing.y)
        for (stroke in shape) {
            drawLine(stroke.start.rotated(thing.angle) + place, stroke.end.rotated(thing.angle) + place, color)
        }
    }

    /** AM_drawMline: most of the lines are far from what is seen. */
    context(automap: Automap, screen: Screen)
    private fun drawLine(start: Point, end: Point, color: Int) {
        val [left, bottom, right, top] = automap.window
        val isOutside =
            (start.x < left && end.x < left) ||
                (start.x > right && end.x > right) ||
                (start.y < bottom && end.y < bottom) ||
                (start.y > top && end.y > top)

        if (!isOutside) screen.drawLine(automap.pixelOf(start), automap.pixelOf(end), color, Automap.HEIGHT)
    }

    /** AM_drawMarks. */
    context(automap: Automap, screen: Screen)
    private fun drawMarks() {
        for ([number, place] in automap.marks) {
            val [x, y] = automap.pixelOf(place)
            if (x in 0..Screen.WIDTH - MARK_WIDTH && y in 0..Automap.HEIGHT - MARK_HEIGHT) {
                screen.draw(pictures["AMMNUM$number"], x, y)
            }
        }
    }
}
