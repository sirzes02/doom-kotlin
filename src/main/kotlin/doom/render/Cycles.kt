// Ported from linuxdoom-1.10/p_spec.c (animdefs, P_InitPicAnims, P_UpdateSpecials)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.wad.WadException

/** The tics that each picture is seen. */
private const val PICTURE_TICS = 8

/** The first and the last picture of each cycle. The others are those between them in the WAD. */
internal val FLAT_CYCLES =
    listOf(
        "NUKAGE1" to "NUKAGE3",
        "FWATER1" to "FWATER4",
        "SWATER1" to "SWATER4",
        "LAVA1" to "LAVA4",
        "BLOOD1" to "BLOOD3",
        // DOOM II
        "RROCK05" to "RROCK08",
        "SLIME01" to "SLIME04",
        "SLIME05" to "SLIME08",
        "SLIME09" to "SLIME12",
    )

internal val TEXTURE_CYCLES =
    listOf(
        "BLODGR1" to "BLODGR4",
        "SLADRIP1" to "SLADRIP3",
        "BLODRIP1" to "BLODRIP4",
        "FIREWALA" to "FIREWALL",
        "GSTFONT1" to "GSTFONT3",
        "FIRELAV3" to "FIRELAVA",
        "FIREMAG1" to "FIREMAG3",
        "FIREBLU1" to "FIREBLU2",
        "ROCKRED1" to "ROCKRED3",
        "BFALL1" to "BFALL4",
        "SFALL1" to "SFALL4",
        "WFALL1" to "WFALL4",
        "DBRAIN1" to "DBRAIN4",
    )

/** anim_t: the pictures that take turns, such as those of the slime. [names] are all of them, in order. */
class Cycles(names: List<String>, cycles: List<Pair<String, String>>) {
    /** For each picture, those that are seen in its place, one after another. */
    private val turns: Map<String, List<String>> = buildMap {
        for ([first, last] in cycles) {
            val start = names.indexOf(first)
            // It belongs to another version of the game
            if (start < 0) continue

            val end = names.indexOf(last)
            if (end <= start) throw WadException("bad cycle from $first to $last")

            val pictures = names.subList(start, end + 1)
            // The original begins with the number of the picture in the whole list, and not in the cycle
            for (number in start..end) {
                put(names[number], List(pictures.size) { pictures[(it + number) % pictures.size] })
            }
        }
    }

    /** The picture that is seen at some [time] where the map says [name]. */
    fun nameAt(name: String, time: Int): String {
        val pictures = turns[name.uppercase()] ?: return name
        return pictures[time / PICTURE_TICS % pictures.size]
    }
}
