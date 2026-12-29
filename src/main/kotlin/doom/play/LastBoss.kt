// Ported from linuxdoom-1.10/p_enemy.c (A_BrainAwake, A_BrainSpit, A_SpawnFly, A_BrainScream, A_BrainExplode)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/** A_BrainAwake: looks for the places where the cubes will fall, that take turns without end. */
internal fun World.findCubeTargets() {
    val spots = thinkers.filterIsInstance<Thing>().filter { it.type == ThingType.BOSS_TARGET }
    cubeTargets = iterator { while (spots.isNotEmpty()) yieldAll(spots) }
    onSound(Sound.BOSSIT, null)
}

/** A_BrainSpit: throws a cube to the next place. */
internal fun Thing.throwCube() {
    world.isCubeSkipped = !world.isCubeSkipped
    if (world.isCubeSkipped && world.rules.skill <= Skill.EASY) return
    // Without places the original divides by zero
    if (!world.cubeTargets.hasNext()) return

    val spot = world.cubeTargets.next()
    val cube = launchAt(spot, ThingType.SPAWN_SHOT)
    cube.target = spot
    cube.reactionTime = cube.statesIn(spot.y - y)
    world.onSound(Sound.BOSPIT, null)
}

/** How many times a cube changes its state while it advances a [distance] to the north or to the south. */
private fun Thing.statesIn(distance: Fixed): Int {
    // It would never arrive, and the original divides by zero
    if (momentumY == Fixed.ZERO) return 0
    return distance.bits / momentumY.bits / state.tics
}

/** A_SpawnFly: when the cube arrives, it becomes a monster that kills what is in its place. */
internal fun Thing.hatch() {
    reactionTime--
    if (reactionTime != 0) return

    val spot = target ?: return
    world.spawn(ThingType.SPAWN_FIRE, spot.x, spot.y, spot.z).cry(Sound.TELEPT)

    val monster = world.spawn(world.chooseMonster(), spot.x, spot.y, spot.z)
    if (monster.findPlayer(isAllAround = true)) monster.enter(monster.type.seeState)
    monster.appearAt(monster.x, monster.y)
    remove()
}

/** The stronger ones come less often, but the arch-vile is the only one that is really rare. */
private fun World.chooseMonster(): ThingType =
    when (random.next()) {
        in 0..<50 -> ThingType.TROOP
        in 50..<90 -> ThingType.SERGEANT
        in 90..<120 -> ThingType.SHADOWS
        in 120..<130 -> ThingType.PAIN
        in 130..<160 -> ThingType.HEAD
        in 160..<162 -> ThingType.VILE
        in 162..<172 -> ThingType.UNDEAD
        in 172..<192 -> ThingType.BABY
        in 192..<222 -> ThingType.FATSO
        in 222..<246 -> ThingType.KNIGHT
        else -> ThingType.BRUISER
    }

/** A_BrainScream: it dies behind a row of explosions. */
internal fun Thing.blowUpWall() {
    for (offset in -196..<320 step 8) world.spawnBlast(x + offset.toFixed(), y - 320.toFixed())
    world.onSound(Sound.BOSDTH, null)
}

/** A_BrainExplode: each explosion leaves another one near. */
internal fun Thing.blowUpAgain() {
    world.spawnBlast(x + Fixed((world.random.next() - world.random.next()) * 2048), y)
}

/** A rocket that goes up while it explodes. */
private fun World.spawnBlast(x: Fixed, y: Fixed) {
    // The original forgot to turn the 128 into units, and it is almost nothing
    val height = Fixed(128) + (random.next() * 2).toFixed()
    val blast = spawn(ThingType.ROCKET, x, y, height)

    blast.momentumZ = Fixed(random.next() * 512)
    blast.enter(State.BRAINEXPLODE1)
    blast.varyTics(mask = 7)
}
