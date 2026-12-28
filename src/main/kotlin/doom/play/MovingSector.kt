// Ported from linuxdoom-1.10/p_floor.c (T_MovePlane), p_map.c (P_ChangeSector, PIT_ChangeSector) and p_spec.c
// (P_FindLowestCeilingSurrounding)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed

/** result_e: how a move went. */
internal enum class Progress {
    MOVING,
    ARRIVED,

    /** Somebody is in the way. */
    BLOCKED,
}

/** T_MovePlane, for the ceilings: one [step] towards the [goal], down if it is negative. */
internal fun World.moveCeiling(sector: Sector, goal: Fixed, step: Fixed): Progress {
    val before = sector.ceilingHeight
    val next = before + step
    val isLast = if (step < Fixed.ZERO) next < goal else next > goal

    sector.ceilingHeight = if (isLast) goal else next
    val doAllFit = settleThings(sector)
    // Going up it goes on, even if somebody still does not fit
    if (doAllFit || !isLast && step > Fixed.ZERO) return if (isLast) Progress.ARRIVED else Progress.MOVING

    sector.ceilingHeight = before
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

/** P_FindLowestCeilingSurrounding, or null if there is nothing around. */
internal fun Sector.lowestCeilingAround(): Fixed? =
    lines.mapNotNull { it.sectorAcross(this)?.ceilingHeight }.minOrNull()
