// Ported from linuxdoom-1.10/r_defs.h (patch_t, post_t)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.video

import doom.wad.Lump
import java.nio.ByteBuffer

/**
 * A run of pixels going down, [top] rows below the top of its picture.
 *
 * [source] has the [pixels] and what comes after them in the lump: the loops that stretch a picture can go a bit too
 * far, and they always read from 128 bytes.
 */
class Post(val top: Int, val pixels: ByteArray, val source: ByteArray = pixels.copyOf(SOURCE_SIZE))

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
private const val SOURCE_SIZE = 128

private fun ByteBuffer.readColumn(): List<Post> = buildList {
    while (true) {
        val top = unsignedByte()

        if (top == END_OF_COLUMN) break

        val lenght = unsignedByte()
        // One byte that is not drawn before the pixels, and another after them
        get()
        val source = ByteArray(SOURCE_SIZE)
        get(position(), source, 0, minOf(SOURCE_SIZE, remaining()))
        add(Post(top, ByteArray(lenght).also { get(it) }, source))
        get()
    }
}

private fun ByteBuffer.unsignedByte(): Int = get().toUByte().toInt()
