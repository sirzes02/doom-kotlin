// Ported from linuxdoom-1.10/r_defs.h (drawseg_t) and r_segs.c (the end of R_StoreWallRange)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.math.Fixed
import doom.play.Seg

/**
 * What has to be remembered of a wall to know which part of the sprites it hides.
 *
 * It hides those that go above [topLimit], and those that go below [bottomLimit].
 */
internal class DrawnWall(
    val seg: Seg,
    val columns: IntRange,
    val firstScale: Fixed,
    val scaleStep: Fixed,
    lastScale: Fixed,
    val topLimit: Fixed,
    val bottomLimit: Fixed,
    private val ceilingClip: IntArray,
    private val floorClip: IntArray,
    val masked: MaskedTexture?,
) {
    val nearestScale = if (firstScale > lastScale) firstScale else lastScale
    val farthestScale = if (firstScale > lastScale) lastScale else firstScale

    fun ceilingClipAt(x: Int): Int = ceilingClip[x - columns.first]

    fun floorClipAt(x: Int): Int = floorClip[x - columns.first]
}

/** A texture with holes, such as a grating, between two sectors. It is drawn later, by pieces and only once. */
internal class MaskedTexture(val surface: Walls.Surface, val placed: Walls.PlacedTexture, width: Int) {
    val isDrawn = BooleanArray(width)
}
