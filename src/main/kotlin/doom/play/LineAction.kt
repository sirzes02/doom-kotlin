// Ported from linuxdoom-1.10/p_spec.c (P_CrossSpecialLine, P_ShootSpecialLine), p_switch.c (P_UseSpecialLine) and
// p_map.c (the end of P_TryMove)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed

/** What has to be done to a line so that something happens. */
internal enum class Trigger {
    USE,
    CROSS,
    SHOOT,
}

/** What a line does, and how. [start] tells if something began to move. */
private class LineAction(val trigger: Trigger, val isRepeatable: Boolean, val start: Thing.(Line) -> Boolean)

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
        start: Thing.(Line) -> Boolean,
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
    add(crossOnce = 54, cross = 89) { world.stopPlatforms(it) }
}

/** What the monsters can also turn on: a door, the slow lifts, and a door that is shot. */
private val MONSTER_LINES = setOf(4, 10, 88, 46)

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

/** The end of P_TryMove: turns on those of the [lines] that its center crossed when it came from a place. */
internal fun Thing.crossLines(lines: List<Line>, fromX: Fixed, fromY: Fixed) {
    if (type in INERT_MISSILES) return

    for (line in lines.asReversed()) {
        if (line.isBehind(x, y) != line.isBehind(fromX, fromY)) turnOn(line, Trigger.CROSS)
    }
}

/** Does what the [line] says, if this is the way to turn it on. */
internal fun Thing.turnOn(line: Line, trigger: Trigger) {
    val action = LINE_ACTIONS[line.special]?.takeIf { it.trigger == trigger } ?: return
    if (player == null && line.special !in MONSTER_LINES) return

    val hasBegun = action.start(this, line)
    // A switch that does nothing cannot even be pressed, but one that is shot is always spent
    if (trigger == Trigger.USE && !hasBegun) return

    if (!action.isRepeatable) line.special = 0
    if (trigger != Trigger.CROSS) world.flipSwitch(line, comesBack = action.isRepeatable)
}
