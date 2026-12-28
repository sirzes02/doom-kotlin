// Ported from linuxdoom-1.10/r_data.c (R_InitTextures, R_TextureNumForName)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.render

import doom.wad.Lump
import doom.wad.Wad
import doom.wad.WadException
import doom.wad.readText

/** The textures of the walls, by their name. */
class Textures(textures: List<Texture>) {
    /** With a repeated name the first one stays. */
    private val byName = textures.asReversed().associateBy { it.name.uppercase() }

    private val firstHeight by lazy { textures.first().height }

    private val cycles = Cycles(textures.map { it.name.uppercase() }, TEXTURE_CYCLES)

    operator fun get(name: String): Texture = byName[name.uppercase()] ?: throw WadException("texture not found: $name")

    /** The one that is seen at some [time], if it is one of those that move. */
    operator fun get(name: String, time: Int): Texture = this[cycles.nameAt(name, time)]

    /** textureheight. For the original no texture is the number 0, and so the first one. */
    fun heightOf(name: String?): Int = if (name == null) firstHeight else this[name].height

    companion object {
        /** The names of the patches are in one lump, and the textures in one or two more. */
        fun read(wad: Wad): Textures {
            val names = wad["PNAMES"].data()
            val patches = List(names.getInt()) { wad.find(names.readText(8)) }

            return Textures(listOfNotNull(wad["TEXTURE1"], wad.find("TEXTURE2")).flatMap { readTextures(it, patches) })
        }
    }
}

/** Reads a list of maptexture_t. A patch can be missing if no texture uses it. */
private fun readTextures(lump: Lump, patches: List<Lump?>): List<Texture> {
    val data = lump.data()
    val starts = List(data.getInt()) { data.getInt() }

    return starts.map { start ->
        data.position(start)
        val name = data.readText(8)
        data.getInt() // masked, not used
        val width = data.getShort().toInt()
        val height = data.getShort().toInt()
        data.getInt() // columndirectory, not used

        val parts =
            List(data.getShort().toInt()) {
                val x = data.getShort().toInt()
                val y = data.getShort().toInt()
                val patch = patches[data.getShort().toInt()] ?: throw WadException("missing patch in texture $name")
                data.getInt() // stepdir and colormap, not used

                TexturePart(x, y, patch)
            }
        Texture(name, width, height, parts)
    }
}
