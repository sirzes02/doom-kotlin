// Ported from linuxdoom-1.10/p_inter.c (P_DamageMobj, P_KillMobj) and p_map.c (P_RadiusAttack)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.toFixed

/** BASETHRESHOLD: for how long a monster goes only after the one that hit it. */
private const val GRUDGE = 100

/** From this height, something that dies can fall towards the one that hit it. */
private val HIGH_PLACE = 64.toFixed()

/** From this damage on, not even the invulnerability helps: that of a teleport over somebody. */
private const val IRRESISTIBLE = 1000

/** The special number of the floor where the first episode ends. */
private const val LAST_FLOOR = 11

/** The two big bosses do not feel the explosions. */
private val BLAST_PROOF = setOf(ThingType.CYBORG, ThingType.SPIDER)

/**
 * P_DamageMobj: loses health, and with it the balance, the patience or the life.
 *
 * The [inflictor] is what hits it and pushes it away: a missile, a barrel, or null for the slime. The [source] is who
 * is to blame, and a monster will go after it.
 */
fun Thing.hurt(damage: Int, inflictor: Thing?, source: Thing? = inflictor) {
    if (ThingFlag.SHOOTABLE !in flags || health <= 0) return

    if (ThingFlag.SKULL_FLY in flags) {
        momentumX = Fixed.ZERO
        momentumY = Fixed.ZERO
        momentumZ = Fixed.ZERO
    }
    val blow = if (player != null && world.rules.skill == Skill.BABY) damage shr 1 else damage

    // The chainsaw does not push its victim out of its reach
    val isSawed = source?.player?.arsenal?.current == Weapon.CHAINSAW
    if (inflictor != null && ThingFlag.NO_CLIP !in flags && !isSawed) recoilFrom(inflictor, blow)

    // At the end of the first episode the player only gets to the brink of death: the level ends there
    val isSpared = player != null && sector.special == LAST_FLOOR && blow >= health
    val harm = if (isSpared) health - 1 else blow

    if (player?.powers?.contains(Power.INVULNERABILITY) == true && harm < IRRESISTIBLE) return
    health -= player?.suffer(harm, source) ?: harm
    if (health <= 0) return die()

    if (world.random.next() < type.painChance && ThingFlag.SKULL_FLY !in flags) {
        flags += ThingFlag.JUST_HIT
        enter(type.painState)
    }
    reactionTime = 0

    if (source != null && canBeAngryWith(source)) {
        target = source
        threshold = GRUDGE
        if (state == type.spawnState && type.seeState != null) enter(type.seeState)
    }
}

/** The part of P_DamageMobj that pushes: the heavier the thing, the less it moves. */
private fun Thing.recoilFrom(inflictor: Thing, damage: Int) {
    val away = Angle.towards(x - inflictor.x, y - inflictor.y)
    val force = damage * (Fixed.ONE.bits shr 3) * 100 / type.mass

    val fallsForwards =
        damage < 40 && z - inflictor.z > HIGH_PLACE && damage > health && world.random.next() and 1 != 0
    if (fallsForwards) push(away + Angle.DEG_180, Fixed(force * 4)) else push(away, Fixed(force))
}

/** Nobody gets angry with the arch-vile, and only the arch-vile changes its mind before the grudge is over. */
private fun Thing.canBeAngryWith(source: Thing): Boolean =
    source !== this && source.type != ThingType.VILE && (threshold == 0 || type == ThingType.VILE)

/** P_KillMobj. */
private fun Thing.die() {
    flags -= setOf(ThingFlag.SHOOTABLE, ThingFlag.FLOAT, ThingFlag.SKULL_FLY)
    flags += setOf(ThingFlag.CORPSE, ThingFlag.DROP_OFF)
    if (type != ThingType.SKULL) flags -= ThingFlag.NO_GRAVITY
    // The monsters do it later, when they fall
    if (type == ThingType.PLAYER) flags -= ThingFlag.SOLID
    height = height shr 2

    // Alone, all the dead count for the player
    if (ThingFlag.COUNT_KILL in flags) world.player?.kills += 1
    player?.die()

    val isBlownUp = health < -type.health && type.extremeDeathState != null
    enter(if (isBlownUp) type.extremeDeathState else type.deathState)
    varyTics()

    type.loot?.let { world.spawn(it, x, y).flags += ThingFlag.DROPPED }
}

/** What a monster leaves when it dies. */
private val ThingType.loot: ThingType?
    get() =
        when (this) {
            ThingType.POSSESSED, ThingType.WOLF_SS -> ThingType.CLIP
            ThingType.SHOTGUN_GUY -> ThingType.SHOTGUN
            ThingType.CHAINGUN_GUY -> ThingType.CHAINGUN
            else -> null
        }

/**
 * P_RadiusAttack: hurts all that is around and has no wall before it. Each unit of distance takes a point away.
 *
 * The original wants to look 32 units further, for the things that are wide, but the sum overflows and it does not. So
 * some of them are not hurt at the edge of the explosion, and here neither.
 */
internal fun Thing.explode(power: Int, source: Thing?) {
    for (other in world.level.blockMap.thingsAround(BoundingBox.around(x, y, power.toFixed()))) {
        if (ThingFlag.SHOOTABLE !in other.flags || other.type in BLAST_PROOF) continue

        val farthest = maxOf((other.x - x).absoluteValue, (other.y - y).absoluteValue)
        val distance = (farthest - other.radius).toInt().coerceAtLeast(0)
        if (distance < power && other.sees(this)) other.hurt(power - distance, inflictor = this, source)
    }
}
