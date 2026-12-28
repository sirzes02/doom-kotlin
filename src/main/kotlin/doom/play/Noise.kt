// Ported from linuxdoom-1.10/p_enemy.c (P_NoiseAlert, P_RecursiveSound, A_Scream, A_Pain, A_XScream)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.sound.Sound

/** The sounds that are one of several, by chance. */
private val VOICES =
    listOf(
        Sound.POSIT1..Sound.POSIT3,
        Sound.BGSIT1..Sound.BGSIT2,
        Sound.PODTH1..Sound.PODTH3,
        Sound.BGDTH1..Sound.BGDTH2,
    )

/** The two big bosses are heard in the whole level. */
private val LOUDEST = setOf(ThingType.SPIDER, ThingType.CYBORG)

/** P_NoiseAlert: a shot is heard in all the sectors that it gets to, and their monsters go after this thing. */
internal fun Thing.alertMonsters() {
    /** The lines that stop the sound between the shot and each sector: 0 or 1. */
    val walls = mutableMapOf<Sector, Int>()

    /** P_RecursiveSound. */
    fun flood(sector: Sector, crossed: Int) {
        // It was already here, and at least as loud
        if (walls.getOrDefault(sector, 2) <= crossed) return
        walls[sector] = crossed
        sector.noisyThing = this

        for (line in sector.lines) {
            val other = line.sectorAcross(sector) ?: continue
            val top = minOf(sector.ceilingHeight, other.ceilingHeight)
            val bottom = maxOf(sector.floorHeight, other.floorHeight)
            // A closed door
            if (top <= bottom) continue

            when {
                !line.has(LineFlag.SOUND_BLOCK) -> flood(other, crossed)
                crossed == 0 -> flood(other, crossed = 1)
            }
        }
    }
    flood(sector, crossed = 0)
}

/** The sound comes from this thing. Nobody hears it until there is somebody in [World.onSound]. */
internal fun Thing.cry(sound: Sound) = world.onSound(sound, this)

/** When it sees somebody, or when it dies (A_Scream): the soldiers and the imps do not have only one voice. */
internal fun Thing.shout(sound: Sound?) {
    if (sound == null) return

    val voices = VOICES.find { sound in it } ?: sound..sound
    val count = voices.endInclusive.ordinal - voices.start.ordinal + 1
    val voice = if (count == 1) sound else Sound.entries[voices.start.ordinal + world.random.next() % count]
    world.onSound(voice, if (type in LOUDEST) null else this)
}
