// Ported from linuxdoom-1.10/p_doors.c (T_VerticalDoor, EV_VerticalDoor, P_SpawnDoorCloseIn30...)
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

/** The two cards that open the same locks. */
enum class Lock(vararg val keys: DoorKey) {
    BLUE(DoorKey.BLUE_CARD, DoorKey.BLUE_SKULL),
    YELLOW(DoorKey.YELLOW_CARD, DoorKey.YELLOW_SKULL),
    RED(DoorKey.RED_CARD, DoorKey.RED_SKULL),
}

/** vldoor_e: how a door behaves. The one that [staysOpen] only works once. */
data class DoorType(val lock: Lock? = null, val staysOpen: Boolean = false, val isFast: Boolean = false)

/** The doors that are opened by hand, by the special of their lines. */
private val MANUAL_DOORS =
    mapOf(
        1 to DoorType(),
        26 to DoorType(Lock.BLUE),
        27 to DoorType(Lock.YELLOW),
        28 to DoorType(Lock.RED),
        31 to DoorType(staysOpen = true),
        32 to DoorType(Lock.BLUE, staysOpen = true),
        33 to DoorType(Lock.RED, staysOpen = true),
        34 to DoorType(Lock.YELLOW, staysOpen = true),
        117 to DoorType(isFast = true),
        118 to DoorType(staysOpen = true, isFast = true),
    )

/** What a door is doing. Only the one that waits has a time. */
sealed interface DoorPhase {
    data object Opening : DoorPhase
    data object Closing : DoorPhase

    class Waiting(var tics: Int, val next: DoorPhase) : DoorPhase
}

/** vldoor_t and T_VerticalDoor: a door is a sector whose ceiling goes up and down. */
class Door(private val world: World, private val sector: Sector, private val type: DoorType, phase: DoorPhase) :
    Thinker() {
    var phase = phase
        private set

    private val speed = if (type.isFast) FAST_DOOR_SPEED else DOOR_SPEED

    /** topheight: where it ends when it is open. */
    private val top = (sector.lowestCeilingAround() ?: Fixed.MAX) - DOOR_EDGE

    override fun think() {
        when (val now = phase) {
            is DoorPhase.Waiting -> {
                now.tics--
                if (now.tics == 0) begin(now.next)
            }

            DoorPhase.Opening ->
                if (world.moveCeiling(sector, top, speed) == Progress.ARRIVED) {
                    if (type.staysOpen) remove() else phase = DoorPhase.Waiting(DOOR_WAIT, DoorPhase.Closing)
                }

            DoorPhase.Closing ->
                when (world.moveCeiling(sector, sector.floorHeight, -speed)) {
                    Progress.MOVING -> {}
                    Progress.BLOCKED -> begin(DoorPhase.Opening)
                    // One that stays open only closes if somebody turned it back. The original forgets it there, until
                    // it is used again
                    Progress.ARRIVED if type.staysOpen -> {}
                    Progress.ARRIVED -> {
                        remove()
                        if (type.isFast) world.onSound(Sound.BDCLS, sector)
                    }
                }
        }
    }

    /** Goes on with another phase, and lets it be heard. */
    private fun begin(next: DoorPhase) {
        phase = next
        val sound =
            when (next) {
                DoorPhase.Opening -> Sound.DOROPN
                DoorPhase.Closing -> if (type.isFast) Sound.BDCLS else Sound.DORCLS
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

    override fun remove() {
        super.remove()
        sector.mover = null
    }
}

private fun World.addDoor(sector: Sector, type: DoorType, phase: DoorPhase) {
    val door = Door(this, sector, type, phase)
    sector.mover = door
    thinkers += door
}

/** EV_VerticalDoor: opens the door that is behind a [line], if it is one and the [user] has the key. */
internal fun World.openByHand(line: Line, user: Thing) {
    val type = MANUAL_DOORS[line.special] ?: return
    if (type.lock != null && !user.canOpen(type.lock)) return
    // The original does not check that there is something behind
    val sector = line.left?.sector ?: return

    val door = sector.mover
    if (door is Door && !type.staysOpen) return door.turnBack(user)

    onSound(if (type.isFast) Sound.BDOPN else Sound.DOROPN, sector)
    addDoor(sector, type, DoorPhase.Opening)
    if (type.staysOpen) line.special = 0
}

/** Only the players have keys. Without the right one, they complain. */
private fun Thing.canOpen(lock: Lock): Boolean {
    val player = player ?: return false
    if (lock.keys.any { it in player.keys }) return true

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
                10 -> DoorPhase.Waiting(30 * TICS_PER_SECOND, DoorPhase.Closing)
                14 -> DoorPhase.Waiting(5 * 60 * TICS_PER_SECOND, DoorPhase.Opening)
                else -> continue
            }
        addDoor(sector, DoorType(), phase)
        sector.special = 0
    }
}
