// Ported from linuxdoom-1.10/r_defs.h (patch_t, post_t)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.video

import doom.wad.Lump
import java.nio.ByteBuffer

/** A run of pixels going down, [top] rows below the top of its picture. */
class Post(val top: Int, val pixels: ByteArray)

/** A picture stored by columns. What no post covers is transparent. */
class Patch(val leftOffSet: Int, val topOffset: Int, val height: Int, val columns: List<List<Post>>) {
    val width: Int
        get() = columns.size

    companion object {
        fun read(lump: Lump): Patch {
            val data = lump.data()
            val width = data.getShort().toInt()
            val height = data.getShort().toInt()
            val leftOffset = data.getShort().toInt()
            val topOffset = data.getShort().toInt()
            val columnStarts = List(width) { data.getInt() }

            return Patch(leftOffset, topOffset, height, columnStarts.map { data.position(it).readColumn() })
        }
    }
}

private const val END_OF_COLUMN = 0xff

private fun ByteBuffer.readColumn(): List<Post> = buildList {
    while (true) {
        val top = unsignedByte()

        if (top == END_OF_COLUMN) break

        val lenght = unsignedByte()
        // One byte that is not drawn before the pixels, and another after them
        get()
        add(Post(top, ByteArray(lenght).also { get(it) }))
        get()
    }
}

private fun ByteBuffer.unsignedByte(): Int = get().toUByte().toInt()
