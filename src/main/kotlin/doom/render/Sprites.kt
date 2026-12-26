// Ported from linuxdoom-1.10/r_things.c (R_InitSpriteDefs, R_InstallSpriteLump)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Angle
import doom.video.Patch
import doom.wad.Lump
import doom.wad.Wad
import doom.wad.WadException

/** A picture of a sprite from one side. The left and the right can share the lump, one of them [isFlipped]. */
class SpriteView(private val lump: Lump, val isFlipped: Boolean) {
    val patch by lazy { Patch.read(lump) }
}

/** What a thing shows in a moment: one view, the same from everywhere, or eight, turning clockwise from its front. */
class SpriteFrame(private val views: List<SpriteView>) {
    /** The view for somebody who looks in the direction [toThing] at a thing that looks in the direction [facing]. */
    fun seenFrom(toThing: Angle, facing: Angle): SpriteView {
        if (views.size == 1) return views.single()

        // Half a view more, so that each one is centered in its direction
        val turn = toThing - facing + Angle.DEG_180 + HALF_VIEW
        return views[(turn.bits shr 29).toInt()]
    }

    private companion object {
        val HALF_VIEW = Angle(Angle.DEG_45.bits / 2u)
    }
}

/** The sprites of the game, by the name of the sprite and the letter of the frame: "TROOA". */
class Sprites(private val frames: Map<String, SpriteFrame>) {
    operator fun get(name: String): SpriteFrame = frames[name] ?: throw WadException("sprite not found: $name")

    companion object {
        /**
         * The lumps between S_START and S_END have a name such as TROOA1, or TROOA2A8 if they have two views: the
         * frame A from the side 2, and flipped from the side 8. The side 0 is for all the directions.
         */
        fun read(wad: Wad): Sprites {
            val lumps = wad.lumps.dropWhile { it.name != "S_START" }.drop(1).takeWhile { it.name != "S_END" }
            val parts = lumps.flatMap { partsOf(it.name, wad[it.name]) }

            return Sprites(parts.groupBy { it.frame }.mapValues { [name, sides] -> frameOf(name, sides) })
        }

        private fun partsOf(name: String, lump: Lump): List<SpritePart> =
            name.drop(4).chunked(2).mapIndexed { index, part ->
                SpritePart(name.take(4) + part[0], part[1].digitToInt(), SpriteView(lump, isFlipped = index > 0))
            }

        private fun frameOf(name: String, parts: List<SpritePart>): SpriteFrame {
            val sorted = parts.sortedBy { it.side }
            val sides = sorted.map { it.side }

            if (sides != listOf(0) && sides != (1..8).toList()) throw WadException("sprite $name has the sides $sides")
            return SpriteFrame(sorted.map { it.view })
        }
    }
}

private class SpritePart(val frame: String, val side: Int, val view: SpriteView)
