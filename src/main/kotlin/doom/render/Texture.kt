// Ported from linuxdoom-1.10/r_data.c (R_GenerateLookup, R_GenerateComposite, R_GetColumn)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.video.Patch
import doom.video.Post
import doom.wad.Lump

/** The pixels of a column that [Canvas] can reach, whatever the height of the texture. */
private const val COLUMN_SIZE = 128

/** A patch placed in a texture, with its corner at ([x], [y]). */
class TexturePart(val x: Int, val y: Int, private val lump: Lump) {
    private val patch by lazy { Patch.read(lump) }

    fun covers(column: Int): Boolean = column - x in 0..<patch.width

    /**
     * R_DrawColumnInCache: copies what fits of a column to the [height] bytes of [target] that begin at [start].
     *
     * As in the original, a post that begins above the texture loses pixels at its end, and not at its beginning.
     */
    fun copyColumn(column: Int, target: ByteArray, start: Int, height: Int) {
        for (post in patch.columns[column - x]) {
            val top = y + post.top
            val first = top.coerceAtLeast(0)
            val end = (top + post.pixels.size).coerceAtMost(height)

            if (first < end) post.pixels.copyInto(target, start + first, 0, end - first)
        }
    }

    fun postsAt(column: Int): List<Post> = patch.columns[column - x]

    /** The bytes of the lump from the first pixel of a column on, whatever they are. */
    fun rawColumn(column: Int): ByteArray {
        val data = lump.data()
        val columnStart = data.getInt(PATCH_HEADER + (column - x) * Int.SIZE_BYTES)
        data.position(columnStart + POST_HEADER)

        return ByteArray(COLUMN_SIZE).also { data.get(it, 0, minOf(COLUMN_SIZE, data.remaining())) }
    }

    private companion object {
        const val PATCH_HEADER = 8
        const val POST_HEADER = 3
    }
}

/** A picture for the walls, made of one or more patches. */
class Texture(val name: String, val width: Int, val height: Int, private val parts: List<TexturePart>) {
    /** Built the first time it is seen: a level uses only some of the textures. */
    private val columns by lazy { buildColumns() }

    /** The same with its holes, for the walls that have something behind. */
    private val postColumns by lazy { buildPostColumns() }

    /** The largest power of two that fits in the width, minus one. */
    private val widthMask = width.takeHighestOneBit() - 1

    /** R_GetColumn: the [COLUMN_SIZE] pixels of a column, from top to bottom. The texture repeats to both sides. */
    fun column(x: Int): ByteArray = columns[x and widthMask]

    fun posts(x: Int): List<Post> = postColumns[x and widthMask]

    /**
     * Only a column with one patch can have holes. The original takes the others for posts too, and draws nonsense (the
     * "Medusa effect"). Here they are drawn whole.
     */
    private fun buildPostColumns(): List<List<Post>> =
        List(width) { x ->
            parts.singleOrNull { it.covers(x) }?.postsAt(x) ?: listOf(Post(top = 0, columns[x].copyOf(height)))
        }

    /**
     * As in the original, a column with one patch is read from the lump, without looking at the height where the patch
     * is placed. Only those with several are drawn, one after another in a block. Under a texture that is too short for
     * its wall appears what comes next, in the lump or in the block.
     *
     * The original gives up on a texture with a column without patches. Here that column is black.
     */
    private fun buildColumns(): List<ByteArray> {
        val partsAt = List(width) { x -> parts.filter { it.covers(x) } }
        val mixed = partsAt.indices.filter { partsAt[it].size != 1 }
        val block = ByteArray(mixed.size * height + COLUMN_SIZE)

        for ([index, x] in mixed.withIndex()) {
            for (part in partsAt[x]) part.copyColumn(x, block, index * height, height)
        }

        return partsAt.mapIndexed { x, parts ->
            val start = mixed.indexOf(x) * height
            if (start < 0) parts.single().rawColumn(x) else block.copyOfRange(start, start + COLUMN_SIZE)
        }
    }
}
