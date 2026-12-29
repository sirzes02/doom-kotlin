// Ported from linuxdoom-1.10/w_wad.h and w_wad.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.wad

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Path
import kotlin.io.path.name
import kotlin.io.path.readBytes

/** The game data cannot be used: a file that is not a WAD, or a lump that is missing. */
class WadException(message: String) : Exception(message)

/** The lumps of one or more files, in order. */
class Wad(val lumps: List<Lump>) {
    /** With a repeated name the last lump stays, so a file replaces the lumps of the ones before it. */
    private val byName: Map<String, Lump> = lumps.associateBy { it.name }

    /** W_CheckNumForName: the lump with that name, in upper or lower case, or null. Only 8 letters count. */
    fun find(name: String): Lump? = byName[name.take(NAME_LENGTH).uppercase()]

    operator fun contains(name: String): Boolean = find(name) != null

    /** W_GetNumForName: the lump with that name, which has to be there. */
    operator fun get(name: String): Lump = find(name) ?: throw WadException("lump not found: $name")

    operator fun plus(other: Wad) = Wad(lumps + other.lumps)

    companion object {
        /** W_AddFile: a file that is not a .wad is a single lump, named after the file. */
        fun read(path: Path): Wad {
            val bytes = path.readBytes()
            return if (path.name.endsWith("wad", ignoreCase = true)) {
                parse(bytes)
            } else {
                Wad(listOf(Lump(path.name.substringBefore('.').uppercase(), ByteBuffer.wrap(bytes))))
            }
        }

        /** Reads the header and the directory: where each lump is, how long it is and its name. */
        fun parse(bytes: ByteArray): Wad {
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

            if (bytes.size < HEADER_SIZE || buffer.readText(4) !in setOf("IWAD", "PWAD")) {
                throw WadException("not a WAD file: it does not start with IWAD or PWAD")
            }

            val count = buffer.getInt()
            val directory = buffer.getInt()

            if (count < 0 || directory < 0 || directory + count.toLong() * ENTRY_SIZE > bytes.size) {
                throw WadException("the directory of the WAD does not fit in the file")
            }

            buffer.position(directory)
            return Wad(List(count) { buffer.readLump() })
        }
    }
}

private const val HEADER_SIZE = 12
private const val ENTRY_SIZE = 16
private const val NAME_LENGTH = 8

/** Reads one entry of the directory (filelump_t). */
private fun ByteBuffer.readLump(): Lump {
    val position = getInt()
    val size = getInt()
    val name = readText(NAME_LENGTH)

    if (position < 0 || size < 0 || position > capacity() - size) {
        throw WadException("the lump $name does not fit in the file")
    }

    return Lump(name, slice(position, size))
}

/** Reads a text of [length] bytes, which ends before if there is a zero. */
internal fun ByteBuffer.readText(length: Int): String {
    val bytes = ByteArray(length)
    get(bytes)
    return String(bytes, Charsets.ISO_8859_1).substringBefore('\u0000')
}
