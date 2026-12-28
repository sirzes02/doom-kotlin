// Ported from linuxdoom-1.10/p_spec.c (P_UpdateSpecials and P_SpawnSpecials, the part of the lines)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed

/** The special of the lines whose wall moves. */
private const val SCROLLING = 48

/** A wall whose texture goes to the left, one unit in each tic. */
private class ScrollingWall(private val side: Side) : Thinker() {
    override fun think() {
        side.textureOffset += Fixed.ONE
    }
}

fun World.startScrolling() {
    for (line in level.lines) if (line.special == SCROLLING) thinkers += ScrollingWall(line.right)
}
