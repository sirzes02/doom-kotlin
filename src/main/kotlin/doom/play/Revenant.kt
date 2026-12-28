// Ported from linuxdoom-1.10/p_enemy.c (A_SkelMissile, A_Tracer, A_SkelWhoosh, A_SkelFist)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** The missiles of the revenant come out of its shoulders, higher than the others. */
private val SHOULDERS = 16.toFixed()

/** TRACEANGLE: what its missiles can turn each time, almost 17 degrees. */
private val MAX_TURN = Angle(0xc00_0000u)

/** From the feet of its enemy to where the missile wants to hit. */
private val CHEST = 40.toFixed()

/** What the missile changes each time the speed with which it goes up or down. */
private val CLIMB = Fixed.ONE shr 3

/** A_SkelMissile: throws a missile that follows its enemy. */
internal fun Thing.throwTracer() {
    val enemy = target ?: return

    faceTarget()
    val missile = temporarily(this::z, z + SHOULDERS) { launchAt(enemy, ThingType.TRACER) }
    missile.putAt(missile.x + missile.momentumX, missile.y + missile.momentumY)
    missile.tracer = enemy
}

/**
 * A_Tracer: leaves smoke behind, and turns towards its enemy.
 *
 * Only in one of every four tics: a missile that comes to its states in the odd ones never turns. The original counts
 * them since the program began, and here since the level did. There, the smoke is also that of a punch if the last
 * attack of anybody was one.
 */
internal fun Thing.followEnemy() {
    if (world.time and 3 != 0) return

    world.spawnPuff(x, y, z, isMelee = false)
    world.spawn(ThingType.SMOKE, x - momentumX, y - momentumY, z).apply {
        momentumZ = Fixed.ONE
        varyTics()
    }

    val enemy = tracer?.takeIf { it.health > 0 } ?: return
    flyTowards(angle + turnTo(enemy))

    val rise = (enemy.z + CHEST - z).perTic(distanceTo(enemy), type.speed.toFixed())
    momentumZ += if (rise < momentumZ) -CLIMB else CLIMB
}

/** What is left to look at the [enemy], by the shortest side, but no more than [MAX_TURN]. */
private fun Thing.turnTo(enemy: Thing): Angle {
    val left = angleTo(enemy) - angle
    return if (left <= Angle.DEG_180) minOf(left, MAX_TURN) else -minOf(-left, MAX_TURN)
}

/** A_SkelWhoosh: raises its fist. */
internal fun Thing.raiseFist() {
    if (target == null) return

    faceTarget()
    cry(Sound.SKESWG)
}
