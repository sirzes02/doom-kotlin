package doom.testsupport

import doom.sound.Song
import doom.sound.SoundOutput
import doom.sound.Voice
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A sound of a WAD: its header, and then the [samples], from 0 to 255. */
fun soundBytes(samples: List<Int>, rate: Int = 11_025): ByteArray {
    val buffer = ByteBuffer.allocate(8 + samples.size).order(ByteOrder.LITTLE_ENDIAN)
    buffer.putShort(3).putShort(rate.toShort()).putInt(samples.size)
    for (sample in samples) buffer.put(sample.toByte())
    return buffer.array()
}

/** A song of a WAD with those [events], as they are written there. */
fun songBytes(vararg events: Int): ByteArray {
    val buffer = ByteBuffer.allocate(16 + events.size).order(ByteOrder.LITTLE_ENDIAN)
    buffer.put("MUS\u001a".toByteArray()).putShort(events.size.toShort()).putShort(16)
    buffer.position(16)
    for (event in events) buffer.put(event.toByte())
    return buffer.array()
}

/** Makes no noise, but remembers what it was asked for. */
class RecordedOutput : SoundOutput {
    val voices = mutableListOf<Voice>()
    val songs = mutableListOf<Pair<Song?, Boolean>>()
    val volumes = mutableListOf<Int>()
    val pauses = mutableListOf<Boolean>()

    override fun play(voice: Voice) {
        voices += voice
    }

    override fun play(song: Song?, isLooping: Boolean) {
        songs += song to isLooping
    }

    override fun setMusicVolume(volume: Int) {
        volumes += volume
    }

    override fun pauseMusic(isPaused: Boolean) {
        pauses += isPaused
    }
}
