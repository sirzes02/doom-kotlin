package doom.video

import doom.wad.Wad

/** The pictures of a [wad] by their names. Each one is read only the first time. */
class Pictures(private val wad: Wad) {
    private val patches = mutableMapOf<String, Patch>()

    operator fun get(name: String): Patch = patches.getOrPut(name) { Patch.read(wad[name]) }
}
