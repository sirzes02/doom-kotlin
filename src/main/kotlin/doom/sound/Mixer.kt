// Ported from linuxdoom-1.10/i_sound.c (I_UpdateSound)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.sound

/** SAMPLERATE: how many samples are heard in a second. */
const val SAMPLE_RATE = 11_025

/** Adds up all the voices. It does not know who will listen, so it can be tested without making any noise. */
class Mixer {
    private val voices = mutableListOf<Voice>()

    operator fun plusAssign(voice: Voice) {
        voices += voice
    }

    /** Fills [output] with what comes next: a sample for the left ear, one for the right, and so on. */
    fun mix(output: ShortArray) {
        val sum = IntArray(output.size)
        for (voice in voices) voice.addTo(sum)
        voices.removeAll { it.isOver }

        // Several loud sounds together do not fit, and they are cut
        for ([index, sample] in sum.withIndex()) {
            output[index] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
