// Ported from linuxdoom-1.10/p_enemy.c (A_VileChase, PIT_VileCheck, A_VileTarget, A_VileAttack, A_Fire)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** How far from its next step it looks for corpses, as well as in the squares around. */
private val CORPSE_RANGE = 32.toFixed()

/** From the fire to the one that burns. */
private val FIRE_DISTANCE = 24.toFixed()

private const val BURN = 20
private const val FIRE_POWER = 70

/** What its attack throws up: the lighter the victim, the higher. */
private const val LIFT = 1000

/** A_VileChase: if there is a corpse in its way, it raises it. If not, it goes after its enemy like all the others. */
internal fun Thing.chaseOrRaise() {
    val corpse = findCorpse() ?: return chase()

    temporarily(this::target, corpse) { faceTarget() }
    enter(State.VILE_HEAL1)
    corpse.cry(Sound.SLOP)
    corpse.rise()
}

private fun Thing.findCorpse(): Thing? {
    val way = direction ?: return null
    val nextX = x + Fixed(type.speed * way.x.bits)
    val nextY = y + Fixed(type.speed * way.y.bits)

    world.level.blockMap.forEachThingNear(BoundingBox.around(nextX, nextY, CORPSE_RANGE)) { other ->
        val distance = other.type.radius + type.radius
        val isTouched = (other.x - nextX).absoluteValue <= distance && (other.y - nextY).absoluteValue <= distance
        if (isTouched && other.canRise()) return other
    }
    return null
}

/** PIT_VileCheck: if it is a corpse that lies still, and there is place for it to stand up. */
private fun Thing.canRise(): Boolean {
    if (ThingFlag.CORPSE !in flags || tics != FOREVER || type.raiseState == null) return false

    momentumX = Fixed.ZERO
    momentumY = Fixed.ZERO
    return temporarily(this::height, standingHeight) { !spotAt(x, y).isBlocked }
}

/** The one it had before [Thing.hurt] killed it. A corpse that a door crushed has none, and it rises without it. */
private val Thing.standingHeight: Fixed
    get() = Fixed(height.bits shl 2)

/** The end of A_VileChase: it is as new, but it has forgotten its enemy. */
private fun Thing.rise() {
    enter(type.raiseState)
    height = standingHeight
    flags.clear()
    flags += type.flags
    health = type.health
    target = null
}

/** A_VileTarget: lights a fire that follows its enemy. */
internal fun Thing.lightFire() {
    val enemy = target ?: return

    faceTarget()
    // The original also writes x twice. It is only seen if the enemy hides just now
    val fire = world.spawn(ThingType.FIRE, enemy.x, enemy.x, enemy.z)
    tracer = fire
    fire.target = this
    fire.tracer = enemy
    fire.burnBeforeEnemy()
}

/** A_Fire: the fire stays before the eyes of the enemy, while the arch-vile sees it. */
internal fun Thing.burnBeforeEnemy() {
    val enemy = tracer ?: return
    if (target?.sees(enemy) != true) return

    moveTo(enemy.x + FIRE_DISTANCE * enemy.angle.cos, enemy.y + FIRE_DISTANCE * enemy.angle.sin, floorZ, ceilingZ)
    z = enemy.z
}

/** A_StartFire and A_FireCrackle. */
internal fun Thing.crackle(sound: Sound) {
    cry(sound)
    burnBeforeEnemy()
}

/** A_VileAttack: if it still sees its enemy, it burns it, throws it up and blows up the fire. */
internal fun Thing.blowUpFire() {
    val enemy = target ?: return

    faceTarget()
    if (!sees(enemy)) return

    cry(Sound.BAREXP)
    enemy.hurt(BURN, inflictor = this)
    enemy.momentumZ = Fixed(LIFT.toFixed().bits / enemy.type.mass)

    val fire = tracer ?: return
    // Between both of them
    fire.putAt(enemy.x - FIRE_DISTANCE * angle.cos, enemy.y - FIRE_DISTANCE * angle.sin)
    fire.explode(FIRE_POWER, source = this)
}
