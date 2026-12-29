// Ported from linuxdoom-1.10/f_finale.c (castorder, F_StartCast, F_CastTicker, F_CastResponder)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.play.FOREVER
import doom.play.State
import doom.play.ThingType
import doom.sound.Sound

/** castorder: in order of appearance. */
private val ORDER =
    listOf(
        "ZOMBIEMAN" to ThingType.POSSESSED,
        "SHOTGUN GUY" to ThingType.SHOTGUN_GUY,
        "HEAVY WEAPON DUDE" to ThingType.CHAINGUN_GUY,
        "IMP" to ThingType.TROOP,
        "DEMON" to ThingType.SERGEANT,
        "LOST SOUL" to ThingType.SKULL,
        "CACODEMON" to ThingType.HEAD,
        "HELL KNIGHT" to ThingType.KNIGHT,
        "BARON OF HELL" to ThingType.BRUISER,
        "ARACHNOTRON" to ThingType.BABY,
        "PAIN ELEMENTAL" to ThingType.PAIN,
        "REVENANT" to ThingType.UNDEAD,
        "MANCUBUS" to ThingType.FATSO,
        "ARCH-VILE" to ThingType.VILE,
        "THE SPIDER MASTERMIND" to ThingType.SPIDER,
        "THE CYBERDEMON" to ThingType.CYBORG,
        "OUR HERO" to ThingType.PLAYER,
    )

/** Here the states do nothing, so what is heard when they shoot has to be said again. */
private val SOUNDS: Map<State, Sound> = buildMap {
    fun put(sound: Sound, vararg states: State) = states.forEach { put(it, sound) }

    put(Sound.DSHTGN, State.PLAY_ATK1)
    put(Sound.PISTOL, State.POSS_ATK2)
    put(Sound.SHOTGN, State.SPOS_ATK2, State.CPOS_ATK2, State.CPOS_ATK3, State.CPOS_ATK4)
    put(Sound.SHOTGN, State.SPID_ATK2, State.SPID_ATK3)
    put(Sound.VILATK, State.VILE_ATK2)
    put(Sound.SKESWG, State.SKEL_FIST2)
    put(Sound.SKEPCH, State.SKEL_FIST4)
    put(Sound.SKEATK, State.SKEL_MISS2)
    put(Sound.FIRSHT, State.FATT_ATK2, State.FATT_ATK5, State.FATT_ATK8)
    put(Sound.FIRSHT, State.BOSS_ATK2, State.BOS2_ATK2, State.HEAD_ATK2)
    put(Sound.CLAW, State.TROO_ATK3)
    put(Sound.SGTATK, State.SARG_ATK2)
    put(Sound.SKLATK, State.SKULL_ATK2, State.PAIN_ATK3)
    put(Sound.PLASMA, State.BSPI_ATK2)
    put(Sound.RLAUNC, State.CYBER_ATK2, State.CYBER_ATK4, State.CYBER_ATK6)
}

/** The states that each one walks before it attacks, and that it goes through at most until it stops attacking. */
private const val WALKED_STATES = 12
private const val ATTACKED_STATES = 24

/** The tics of a state that has no end. */
private const val LAST_STATE_TICS = 15

/** All those of DOOM II, one after another: each one walks and attacks until somebody kills it. */
class Cast(private val onSound: (Sound) -> Unit = {}) {
    /** castnum. */
    private var number = 0

    private val type: ThingType
        get() = ORDER[number].second

    val name: String
        get() = ORDER[number].first

    /** caststate. */
    var state: State = walking
        private set

    private val walking: State
        get() = checkNotNull(type.seeState) { "$type does not walk" }

    private var tics = state.tics
    private var isDying = false
    private var isAttacking = false

    /** castframes: how many states it has gone through. */
    private var frames = 0

    /** castonmelee: the two ways to attack take turns. */
    private var isNextNear = false

    /** F_CastTicker. */
    fun tick() {
        tics--
        if (tics > 0) return

        val next = state.next
        when {
            state.tics == FOREVER || next == null -> bringNext()
            // The last picture of the player does not come back alone
            state == State.PLAY_ATK1 -> walkAgain()
            else -> {
                state = next
                frames++
                SOUNDS[next]?.let(onSound)
            }
        }

        if (frames == WALKED_STATES) attack()
        if (isAttacking && (frames == ATTACKED_STATES || state == walking)) walkAgain()
        tics = if (state.tics == FOREVER) LAST_STATE_TICS else state.tics
    }

    private fun bringNext() {
        number = (number + 1) % ORDER.size
        isDying = false
        type.seeSound?.let(onSound)
        state = walking
        frames = 0
    }

    private fun attack() {
        isAttacking = true
        val [first, second] =
            if (isNextNear) type.meleeState to type.missileState else type.missileState to type.meleeState
        isNextNear = !isNextNear
        // Some know only one way
        state = checkNotNull(first ?: second) { "$type does not attack" }
    }

    private fun walkAgain() {
        isAttacking = false
        frames = 0
        state = walking
    }

    /** F_CastResponder. */
    fun kill() {
        if (isDying) return

        isDying = true
        state = checkNotNull(type.deathState) { "$type does not die" }
        tics = state.tics
        frames = 0
        isAttacking = false
        type.deathSound?.let(onSound)
    }
}
