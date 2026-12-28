// Ported from linuxdoom-1.10/p_floor.c (T_MoveFloor, EV_DoFloor, EV_BuildStairs) and p_spec.c (EV_DoDonut)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** What the two parts of a donut move in each tic. */
private val DONUT_SPEED = Fixed.ONE shr 1

/** floormove_t and T_MoveFloor: a floor that goes to its [goal], down if the [step] is negative. */
class Floor(
    world: World,
    sector: Sector,
    private val goal: Fixed,
    private val step: Fixed,
    private val isCrushing: Boolean = false,
    private val onArrival: () -> Unit = {},
) : SectorMover(world, sector) {
    override fun move() {
        val progress = world.moveFloor(sector, goal, step, isCrushing)
        if (world.time % 8 == 0) world.onSound(Sound.STNMOV, sector)
        if (progress != Progress.ARRIVED) return

        onArrival()
        remove()
        world.onSound(Sound.PSTOP, sector)
    }
}

/** EV_DoFloor: moves the floors with the tag of the [line], [speed] units in each tic, to where [goal] says. */
internal fun World.moveFloors(
    line: Line,
    speed: Int,
    isCrushing: Boolean = false,
    goal: Sector.() -> Fixed,
): Boolean = startTagged(line) { addMover(Floor(world = this, it, it.goal(), speed.toFixed(), isCrushing)) }

/** turboLower: a bit above the highest floor around, so that it is still seen as a step. */
internal fun Sector.stepAboveOthers(): Fixed {
    val floor = highestFloorAround()
    return if (floor == floorHeight) floor else floor + 8.toFixed()
}

/** raiseFloor: until the lowest ceiling, its own included. */
internal fun Sector.lowestCeiling(): Fixed = minOf(lowestCeilingAround() ?: Fixed.MAX, ceilingHeight)

/** raiseToTexture: what the shortest of the textures below its lines measures. */
internal fun World.shortestTextureAround(sector: Sector): Fixed =
    sector.lines
        .filter { it.has(LineFlag.TWO_SIDED) }
        .flatMap { listOfNotNull(it.right, it.left) }
        .minOfOrNull { textureHeight(it.bottomTexture).toFixed() }
        ?: Fixed.MAX

/** raiseFloor24AndChange: 24 units up, and since the beginning like the sector in front of the [line]. */
internal fun World.raiseAndChangeFloors(line: Line): Boolean =
    startTagged(line) { sector ->
        addMover(Floor(world = this, sector, sector.floorHeight + 24.toFixed(), step = Fixed.ONE))
        sector.lookLike(line.right.sector)
    }

/**
 * lowerAndChange: down to the lowest floor, and there it becomes like the first sector around with that height.
 *
 * The original looks for it in the wrong list of lines after the first one, and sometimes does not find it.
 */
internal fun World.lowerAndChangeFloors(line: Line): Boolean =
    startTagged(line) { sector ->
        val goal = sector.lowestFloorAround()
        val model = sector.neighbors.firstOrNull { it.floorHeight == goal } ?: sector
        // What it is like now, and not when the floor arrives
        val flat = model.floorFlat
        val special = model.special

        val floor =
            Floor(world = this, sector, goal, step = -Fixed.ONE) {
                sector.floorFlat = flat
                sector.special = special
            }
        addMover(floor)
    }

private fun Sector.lookLike(other: Sector) {
    floorFlat = other.floorFlat
    special = other.special
}

/**
 * EV_BuildStairs: the sector with the tag of the [line] goes up [height] units, the next one twice that, and so on.
 *
 * The next one is behind a line that has the step in front of it, and has the same floor.
 */
internal fun World.buildStairs(line: Line, height: Int, speed: Fixed): Boolean {
    var lastNumber = -1

    return startTagged(line) { first ->
        // The original goes on looking for tags after the last step
        if (first.number <= lastNumber) return@startTagged

        var goal = first.floorHeight
        var next: Sector? = first
        while (next != null) {
            val step = next
            goal += height.toFixed()
            addMover(Floor(world = this, step, goal, speed))
            lastNumber = step.number

            val others =
                step.lines
                    .filter { it.has(LineFlag.TWO_SIDED) && it.right.sector === step }
                    .mapNotNull { it.left?.sector }
                    .filter { it.floorFlat == first.floorFlat }
            next = others.firstOrNull { it.mover == null }
            // Those that already move are not steps, but they count
            repeat(others.indexOf(next)) { goal += height.toFixed() }
        }
    }
}

/** EV_DoDonut: a pillar goes down while the ring around it goes up, until both are like what is outside. */
internal fun World.moveDonuts(line: Line): Boolean =
    startTagged(line) { pillar ->
        val ring = pillar.lines.first().sectorAcross(pillar) ?: return@startTagged
        val outside = ring.lines.mapNotNull { it.left?.sector }.firstOrNull { it !== pillar } ?: return@startTagged
        val goal = outside.floorHeight
        val flat = outside.floorFlat

        val rising =
            Floor(world = this, ring, goal, DONUT_SPEED) {
                ring.floorFlat = flat
                ring.special = 0
            }
        addMover(rising)
        addMover(Floor(world = this, pillar, goal, -DONUT_SPEED))
    }
