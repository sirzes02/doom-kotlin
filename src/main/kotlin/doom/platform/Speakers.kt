// Ported from linuxdoom-1.10/i_sound.c (I_InitSound, I_SubmitSound, I_ShutdownSound), with Java Sound instead of the
// sound card of Linux
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.platform

import doom.sound.Mixer
import doom.sound.NoSound
import doom.sound.SAMPLE_RATE
import doom.sound.Song
import doom.sound.SoundOutput
import doom.sound.Voice
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import javax.sound.sampled.SourceDataLine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Two ears, and two bytes for each sample. */
private const val EARS = 2
private const val SAMPLE_BYTES = 2

/** The samples that are mixed each time: 23 ms. The original does twice as many. */
private const val BLOCK = 256

/** What waits in the sound card. Less would leave gaps, and with more the shots would be heard late. */
private const val WAITING_BLOCKS = 4

/**
 * The sound of the computer, made in the background with coroutines.
 *
 * With plain threads, the game would have to start two, one for the effects and another for the music, share the list
 * of voices with a lock, and stop each of them by hand. Here both live in a [scope]: closing it ends all that was
 * started in it. And nothing is shared: the voices are sent through a [Channel], and only one coroutine touches the
 * mixer. The music, that spends its life waiting, does not even take up a thread while it waits.
 */
class Speakers private constructor(private val line: SourceDataLine) : SoundOutput, AutoCloseable {
    /** If one of them fails, the other goes on. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The voices that have not got to the mixer. The game never waits for it. */
    private val newVoices = Channel<Voice>(Channel.UNLIMITED)
    private val music = MusicPlayer(scope)

    init {
        scope.launch { playEffects() }
    }

    override fun play(voice: Voice) {
        newVoices.trySend(voice)
    }

    override fun play(song: Song?, isLooping: Boolean) = music.play(song, isLooping)

    override fun setMusicVolume(volume: Int) = music.setVolume(volume)

    override fun pauseMusic(isPaused: Boolean) = music.pause(isPaused)

    /** I_UpdateSound and I_SubmitSound, over and over: writing waits until there is room, and that sets the pace. */
    private suspend fun playEffects() {
        val mixer = Mixer()
        val samples = ShortArray(BLOCK * EARS)
        val bytes = ByteArray(samples.size * SAMPLE_BYTES)

        while (true) {
            // Between one block and the next, it is asked if it has to end: writing knows nothing about coroutines
            currentCoroutineContext().ensureActive()
            while (true) mixer += newVoices.tryReceive().getOrNull() ?: break

            mixer.mix(samples)
            for ([index, sample] in samples.withIndex()) {
                bytes[index * SAMPLE_BYTES] = sample.toByte()
                bytes[index * SAMPLE_BYTES + 1] = (sample.toInt() shr 8).toByte()
            }
            line.write(bytes, 0, bytes.size)
        }
    }

    /** I_ShutdownSound. */
    override fun close() {
        scope.cancel()
        line.close()
    }

    companion object {
        /** I_InitSound: opens the sound card, or stays in silence if there is none. */
        fun open(): SoundOutput {
            val format =
                AudioFormat(SAMPLE_RATE.toFloat(), SAMPLE_BYTES * 8, EARS, /* signed = */ true, /* bigEndian = */ false)
            return try {
                val line = AudioSystem.getSourceDataLine(format)
                line.open(format, BLOCK * WAITING_BLOCKS * EARS * SAMPLE_BYTES)
                line.start()
                Speakers(line)
            } catch (e: LineUnavailableException) {
                silence(e)
            } catch (e: IllegalArgumentException) {
                silence(e)
            }
        }

        private fun silence(cause: Exception): SoundOutput {
            System.err.println("There will be no sound: ${cause.message}")
            return NoSound
        }
    }
}
