// Ported from linuxdoom-1.10/r_data.c (R_InitFlats, R_FlatNumForName)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.wad.Wad

/** The pictures of the floors and ceilings, by their name: 64 rows of 64 pixels. Each one is read once. */
class Flats(private val wad: Wad) {
    private val byName = mutableMapOf<String, ByteArray>()

    operator fun get(name: String): ByteArray =
        byName.getOrPut(name) { ByteArray(64 * 64).also { wad[name].data().get(it) } }
}
