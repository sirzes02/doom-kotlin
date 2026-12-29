// Ported from linuxdoom-1.10/d_player.h (cheat_t) and st_stuff.c (what the cheats do to the player)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** What the health becomes with the god mode. */
private const val GOD_HEALTH = 100

/** cheat_t: the cheats that stay until they are written again. CF_NOMOMENTUM is not here: nothing turns it on. */
enum class Cheat {
    /** It goes through the walls. */
    NO_CLIP,

    /** Almost nothing hurts it. */
    GOD_MODE,
}

/** Puts it if it was not there, and takes it away if it was. Returns if it is there now. */
internal fun <T> MutableSet<T>.toggle(element: T): Boolean = add(element) || !remove(element)

/** iddqd: returns if it is a god now. */
internal fun Player.toggleGodMode(): Boolean {
    val isGod = cheats.toggle(Cheat.GOD_MODE)
    if (isGod) thing.health = GOD_HEALTH
    return isGod
}

/** idfa: those [weapons], and all that fits. */
internal fun Player.fillUp(weapons: Set<Weapon>) {
    armor.fill()
    arsenal.owned += weapons
    for (ammo in Ammo.entries) arsenal[ammo] = arsenal.limitOf(ammo)
}

/** idbehold: gives a power, or takes it away. The computer map stays. */
internal fun Player.togglePower(power: Power) {
    if (power in powers) powers.finish(power) else gain(power)
}
