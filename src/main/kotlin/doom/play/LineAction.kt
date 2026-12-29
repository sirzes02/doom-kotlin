// Ported from linuxdoom-1.10/p_spec.c (P_CrossSpecialLine, P_ShootSpecialLine), p_switch.c (P_UseSpecialLine) and
// p_map.c (the end of P_TryMove)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed

/** What has to be done to a line so that something happens. */
internal enum class Trigger {
    USE,
    CROSS,
    SHOOT,
}

/** What somebody makes a line do. Tells if something began to move, or changed. */
private typealias Effect = Thing.(Line) -> Boolean

/** What a line does, and how. */
private class LineAction(val trigger: Trigger, val isRepeatable: Boolean, val start: Effect)

/** The doors that only move once. */
private val OPEN_DOOR = DoorType(cycle = DoorCycle.OPEN)
private val CLOSE_DOOR = DoorType(cycle = DoorCycle.CLOSE)
private val FAST_OPEN_DOOR = OPEN_DOOR.copy(isFast = true)

/** What the lines do, by their special. */
private val LINE_ACTIONS: Map<Int, LineAction> = buildMap {
    /** The same action has a number for each way to turn it on. */
    fun add(
        useOnce: Int? = null,
        use: Int? = null,
        crossOnce: Int? = null,
        cross: Int? = null,
        shootOnce: Int? = null,
        shoot: Int? = null,
        start: Effect,
    ) {
        if (useOnce != null) put(useOnce, LineAction(Trigger.USE, isRepeatable = false, start))
        if (use != null) put(use, LineAction(Trigger.USE, isRepeatable = true, start))
        if (crossOnce != null) put(crossOnce, LineAction(Trigger.CROSS, isRepeatable = false, start))
        if (cross != null) put(cross, LineAction(Trigger.CROSS, isRepeatable = true, start))
        if (shootOnce != null) put(shootOnce, LineAction(Trigger.SHOOT, isRepeatable = false, start))
        if (shoot != null) put(shoot, LineAction(Trigger.SHOOT, isRepeatable = true, start))
    }

    // The doors
    add(useOnce = 29, use = 63, crossOnce = 4, cross = 90) { moveDoors(it, DoorType()) }
    add(useOnce = 103, use = 61, crossOnce = 2, cross = 86, shoot = 46) { moveDoors(it, OPEN_DOOR) }
    add(useOnce = 50, use = 42, crossOnce = 3, cross = 75) { moveDoors(it, CLOSE_DOOR) }
    add(crossOnce = 16, cross = 76) { moveDoors(it, DoorType(cycle = DoorCycle.CLOSE_AND_OPEN)) }

    // The fast ones
    add(useOnce = 111, use = 114, crossOnce = 108, cross = 105) { moveDoors(it, DoorType(isFast = true)) }
    add(useOnce = 112, use = 115, crossOnce = 109, cross = 106) { moveDoors(it, FAST_OPEN_DOOR) }
    add(useOnce = 113, use = 116, crossOnce = 110, cross = 107) { moveDoors(it, CLOSE_DOOR.copy(isFast = true)) }
    add(useOnce = 133, use = 99) { moveDoors(it, FAST_OPEN_DOOR.copy(lock = Lock.BLUE)) }
    add(useOnce = 135, use = 134) { moveDoors(it, FAST_OPEN_DOOR.copy(lock = Lock.RED)) }
    add(useOnce = 137, use = 136) { moveDoors(it, FAST_OPEN_DOOR.copy(lock = Lock.YELLOW)) }

    // The platforms
    add(useOnce = 21, use = 62, crossOnce = 10, cross = 88) { world.lowerLifts(it) }
    add(useOnce = 122, use = 123, crossOnce = 121, cross = 120) { world.lowerLifts(it, isFast = true) }
    add(useOnce = 15, use = 66) { world.raisePlatforms(it, units = 24) }
    add(useOnce = 14, use = 67) { world.raisePlatforms(it, units = 32) }
    add(useOnce = 20, use = 68, crossOnce = 22, cross = 95, shootOnce = 47) { world.raisePlatforms(it, units = null) }
    add(crossOnce = 53, cross = 87) { world.startShuttles(it) }
    add(crossOnce = 54, cross = 89) { world.stop<Platform>(it) }

    // The floors
    add(useOnce = 102, use = 45, crossOnce = 19, cross = 83) {
        world.moveFloors(it, speed = -1) { highestFloorAround() }
    }
    add(useOnce = 23, use = 60, crossOnce = 38, cross = 82) { world.moveFloors(it, speed = -1) { lowestFloorAround() } }
    add(useOnce = 71, use = 70, crossOnce = 36, cross = 98) { world.moveFloors(it, speed = -4) { stepAboveOthers() } }
    add(useOnce = 18, use = 69, crossOnce = 119, cross = 128) { world.moveFloors(it, speed = 1) { nextFloorAbove() } }
    add(useOnce = 131, use = 132, crossOnce = 130, cross = 129) { world.moveFloors(it, speed = 4) { nextFloorAbove() } }
    add(useOnce = 101, use = 64, crossOnce = 5, cross = 91, shootOnce = 24) {
        world.moveFloors(it, speed = 1) { lowestCeiling() }
    }
    add(useOnce = 55, use = 65, crossOnce = 56, cross = 94) {
        world.moveFloors(it, speed = 1, isCrushing = true) { lowestCeiling() - 8.toFixed() }
    }
    add(crossOnce = 58, cross = 92) { world.moveFloors(it, speed = 1) { floorHeight + 24.toFixed() } }
    add(useOnce = 140) { world.moveFloors(it, speed = 1) { floorHeight + 512.toFixed() } }
    add(crossOnce = 30, cross = 96) {
        world.moveFloors(it, speed = 1) { floorHeight + world.shortestTextureAround(this) }
    }
    add(crossOnce = 59, cross = 93) { world.raiseAndChangeFloors(it) }
    add(crossOnce = 37, cross = 84) { world.lowerAndChangeFloors(it) }
    add(useOnce = 7, crossOnce = 8) { world.buildStairs(it, height = 8, speed = Fixed.ONE shr 2) }
    add(useOnce = 127, crossOnce = 100) { world.buildStairs(it, height = 16, speed = 4.toFixed()) }
    add(useOnce = 9) { world.moveDonuts(it) }

    // The ceilings
    add(useOnce = 41, use = 43) { world.moveCeilings(it, CeilingType.LOWER) }
    add(crossOnce = 44, cross = 72) { world.moveCeilings(it, CeilingType.LOWER_ALMOST) }
    add(useOnce = 49, crossOnce = 25, cross = 73) { world.moveCeilings(it, CeilingType.CRUSH) }
    add(crossOnce = 6, cross = 77) { world.moveCeilings(it, CeilingType.FAST_CRUSH) }
    add(crossOnce = 141) { world.moveCeilings(it, CeilingType.SILENT_CRUSH) }
    add(crossOnce = 57, cross = 74) { world.stop<Ceiling>(it) }
    // The floor should also go down, but each sector only has place for one mover: the ceiling
    add(crossOnce = 40) { world.moveCeilings(it, CeilingType.RAISE) }

    // The lights
    add(crossOnce = 12, cross = 80) { world.setLights(it, light = null) }
    add(use = 138, crossOnce = 13, cross = 81) { world.setLights(it, light = 255) }
    add(use = 139, crossOnce = 35, cross = 79) { world.setLights(it, light = 35) }
    add(crossOnce = 17) { world.startStrobes(it) }
    add(crossOnce = 104) { world.dimLights(it) }

    // The teleports
    add(crossOnce = 39, cross = 97) { teleport(it) }
    add(crossOnce = 125, cross = 126) { teleport(it) }

    // The exits
    add(useOnce = 11, cross = 52) {
        world.complete()
        true
    }
    add(useOnce = 51, cross = 124) {
        world.complete(Exit.SECRET)
        true
    }
}

/** The teleports that are only for the monsters. */
private val ONLY_MONSTER_LINES = setOf(125, 126)

/** What the monsters can also turn on: a door, the slow lifts, a door that is shot, and the teleports. */
private val MONSTER_LINES = setOf(4, 10, 88, 46, 39, 97) + ONLY_MONSTER_LINES

/** The missiles that do not turn on anything. The original forgot those of the monsters of DOOM II. */
private val INERT_MISSILES =
    setOf(
        ThingType.ROCKET,
        ThingType.PLASMA,
        ThingType.BFG,
        ThingType.TROOP_SHOT,
        ThingType.HEAD_SHOT,
        ThingType.BRUISER_SHOT,
    )

/** The end of P_TryMove: turns on the lines of the [spot] that its center crossed when it came from a place. */
internal fun Thing.crossLines(spot: Spot, fromX: Fixed, fromY: Fixed) {
    if (type in INERT_MISSILES) return

    for (line in spot.specialLines.asReversed()) {
        if (line.isBehind(x, y) != line.isBehind(fromX, fromY)) turnOn(line, Trigger.CROSS)
        // It was teleported: the other lines are not here
        if (world.lastSpot !== spot) return
    }
}

/** Does what the [line] says, if this is the way to turn it on. */
internal fun Thing.turnOn(line: Line, trigger: Trigger) {
    val action = LINE_ACTIONS[line.special]?.takeIf { it.trigger == trigger } ?: return
    if (line.special in ONLY_MONSTER_LINES && player != null) return
    if (line.special !in MONSTER_LINES && player == null) return

    val hasBegun = action.start(this, line)
    // A switch that does nothing cannot even be pressed, but one that is shot is always spent
    if (trigger == Trigger.USE && !hasBegun) return

    if (!action.isRepeatable) line.special = 0
    if (trigger != Trigger.CROSS) world.flipSwitch(line, comesBack = action.isRepeatable)
}
