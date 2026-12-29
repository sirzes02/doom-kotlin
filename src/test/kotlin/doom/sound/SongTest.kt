package doom.sound

import doom.testsupport.songBytes
import doom.wad.Lump
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first byte of each event has its type in the bits 4 to 6, and its channel in the lowest ones. */
@Tag("sound")
class SongTest {
    private fun read(bytes: ByteArray): Song? = Song.read(Lump("D_TEST", ByteBuffer.wrap(bytes)))

    private fun eventsOf(vararg events: Int) = assertNotNull(read(songBytes(*events, 0x60))).steps.map { it.event }

    @Test
    fun `a note remembers the last volume of its channel`() {
        assertEquals(
            listOf<SongEvent>(
                SongEvent.NoteOn(channel = 0, note = 60, volume = 127),
                SongEvent.NoteOn(channel = 0, note = 61, volume = 90),
                SongEvent.NoteOn(channel = 0, note = 62, volume = 90),
                SongEvent.NoteOn(channel = 1, note = 60, volume = 127),
                SongEvent.NoteOff(channel = 0, note = 60),
            ),
            eventsOf(0x10, 60, 0x10, 61 or 128, 90, 0x10, 62, 0x11, 60, 0x00, 60),
        )
    }

    @Test
    fun `the drums are in another channel, and the others leave it free`() {
        assertEquals(listOf(8, 10, 9), eventsOf(0x18, 1, 0x19, 1, 0x1f, 1).map { it.channel })
    }

    @Test
    fun `the controllers have other numbers in MIDI`() {
        assertEquals(
            listOf(
                SongEvent.Instrument(channel = 0, number = 30),
                SongEvent.Controller(channel = 0, number = 7, value = 100),
                SongEvent.Controller(channel = 0, number = 10, value = 64),
                SongEvent.Controller(channel = 0, number = 123, value = 0),
                SongEvent.Bend(channel = 0, value = 8192),
            ),
            eventsOf(0x40, 0, 30, 0x40, 3, 100, 0x40, 4, 64, 0x30, 11, 0x20, 128),
        )
    }

    @Test
    fun `what MIDI does not have is left out`() {
        assertEquals(emptyList(), eventsOf(0x40, 1, 5, 0x40, 99, 5, 0x30, 99, 0x50))
    }

    @Test
    fun `the time goes before the next event, and what is left before the beginning`() {
        // Two notes together, 200 tics, another one that is left out with 5 more, and 3 at the end
        val song = assertNotNull(read(songBytes(0x10, 60, 0x90, 61, 0x81, 0x48, 0xb0, 99, 5, 0x80, 60, 3, 0x60)))

        assertEquals(listOf(0, 0, 205), song.steps.map { it.delay })
        assertEquals(3, song.rest)
    }

    @Test
    fun `only the format of DOOM is known`() {
        assertNull(read("MThd and other things".toByteArray()))
        assertNull(read(ByteArray(3)))
    }
}
