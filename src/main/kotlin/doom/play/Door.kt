// Ported from linuxdoom-1.10/p_doors.c (T_VerticalDoor, EV_VerticalDoor, EV_DoDoor, P_SpawnDoorCloseIn30...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** VDOORSPEED: what a door moves in each tic. The fast ones, four times more. */
private val DOOR_SPEED = 2.toFixed()
private val FAST_DOOR_SPEED = 8.toFixed()

/** VDOORWAIT: the tics that it stays open. */
private const val DOOR_WAIT = 150

/** What is seen of a door when it is open. */
private val DOOR_EDGE = 4.toFixed()

private const val TICS_PER_SECOND = 35

/** The tics that a door stays closed if it opens again on its own. */
private const val CLOSED_WAIT = 30 * TICS_PER_SECOND

/** The two cards that open the same locks. */
enum class Lock(val color: String, vararg val keys: DoorKey) {
    BLUE("blue", DoorKey.BLUE_CARD, DoorKey.BLUE_SKULL),
    YELLOW("yellow", DoorKey.YELLOW_CARD, DoorKey.YELLOW_SKULL),
    RED("red", DoorKey.RED_CARD, DoorKey.RED_SKULL),
}

/** What a door does, and with what it begins. */
enum class DoorCycle(val firstPhase: DoorPhase) {
    OPEN_AND_CLOSE(DoorPhase.Opening),
    OPEN(DoorPhase.Opening),
    CLOSE(DoorPhase.Closing),

    /** It opens half a minute later. */
    CLOSE_AND_OPEN(DoorPhase.Closing),
}

/** vldoor_e: how a door behaves. */
data class DoorType(
    val lock: Lock? = null,
    val cycle: DoorCycle = DoorCycle.OPEN_AND_CLOSE,
    val isFast: Boolean = false,
) {
    val openingSound: Sound
        get() = if (isFast) Sound.BDOPN else Sound.DOROPN

    val closingSound: Sound
        get() = if (isFast) Sound.BDCLS else Sound.DORCLS
}

/** The doors that are opened by hand, by the special of their lines. */
private val MANUAL_DOORS =
    mapOf(
        1 to DoorType(),
        26 to DoorType(Lock.BLUE),
        27 to DoorType(Lock.YELLOW),
        28 to DoorType(Lock.RED),
        31 to DoorType(cycle = DoorCycle.OPEN),
        32 to DoorType(Lock.BLUE, DoorCycle.OPEN),
        33 to DoorType(Lock.RED, DoorCycle.OPEN),
        34 to DoorType(Lock.YELLOW, DoorCycle.OPEN),
        117 to DoorType(isFast = true),
        118 to DoorType(cycle = DoorCycle.OPEN, isFast = true),
    )

/** What a door is doing. Only the one that waits has a time. */
sealed interface DoorPhase {
    data object Opening : DoorPhase
    data object Closing : DoorPhase

    class Waiting(var tics: Int, val next: DoorPhase) : DoorPhase
}

/** vldoor_t and T_VerticalDoor: a door is a sector whose ceiling goes up and down. */
class Door(world: World, sector: Sector, private val type: DoorType, phase: DoorPhase) :
    SectorMover(world, sector) {
    var phase = phase
        private set

    private val speed = if (type.isFast) FAST_DOOR_SPEED else DOOR_SPEED

    /** topheight: where it ends when it is open. */
    private val top =
        when (type.cycle) {
            DoorCycle.CLOSE_AND_OPEN -> sector.ceilingHeight
            else -> (sector.lowestCeilingAround() ?: Fixed.MAX) - DOOR_EDGE
        }

    val isOpen: Boolean
        get() = sector.ceilingHeight == top

    override fun move() {
        when (val now = phase) {
            is DoorPhase.Waiting -> {
                now.tics--
                if (now.tics == 0) begin(now.next)
            }

            DoorPhase.Opening ->
                if (world.moveCeiling(sector, top, speed) == Progress.ARRIVED) endAbove()

            DoorPhase.Closing ->
                when (world.moveCeiling(sector, sector.floorHeight, -speed)) {
                    Progress.MOVING -> {}
                    // One that only closes goes on pushing
                    Progress.BLOCKED -> if (type.cycle != DoorCycle.CLOSE) begin(DoorPhase.Opening)
                    Progress.ARRIVED -> endBelow()
                }
        }
    }

    private fun endAbove() {
        when (type.cycle) {
            DoorCycle.OPEN_AND_CLOSE -> phase = DoorPhase.Waiting(DOOR_WAIT, DoorPhase.Closing)
            DoorCycle.OPEN, DoorCycle.CLOSE_AND_OPEN -> remove()
            // It only comes here if somebody turned it back. The original forgets it, until it is used again
            DoorCycle.CLOSE -> {}
        }
    }

    private fun endBelow() {
        when (type.cycle) {
            DoorCycle.OPEN_AND_CLOSE, DoorCycle.CLOSE -> {
                remove()
                if (type.isFast) world.onSound(Sound.BDCLS, sector)
            }

            DoorCycle.CLOSE_AND_OPEN -> phase = DoorPhase.Waiting(CLOSED_WAIT, DoorPhase.Opening)
            // Forgotten too
            DoorCycle.OPEN -> {}
        }
    }

    /** Goes on with another phase, and lets it be heard. */
    private fun begin(next: DoorPhase) {
        phase = next
        val sound =
            when (next) {
                DoorPhase.Opening -> Sound.DOROPN
                DoorPhase.Closing -> type.closingSound
                is DoorPhase.Waiting -> return
            }
        world.onSound(sound, sector)
    }

    /** What happens if somebody uses it while it moves or waits. The monsters never close it. */
    internal fun turnBack(user: Thing) {
        when {
            phase == DoorPhase.Closing -> phase = DoorPhase.Opening
            user.player != null -> phase = DoorPhase.Closing
        }
    }
}

private fun World.addDoor(sector: Sector, type: DoorType, phase: DoorPhase = type.cycle.firstPhase): Door {
    val door = Door(this, sector, type, phase)
    addMover(door)
    return door
}

/** EV_VerticalDoor: opens the door that is behind a [line], if it is one and the [user] has the key. */
internal fun World.openByHand(line: Line, user: Thing) {
    val type = MANUAL_DOORS[line.special] ?: return
    if (type.lock != null && !user.canOpen(type.lock, "open this door")) return
    // The original does not check that there is something behind
    val sector = line.left?.sector ?: return

    val door = sector.mover
    if (door is Door && type.cycle != DoorCycle.OPEN) return door.turnBack(user)
    // The original takes anything that moves for a door, and breaks it
    if (door != null && door !is Door) return

    onSound(type.openingSound, sector)
    addDoor(sector, type)
    if (type.cycle == DoorCycle.OPEN) line.special = 0
}

/** EV_DoDoor and EV_DoLockedDoor: moves the doors with the tag of the [line]. Tells if any of them began. */
internal fun Thing.moveDoors(line: Line, type: DoorType): Boolean {
    if (type.lock != null && !canOpen(type.lock, "activate this object")) return false

    return world.moveDoors(line.tag, type)
}

/** EV_DoDoor: the same for a [tag], without looking at the lock. */
internal fun World.moveDoors(tag: Int, type: DoorType): Boolean =
    startTagged(tag) { sector ->
        val door = addDoor(sector, type)
        when {
            door.phase == DoorPhase.Closing -> onSound(type.closingSound, sector)
            !door.isOpen -> onSound(type.openingSound, sector)
        }
    }

/** Only the players have keys. Without the right one, they complain, and are told what for they need it. */
private fun Thing.canOpen(lock: Lock, purpose: String): Boolean {
    val player = player ?: return false
    if (lock.keys.any { it in player.keys }) return true

    player.tell("You need a ${lock.color} key to $purpose")
    world.onSound(Sound.OOF, null)
    return false
}

/**
 * P_SpawnSpecials, the part of the doors: those that move on their own some time after the level begins.
 *
 * The original forgets to say how high the first ones open again if somebody is in their way. Here, as all the others.
 */
fun World.startDoors() {
    for (sector in level.sectors) {
        val phase =
            when (sector.special) {
                10 -> DoorPhase.Waiting(CLOSED_WAIT, DoorPhase.Closing)
                14 -> DoorPhase.Waiting(5 * 60 * TICS_PER_SECOND, DoorPhase.Opening)
                else -> continue
            }
        addDoor(sector, DoorType(), phase)
        sector.special = 0
    }
}
