package doom.sound

import doom.testsupport.RecordedOutput
import doom.testsupport.songBytes
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("sound")
class JukeboxTest {
    private val output = RecordedOutput()
    private val jukebox = Jukebox(Wad(listOf(Lump("D_E1M1", ByteBuffer.wrap(songBytes(0x10, 60, 0x60))))), output)

    @Test
    fun `the same song does not begin again`() {
        repeat(3) { jukebox.play(Track("E1M1")) }
        val [song, isLooping] = output.songs.single()
        assertNotNull(song)
        assertEquals(true, isLooping)
    }

    @Test
    fun `a song that is not there is silence`() {
        jukebox.play(Track("E1M1"))
        jukebox.play(Track("E1M2", isLooping = false))
        assertNull(output.songs.last().first)
        assertEquals("E1M2", jukebox.current?.name)
    }

    @Test
    fun `it is only told what changes`() {
        jukebox.volume = 15
        for (isPaused in listOf(false, true, true, false)) jukebox.isPaused = isPaused

        assertEquals(listOf(120), output.volumes)
        assertEquals(listOf(true, false), output.pauses)
    }
}
