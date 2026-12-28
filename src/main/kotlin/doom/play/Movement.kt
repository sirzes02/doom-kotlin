// Ported from linuxdoom-1.10/p_map.c (P_CheckPosition, P_TryMove) and p_maputl.c (P_LineOpening)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.toFixed
import doom.render.SKY_FLAT

/** The highest step that can be climbed, and the deepest one that a monster dares to go down. */
internal val MAX_STEP = 24.toFixed()

/** What makes a thing more than a decoration. */
private val TANGIBLE = setOf(ThingFlag.SOLID, ThingFlag.SPECIAL, ThingFlag.SHOOTABLE)

/** What the [mover] would find in ([x], [y]). The original leaves it in global variables: tmfloorz, tmceilingz... */
class Spot(val mover: Thing, val x: Fixed, val y: Fixed, sector: Sector) {
    /** If there is a wall or a solid thing. Then what follows can be incomplete. */
    var isBlocked = false
        internal set

    /** The thing that is in the way, if that is what blocks it. */
    var thing: Thing? = null
        internal set

    /** What it would pick up. */
    val items: List<Thing>
        field = mutableListOf()

    /** The highest floor and the lowest ceiling that the thing would touch, and not only those of its center. */
    var floor = sector.floorHeight
        private set

    var ceiling = sector.ceilingHeight
        private set

    /** tmdropoffz: the lowest floor that it would touch. */
    var lowestFloor = sector.floorHeight
        private set

    /** If the lowest ceiling is that of a line with the sky behind it: a missile does not explode there. */
    var isUnderSky = false
        private set

    /** The lines that do something when they are crossed. */
    val specialLines: List<Line>
        field = mutableListOf()

    /** floatok: it would fit there, although maybe higher or lower. */
    val isHighEnough: Boolean
        get() = !isBlocked && ceiling - floor >= mover.height

    internal fun add(item: Thing) {
        items += item
    }

    /** P_LineOpening: the thing would be over [line], and so in the sectors of both sides. */
    internal fun add(line: Line, front: Sector, back: Sector) {
        val top = minOf(front.ceilingHeight, back.ceilingHeight)
        if (top < ceiling) {
            ceiling = top
            isUnderSky = back.ceilingFlat == SKY_FLAT
        }
        floor = maxOf(floor, front.floorHeight, back.floorHeight)
        lowestFloor = minOf(lowestFloor, front.floorHeight, back.floorHeight)

        if (line.special != 0 && line !in specialLines) specialLines += line
    }
}

/** P_CheckPosition: what the thing would find with its center in ([x], [y]). It does not move it. */
fun Thing.spotAt(x: Fixed, y: Fixed): Spot {
    val level = world.level
    val spot = Spot(this, x, y, level.bsp.subSectorAt(x, y).sector)
    world.lastSpot = spot
    if (ThingFlag.NO_CLIP in flags) return spot

    val box = BoundingBox.around(x, y, radius)
    level.blockMap.forEachThingNear(box) { other ->
        if (other === this || !other.isTouchedFrom(x, y, radius)) return@forEachThingNear

        if (ThingFlag.PICKUP in flags && ThingFlag.SPECIAL in other.flags) spot.add(other)
        if (stopsAt(other)) {
            return spot.apply {
                isBlocked = true
                thing = other
            }
        }
    }
    level.blockMap.forEachLineNear(box) { line ->
        if (line.box.overlaps(box) && line.isCrossedBy(box)) {
            val back = line.left?.sector
            if (back == null || stopsAt(line)) return spot.apply { isBlocked = true }
            spot.add(line, line.right.sector, back)
        }
    }
    return spot
}

/** If a thing in ([x], [y]) would touch this one. They are squares that do not turn, and their height is ignored. */
private fun Thing.isTouchedFrom(x: Fixed, y: Fixed, radius: Fixed): Boolean {
    val distance = this.radius + radius
    return (this.x - x).absoluteValue < distance && (this.y - y).absoluteValue < distance
}

private fun Thing.stopsAt(other: Thing): Boolean =
    when {
        // A flying skull even hits the items
        ThingFlag.SKULL_FLY in flags -> other.flags.any { it in TANGIBLE }
        ThingFlag.MISSILE in flags -> isStoppedBy(other)
        else -> ThingFlag.SOLID in other.flags
    }

/** Some lines stop the things although there is a hole. The missiles go through them. */
private fun Thing.stopsAt(line: Line): Boolean =
    ThingFlag.MISSILE !in flags &&
        (line.has(LineFlag.BLOCKING) || type != ThingType.PLAYER && line.has(LineFlag.BLOCK_MONSTERS))

/** P_TryMove: goes to ([x], [y]) if it fits there. */
fun Thing.tryMove(x: Fixed, y: Fixed): Boolean = tryMove(spotAt(x, y))

/** The same with what [spotAt] found, for those that also want to know why they do not fit. */
internal fun Thing.tryMove(spot: Spot): Boolean {
    // Even if it does not fit, as in the original
    meet(spot)
    if (spot.isBlocked || !fitsIn(spot)) return false

    val fromX = x
    val fromY = y
    moveTo(spot.x, spot.y, spot.floor, spot.ceiling)
    if (ThingFlag.TELEPORT !in flags && ThingFlag.NO_CLIP !in flags) crossLines(spot.specialLines, fromX, fromY)
    return true
}

/** The part of PIT_CheckThing that does something to what is in the [spot]. */
internal fun Thing.meet(spot: Spot) {
    for (item in spot.items) player?.touch(item)

    val other = spot.thing ?: return
    when {
        ThingFlag.SKULL_FLY in flags -> slam(other)
        ThingFlag.MISSILE in flags -> strike(other)
    }
}

private fun Thing.fitsIn(spot: Spot): Boolean =
    when {
        ThingFlag.NO_CLIP in flags -> true
        spot.ceiling - spot.floor < height -> false
        // Something that is teleported does not come walking
        ThingFlag.TELEPORT !in flags && (spot.ceiling - z < height || spot.floor - z > MAX_STEP) -> false
        ThingFlag.DROP_OFF in flags || ThingFlag.FLOAT in flags -> true
        else -> spot.floor - spot.lowestFloor <= MAX_STEP
    }
