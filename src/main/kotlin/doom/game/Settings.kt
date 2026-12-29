// Ported from linuxdoom-1.10/m_misc.c (defaults, M_LoadDefaults, M_SaveDefaults)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.render.Viewport
import doom.video.Palette
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import kotlin.io.path.createParentDirectories
import kotlin.io.path.readLines
import kotlin.io.path.writeLines
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** A number of the file, that never leaves its [range]. */
private class Setting(val name: String, val range: IntRange, private var value: Int) : ReadWriteProperty<Any?, Int> {
    override fun getValue(thisRef: Any?, property: KProperty<*>): Int = value

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: Int) = set(value)

    fun set(value: Int) {
        this.value = value.coerceIn(range)
    }

    override fun toString() = "$name\t\t$value"
}

/**
 * What the player chose in the menus, that is kept in a file from one day to the next.
 *
 * The keys are not here: they are always those of [Controls]. As in the original, the file has a name and a number in
 * each line, and what is not in it has its usual value.
 */
class Settings {
    private val all = mutableListOf<Setting>()

    /** Between 0 and 9. */
    var mouseSensitivity by setting("mouse_sensitivity", 0..9, usual = 5)

    /** From 0 to 15, as in the menu. */
    var soundVolume by setting("sfx_volume", 0..15, usual = 8)
    var musicVolume by setting("music_volume", 0..15, usual = 8)

    /** snd_channels: the sounds that are heard at the same time. */
    val soundChannels by setting("snd_channels", 1..32, usual = 3)

    private var messages by setting("show_messages", 0..1, usual = 1)

    var showsMessages: Boolean
        get() = messages != 0
        set(value) {
            messages = if (value) 1 else 0
        }

    /** screenblocks: the sizes of [Viewport.ofSize]. At first, the original leaves a frame around the view. */
    var viewSize by setting("screenblocks", Viewport.SIZES, usual = 10)

    /** usegamma. */
    var brightness by setting("usegamma", 0..Palette.MAX_BRIGHTNESS, usual = 0)

    /** What comes after `by` is made here, and at the same time it joins the others. */
    private fun setting(name: String, range: IntRange, usual: Int): Setting =
        Setting(name, range, usual).also { all += it }

    /** M_LoadDefaults: without a file, everything stays as it is. A line that is not understood is left out. */
    fun load(file: Path) {
        val lines =
            try {
                file.readLines()
            } catch (_: NoSuchFileException) {
                return
            }
        for (line in lines) {
            val words = line.split(Regex("""\s+"""))
            val value = words.getOrNull(1)?.toIntOrNull() ?: continue
            all.find { it.name == words.first() }?.set(value)
        }
    }

    /** M_SaveDefaults. */
    fun save(file: Path) {
        file.createParentDirectories()
        file.writeLines(all.map { it.toString() })
    }
}
