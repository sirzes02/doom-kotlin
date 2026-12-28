// Ported from linuxdoom-1.10/p_floor.c (T_MovePlane), p_map.c (P_ChangeSector, PIT_ChangeSector) and p_spec.c
// (P_FindLowestCeilingSurrounding, P_FindSectorFromLineTag...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import kotlin.reflect.KMutableProperty0

/** MAX_ADJOINING_SECTORS: the higher floors that [nextFloorAbove] looks at. */
private const val MAX_HIGHER_FLOORS = 20

/** result_e: how a move went. */
internal enum class Progress {
    MOVING,
    ARRIVED,

    /** Somebody is in the way. */
    BLOCKED,
}

/** Moves the ceiling one [step] towards the [goal]. Going up it goes on, even if somebody still does not fit. */
internal fun World.moveCeiling(sector: Sector, goal: Fixed, step: Fixed): Progress =
    movePlane(sector, sector::ceilingHeight, goal, step, canBeBlocked = step < Fixed.ZERO)

/** The same with the floor, that stops in both directions. */
internal fun World.moveFloor(sector: Sector, goal: Fixed, step: Fixed): Progress =
    movePlane(sector, sector::floorHeight, goal, step, canBeBlocked = true)

/** T_MovePlane: changes a [height] of the sector. It goes down if the [step] is negative. */
private fun World.movePlane(
    sector: Sector,
    height: KMutableProperty0<Fixed>,
    goal: Fixed,
    step: Fixed,
    canBeBlocked: Boolean,
): Progress {
    val before = height.get()
    val next = before + step
    val isLast = if (step < Fixed.ZERO) next < goal else next > goal

    height.set(if (isLast) goal else next)
    val doAllFit = settleThings(sector)
    if (doAllFit || !isLast && !canBeBlocked) return if (isLast) Progress.ARRIVED else Progress.MOVING

    height.set(before)
    settleThings(sector)
    return if (isLast) Progress.ARRIVED else Progress.BLOCKED
}

/** P_ChangeSector: puts the things that are near between the new floor and ceiling, and tells if they fit. */
private fun World.settleThings(sector: Sector): Boolean {
    var doAllFit = true
    for (thing in level.blockMap.thingsNear(sector.box)) {
        if (thing.settle()) continue

        when {
            thing.health <= 0 -> thing.becomeGibs()
            ThingFlag.DROPPED in thing.flags -> thing.remove()
            ThingFlag.SHOOTABLE in thing.flags -> doAllFit = false
        }
    }
    return doAllFit
}

/** What a door leaves of a corpse: nothing that takes up any place. */
private fun Thing.becomeGibs() {
    enter(State.GIBS)
    flags -= ThingFlag.SOLID
    height = Fixed.ZERO
    radius = Fixed.ZERO
}

/** The sectors on the other side of its lines. One can come more than once. */
private val Sector.neighbors: List<Sector>
    get() = lines.mapNotNull { it.sectorAcross(this) }

/** P_FindLowestCeilingSurrounding, or null if there is nothing around. */
internal fun Sector.lowestCeilingAround(): Fixed? = neighbors.minOfOrNull { it.ceilingHeight }

/** P_FindLowestFloorSurrounding: its own floor also counts. */
internal fun Sector.lowestFloorAround(): Fixed = (neighbors + this).minOf { it.floorHeight }

/** P_FindHighestFloorSurrounding, but its own floor also counts. */
internal fun Sector.highestFloorAround(): Fixed = (neighbors + this).maxOf { it.floorHeight }

/** P_FindNextHighestFloor: the lowest of the floors that are higher than its own, or its own if there is none. */
internal fun Sector.nextFloorAbove(): Fixed =
    neighbors.map { it.floorHeight }.filter { it > floorHeight }.take(MAX_HIGHER_FLOORS).minOrNull() ?: floorHeight

/** P_FindSectorFromLineTag: does the [action] with the still sectors that a [line] moves. Tells if there is any. */
internal fun World.startTagged(line: Line, action: (Sector) -> Unit): Boolean {
    var isAnyStarted = false
    for (sector in level.sectors) {
        // It is looked at here, and not before: one can begin to move because of another
        if (sector.tag != line.tag || sector.mover != null) continue
        action(sector)
        isAnyStarted = true
    }
    return isAnyStarted
}
