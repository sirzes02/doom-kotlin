// The format of the music, that the DOS version played with the library DMX. In linuxdoom-1.10 there is no music: the
// functions of i_sound.c for it are empty
package doom.sound

import doom.wad.Lump
import doom.wad.readText

/** The clock of the music: how many times it ticks in a second. */
const val SONG_TICS_PER_SECOND = 140

private const val MARK = "MUS\u001a"

/** Where the header says where the music begins. */
private const val START_OFFSET = 6

/** The channel of the drums: in the WAD it is the last one, and in MIDI the tenth. */
private const val DRUMS = 15
private const val MIDI_DRUMS = 9

/** What the controllers of the WAD, from the third one, are in MIDI: the volume, the balance, the echo... */
private val CONTROLLERS = listOf(1, 7, 10, 11, 91, 93, 64, 67)
private const val FIRST_CONTROLLER = 2

/** The same for the orders without a value: all off, one voice, many voices, and as at the beginning. */
private val ORDERS = listOf(120, 123, 126, 127, 121)
private const val FIRST_ORDER = 10

/** Something that a channel of the synthesizer has to do. The numbers are those of MIDI. */
sealed interface SongEvent {
    val channel: Int

    data class NoteOn(override val channel: Int, val note: Int, val volume: Int) : SongEvent

    data class NoteOff(override val channel: Int, val note: Int) : SongEvent

    data class Instrument(override val channel: Int, val number: Int) : SongEvent

    data class Controller(override val channel: Int, val number: Int, val value: Int) : SongEvent

    /** The pitch, from 0 to 16383, with 8192 in the middle. */
    data class Bend(override val channel: Int, val value: Int) : SongEvent
}

/** An [event], and how many tics have to pass after the one before. */
data class SongStep(val delay: Int, val event: SongEvent)

/** A piece of music: its [steps], and the tics that are left after the last one until it begins again. */
class Song(val steps: List<SongStep>, val rest: Int = 0) {
    companion object {
        /** Reads a lump such as D_E1M1, or returns null if it is not in the format of DOOM. */
        fun read(lump: Lump): Song? {
            if (lump.size <= START_OFFSET + 2 || lump.data().readText(MARK.length) != MARK) return null
            return SongReader(lump).read()
        }
    }
}

/** Reads the events one after another. Each byte says what there is in the next ones. */
private class SongReader(lump: Lump) {
    private val data = lump.data()

    /** A note without a volume has that of the last one of its channel. */
    private val volumes = IntArray(16) { MAX_VOLUME }

    init {
        data.position(data.getShort(START_OFFSET).toUShort().toInt())
    }

    fun read(): Song {
        var delay = 0
        val steps = buildList {
            while (data.hasRemaining()) {
                val head = byte()
                val type = head shr 4 and 7
                if (type == END) break

                readEvent(type, channelOf(head and 15))?.let {
                    add(SongStep(delay, it))
                    delay = 0
                }
                // Those that sound together have no time between them
                if (head and LAST_OF_GROUP != 0) delay += readDelay()
            }
        }
        return Song(steps, delay)
    }

    private fun readEvent(type: Int, channel: Int): SongEvent? =
        when (type) {
            0 -> SongEvent.NoteOff(channel, byte() and 127)
            1 -> {
                val note = byte()
                if (note and HAS_VOLUME != 0) volumes[channel] = byte() and 127
                SongEvent.NoteOn(channel, note and 127, volumes[channel])
            }

            // From 0 to 255: MIDI has more steps
            2 -> SongEvent.Bend(channel, byte() * 64)
            3 -> ORDERS.getOrNull(byte() - FIRST_ORDER)?.let { SongEvent.Controller(channel, it, value = 0) }
            4 -> {
                val number = byte()
                val value = byte() and 127
                if (number == 0) {
                    SongEvent.Instrument(channel, value)
                } else {
                    CONTROLLERS.getOrNull(number - FIRST_CONTROLLER)?.let { SongEvent.Controller(channel, it, value) }
                }
            }

            // The end of a measure
            else -> null
        }

    /** As many bytes as needed, of 7 bits each: the eighth says if there is another one. */
    private fun readDelay(): Int {
        var delay = 0
        do {
            val byte = byte()
            delay = delay * 128 + (byte and 127)
        } while (byte and 128 != 0)
        return delay
    }

    private fun byte(): Int = data.get().toUByte().toInt()

    private companion object {
        const val END = 6
        const val LAST_OF_GROUP = 128
        const val HAS_VOLUME = 128

        /** The others leave its place to the drums. */
        fun channelOf(number: Int): Int =
            when {
                number == DRUMS -> MIDI_DRUMS
                number >= MIDI_DRUMS -> number + 1
                else -> number
            }
    }
}
