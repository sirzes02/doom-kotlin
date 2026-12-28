// Ported from linuxdoom-1.10/p_mobj.c (P_XYMovement, P_ZMovement), p_map.c (P_SlideMove) and p_user.c (P_Thrust)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** MAXMOVE: the most that a thing moves in a tic. */
private val MAX_SPEED = 30.toFixed()

/** What is left of the momentum after each tic on the floor: 0.906. */
private val FRICTION = Fixed(0xe800)

/** Below this, it stops. */
private val STOP_SPEED = Fixed(0x1000)

private val GRAVITY = Fixed.ONE

/** Falling faster than this, a player bends its legs. */
private val HARD_LANDING = 8.toFixed()

/** Above this, a corpse does not stop on the edge of a step. */
private val SLIDE_SPEED = Fixed(Fixed.ONE.bits / 4)

/** The part of the way that is left before a wall, so as not to touch it. */
private val GAP = Fixed(0x800)

/** P_Thrust: adds momentum in a direction. */
fun Thing.push(angle: Angle, force: Fixed) {
    momentumX += force * angle.cos
    momentumY += force * angle.sin
}

/** P_XYMovement. */
internal fun Thing.moveAlong() {
    // Only a skull comes here without momentum, when something stopped it
    if (momentumX == Fixed.ZERO && momentumY == Fixed.ZERO) return endFlight()

    momentumX = momentumX.coerceIn(-MAX_SPEED, MAX_SPEED)
    momentumY = momentumY.coerceIn(-MAX_SPEED, MAX_SPEED)

    var leftX = momentumX
    var leftY = momentumY
    do {
        // A long move is done in two halves. The original forgets those towards the west and the south
        val isLong = leftX > MAX_SPEED shr 1 || leftY > MAX_SPEED shr 1
        val stepX = if (isLong) Fixed(leftX.bits / 2) else leftX
        val stepY = if (isLong) Fixed(leftY.bits / 2) else leftY
        leftX = if (isLong) leftX shr 1 else Fixed.ZERO
        leftY = if (isLong) leftY shr 1 else Fixed.ZERO

        val spot = spotAt(x + stepX, y + stepY)
        if (!tryMove(spot)) {
            val victim = spot.thing
            when {
                ThingFlag.SKULL_FLY in flags && victim != null -> slam(victim)
                type == ThingType.PLAYER -> slide()
                ThingFlag.MISSILE !in flags -> stop()
                spot.isUnderSky -> return remove()
                else -> crash(spot)
            }
        }
    } while (leftX != Fixed.ZERO || leftY != Fixed.ZERO)

    val isFlying = ThingFlag.MISSILE in flags || ThingFlag.SKULL_FLY in flags
    if (z <= floorZ && !isSlidingOff && !isFlying) slowDown()
}

/** If it is a corpse with a part of it over a step, that goes on until it falls. */
private val Thing.isSlidingOff: Boolean
    get() =
        ThingFlag.CORPSE in flags &&
            floorZ != sector.floorHeight &&
            (momentumX.absoluteValue > SLIDE_SPEED || momentumY.absoluteValue > SLIDE_SPEED)

internal fun Thing.stop() {
    momentumX = Fixed.ZERO
    momentumY = Fixed.ZERO
}

/** The states of a player that runs. */
private val RUNNING = State.PLAY_RUN1..State.PLAY_RUN4

private fun Thing.slowDown() {
    val isSlow = momentumX.absoluteValue < STOP_SPEED && momentumY.absoluteValue < STOP_SPEED
    // While the player wants to walk it does not stop, not even against a wall
    if (isSlow && player?.command?.isWalking != true) {
        if (player != null && state in RUNNING) enter(State.PLAY)
        return stop()
    }

    momentumX *= FRICTION
    momentumY *= FRICTION
}

/** The cube of the last boss also flies, but goes through everything. */
private val Thing.canBurst: Boolean
    get() = ThingFlag.MISSILE in flags && ThingFlag.NO_CLIP !in flags

/** The part of P_ZMovement for those who float: they go to the height of their enemy when they are near. */
private fun Thing.floatTo(enemy: Thing) {
    val rise = enemy.z + (height shr 1) - z
    if (distanceTo(enemy) >= Fixed(rise.absoluteValue.bits * 3)) return

    z += if (rise < Fixed.ZERO) -FLOAT_SPEED else FLOAT_SPEED
}

/** P_ZMovement: falls until the floor, and does not go through the ceiling. */
internal fun Thing.riseOrFall() {
    if (z < floorZ) player?.climb(floorZ - z)
    z += momentumZ

    val isSkullFlying = ThingFlag.SKULL_FLY in flags
    if (ThingFlag.FLOAT in flags && ThingFlag.IN_FLOAT !in flags && !isSkullFlying) target?.let { floatTo(it) }

    if (z <= floorZ) {
        z = floorZ
        // It bounces
        if (isSkullFlying) momentumZ = -momentumZ
        if (momentumZ < -HARD_LANDING) player?.land(momentumZ)
        momentumZ = maxOf(momentumZ, Fixed.ZERO)
        if (canBurst) return burst()
    } else if (ThingFlag.NO_GRAVITY !in flags) {
        // The first tic counts double
        momentumZ -= if (momentumZ == Fixed.ZERO) GRAVITY + GRAVITY else GRAVITY
    }

    if (z + height > ceilingZ) {
        z = ceilingZ - height
        momentumZ = minOf(momentumZ, Fixed.ZERO)
        if (isSkullFlying) momentumZ = -momentumZ
        if (canBurst) burst()
    }
}

/** P_SlideMove: something is in the way, so it goes up to it and uses the rest of the move along it. */
private fun Thing.slide() {
    repeat(2) {
        val wall = nearestWall() ?: return moveByParts()
        val free = wall.distance - GAP
        if (free > Fixed.ZERO && !tryMove(x + momentumX * free, y + momentumY * free)) return moveByParts()

        val rest = Fixed.ONE - wall.distance
        if (rest == Fixed.ZERO) return

        turnAlong(wall.obstacle, momentumX * rest, momentumY * rest)
        if (tryMove(x + momentumX, y + momentumY)) return
    }
    moveByParts()
}

/** The end of P_SlideMove: what is left when there is no wall to follow. */
private fun Thing.moveByParts() {
    if (!tryMove(x, y + momentumY)) tryMove(x + momentumX, y)
}

/** The first thing that P_SlideMove does: looks ahead from the three corners that could hit. */
private fun Thing.nearestWall(): Crossing<Line>? {
    val frontX = if (momentumX > Fixed.ZERO) type.radius else -type.radius
    val frontY = if (momentumY > Fixed.ZERO) type.radius else -type.radius

    return listOfNotNull(
        wallFrom(x + frontX, y + frontY),
        wallFrom(x - frontX, y + frontY),
        wallFrom(x + frontX, y - frontY),
    )
        .minByOrNull { it.distance }
}

private fun Thing.wallFrom(fromX: Fixed, fromY: Fixed): Crossing<Line>? =
    world.level.crossings(fromX, fromY, fromX + momentumX, fromY + momentumY).firstOrNull { isWall(it.obstacle) }

/** PTR_SlideTraverse: if it cannot go to the other side of the [line]. */
private fun Thing.isWall(line: Line): Boolean {
    if (!line.has(LineFlag.TWO_SIDED)) return !line.isBehind(x, y)

    val front = line.right.sector
    val back = line.left?.sector ?: return true
    val floor = maxOf(front.floorHeight, back.floorHeight)
    val ceiling = minOf(front.ceilingHeight, back.ceilingHeight)
    return ceiling - floor < height || ceiling - z < height || floor - z > MAX_STEP
}

/** P_HitSlideLine: the momentum becomes the part of the move that goes in the direction of the [line]. */
private fun Thing.turnAlong(line: Line, moveX: Fixed, moveY: Fixed) {
    if (line.slope == Slope.HORIZONTAL || line.slope == Slope.VERTICAL) {
        momentumX = if (line.slope == Slope.VERTICAL) Fixed.ZERO else moveX
        momentumY = if (line.slope == Slope.HORIZONTAL) Fixed.ZERO else moveY
        return
    }

    val along = Angle.towards(line.dx, line.dy)
    val wallAngle = if (line.isBehind(x, y)) along + Angle.DEG_180 else along
    val turn = Angle.towards(moveX, moveY) - wallAngle
    val length = approximateLength(moveX, moveY) * (if (turn > Angle.DEG_180) turn + Angle.DEG_180 else turn).cos

    momentumX = length * wallAngle.cos
    momentumY = length * wallAngle.sin
}
