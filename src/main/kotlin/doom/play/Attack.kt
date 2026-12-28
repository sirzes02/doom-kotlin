// Ported from linuxdoom-1.10/p_map.c (P_AimLineAttack, P_LineAttack), p_mobj.c (P_SpawnPuff, P_SpawnBlood) and
// p_pspr.c (P_BulletSlope, P_GunShot)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.render.SKY_FLAT

/** MELEERANGE: how far a punch gets. */
val MELEE_RANGE = 64.toFixed()

/** MISSILERANGE: how far a bullet gets. */
val BULLET_RANGE = 2048.toFixed()

/** How far a bullet looks for something to aim at. */
internal val AIM_RANGE = 1024.toFixed()

/** The steepest slope of a shot: what is seen at the edges of the screen. */
private val MAX_SLOPE = Fixed(100 * Fixed.ONE.bits / 160)

/** What is aimed at, the direction, and the slope that leads to the middle of what is seen of it. */
class Aim(val target: Thing, val angle: Angle, val slope: Fixed)

/** shootz: the height from which it shoots. */
private val Thing.gunHeight: Fixed
    get() = z + (height shr 1) + 8.toFixed()

private fun Thing.pathAhead(angle: Angle, range: Fixed): Path {
    // Only whole units, as in the original: the range of the chainsaw has a fraction
    val length = range.toInt().toFixed()
    return world.level.pathBetween(x, y, x + angle.cos * length, y + angle.sin * length)
}

/** The slopes that lead to a thing at this [distance]. */
private fun Thing.slopesFrom(gunHeight: Fixed, distance: Fixed): ClosedRange<Fixed> =
    (z - gunHeight) / distance..(z + height - gunHeight) / distance

/** P_AimLineAttack: the first thing in that direction that can be shot, or null if there is none. */
fun Thing.aim(angle: Angle, range: Fixed): Aim? {
    val seen = SlopeRange(gunHeight, bottom = -MAX_SLOPE, top = MAX_SLOPE)

    for (crossing in world.level.obstacles(pathAhead(angle, range))) {
        val distance = range * crossing.distance

        when (val obstacle = crossing.obstacle) {
            is Line -> {
                val back = obstacle.backSector ?: return null
                if (!seen.narrow(obstacle.right.sector, back, distance)) return null
            }

            is Thing if obstacle.canBeShotBy(this) -> {
                val slopes = obstacle.slopesFrom(gunHeight, distance)
                val bottom = maxOf(slopes.start, seen.bottom)
                val top = minOf(slopes.endInclusive, seen.top)
                if (bottom <= top) return Aim(obstacle, angle, Fixed((top + bottom).bits / 2))
            }

            is Thing -> {}
        }
    }
    return null
}

private fun Thing.canBeShotBy(shooter: Thing): Boolean = this !== shooter && ThingFlag.SHOOTABLE in flags

/** P_LineAttack: what is hit first loses blood or gives off smoke, and takes the [damage]. */
fun Thing.shoot(angle: Angle, range: Fixed, slope: Fixed, damage: Int) {
    val path = pathAhead(angle, range)

    /** Something happens a bit before the place of the hit, so that it is seen. */
    fun Crossing<Obstacle>.before(gap: Int, action: (x: Fixed, y: Fixed, z: Fixed) -> Unit) {
        val part = distance - gap.toFixed() / range
        action(path.x + path.dx * part, path.y + path.dy * part, gunHeight + slope * (part * range))
    }

    for (crossing in world.level.obstacles(path)) {
        val distance = range * crossing.distance

        when (val obstacle = crossing.obstacle) {
            is Line -> {
                // Even if the shot goes on through it
                turnOn(obstacle, Trigger.SHOOT)
                if (!obstacle.stopsShot(gunHeight, slope, distance)) continue

                return crossing.before(gap = 4) { x, y, z ->
                    if (!obstacle.isSkyAt(z)) world.spawnPuff(x, y, z, isMelee = range == MELEE_RANGE)
                }
            }

            is Thing if obstacle.canBeShotBy(this) && slope in obstacle.slopesFrom(gunHeight, distance) -> {
                crossing.before(gap = 10) { x, y, z ->
                    if (ThingFlag.NO_BLOOD in obstacle.flags) {
                        world.spawnPuff(x, y, z, isMelee = range == MELEE_RANGE)
                    } else {
                        world.spawnBlood(x, y, z, damage)
                    }
                }
                // A shot without damage does not even wake it up
                if (damage != 0) obstacle.hurt(damage, inflictor = this)
                return
            }

            else -> {}
        }
    }
}

/** The part of PTR_ShootTraverse for the lines: if the shot hits what is above or below the hole, or there is none. */
private fun Line.stopsShot(height: Fixed, slope: Fixed, distance: Fixed): Boolean {
    val front = right.sector
    val back = backSector ?: return true
    val floor = maxOf(front.floorHeight, back.floorHeight)
    val ceiling = minOf(front.ceilingHeight, back.ceilingHeight)

    return front.floorHeight != back.floorHeight && (floor - height) / distance > slope ||
        front.ceilingHeight != back.ceilingHeight && (ceiling - height) / distance < slope
}

/** The sky is a ceiling, and also the walls between two sectors with sky. Nothing hits it. */
private fun Line.isSkyAt(z: Fixed): Boolean =
    right.sector.ceilingFlat == SKY_FLAT && (z > right.sector.ceilingHeight || left?.sector?.ceilingFlat == SKY_FLAT)

/** P_SpawnPuff: the smoke of a bullet that hits something hard. A punch does not give off sparks. */
fun World.spawnPuff(x: Fixed, y: Fixed, z: Fixed, isMelee: Boolean) {
    val puff = spawnHit(ThingType.PUFF, x, y, z, speed = 1)
    if (isMelee) puff.enter(State.PUFF3)
}

/** P_SpawnBlood: the more [damage], the more blood. */
fun World.spawnBlood(x: Fixed, y: Fixed, z: Fixed, damage: Int) {
    val blood = spawnHit(ThingType.BLOOD, x, y, z, speed = 2)
    when {
        damage < 9 -> blood.enter(State.BLOOD3)
        damage <= 12 -> blood.enter(State.BLOOD2)
    }
}

private fun World.spawnHit(type: ThingType, x: Fixed, y: Fixed, z: Fixed, speed: Int): Thing {
    val height = z + Fixed((random.next() - random.next()) shl 10)

    return spawn(type, x, y, height).apply {
        momentumZ = speed.toFixed()
        varyTics()
    }
}

/** Aims ahead, and if there is nothing, a bit to the left and to the right. */
internal fun Thing.findAim(): Aim? {
    val aside = Angle(1u shl 26)
    return sequenceOf(angle, angle + aside, angle - aside).firstNotNullOfOrNull { aim(it, AIM_RANGE) }
}

/** P_BulletSlope. */
internal fun Thing.bulletSlope(): Fixed = findAim()?.slope ?: Fixed.ZERO

/** P_GunShot: one bullet. If it is not accurate, it goes a bit to one side. */
fun Thing.shootBullet(isAccurate: Boolean, slope: Fixed = bulletSlope()) {
    val random = world.random
    val damage = 5 * (random.next() % 3 + 1)
    val deviation = if (isAccurate) 0 else (random.next() - random.next()) shl 18

    shoot(angle + Angle(deviation.toUInt()), BULLET_RANGE, slope, damage)
}
