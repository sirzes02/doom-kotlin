// Ported from linuxdoom-1.10/r_sky.h, r_sky.c and g_game.c (the texture of the sky)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

/** The flat that marks a ceiling without roof: the sky is drawn instead. */
const val SKY_FLAT = "F_SKY1"

/** The sky of a map: each episode of DOOM has its own, as each third of DOOM II, whose maps are MAP01, MAP02... */
fun skyTextureOf(map: String): String {
    val number = map.removePrefix("MAP").toIntOrNull()

    return when {
        number == null -> "SKY${map[1]}"
        number < 12 -> "SKY1"
        number < 21 -> "SKY2"
        else -> "SKY3"
    }
}
