// Ported from linuxdoom-1.10/st_stuff.c (cheat_..._seq, ST_Responder) and d_englsh.h (STSTR_...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.play.Cheat
import doom.play.DoorKey
import doom.play.Power
import doom.play.Weapon
import doom.play.fillUp
import doom.play.toggle
import doom.play.toggleGodMode
import doom.play.togglePower

/** The letter of each power, in the order of [Power]. */
private const val POWER_LETTERS = "vsiral"

/** How the numbers of idmypos are written: as in 0x1c0000. */
private val HEXADECIMAL = HexFormat {
    number {
        prefix = "0x"
        removeLeadingZeros = true
    }
}

/** The cheats of DOOM. */
internal fun doomCheats(): CheatCodes = cheatCodes {
    "iddqd" { if (player.toggleGodMode()) "Degreelessness Mode On" else "Degreelessness Mode Off" }
    "idfa" {
        player.fillUp(edition.weapons)
        "Ammo (no keys) Added"
    }
    "idkfa" {
        player.fillUp(edition.weapons)
        player.keys += DoorKey.entries
        "Very Happy Ammo Added"
    }

    // The first one is that of DOOM, and the other that of DOOM II, but both work in both
    for (word in listOf("idspispopd", "idclip")) {
        word { if (player.cheats.toggle(Cheat.NO_CLIP)) "No Clipping Mode ON" else "No Clipping Mode OFF" }
    }

    "idbehold" { "inVuln, Str, Inviso, Rad, Allmap, or Lite-amp" }
    for ([index, letter] in POWER_LETTERS.withIndex()) {
        "idbehold$letter" {
            player.togglePower(Power.entries[index])
            "Power-up Toggled"
        }
    }
    "idchoppers" {
        player.arsenal.owned += Weapon.CHAINSAW
        // It lasts only a tic, as in the original
        player.powers.finish(Power.INVULNERABILITY)
        "... doesn't suck - GM"
    }

    "idmus"(parameters = 2) { typed ->
        val track = edition.trackFor(typed)
        if (track == null) {
            "IMPOSSIBLE SELECTION"
        } else {
            chosenTrack = track
            "Music Change"
        }
    }
    "idmypos" {
        val [angle, x, y] = with(player.thing) { listOf(angle.bits.toInt(), x.bits, y.bits) }
            .map { it.toHexString(HEXADECIMAL) }
        "ang=$angle;x,y=($x,$y)"
    }
    // In DOOM II the original never accepts it, by mistake
    "idclev"(parameters = 2) { typed ->
        val name = if (edition == Edition.COMMERCIAL) "MAP$typed" else "E${typed[0]}M${typed[1]}"
        val isThere = MapName.parse(name)?.let { jumpTo(it) } == true
        if (isThere) "Changing Level..." else null
    }
}
