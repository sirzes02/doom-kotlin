// Ported from linuxdoom-1.10/p_lights.c and p_spec.c (P_SpawnSpecials, P_FindMinSurroundingLight)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Random

/** The tics that a strobe light is off, and on. */
private const val FAST_DARK = 15
private const val SLOW_DARK = 35
private const val STROBE_BRIGHT = 5

/** What a glowing light changes in each tic. */
private const val GLOW_STEP = 8

/** The type of a sector with a strobe light that also hurts. */
private const val STROBE_AND_HURT = 4

/** A light that changes all at once, and then waits. The first time it waits [count] tics. */
abstract class BlinkingLight(protected val sector: Sector, private var count: Int) : Thinker() {
    final override fun think() {
        count--
        if (count == 0) count = change()
    }

    /** Changes the light of the sector, and gives the tics until the next time. */
    protected abstract fun change(): Int
}

/** T_FireFlicker: the light of a fire. */
class FireLight(sector: Sector, private val random: Random) : BlinkingLight(sector, count = 4) {
    private val brightest = sector.light
    private val darkest = sector.darkestAround() + 16

    override fun change(): Int {
        val amount = (random.next() and 3) * 16
        // It looks at the light of now, and not at the brightest one: so did the original
        sector.light = if (sector.light - amount < darkest) darkest else brightest - amount
        return 4
    }
}

/** T_LightFlash: a broken light, that goes off for a moment now and then. */
class BrokenLight(sector: Sector, private val random: Random) : BlinkingLight(sector, count = random.waitUpTo(64)) {
    private val brightest = sector.light
    private val darkest = sector.darkestAround()

    override fun change(): Int =
        if (sector.light == brightest) {
            sector.light = darkest
            random.waitUpTo(7)
        } else {
            sector.light = brightest
            random.waitUpTo(64)
        }
}

/** T_StrobeFlash: a light that goes on for a moment every [darkTics]. */
class StrobeLight(sector: Sector, private val darkTics: Int, count: Int) : BlinkingLight(sector, count) {
    private val brightest = sector.light
    private val darkest = sector.darkestAround().takeIf { it != brightest } ?: 0

    override fun change(): Int =
        if (sector.light == darkest) {
            sector.light = brightest
            STROBE_BRIGHT
        } else {
            sector.light = darkest
            darkTics
        }
}

/** T_Glow: a light that goes down and up, little by little. */
class GlowingLight(private val sector: Sector) : Thinker() {
    private val range = sector.darkestAround()..sector.light
    private var step = -GLOW_STEP

    override fun think() {
        val light = sector.light + step
        val isAtTheEnd = if (step < 0) light <= range.first else light >= range.last

        if (isAtTheEnd) step = -step else sector.light = light
    }
}

/** From 1 to [mask] + 1 tics. As in the original, 64 is not a mask of ones: it gives 1 or 65, and nothing between. */
private fun Random.waitUpTo(mask: Int): Int = (next() and mask) + 1

/** P_FindMinSurroundingLight: the darkest of the sector and those next to it. */
private fun Sector.darkestAround(): Int = (lines.mapNotNull { it.sectorAcross(this)?.light } + light).min()

/** P_SpawnSpecials, the part of the lights: turns on those that the types of the sectors ask for. */
fun World.startLights() {
    for (sector in level.sectors) {
        thinkers +=
            when (sector.special) {
                1 -> BrokenLight(sector, random)
                2, STROBE_AND_HURT -> StrobeLight(sector, FAST_DARK, count = random.waitUpTo(7))
                3 -> StrobeLight(sector, SLOW_DARK, count = random.waitUpTo(7))
                8 -> GlowingLight(sector)
                12 -> StrobeLight(sector, SLOW_DARK, count = 1)
                13 -> StrobeLight(sector, FAST_DARK, count = 1)
                17 -> FireLight(sector, random)
                else -> continue
            }
        if (sector.special != STROBE_AND_HURT) sector.special = 0
    }
}
