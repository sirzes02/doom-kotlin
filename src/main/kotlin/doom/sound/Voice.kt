// Ported from linuxdoom-1.10/i_sound.c (addsfx, I_SetChannels, I_UpdateSound, I_UpdateSoundParams)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.sound

import kotlin.math.pow

/** The loudest that a sound can be. */
const val MAX_VOLUME = 127

/** NORM_SEP: a sound that comes from the front. It goes from 0, all in the left ear, to 256. */
const val CENTER = 128

/** NORM_PITCH: a sound as it was recorded. 64 more, and it is an octave higher. */
const val NORMAL_PITCH = 128
private const val OCTAVE = 64.0

/** A step of 1 through the samples, in 16.16 as the numbers of the game. */
private const val WHOLE_STEP = 65_536

/** What a sample of a WAD is worth in silence: they have no sign. */
private const val SILENCE = 128

/**
 * A sound that is being heard. The game goes on changing where it comes from, while somebody else adds its [samples].
 *
 * Both do it from their own thread. That is why what one writes and the other reads is [Volatile]: without it, the
 * change could never be seen.
 */
class Voice(private val samples: SoundSamples, volume: Int, separation: Int = CENTER, pitch: Int = NORMAL_PITCH) {
    /** The original has a table with the steps of each pitch. */
    private val step = (samples.step * 2.0.pow((pitch - NORMAL_PITCH) / OCTAVE)).toInt()

    private var position = 0
    private var fraction = 0

    /** What each ear hears of it, up to [MAX_VOLUME]. */
    @Volatile
    private var leftVolume = 0

    @Volatile
    private var rightVolume = 0

    /** If there is nothing left to hear of it. */
    @Volatile
    var isOver = false
        private set

    init {
        steer(volume, separation)
    }

    /** I_UpdateSoundParams, that the original left empty: it changes where a sound comes from while it is heard. */
    fun steer(volume: Int, separation: Int) {
        leftVolume = volume - loss(volume, separation + 1)
        rightVolume = volume - loss(volume, separation - 256)
    }

    /** What an ear does not hear: more, the farther away it is. */
    private fun loss(volume: Int, side: Int): Int = (volume * side * side) shr 16

    fun stop() {
        isOver = true
    }

    /** The part of I_UpdateSound for one channel: adds what comes next to what the others left in [mix]. */
    internal fun addTo(mix: IntArray) {
        val left = leftVolume
        val right = rightVolume

        for (index in mix.indices step 2) {
            if (position >= samples.bytes.size) isOver = true
            if (isOver) return

            val sample = samples.bytes[position].toUByte().toInt() - SILENCE
            mix[index] += left * sample * 256 / MAX_VOLUME
            mix[index + 1] += right * sample * 256 / MAX_VOLUME

            fraction += step
            position += fraction / WHOLE_STEP
            fraction %= WHOLE_STEP
        }
    }
}

/** What is recorded in a lump of the WAD: 8 bits for each sample. */
class SoundSamples(internal val bytes: ByteArray, rate: Int = SAMPLE_RATE) {
    /**
     * What is advanced for each sample that is heard. A few sounds of DOOM II were recorded at twice the speed, and the
     * original, that does not look at it, plays them an octave lower.
     */
    internal val step = WHOLE_STEP * rate / SAMPLE_RATE
}
