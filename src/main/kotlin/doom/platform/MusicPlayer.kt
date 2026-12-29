// Ported from linuxdoom-1.10/i_sound.c (I_PlaySong, I_PauseSong, I_StopSong...), that does nothing in Linux
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.platform

import doom.sound.MAX_VOLUME
import doom.sound.SONG_TICS_PER_SECOND
import doom.sound.Song
import doom.sound.SongEvent
import java.util.concurrent.atomic.AtomicIntegerArray
import javax.sound.midi.MidiSystem
import javax.sound.midi.MidiUnavailableException
import javax.sound.midi.Receiver
import javax.sound.midi.ShortMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

private const val CHANNELS = 16

/** The controllers of MIDI for the volume of a channel, and to leave it in silence and as at the beginning. */
private const val VOLUME = 7
private const val ALL_SOUND_OFF = 120
private const val RESET = 121

/** The volume of a channel that has not said any. */
private const val FIRST_VOLUME = 100

/** Plays the songs with the synthesizer of the JDK, from the coroutines of a [scope]. */
internal class MusicPlayer(private val scope: CoroutineScope) {
    /** It takes a while to be ready, so it is opened in the background, and only the music waits for it. */
    private val synthesizer = scope.async { openSynthesizer() }

    /** What the song wants for each channel. What is heard is that part of the [volume]. */
    private val channelVolumes = VolumeTable()

    /** From 0 to [MAX_VOLUME], for all the channels. */
    private val volume = MutableStateFlow(MAX_VOLUME)
    private val isPaused = MutableStateFlow(false)

    /** The song that is heard now. */
    private var playing: Job? = null

    init {
        // A flow with a state gives the last value to who begins to listen, and then each change
        scope.launch { synthesizer.await()?.let { midi -> volume.collect { midi.send(channelVolumes) } } }
        scope.launch { synthesizer.await()?.let { midi -> isPaused.collect { if (it) midi.silence() } } }
    }

    fun setVolume(volume: Int) {
        this.volume.value = volume
    }

    fun pause(isPaused: Boolean) {
        this.isPaused.value = isPaused
    }

    fun play(song: Song?, isLooping: Boolean) {
        val before = playing
        playing =
            scope.launch {
                // Until the last one has put its notes away, this one does not begin
                before?.cancelAndJoin()
                val midi = synthesizer.await() ?: return@launch
                try {
                    if (song != null) midi.play(song, isLooping)
                } finally {
                    // Also when it is cancelled in the middle of a note
                    midi.silence()
                }
            }
    }

    /**
     * Each event has its time since the beginning, and the wait is until then: if one comes late, the next ones do not.
     *
     * With a thread this would be a `sleep`, that keeps it busy, and that can only be stopped with an exception.
     * The [delay] leaves the thread for others, and cancelling the job is enough to end here.
     */
    private suspend fun Receiver.play(song: Song, isLooping: Boolean) {
        channelVolumes.reset()
        repeat(CHANNELS) { send(ShortMessage.CONTROL_CHANGE, it, RESET, 0) }
        send(channelVolumes)

        var start = TimeSource.Monotonic.markNow()
        var tics = 0L
        suspend fun wait(moreTics: Int) {
            tics += moreTics
            delay(1.seconds * tics.toInt() / SONG_TICS_PER_SECOND - start.elapsedNow())
            if (!isPaused.value) return

            isPaused.first { !it }
            start = TimeSource.Monotonic.markNow()
            tics = 0
        }

        do {
            for ([delay, event] in song.steps) {
                wait(delay)
                send(event)
            }
            // One without any time would never let the others go on
            wait(maxOf(song.rest, 1))
        } while (isLooping)
    }

    private fun Receiver.send(event: SongEvent) {
        val channel = event.channel
        when (event) {
            is SongEvent.NoteOn -> send(ShortMessage.NOTE_ON, channel, event.note, event.volume)
            is SongEvent.NoteOff -> send(ShortMessage.NOTE_OFF, channel, event.note, 0)
            is SongEvent.Instrument -> send(ShortMessage.PROGRAM_CHANGE, channel, event.number, 0)
            is SongEvent.Bend -> send(ShortMessage.PITCH_BEND, channel, event.value and 127, event.value shr 7)
            is SongEvent.Controller ->
                if (event.number == VOLUME) {
                    channelVolumes[channel] = event.value
                    send(ShortMessage.CONTROL_CHANGE, channel, VOLUME, heard(event.value))
                } else {
                    send(ShortMessage.CONTROL_CHANGE, channel, event.number, event.value)
                }
        }
    }

    private fun Receiver.send(volumes: VolumeTable) =
        repeat(CHANNELS) { send(ShortMessage.CONTROL_CHANGE, it, VOLUME, heard(volumes[it])) }

    private fun heard(channelVolume: Int): Int = channelVolume * volume.value / MAX_VOLUME

    private fun Receiver.silence() = repeat(CHANNELS) { send(ShortMessage.CONTROL_CHANGE, it, ALL_SOUND_OFF, 0) }

    private fun Receiver.send(command: Int, channel: Int, first: Int, second: Int) =
        send(ShortMessage(command, channel, first, second), /* timeStamp = */ -1)

    /** Where the messages for the synthesizer are sent. It is closed when all that there is in the scope has ended. */
    private fun openSynthesizer(): Receiver? =
        try {
            val synthesizer = MidiSystem.getSynthesizer()
            synthesizer.open()
            scope.coroutineContext.job.invokeOnCompletion { synthesizer.close() }
            synthesizer.receiver
        } catch (e: MidiUnavailableException) {
            System.err.println("There will be no music: ${e.message}")
            null
        }
}

/** What each channel has asked for. The song writes it, and who changes the volume reads it from another thread. */
private class VolumeTable {
    private val volumes = AtomicIntegerArray(CHANNELS)

    operator fun get(channel: Int): Int = volumes[channel]

    operator fun set(channel: Int, volume: Int) = volumes.set(channel, volume)

    fun reset() = repeat(CHANNELS) { volumes[it] = FIRST_VOLUME }
}
