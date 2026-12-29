package doom.sound

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** A sample of 128 is silence, and one of 255 is the loudest. */
@Tag("sound")
class MixerTest {
    private val mixer = Mixer()

    private fun samplesOf(vararg values: Int, rate: Int = SAMPLE_RATE) =
        SoundSamples(ByteArray(values.size) { values[it].toByte() }, rate)

    /** What each ear hears in the next [count] samples. */
    private fun listen(count: Int): List<Pair<Int, Int>> {
        val output = ShortArray(count * 2).also(mixer::mix)
        return List(count) { output[it * 2].toInt() to output[it * 2 + 1].toInt() }
    }

    private fun listenLeft(count: Int) = listen(count).map { [left, _] -> left }

    @Test
    fun `without voices there is silence`() {
        assertEquals(List(3) { 0 to 0 }, listen(3))
    }

    @Test
    fun `a sound in the middle is almost the same for both ears, and ends`() {
        val voice = Voice(samplesOf(128, 255, 1), MAX_VOLUME)
        mixer += voice

        val heard = listen(4)
        assertEquals(0 to 0, heard[0])
        assertTrue(heard[1].toList().all { it in 24_000..24_600 })
        assertTrue(heard[2].toList().all { it in -24_600..-24_000 })
        assertEquals(0 to 0, heard[3])
        assertTrue(voice.isOver)
    }

    @Test
    fun `what comes from a side is only heard there`() {
        mixer += Voice(samplesOf(255, 255), MAX_VOLUME, separation = 0)
        val [left, right] = listen(1).single()
        assertEquals(127 * 256, left)
        assertEquals(0, right)
    }

    @Test
    fun `it can move and fade while it is heard`() {
        val voice = Voice(samplesOf(255, 255, 255, 255), MAX_VOLUME, separation = 0)
        mixer += voice
        listen(1)

        voice.steer(MAX_VOLUME, separation = 255)
        assertEquals(0 to 127 * 256, listen(1).single())
        voice.steer(0, CENTER)
        assertEquals(0 to 0, listen(1).single())
        assertFalse(voice.isOver)
    }

    @Test
    fun `an octave higher takes half of the time, and one lower twice`() {
        val samples = samplesOf(128 + 10, 128 + 20, 128 + 30, 128 + 40)
        fun heardAt(pitch: Int): List<Int> {
            mixer += Voice(samples, MAX_VOLUME, separation = 0, pitch)
            return listenLeft(9).map { it / 256 }.dropLastWhile { it == 0 }
        }

        assertEquals(listOf(10, 20, 30, 40), heardAt(NORMAL_PITCH))
        assertEquals(listOf(10, 30), heardAt(NORMAL_PITCH + 64))
        assertEquals(listOf(10, 10, 20, 20, 30, 30, 40, 40), heardAt(NORMAL_PITCH - 64))
    }

    @Test
    fun `what was recorded with more detail is heard at its speed`() {
        mixer += Voice(samplesOf(138, 148, 158, 168, rate = SAMPLE_RATE * 2), MAX_VOLUME, separation = 0)
        assertEquals(listOf(10, 30, 0), listenLeft(3).map { it / 256 })
    }

    @Test
    fun `the voices add up, until no more fits`() {
        repeat(2) { mixer += Voice(samplesOf(138, 255, 0), MAX_VOLUME, separation = 0) }
        assertEquals(listOf(20 * 256, 32_767, -32_768), listenLeft(3))
    }

    @Test
    fun `one that is stopped is not heard any more`() {
        val voice = Voice(samplesOf(255, 255), MAX_VOLUME)
        mixer += voice
        voice.stop()
        assertEquals(0 to 0, listen(1).single())
    }
}
