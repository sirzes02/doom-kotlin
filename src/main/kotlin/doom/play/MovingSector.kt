// Ported from linuxdoom-1.10/p_floor.c (T_MovePlane), p_map.c (P_ChangeSector, PIT_ChangeSector), p_spec.c
// (P_FindLowestCeilingSurrounding, P_FindSectorFromLineTag...), p_plats.c and p_ceilng.c (what stops them)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed
import kotlin.reflect.KMutableProperty0

/** MAX_ADJOINING_SECTORS: the higher floors that [nextFloorAbove] looks at. */
private const val MAX_HIGHER_FLOORS = 20

/** What [highestFloorAround] gives at least. */
private val LOWEST_FLOOR = (-500).toFixed()

/** What moves the floor or the ceiling of a [sector]. There is only one in each sector. */
abstract class SectorMover(protected val world: World, val sector: Sector) : Thinker() {
    /** in_stasis: it stays where it is until somebody turns it on again. */
    var isStopped = false
        internal set

    final override fun think() {
        if (!isStopped) move()
    }

    /** What it does in each tic. */
    protected abstract fun move()

    final override fun remove() {
        super.remove()
        sector.mover = null
    }
}

internal fun World.addMover(mover: SectorMover) {
    mover.sector.mover = mover
    thinkers += mover
}

/** EV_StopPlat and EV_CeilingCrushStop: stops the movers of a type with the tag of the [line], if there is any. */
internal inline fun <reified T : SectorMover> World.stop(line: Line): Boolean {
    val movers = moversOf<T>(line)
    for (mover in movers) mover.isStopped = true
    return movers.isNotEmpty()
}

/** P_ActivateInStasis and P_ActivateInStasisCeiling. */
internal inline fun <reified T : SectorMover> World.resume(line: Line) {
    for (mover in moversOf<T>(line)) mover.isStopped = false
}

internal inline fun <reified T : SectorMover> World.moversOf(line: Line): List<T> =
    thinkers.filterIsInstance<T>().filter { it.sector.tag == line.tag }

/** result_e: how a move went. */
internal enum class Progress {
    MOVING,
    ARRIVED,

    /** Somebody is in the way. */
    BLOCKED,
}

/** Moves the ceiling one [step] towards the [goal]. Going up it goes on, even if somebody still does not fit. */
internal fun World.moveCeiling(sector: Sector, goal: Fixed, step: Fixed, isCrushing: Boolean = false): Progress =
    movePlane(sector, sector::ceilingHeight, goal, step, isCrushing, canBeBlocked = step < Fixed.ZERO)

/** The same with the floor, that stops in both directions. */
internal fun World.moveFloor(sector: Sector, goal: Fixed, step: Fixed, isCrushing: Boolean = false): Progress =
    movePlane(sector, sector::floorHeight, goal, step, isCrushing, canBeBlocked = true)

/** T_MovePlane: changes a [height] of the sector. It goes down if the [step] is negative. */
private fun World.movePlane(
    sector: Sector,
    height: KMutableProperty0<Fixed>,
    goal: Fixed,
    step: Fixed,
    isCrushing: Boolean,
    canBeBlocked: Boolean,
): Progress {
    val before = height.get()
    val next = before + step
    val isLast = if (step < Fixed.ZERO) next < goal else next > goal

    height.set(if (isLast) goal else next)
    val doAllFit = settleThings(sector, isCrushing)
    if (doAllFit || !isLast && !canBeBlocked) return if (isLast) Progress.ARRIVED else Progress.MOVING
    // What crushes does not go back
    if (isCrushing && !isLast) return Progress.BLOCKED

    height.set(before)
    settleThings(sector, isCrushing)
    return if (isLast) Progress.ARRIVED else Progress.BLOCKED
}

/** P_ChangeSector: puts the things that are near between the new floor and ceiling, and tells if they fit. */
private fun World.settleThings(sector: Sector, isCrushing: Boolean): Boolean {
    var doAllFit = true
    for (thing in level.blockMap.thingsNear(sector.box)) {
        if (thing.settle()) continue

        when {
            thing.health <= 0 -> thing.becomeGibs()
            ThingFlag.DROPPED in thing.flags -> thing.remove()
            ThingFlag.SHOOTABLE in thing.flags -> {
                doAllFit = false
                if (isCrushing && time % 4 == 0) thing.crush()
            }
        }
    }
    return doAllFit
}

/** It loses health, and blood in any direction. */
private fun Thing.crush() {
    hurt(10, inflictor = null)

    val random = world.random
    world.spawn(ThingType.BLOOD, x, y, z + (height shr 1)).apply {
        momentumX = Fixed((random.next() - random.next()) shl 12)
        momentumY = Fixed((random.next() - random.next()) shl 12)
    }
}

/** What a door leaves of a corpse: nothing that takes up any place. */
private fun Thing.becomeGibs() {
    enter(State.GIBS)
    flags -= ThingFlag.SOLID
    height = Fixed.ZERO
    radius = Fixed.ZERO
}

/** The sectors on the other side of its lines. One can come more than once. */
internal val Sector.neighbors: List<Sector>
    get() = lines.mapNotNull { it.sectorAcross(this) }

/** P_FindLowestCeilingSurrounding, or null if there is nothing around. */
internal fun Sector.lowestCeilingAround(): Fixed? = neighbors.minOfOrNull { it.ceilingHeight }

/** P_FindLowestFloorSurrounding: its own floor also counts. */
internal fun Sector.lowestFloorAround(): Fixed = (neighbors + this).minOf { it.floorHeight }

/** P_FindHighestFloorSurrounding: its own floor does not count. */
internal fun Sector.highestFloorAround(): Fixed = (neighbors.map { it.floorHeight } + LOWEST_FLOOR).max()

/** P_FindHighestCeilingSurrounding: at least 0. */
internal fun Sector.highestCeilingAround(): Fixed = (neighbors.map { it.ceilingHeight } + Fixed.ZERO).max()

/** P_FindNextHighestFloor: the lowest of the floors that are higher than its own, or its own if there is none. */
internal fun Sector.nextFloorAbove(): Fixed =
    neighbors.map { it.floorHeight }.filter { it > floorHeight }.take(MAX_HIGHER_FLOORS).minOrNull() ?: floorHeight

/** Does the [action] with the still sectors that a [line] moves. Tells if there is any. */
internal fun World.startTagged(line: Line, action: (Sector) -> Unit): Boolean = startTagged(line.tag, action)

/** P_FindSectorFromLineTag: the same for a [tag], because the bosses do not have a line. */
internal fun World.startTagged(tag: Int, action: (Sector) -> Unit): Boolean {
    var isAnyStarted = false
    for (sector in level.sectors) {
        // It is looked at here, and not before: one can begin to move because of another
        if (sector.tag != tag || sector.mover != null) continue
        action(sector)
        isAnyStarted = true
    }
    return isAnyStarted
}
