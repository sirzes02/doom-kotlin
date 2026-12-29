package doom.game

import java.nio.file.Path
import kotlin.io.path.readLines
import kotlin.io.path.writeText
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@Tag("game")
class SettingsTest {
    @TempDir
    private lateinit var folder: Path

    @Test
    fun `what is saved is what is loaded`() {
        val file = folder.resolve("new").resolve("doom.cfg")
        Settings().run {
            soundVolume = 3
            musicVolume = 0
            showsMessages = false
            viewSize = 7
            brightness = 2
            mouseSensitivity = 9
            save(file)
        }

        val loaded = Settings().apply { load(file) }
        assertEquals(
            listOf(3, 0, 7, 2, 9),
            with(loaded) { listOf(soundVolume, musicVolume, viewSize, brightness, mouseSensitivity) },
        )
        assertFalse(loaded.showsMessages)
        assertEquals("sfx_volume\t\t3", file.readLines()[1])
    }

    @Test
    fun `a value never leaves its limits`() {
        val settings = Settings()
        settings.soundVolume = 99
        settings.viewSize = 0
        settings.brightness--
        assertEquals(listOf(15, 3, 0), with(settings) { listOf(soundVolume, viewSize, brightness) })
    }

    @Test
    fun `without a file everything has its usual value`() {
        val settings = Settings().apply { load(folder.resolve("nothing.cfg")) }
        assertEquals(listOf(8, 8, 10, 3), with(settings) { listOf(soundVolume, musicVolume, viewSize, soundChannels) })
    }

    @Test
    fun `what is not understood is left out`() {
        val file = folder.resolve("doom.cfg")
        val lines = listOf("key_right 174", "", "sfx_volume", "music_volume loud", "usegamma   1", "screenblocks 50")
        file.writeText(lines.joinToString("\n", postfix = "\nsnd_channels 8\n"))
        val settings = Settings().apply { load(file) }

        assertEquals(
            listOf(8, 8, 1, 11, 8),
            with(settings) { listOf(soundVolume, musicVolume, brightness, viewSize, soundChannels) },
        )
    }
}
