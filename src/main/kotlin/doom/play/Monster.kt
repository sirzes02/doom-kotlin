// Ported from linuxdoom-1.10/p_enemy.c (A_Look, A_Chase, P_Move, P_NewChaseDir, P_LookForPlayers...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** FLOATSPEED: what those who fly go up or down in each step. */
internal val FLOAT_SPEED = 4.toFixed()

/** Nearer than this to the row or the column of its enemy, it does not go on that way. */
private val ALIGNED = 10.toFixed()

/** The claws are shorter than the arms of the player. */
private val CLAW_RANGE = MELEE_RANGE - 20.toFixed()

/** The bits of an angle that say which of the eight directions it is. */
private const val EIGHTH_MASK = 0xe000_0000u

/** A_Look: waits until it hears or sees somebody. */
internal fun Thing.look() {
    // Any shot will wake it up
    threshold = 0
    if (!hearsSomebody() && !findPlayer(isAllAround = false)) return

    shout(type.seeSound)
    enter(type.seeState)
}

private fun Thing.hearsSomebody(): Boolean {
    val noisy = sector.noisyThing?.takeIf { ThingFlag.SHOOTABLE in it.flags } ?: return false
    target = noisy
    return ThingFlag.AMBUSH !in flags || sees(noisy)
}

/** P_LookForPlayers: goes after the player if it sees it. If not [isAllAround], only before it, or very near. */
internal fun Thing.findPlayer(isAllAround: Boolean): Boolean {
    // The original takes turns between four players. If it is that of the second one, the first look is lost
    val isLate = lastLook == 1
    lastLook = 0
    if (isLate) return false

    val prey = world.player?.thing ?: return false
    if (prey.health <= 0 || !sees(prey)) return false
    if (!isAllAround && isBehind(prey) && distanceTo(prey) > MELEE_RANGE) return false

    target = prey
    return true
}

private fun Thing.isBehind(other: Thing): Boolean {
    val side = angleTo(other) - angle
    return side > Angle.DEG_90 && side < Angle.DEG_270
}

internal fun Thing.angleTo(other: Thing): Angle = Angle.towards(other.x - x, other.y - y)

internal fun Thing.distanceTo(other: Thing): Fixed = approximateLength(other.x - x, other.y - y)

/** A_Chase: a step towards its enemy, or the beginning of an attack. */
internal fun Thing.chase() {
    if (reactionTime > 0) reactionTime--
    if (threshold > 0) threshold = if (isTargetAlive) threshold - 1 else 0
    turnToDirection()

    val enemy = target?.takeIf { ThingFlag.SHOOTABLE in it.flags }
    when {
        enemy == null -> if (!findPlayer(isAllAround = true)) enter(type.spawnState)

        // It does not attack twice in a row
        ThingFlag.JUST_ATTACKED in flags -> {
            flags -= ThingFlag.JUST_ATTACKED
            if (!world.rules.isFast) changeDirection(enemy)
        }

        type.meleeState != null && canReach(enemy) -> {
            type.attackSound?.let { cry(it) }
            enter(type.meleeState)
        }

        type.missileState != null && (stepsLeft == 0 || world.rules.isFast) && wantsToShoot(enemy) -> {
            enter(type.missileState)
            flags += ThingFlag.JUST_ATTACKED
        }

        else -> {
            stepsLeft--
            if (stepsLeft < 0 || !step()) changeDirection(enemy)
            type.activeSound?.let { if (world.random.next() < 3) cry(it) }
        }
    }
}

internal val Thing.isTargetAlive: Boolean
    get() = target.let { it != null && it.health > 0 }

/** Turns 45 degrees towards where it walks, if it does not look there yet. */
private fun Thing.turnToDirection() {
    val goal = direction?.angle ?: return
    angle = Angle(angle.bits and EIGHTH_MASK)

    val turn = (angle - goal).bits.toInt()
    if (turn > 0) angle -= Angle.DEG_45
    if (turn < 0) angle += Angle.DEG_45
}

/** P_CheckMeleeRange. */
internal fun Thing.canReach(enemy: Thing): Boolean = distanceTo(enemy) < CLAW_RANGE + enemy.type.radius && sees(enemy)

/** P_CheckMissileRange: the farther it is, the less it shoots. */
private fun Thing.wantsToShoot(enemy: Thing): Boolean {
    if (!sees(enemy)) return false
    if (ThingFlag.JUST_HIT in flags) {
        flags -= ThingFlag.JUST_HIT
        return true
    }
    if (reactionTime > 0) return false

    // Those that cannot hit from near shoot more
    val near = if (type.meleeState == null) 64 + 128 else 64
    val distance = (distanceTo(enemy) - near.toFixed()).toInt()
    val patience =
        when (type) {
            ThingType.VILE if distance > 14 * 64 -> return false
            ThingType.UNDEAD if distance < 196 -> return false
            ThingType.CYBORG -> minOf(distance shr 1, 160)
            ThingType.UNDEAD, ThingType.SPIDER, ThingType.SKULL -> distance shr 1
            else -> distance
        }

    return world.random.next() >= minOf(patience, 200)
}

/** P_Move: a step in its [Thing.direction]. False if something is in the way. */
private fun Thing.step(): Boolean {
    val way = direction ?: return false
    val spot = spotAt(x + Fixed(type.speed * way.x.bits), y + Fixed(type.speed * way.y.bits))

    if (tryMove(spot)) {
        flags -= ThingFlag.IN_FLOAT
        if (ThingFlag.FLOAT !in flags) z = floorZ
        return true
    }
    // If a flying skull hit something, and that made somebody move, the original takes that other move for this one
    val last = world.lastSpot ?: spot
    if (ThingFlag.FLOAT in flags && last.isHighEnough) {
        z += if (z < last.floor) FLOAT_SPEED else -FLOAT_SPEED
        flags += ThingFlag.IN_FLOAT
        return true
    }
    if (last.specialLines.isEmpty()) return false

    // It waits while the doors that it touches open. All of them, so not with any()
    direction = null
    return last.specialLines.asReversed().count { use(it) } > 0
}

/** P_TryWalk: if it can take a step that way, it will go on for some more. */
private fun Thing.setOut(way: Direction): Boolean {
    direction = way
    if (!step()) return false

    stepsLeft = world.random.next() and 15
    return true
}

/** P_NewChaseDir: looks for a way to its [enemy], from the best one to the worst. */
private fun Thing.changeDirection(enemy: Thing) {
    val before = direction
    val back = before?.opposite

    if (waysTo(enemy, before).any { it != back && setOut(it) }) return
    if (back != null && setOut(back)) return
    direction = null
}

/** They come one by one, when the last one was no good: so the random numbers are only used if they are needed. */
private fun Thing.waysTo(enemy: Thing, before: Direction?): Sequence<Direction> = sequence {
    val dx = enemy.x - x
    val dy = enemy.y - y
    val alongX =
        when {
            dx > ALIGNED -> Direction.EAST
            dx < -ALIGNED -> Direction.WEST
            else -> null
        }
    val alongY =
        when {
            dy > ALIGNED -> Direction.NORTH
            dy < -ALIGNED -> Direction.SOUTH
            else -> null
        }
    if (alongX != null && alongY != null) yield(diagonal(alongX, alongY))

    val isYFirst = world.random.next() > 200 || dy.absoluteValue > dx.absoluteValue
    yieldAll(if (isYFirst) listOfNotNull(alongY, alongX) else listOfNotNull(alongX, alongY))

    // There is no straight way: it goes on as before, or anywhere
    if (before != null) yield(before)
    yieldAll(if (world.random.next() and 1 != 0) Direction.entries else Direction.entries.asReversed())
}

private fun diagonal(alongX: Direction, alongY: Direction): Direction =
    when (alongY) {
        Direction.NORTH -> if (alongX == Direction.EAST) Direction.NORTHEAST else Direction.NORTHWEST
        else -> if (alongX == Direction.EAST) Direction.SOUTHEAST else Direction.SOUTHWEST
    }
