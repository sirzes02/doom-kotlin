// Ported from linuxdoom-1.10/m_menu.c (M_ReadSaveStrings) and g_game.c (the files in G_DoSaveGame, G_DoLoadGame)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import java.io.IOException
import java.io.InputStream
import java.nio.file.NoSuchFileException
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.inputStream
import kotlin.io.path.outputStream

/** The places for the saved games: each one is a file of a [folder]. */
class SaveSlots(private val folder: Path) {
    /** savegamestrings: what the player called each one, or null if it is empty. */
    var names: List<String?> = List(COUNT) { null }
        private set

    private fun fileOf(slot: Int): Path = folder.resolve("doomsav$slot.dsg")

    /** M_ReadSaveStrings: looks at the files again. */
    fun refresh() {
        names = List(COUNT) { slot -> readFrom(slot, SavedGame::readDescription) }
    }

    /** The game that is there, or null if there is none that can be read. */
    fun read(slot: Int): SavedGame? = readFrom(slot, SavedGame::read)

    private fun <T> readFrom(slot: Int, read: (InputStream) -> T): T? =
        try {
            fileOf(slot).inputStream().buffered().use(read)
        } catch (_: NoSuchFileException) {
            null
        } catch (e: IOException) {
            System.err.println("${fileOf(slot)} cannot be read: ${e.message}")
            null
        }

    /** Tells if it could be written. */
    fun write(slot: Int, game: SavedGame): Boolean =
        try {
            folder.createDirectories()
            fileOf(slot).outputStream().buffered().use(game::write)
            true
        } catch (e: IOException) {
            System.err.println("${fileOf(slot)} cannot be written: ${e.message}")
            false
        }

    companion object {
        const val COUNT = 6
    }
}
