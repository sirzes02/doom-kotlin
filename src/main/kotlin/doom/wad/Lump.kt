// Ported from linuxdoom-1.10/w_wad.h (lumpinfo_t) and w_wad.c (W_LumpLength, W_ReadLump)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.wad

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** One piece of a WAD file: a picture, a sound, a part of a map... */
class Lump(val name: String, private val bytes: ByteBuffer) {
    val size: Int
        get() = bytes.capacity()

    /**
     * The data, to read from its start. Every call gives its own position over the same bytes, which are not copied.
     */
    fun data(): ByteBuffer = bytes.asReadOnlyBuffer().rewind().order(ByteOrder.LITTLE_ENDIAN)

    override fun toString() = "$name ($size bytes)"
}
