// Ported from linuxdoom-1.10/p_mobj.c (P_SpawnPlayerMissile, P_SpawnMissile, P_CheckMissileSpawn,
// P_ExplodeMissile), p_map.c (PIT_CheckThing) and p_pspr.c (A_BFGSpray)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** From the feet of the shooter to its missile. */
private val LAUNCH_HEIGHT = 32.toFixed()

/** The two barons are of the same kind: their missiles do not hurt each other. */
private val BARONS = setOf(ThingType.BRUISER, ThingType.KNIGHT)

/** The BFG looks for victims in 40 directions, that cover 90 degrees. */
private const val SPRAY_RAYS = 40
private val SPRAY_STEP = Angle(Angle.DEG_90.bits / 40u)

/** The dice of 8 sides that are the damage of each one. */
private const val SPRAY_DICE = 15

/** P_SpawnPlayerMissile: shoots a missile of a [type] straight ahead, or to what is almost there. */
internal fun Thing.launch(type: ThingType) {
    val aim = findAim()
    val slope = aim?.slope ?: Fixed.ZERO

    val missile = world.spawn(type, x, y, z + LAUNCH_HEIGHT)
    missile.takeOff(this, aim?.angle ?: angle, missile.speed.toFixed() * slope)
}

/** P_SpawnMissile: a monster shoots a missile of a [type] to its [enemy], without looking at what is between them. */
internal fun Thing.launchAt(enemy: Thing, type: ThingType): Thing {
    val missile = world.spawn(type, x, y, z + LAUNCH_HEIGHT)
    // It is hard to aim at a shadow
    val error = if (ThingFlag.SHADOW in enemy.flags) deviation(20) else Angle.ZERO
    val rise = (enemy.z - z).perTic(distanceTo(enemy), missile.speed.toFixed())

    missile.takeOff(this, angleTo(enemy) + error, rise)
    return missile
}

/** P_CheckMissileSpawn: something can be so near that the missile explodes before it flies. */
private fun Thing.takeOff(shooter: Thing, direction: Angle, rise: Fixed) {
    type.seeSound?.let { cry(it) }
    target = shooter
    flyTowards(direction)
    momentumZ = rise
    varyTics()
    advanceHalf()

    val spot = spotAt(x, y)
    if (!tryMove(spot)) burst()
}

/** Goes on in another [direction], with its [speed]. */
internal fun Thing.flyTowards(direction: Angle) {
    angle = direction
    momentumX = speed.toFixed() * direction.cos
    momentumY = speed.toFixed() * direction.sin
}

/** The part of PIT_CheckThing for the missiles: if it finds the [other] in its way. */
internal fun Thing.isStoppedBy(other: Thing): Boolean =
    when {
        // Here the height counts, and not as when one walks
        z > other.z + other.height || z + height < other.z -> false
        other === target -> false
        else -> ThingFlag.SOLID in other.flags || ThingFlag.SHOOTABLE in other.flags
    }

/** The end of the part of PIT_CheckThing for the missiles: hurts the [victim] that is in its way. */
internal fun Thing.strike(victim: Thing) {
    if (ThingFlag.SHOOTABLE !in victim.flags || respects(victim)) return

    val damage = (world.random.next() % 8 + 1) * type.damage
    victim.hurt(damage, inflictor = this, source = target)
}

/** The missile of a monster does nothing to those of its kind. Those of the players do. */
private fun Thing.respects(victim: Thing): Boolean {
    val shooter = target?.type ?: return false
    return shooter == victim.type && shooter != ThingType.PLAYER || shooter in BARONS && victim.type in BARONS
}

/** P_ExplodeMissile. */
internal fun Thing.burst() {
    stop()
    momentumZ = Fixed.ZERO
    enter(type.deathState)
    varyTics()
    flags -= ThingFlag.MISSILE
    type.deathSound?.let { cry(it) }
}

/** A_BFGSpray: when its ball explodes, it also hurts all that the shooter has before it, wherever the ball is. */
internal fun Thing.spray() {
    val shooter = target ?: return
    val random = world.random

    for (ray in 0..<SPRAY_RAYS) {
        val direction = angle - Angle.DEG_45 + Angle(SPRAY_STEP.bits * ray.toUInt())
        val victim = shooter.aim(direction, AIM_RANGE)?.target ?: continue

        world.spawn(ThingType.EXTRA_BFG, victim.x, victim.y, victim.z + (victim.height shr 2))
        val damage = (1..SPRAY_DICE).sumOf { random.next() % 8 + 1 }
        victim.hurt(damage, inflictor = shooter)
    }
}
