// Ported from linuxdoom-1.10/p_mobj.c (P_NightmareRespawn, the end of P_MobjThinker) and g_game.c (the speeds in
// G_InitNew)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.app.TicClock.Companion.TICS_PER_SECOND
import doom.math.Angle
import doom.math.toFixed

/** What the demons do in half of the time: walking, biting and suffering. */
private val FAST_STATES = State.SARG_RUN1..State.SARG_PAIN2

/** The missiles that fly faster, and how much. */
private val FAST_MISSILES = setOf(ThingType.BRUISER_SHOT, ThingType.HEAD_SHOT, ThingType.TROOP_SHOT)
private const val FAST_MISSILE_SPEED = 20

/** What a monster is dead, at least. */
private const val REST_TICS = 12 * TICS_PER_SECOND

/** The tics that it waits before it attacks, when it comes back. */
private const val WAKING_TICS = 18

/** The tics that a [state] lasts. The original changes its tables when a game begins. */
internal fun Rules.ticsOf(state: State): Int = if (isFast && state in FAST_STATES) state.tics / 2 else state.tics

/** What a thing moves: that of its type, or more. */
internal val Thing.speed: Int
    get() = if (world.rules.isFast && type in FAST_MISSILES) FAST_MISSILE_SPEED else type.speed

/** The end of P_MobjThinker: a dead monster waits, and after a while it tries its luck about once a second. */
internal fun Thing.rest() {
    if (ThingFlag.COUNT_KILL !in flags || !world.rules.hasReturns) return

    // The dead do not walk: the original counts here the tics that they rest
    stepsLeft++
    if (stepsLeft < REST_TICS || world.time % 32 != 0 || world.random.next() > 4) return
    comeBack()
}

/** P_NightmareRespawn: another one like it appears where it was at the beginning, if there is room. */
private fun Thing.comeBack() {
    val [x, y, degrees, _, options] = origin
    if (spotAt(x.toFixed(), y.toFixed()).isBlocked) return

    val place = world.level.bsp.subSectorAt(x.toFixed(), y.toFixed()).sector
    world.spawnFog(this.x, this.y, sector.floorHeight)
    world.spawnFog(x.toFixed(), y.toFixed(), place.floorHeight)

    val monster = world.spawn(type, x.toFixed(), y.toFixed())
    monster.origin = origin
    monster.angle = Angle.ofDegrees(degrees)
    if (options and AMBUSH != 0) monster.flags += ThingFlag.AMBUSH
    monster.reactionTime = WAKING_TICS
    remove()
}
