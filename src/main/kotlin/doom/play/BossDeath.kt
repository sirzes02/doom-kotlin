// Ported from linuxdoom-1.10/p_enemy.c (A_BossDeath, A_KeenDie)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed

/** The tags of the sectors that move when the bosses of a level die. */
private const val BOSS_TAG = 666
private const val SECOND_BOSS_TAG = 667

/** What happens when the last boss of a type dies, in the levels where it matters. */
private val VICTORIES: Map<Pair<String, ThingType>, World.() -> Unit> = buildMap {
    put("E1M8" to ThingType.BRUISER) { lowerBossFloors() }
    put("E2M8" to ThingType.CYBORG) { complete() }
    put("E3M8" to ThingType.SPIDER) { complete() }
    put("E4M6" to ThingType.CYBORG) { moveDoors(BOSS_TAG, DoorType(cycle = DoorCycle.OPEN, isFast = true)) }
    put("E4M8" to ThingType.SPIDER) { lowerBossFloors() }
    put("MAP07" to ThingType.FATSO) { lowerBossFloors() }
    put("MAP07" to ThingType.BABY) {
        startTagged(SECOND_BOSS_TAG) { sector ->
            val goal = sector.floorHeight + shortestTextureAround(sector)
            addMover(Floor(world = this, sector, goal, step = Fixed.ONE))
        }
    }
}

private fun World.lowerBossFloors() {
    startTagged(BOSS_TAG) { addMover(Floor(world = this, it, it.lowestFloorAround(), step = -Fixed.ONE)) }
}

/** A_BossDeath: if it was the last one of its type and the player lives, something happens in the level. */
internal fun Thing.dieAsBoss() {
    val celebrate = VICTORIES[world.level.name to type] ?: return
    val player = world.player ?: return
    if (player.thing.health <= 0 || hasLivingKin()) return

    world.celebrate()
}

/** A_KeenDie: the last one opens a door, in any level. */
internal fun Thing.dieAsKeen() {
    flags -= ThingFlag.SOLID
    if (!hasLivingKin()) world.moveDoors(BOSS_TAG, DoorType(cycle = DoorCycle.OPEN))
}

/** If there is another one of its type alive. */
private fun Thing.hasLivingKin(): Boolean =
    world.thinkers.any { it is Thing && it !== this && it.type == type && it.health > 0 }
