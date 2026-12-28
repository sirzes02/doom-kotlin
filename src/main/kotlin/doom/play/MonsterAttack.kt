// Ported from linuxdoom-1.10/p_enemy.c (A_FaceTarget, A_PosAttack, A_TroopAttack, A_SkullAttack...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** SKULLSPEED. */
private val SKULL_SPEED = 20.toFixed()

private fun Thing.roll(sides: Int): Int = world.random.next() % sides + 1

/** An angle near 0, to one side or the other: the bigger the [shift], the farther it can be. */
internal fun Thing.deviation(shift: Int): Angle =
    Angle(((world.random.next() - world.random.next()) shl shift).toUInt())

/** A_FaceTarget: looks at its enemy, more or less if it is a shadow. */
internal fun Thing.faceTarget() {
    val enemy = target ?: return

    flags -= ThingFlag.AMBUSH
    angle = angleTo(enemy)
    if (ThingFlag.SHADOW in enemy.flags) angle += deviation(21)
}

/** A_PosAttack, A_SPosAttack and A_CPosAttack: the bullets of the soldiers never go straight. */
internal fun Thing.fireBullets(count: Int, sound: Sound) {
    if (target == null) return

    cry(sound)
    faceTarget()
    val slope = aim(angle, BULLET_RANGE)?.slope ?: Fixed.ZERO
    repeat(count) {
        val direction = angle + deviation(20)
        shoot(direction, BULLET_RANGE, slope, damage = roll(5) * 3)
    }
}

/** A_CPosRefire and A_SpidRefire: goes on shooting until its enemy dies or hides, or by [chance], out of 256. */
internal fun Thing.refire(chance: Int) {
    faceTarget()
    if (world.random.next() < chance) return

    val enemy = target
    if (enemy == null || enemy.health <= 0 || !sees(enemy)) enter(type.seeState)
}

/** What A_TroopAttack, A_SargAttack, A_HeadAttack and A_BruisAttack have in common: if it is near, it hurts it. */
internal fun Thing.claw(sides: Int, points: Int, sound: Sound? = null): Boolean {
    val enemy = target?.takeIf { canReach(it) } ?: return false

    sound?.let { cry(it) }
    enemy.hurt(roll(sides) * points, inflictor = this)
    return true
}

/** The other half of those attacks: from far away, it throws something. */
internal fun Thing.throwAtTarget(type: ThingType) {
    target?.let { launchAt(it, type) }
}

/** A_SkullAttack: it throws itself. */
internal fun Thing.throwItself() {
    val enemy = target ?: return

    flags += ThingFlag.SKULL_FLY
    type.attackSound?.let { cry(it) }
    faceTarget()
    momentumX = SKULL_SPEED * angle.cos
    momentumY = SKULL_SPEED * angle.sin
    momentumZ = (enemy.z + (enemy.height shr 1) - z).perTic(distanceTo(enemy), SKULL_SPEED)
}

/** What to go up in each tic to go up all this in a [distance]. */
internal fun Fixed.perTic(distance: Fixed, speed: Fixed): Fixed = Fixed(bits / maxOf(distance.bits / speed.bits, 1))

/**
 * The part of PIT_CheckThing for a flying skull: hurts what it hits, and stops.
 *
 * If the hit wakes up a monster and it takes a step, the original believes that the monster is the one that flew: it
 * goes to sleep again, and the skull stops in the next tic.
 */
internal fun Thing.slam(victim: Thing) {
    victim.hurt(roll(8) * type.damage, inflictor = this)
    world.mover?.endFlight()
    stop()
}

/** The skull does not fly any more, and looks for somebody again. */
internal fun Thing.endFlight() {
    flags -= ThingFlag.SKULL_FLY
    stop()
    momentumZ = Fixed.ZERO
    enter(type.spawnState)
}
