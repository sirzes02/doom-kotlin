// Ported from linuxdoom-1.10/r_defs.h and doomdata.h (ML_...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.BoundingBox
import doom.math.Fixed
import doom.wad.MapThing

/** A map ready to be played and drawn: its parts refer to each other, and not to a number in a list. */
class Level(
    val name: String,
    val things: List<MapThing>,
    val sectors: List<Sector>,
    val lines: List<Line>,
    val bsp: BspPart,
    val blockMap: BlockMap,
    val reject: Reject,
)

class Vertex(val x: Fixed, val y: Fixed)

/** Where a sound comes from. A sector sounds in its middle. */
sealed interface SoundSource

/** An area with one floor and one ceiling. Both can move, and the light can change. */
class Sector(
    /** Its place in the map, for [Reject]. */
    val number: Int,
    var floorHeight: Fixed,
    var ceilingHeight: Fixed,
    var floorFlat: String,
    val ceilingFlat: String,
    var light: Int,
    var special: Int,
    val tag: Int,
) : SoundSource {
    /** The lines around it. They need the sectors to exist first, so [buildLevel] sets this at the end. */
    lateinit var lines: List<Line>

    /** The smallest box that holds all its lines. */
    val box by lazy {
        lines.fold(BoundingBox.EMPTY) { box, line ->
            box.including(line.start.x, line.start.y).including(line.end.x, line.end.y)
        }
    }

    /** specialdata: what moves its floor or its ceiling now. */
    var mover: Thinker? = null
        internal set

    /** soundtarget: who made the last noise that was heard here. */
    var noisyThing: Thing? = null
        internal set

    /** What stands in it now. */
    val things = mutableListOf<Thing>()
}

/** What a line shows to the [sector] in front of it. A texture is null where nothing is drawn. */
class Side(
    var textureOffset: Fixed,
    val rowOffset: Fixed,
    var topTexture: String?,
    var bottomTexture: String?,
    var middleTexture: String?,
    val sector: Sector,
)

/** The flags of a line, in the order of their bits. */
enum class LineFlag {
    BLOCKING,
    BLOCK_MONSTERS,
    TWO_SIDED,
    DONT_PEG_TOP,
    DONT_PEG_BOTTOM,
    SECRET,
    SOUND_BLOCK,
    DONT_DRAW,
    MAPPED;

    val bit: Int
        get() = 1 shl ordinal
}

enum class Slope {
    HORIZONTAL,
    VERTICAL,
    POSITIVE,
    NEGATIVE,
}

/** A line from [start] to [end]. [left] is null when nobody can be behind it. */
class Line(
    val start: Vertex,
    val end: Vertex,
    private var flags: Int,
    var special: Int,
    val tag: Int,
    val right: Side,
    val left: Side?,
) : Obstacle {
    val dx = end.x - start.x
    val dy = end.y - start.y

    val slope =
        when {
            dx == Fixed.ZERO -> Slope.VERTICAL
            dy == Fixed.ZERO -> Slope.HORIZONTAL
            dy / dx > Fixed.ZERO -> Slope.POSITIVE
            else -> Slope.NEGATIVE
        }

    val box = BoundingBox.EMPTY.including(start.x, start.y).including(end.x, end.y)

    fun has(flag: LineFlag): Boolean = flags and flag.bit != 0

    /** The player has seen it, and now it is in the automap. */
    internal fun markAsMapped() {
        flags = flags or LineFlag.MAPPED.bit
    }

    /** The one behind it, or null if nothing goes through the line. */
    val backSector: Sector?
        get() = if (has(LineFlag.TWO_SIDED)) left?.sector else null

    /** getNextSector: the one on the other side of the line, if it can be crossed. */
    fun sectorAcross(sector: Sector): Sector? =
        when {
            !has(LineFlag.TWO_SIDED) -> null
            right.sector === sector -> left?.sector
            else -> right.sector
        }

    /** P_DivlineSide. */
    fun sideOf(x: Fixed, y: Fixed): LineSide = sideOf(x, y, start.x, start.y, dx, dy)

    /** P_BoxOnLineSide: if [box] has a part on each side of the line, that here has no ends. */
    fun isCrossedBy(box: BoundingBox): Boolean =
        when (slope) {
            Slope.HORIZONTAL -> (box.top > start.y) != (box.bottom > start.y)
            Slope.VERTICAL -> (box.right < start.x) != (box.left < start.x)
            Slope.POSITIVE -> isBehind(box.left, box.top) != isBehind(box.right, box.bottom)
            Slope.NEGATIVE -> isBehind(box.right, box.top) != isBehind(box.left, box.bottom)
        }

    /**
     * P_PointOnLineSide: if the point is on the left side.
     *
     * It is not the same as [isOnLeft]: without the shortcut of the signs, some points next to the line change side.
     */
    fun isBehind(x: Fixed, y: Fixed): Boolean =
        when {
            dx == Fixed.ZERO -> if (x <= start.x) dy > Fixed.ZERO else dy < Fixed.ZERO
            dy == Fixed.ZERO -> if (y <= start.y) dx < Fixed.ZERO else dx > Fixed.ZERO
            else -> (y - start.y) * Fixed(dx.toInt()) >= Fixed(dy.toInt()) * (x - start.x)
        }
}

/** The part of one side of a [line] that belongs to one subsector. The renderer draws segs, not lines. */
class Seg(
    val start: Vertex,
    val end: Vertex,
    val angle: Angle,
    val offset: Fixed,
    val line: Line,
    val side: Side,
    val backSector: Sector?,
) {
    val frontSector: Sector
        get() = side.sector

    /** R_PointOnSegSide: if the point is on the side that the seg does not show. */
    fun isBehind(pointX: Fixed, pointY: Fixed): Boolean =
        isOnLeft(pointX, pointY, start.x, start.y, end.x - start.x, end.y - start.y)
}
