// Ported from linuxdoom-1.10/p_setup.c (the lump REJECT) and p_sight.c (the first check of P_CheckSight)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.wad.Lump
import java.util.BitSet

/** A bit for each pair of sectors: from where it is known that nothing of the other one can be seen. */
class Reject(private val bits: BitSet, private val sectorCount: Int) {
    /** `reject[from, to]`: whether it is useless to look. */
    operator fun get(from: Sector, to: Sector): Boolean = bits[from.number * sectorCount + to.number]

    companion object {
        /** A lump that is too short has zeros at the end. The original reads whatever is after it. */
        fun read(lump: Lump, sectorCount: Int) = Reject(BitSet.valueOf(lump.data()), sectorCount)
    }
}
