// Ported from linuxdoom-1.10/p_plats.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** PLATSPEED and what each type multiplies it by: what a platform moves in each tic. */
private val LIFT_SPEED = 4.toFixed()
private val FAST_LIFT_SPEED = 8.toFixed()
private val SHUTTLE_SPEED = Fixed.ONE
private val RAISE_SPEED = Fixed.ONE shr 1

/** PLATWAIT: the tics that it stays at each end. */
private const val PLATFORM_WAIT = 3 * 35

/** plattype_e. */
enum class PlatformType {
    /** Goes down, waits, and comes back. */
    LIFT,

    /** Goes down and up until somebody stops it. */
    SHUTTLE,

    /** Goes up and stays there, with another floor. */
    RAISE,
}

/** plat_e: what a platform is doing. */
sealed interface PlatformPhase {
    data object Rising : PlatformPhase
    data object Sinking : PlatformPhase

    class Waiting(var tics: Int) : PlatformPhase
}

/** plat_t and T_PlatRaise: a sector whose floor goes from [low] to [high]. */
class Platform(
    world: World,
    sector: Sector,
    private val type: PlatformType,
    private val speed: Fixed,
    private val low: Fixed,
    private val high: Fixed,
    phase: PlatformPhase,
) : SectorMover(world, sector) {
    var phase = phase
        private set

    override fun move() {
        when (val now = phase) {
            PlatformPhase.Rising -> rise()
            PlatformPhase.Sinking -> if (world.moveFloor(sector, low, -speed) == Progress.ARRIVED) rest()
            is PlatformPhase.Waiting -> {
                now.tics--
                if (now.tics == 0) begin(if (sector.floorHeight == low) PlatformPhase.Rising else PlatformPhase.Sinking)
            }
        }
    }

    private fun rise() {
        val progress = world.moveFloor(sector, high, speed)
        if (type == PlatformType.RAISE && world.time % 8 == 0) world.onSound(Sound.STNMOV, sector)

        when (progress) {
            Progress.MOVING -> {}
            Progress.BLOCKED -> begin(PlatformPhase.Sinking)
            Progress.ARRIVED -> {
                rest()
                if (type != PlatformType.SHUTTLE) remove()
            }
        }
    }

    private fun begin(next: PlatformPhase) {
        phase = next
        world.onSound(Sound.PSTART, sector)
    }

    /** At one of its ends. One that only goes up has no time to wait: if somebody made it go down, it stays there. */
    private fun rest() {
        phase = PlatformPhase.Waiting(if (type == PlatformType.RAISE) 0 else PLATFORM_WAIT)
        world.onSound(Sound.PSTOP, sector)
    }
}

private fun World.addPlatform(platform: Platform, sound: Sound) {
    addMover(platform)
    onSound(sound, platform.sector)
}

/** EV_DoPlat, downWaitUpStay and blazeDWUS: calls the lifts with the tag of the [line]. */
internal fun World.lowerLifts(line: Line, isFast: Boolean = false): Boolean =
    startTagged(line) { sector ->
        val lift =
            Platform(
                world = this,
                sector,
                PlatformType.LIFT,
                speed = if (isFast) FAST_LIFT_SPEED else LIFT_SPEED,
                low = sector.lowestFloorAround(),
                high = sector.floorHeight,
                PlatformPhase.Sinking,
            )
        addPlatform(lift, Sound.PSTART)
    }

/** EV_DoPlat, perpetualRaise: also turns on again those that were stopped. */
internal fun World.startShuttles(line: Line): Boolean {
    resume<Platform>(line)

    return startTagged(line) { sector ->
        val shuttle =
            Platform(
                world = this,
                sector,
                PlatformType.SHUTTLE,
                SHUTTLE_SPEED,
                low = sector.lowestFloorAround(),
                high = maxOf(sector.highestFloorAround(), sector.floorHeight),
                phase = if (random.next() and 1 == 0) PlatformPhase.Rising else PlatformPhase.Sinking,
            )
        addPlatform(shuttle, Sound.PSTART)
    }
}

/**
 * EV_DoPlat, raiseAndChange and raiseToNearestAndChange: the floor goes up some [units], or to the next one if it is
 * null, and looks like the one in front of the [line].
 */
internal fun World.raisePlatforms(line: Line, units: Int?): Boolean =
    startTagged(line) { sector ->
        val floor = sector.floorHeight
        val platform =
            Platform(
                world = this,
                sector,
                PlatformType.RAISE,
                RAISE_SPEED,
                // The original does not say how low it goes if somebody is in its way
                low = floor,
                high = if (units != null) floor + units.toFixed() else sector.nextFloorAbove(),
                PlatformPhase.Rising,
            )
        sector.floorFlat = line.right.sector.floorFlat
        // It does not hurt any more
        if (units == null) sector.special = 0
        addPlatform(platform, Sound.STNMOV)
    }
