// Ported from linuxdoom-1.10/p_ceilng.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** What some ceilings move in each tic while they hit somebody. */
private val PUSHING_SPEED = Fixed.ONE shr 3

/** What is left between a ceiling that crushes and the floor. */
private val CRUSHING_GAP = 8.toFixed()

/** ceiling_e. Those that crush go down and up until somebody stops them. Some go slower while they hit somebody. */
enum class CeilingType(
    val isCrusher: Boolean = false,
    val isSilent: Boolean = false,
    val speed: Fixed = Fixed.ONE,
    val pushingSpeed: Fixed = speed,
) {
    /** To the highest ceiling around. */
    RAISE,

    /** Down to the floor. */
    LOWER,

    /** lowerAndCrush. In spite of its name, it does not hurt anybody. */
    LOWER_ALMOST(pushingSpeed = PUSHING_SPEED),
    CRUSH(isCrusher = true, pushingSpeed = PUSHING_SPEED),
    SILENT_CRUSH(isCrusher = true, isSilent = true, pushingSpeed = PUSHING_SPEED),
    FAST_CRUSH(isCrusher = true, speed = 2.toFixed()),
}

/** ceiling_t and T_MoveCeiling. */
class Ceiling(world: World, sector: Sector, private val type: CeilingType) : SectorMover(world, sector) {
    private val high = if (type == CeilingType.RAISE) sector.highestCeilingAround() else sector.ceilingHeight
    private val low = if (type == CeilingType.LOWER) sector.floorHeight else sector.floorHeight + CRUSHING_GAP

    private var isRising = type == CeilingType.RAISE
    private var speed = type.speed

    override fun move() {
        val progress =
            if (isRising) {
                world.moveCeiling(sector, high, speed)
            } else {
                world.moveCeiling(sector, low, -speed, type.isCrusher)
            }
        if (!type.isSilent && world.time % 8 == 0) world.onSound(Sound.STNMOV, sector)

        when (progress) {
            Progress.MOVING -> {}
            Progress.BLOCKED -> speed = type.pushingSpeed
            Progress.ARRIVED -> if (type.isCrusher) turnBack() else remove()
        }
    }

    private fun turnBack() {
        if (type.isSilent) world.onSound(Sound.PSTOP, sector)
        isRising = !isRising
        speed = type.speed
    }
}

/** EV_DoCeiling: moves the ceilings with the tag of the [line], and those that crush also if they were stopped. */
internal fun World.moveCeilings(line: Line, type: CeilingType): Boolean {
    if (type.isCrusher) resume<Ceiling>(line)
    return startTagged(line) { addMover(Ceiling(world = this, it, type)) }
}
