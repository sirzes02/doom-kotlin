// Ported from linuxdoom-1.10/doomdef.h (GameMode_t) and d_main.c (IdentifyVersion)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.play.Weapon
import doom.wad.Wad

/** GameMode_t: which of the games that were sold it is. */
enum class Edition {
    /** One episode. */
    SHAREWARE,

    /** Three episodes. */
    REGISTERED,

    /** The Ultimate DOOM, with four. */
    RETAIL,

    /** DOOM II, without episodes. */
    COMMERCIAL;

    /** The weapons that it has pictures for. In the original a cheat gives them all, but some cannot be used. */
    val weapons: Set<Weapon>
        get() =
            when (this) {
                SHAREWARE -> Weapon.entries - setOf(Weapon.PLASMA_RIFLE, Weapon.BFG, Weapon.SUPER_SHOTGUN)
                REGISTERED, RETAIL -> Weapon.entries - Weapon.SUPER_SHOTGUN
                COMMERCIAL -> Weapon.entries
            }.toSet()

    companion object {
        /** The original looks at the name of the file. Here, at the maps that it has. */
        fun of(wad: Wad): Edition =
            when {
                "MAP01" in wad -> COMMERCIAL
                "E4M1" in wad -> RETAIL
                "E3M1" in wad -> REGISTERED
                else -> SHAREWARE
            }
    }
}
