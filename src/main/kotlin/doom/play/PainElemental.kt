// Ported from linuxdoom-1.10/p_enemy.c (A_PainAttack, A_PainDie, A_PainShootSkull)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed

/** With more skulls than these in the level, it does not spit any more. */
private const val MAX_SKULLS = 20

/** Enough to kill a skull that has no place to come out. */
private const val DEADLY = 10000

/** A_PainAttack: spits a skull to its enemy. */
internal fun Thing.spitSkull() {
    if (target == null) return

    faceTarget()
    shootSkull(angle)
}

/** A_PainDie: three skulls come out of it, to all sides but ahead. */
internal fun Thing.burstIntoSkulls() {
    flags -= ThingFlag.SOLID
    for (turn in listOf(Angle.DEG_90, Angle.DEG_180, Angle.DEG_270)) shootSkull(angle + turn)
}

/** A_PainShootSkull: the skull begins beside it, but it goes after the same enemy whatever the [direction]. */
private fun Thing.shootSkull(direction: Angle) {
    if (world.thinkers.count { it is Thing && it.type == ThingType.SKULL } > MAX_SKULLS) return

    val radii = type.radius + ThingType.SKULL.radius
    val distance = 4.toFixed() + Fixed(3 * radii.bits / 2)
    val skull =
        world.spawn(
            ThingType.SKULL,
            x + distance * direction.cos,
            y + distance * direction.sin,
            z + 8.toFixed(),
        )
    // In a wall, or in somebody
    if (!skull.tryMove(skull.x, skull.y)) return skull.hurt(DEADLY, inflictor = this)

    skull.target = target
    skull.throwItself()
}
