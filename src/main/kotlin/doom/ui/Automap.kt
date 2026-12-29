// Ported from linuxdoom-1.10/am_map.c (AM_Responder, AM_Ticker, AM_LevelInit...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.Event
import doom.app.Key
import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.Point
import doom.math.toFixed
import doom.play.Level
import doom.play.Player
import doom.play.ThingType
import doom.video.Pixel
import doom.video.Screen

/** F_PANINC: the pixels that it moves in each tic. */
private const val PAN_PIXELS = 4

/** M_ZOOMIN and M_ZOOMOUT: what the scale is multiplied by in each tic. In a second it doubles, or halves. */
private val ZOOM_IN = Fixed(66_846)
private val ZOOM_OUT = Fixed(64_250)

/** At first the whole level does not fit, but almost. */
private val FIRST_ZOOM = Fixed(45_875)

/** AM_NUMMARKPOINTS. */
private const val MAX_MARKS = 10

/** The map of the level, that can be seen instead of the view. It asks who the player is, because it changes. */
class Automap(private val currentPlayer: () -> Player) {
    /** cheating: how much is seen. */
    enum class Detail {
        /** The lines that the player has seen. */
        KNOWN,

        /** All of them. */
        LINES,

        /** All of them, and the things. */
        THINGS,
    }

    var isOpen = false
        private set

    var detail = Detail.KNOWN
        private set

    var hasGrid = false
        private set

    /** markpoints: the places with a number. After the last one, they begin again. */
    val marks: Map<Int, Point>
        field = mutableMapOf()

    private var nextMark = 0

    /** followplayer. */
    private var isFollowing = true

    /** f_oldloc: where the player was when the map moved to it. */
    private var followed: Point? = null

    /** scale_mtof: the pixels of a unit of the map, and its limits. */
    private var scale = Fixed.ONE
    private var minScale = Fixed.ONE
    private var maxScale = Fixed.ONE

    /** scale_ftom: the units of a pixel. */
    private val pixelSize: Fixed
        get() = Fixed.ONE / scale

    /** m_x, m_y, m_w and m_h: the part of the map that is seen. */
    var window = BoundingBox.EMPTY
        private set

    private var windowWidth = Fixed.ZERO
    private var windowHeight = Fixed.ZERO

    /** What the keys that are held do in each tic. */
    private var zoom = Fixed.ONE
    private var panX = Fixed.ZERO
    private var panY = Fixed.ZERO

    /** What was seen before the whole level, or null if it is not seen whole. */
    private var before: BoundingBox? = null

    private var level: Level? = null
    private var bounds = BoundingBox.EMPTY

    private val place: Point
        get() = currentPlayer().thing.let { Point(it.x, it.y) }

    /** CXMTOF and CYMTOF: where a place of the map is seen. */
    fun pixelOf(place: Point): Pixel {
        val [x, y] = place
        return Pixel(((x - window.left) * scale).toInt(), HEIGHT - ((y - window.bottom) * scale).toInt())
    }

    /** iddt. */
    internal fun showMore() {
        detail = Detail.entries[(detail.ordinal + 1) % Detail.entries.size]
    }

    /** AM_Responder: tells if the event was for the map. If not, it is for the player. */
    fun handle(event: Event): Boolean {
        when (event) {
            is Event.KeyDown -> return if (isOpen) press(event.key) else event.key == Key.TAB && open()
            is Event.KeyUp -> if (isOpen) release(event.key)
            Event.Quit -> {}
        }
        return false
    }

    private fun press(key: Key): Boolean {
        when (key) {
            Key.LEFT, Key.RIGHT, Key.UP, Key.DOWN -> return startPan(key)
            Key('=') -> zoom = ZOOM_IN
            Key('-') -> zoom = ZOOM_OUT
            Key.TAB -> close()
            Key('0') -> toggleWhole()

            Key('f') -> {
                isFollowing = !isFollowing
                followed = null
                tell(if (isFollowing) "Follow Mode ON" else "Follow Mode OFF")
            }

            Key('g') -> {
                hasGrid = !hasGrid
                tell(if (hasGrid) "Grid ON" else "Grid OFF")
            }

            Key('m') -> {
                tell("Marked Spot $nextMark")
                marks[nextMark] = Point(window.left + windowWidth.half, window.bottom + windowHeight.half)
                nextMark = (nextMark + 1) % MAX_MARKS
            }

            Key('c') -> {
                clearMarks()
                tell("All Marks Cleared")
            }

            else -> return false
        }
        return true
    }

    /** While it follows the player, the arrows are for the player. */
    private fun startPan(key: Key): Boolean {
        if (isFollowing) return false

        val step = PAN_PIXELS.toFixed() * pixelSize
        when (key) {
            Key.LEFT -> panX = -step
            Key.RIGHT -> panX = step
            Key.DOWN -> panY = -step
            else -> panY = step
        }
        return true
    }

    private fun release(key: Key) {
        when (key) {
            Key('='), Key('-') -> zoom = Fixed.ONE
            Key.LEFT, Key.RIGHT -> if (!isFollowing) panX = Fixed.ZERO
            Key.UP, Key.DOWN -> if (!isFollowing) panY = Fixed.ZERO
        }
    }

    private fun tell(text: String) = currentPlayer().tell(text)

    private fun clearMarks() {
        marks.clear()
        nextMark = 0
    }

    /** AM_Start and AM_initVariables. */
    private fun open(): Boolean {
        val current = currentPlayer().thing.world.level
        if (current.name != level?.name) begin(current)

        isOpen = true
        followed = null
        zoom = Fixed.ONE
        panX = Fixed.ZERO
        panY = Fixed.ZERO
        windowWidth = Screen.WIDTH.toFixed() * pixelSize
        windowHeight = HEIGHT.toFixed() * pixelSize
        moveTo(place.x - windowWidth.half, place.y - windowHeight.half)
        pan()
        return true
    }

    /** AM_Stop. */
    private fun close() {
        isOpen = false
        before = null
    }

    /** AM_LevelInit and AM_findMinMaxBoundaries: there is a new [level]. */
    private fun begin(level: Level) {
        this.level = level
        clearMarks()

        bounds = level.lines.fold(BoundingBox.EMPTY) { box, line ->
            box.including(line.start.x, line.start.y).including(line.end.x, line.end.y)
        }
        minScale =
            minOf(
                Screen.WIDTH.toFixed() / (bounds.right - bounds.left),
                HEIGHT.toFixed() / (bounds.top - bounds.bottom),
            )
        maxScale = HEIGHT.toFixed() / (ThingType.PLAYER.radius + ThingType.PLAYER.radius)
        scale = (minScale / FIRST_ZOOM).takeIf { it <= maxScale } ?: minScale
    }

    /** AM_Ticker. In the original it goes on while the menus stop the game. */
    fun tick() {
        if (!isOpen) return
        // The map of the last level is of no use in this one, but it is if the player only started again
        if (currentPlayer().thing.world.level.name != level?.name) return close()

        if (isFollowing) follow()
        if (zoom != Fixed.ONE) changeScale((scale * zoom).coerceIn(minScale, maxScale))
        if (panX != Fixed.ZERO || panY != Fixed.ZERO) {
            isFollowing = false
            followed = null
            pan()
        }
    }

    /** AM_doFollowPlayer: puts the player in the middle, in a whole pixel. */
    private fun follow() {
        val [x, y] = place
        if (followed == place) return

        followed = place
        moveTo(wholePixels(x) - windowWidth.half, wholePixels(y) - windowHeight.half)
    }

    private fun wholePixels(distance: Fixed): Fixed = (distance * scale).toInt().toFixed() * pixelSize

    /** AM_changeWindowLoc: the middle of the map cannot get out of the level. */
    private fun pan() {
        val halfWidth = windowWidth.half
        val halfHeight = windowHeight.half
        moveTo(
            (window.left + panX).coerceIn(bounds.left - halfWidth, bounds.right - halfWidth),
            (window.bottom + panY).coerceIn(bounds.bottom - halfHeight, bounds.top - halfHeight),
        )
    }

    /** AM_activateNewScale: what is in the middle stays there. */
    private fun changeScale(scale: Fixed) {
        val middleX = window.left + windowWidth.half
        val middleY = window.bottom + windowHeight.half

        this.scale = scale
        windowWidth = Screen.WIDTH.toFixed() * pixelSize
        windowHeight = HEIGHT.toFixed() * pixelSize
        moveTo(middleX - windowWidth.half, middleY - windowHeight.half)
    }

    /** AM_minOutWindowScale and AM_restoreScaleAndLoc: shows the whole level, or what was seen before. */
    private fun toggleWhole() {
        val saved = before
        if (saved == null) {
            before = window
            return changeScale(minScale)
        }

        before = null
        windowWidth = saved.right - saved.left
        windowHeight = saved.top - saved.bottom
        if (isFollowing) {
            moveTo(place.x - windowWidth.half, place.y - windowHeight.half)
        } else {
            moveTo(saved.left, saved.bottom)
        }
        scale = Screen.WIDTH.toFixed() / windowWidth
    }

    private fun moveTo(left: Fixed, bottom: Fixed) {
        window = BoundingBox(left, bottom, left + windowWidth, bottom + windowHeight)
    }

    companion object {
        /** The rows over the status bar. */
        const val HEIGHT = StatusBar.TOP

        /** In the original it is a division, that rounds towards 0. */
        private val Fixed.half: Fixed
            get() = Fixed(bits / 2)
    }
}
