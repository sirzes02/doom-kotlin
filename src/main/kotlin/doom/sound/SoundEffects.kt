// Ported from linuxdoom-1.10/s_sound.c (S_StartSound, S_UpdateSounds, S_AdjustSoundParams, S_getChannel...) and
// i_sound.c (getsfx, addsfx)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.sound

import doom.math.Angle
import doom.math.Fixed
import doom.math.Point
import doom.math.Random
import doom.math.toFixed
import doom.play.Sector
import doom.play.SoundSource
import doom.play.Thing
import doom.play.approximateLength
import doom.wad.Lump
import doom.wad.Wad

/** S_CLIPPING_DIST: farther than this, nothing is heard. */
private val FARTHEST = 1200.toFixed()

/** S_CLOSE_DIST: nearer than this, everything is as loud as it can be. */
private val NEAREST = 160.toFixed()

/** S_ATTENUATOR. */
private val FADING_DISTANCE = (FARTHEST - NEAREST).toInt()

/** S_STEREO_SWING: how much a sound can move to one ear. */
private val SWING = 96.toFixed()

/** What is heard at least in the maps where the bosses are. */
private const val BOSS_MAP_VOLUME = 15

/** What the 15 steps of the menu are worth. The original for Linux forgot it, and is hardly heard. */
private const val VOLUME_STEP = 8

/** snd_channels: how many sounds there are at most at the same time. */
private const val DEFAULT_CHANNELS = 3

/** The header of the lumps: the type, how many samples there are in a second, and how many there are. */
private const val HEADER_SIZE = 8

/** Those of the chainsaw. */
private val SAW = Sound.SAWUP..Sound.SAWHIT

/** The only ones that always sound the same. */
private val STEADY = setOf(Sound.ITEMUP, Sound.TINK)

/** addsfx: there is only one of each of these at a time. */
private val LONELY = Sound.entries.filter { it in SAW } + listOf(Sound.STNMOV, Sound.PISTOL)

/** The sound effects: which ones are heard, how loud, and from where. */
class SoundEffects(
    private val wad: Wad,
    private val output: SoundOutput,
    channelCount: Int = DEFAULT_CHANNELS,
    private val random: Random = Random(),
) {
    /** channel_t: a sound that is being heard, and what makes it: null if it comes from nowhere. */
    private class Channel(val sound: Sound, val source: SoundSource?, val voice: Voice)

    /** How a sound gets to who listens. */
    private class Hearing(val volume: Int, val separation: Int)

    /** The empty ones are null. */
    private val channels = arrayOfNulls<Channel>(channelCount)

    private val samples = mutableMapOf<Sound, SoundSamples?>()

    /** snd_SfxVolume, from 0 to 15. */
    var volume = 8

    /** S_StartSound: something is heard, by the [listener] if there is a level. */
    fun play(sound: Sound, source: SoundSource? = null, listener: Thing? = null) {
        val hearing = hear(source, listener) ?: return
        val pitch = NORMAL_PITCH + wobble(sound)

        // Each thing says only one thing at a time
        stop { it.source === source }
        val channel = findChannel(sound) ?: return

        val recording = samples.getOrPut(sound) { read(sound) } ?: return
        if (sound in LONELY) stop { it.sound == sound }
        val voice = Voice(recording, hearing.volume, hearing.separation, pitch)
        channels[channel] = Channel(sound, source, voice)
        output.play(voice)
    }

    /** S_UpdateSounds: what is heard moves, and so does the [listener]. It has to be called once in each tic. */
    fun update(listener: Thing?) {
        for ([index, channel] in channels.withIndex()) {
            if (channel == null) continue

            val hearing = if (channel.voice.isOver) null else hear(channel.source, listener)
            if (hearing == null) stop(index) else channel.voice.steer(hearing.volume, hearing.separation)
        }
    }

    /** The part of S_Start that leaves a level in silence. */
    fun stopAll() = channels.indices.forEach(::stop)

    /** S_StopSound: the first one that is as [isWanted] says. */
    private fun stop(isWanted: (Channel) -> Boolean) {
        val index = channels.indexOfFirst { it != null && isWanted(it) }
        if (index >= 0) stop(index)
    }

    /** S_StopChannel. */
    private fun stop(index: Int) {
        channels[index]?.voice?.stop()
        channels[index] = null
    }

    /** S_getChannel: an empty one, or that of a sound that does not matter more. If there is none, it is null. */
    private fun findChannel(sound: Sound): Int? {
        val empty = channels.indexOf(null)
        if (empty >= 0) return empty

        // The lowest number is the most important
        val other = channels.indexOfFirst { it != null && it.sound.priority >= sound.priority }
        if (other < 0) return null
        stop(other)
        return other
    }

    /** So that it is not always the same, all of them are a bit higher or lower each time. */
    private fun wobble(sound: Sound): Int =
        when (sound) {
            in SAW -> 8 - (random.next() and 15)
            in STEADY -> 0
            else -> 16 - (random.next() and 31)
        }

    /** S_AdjustSoundParams, or null if it is not heard. */
    private fun hear(source: SoundSource?, listener: Thing?): Hearing? {
        val loudest = volume * VOLUME_STEP
        if (source == null || listener == null || source === listener) {
            return if (loudest > 0) Hearing(loudest, CENTER) else null
        }

        val [x, y] = source.place
        val dx = x - listener.x
        val dy = y - listener.y
        val distance = approximateLength(dx, dy)
        val isBossMap = listener.world.level.name.let { it == "MAP08" || it.endsWith("M8") }
        if (distance > FARTHEST && !isBossMap) return null

        val fading = (FARTHEST - minOf(distance, FARTHEST)).toInt()
        val volume =
            when {
                distance < NEAREST -> loudest
                isBossMap -> BOSS_MAP_VOLUME + (loudest - BOSS_MAP_VOLUME) * fading / FADING_DISTANCE
                else -> loudest * fading / FADING_DISTANCE
            }
        // The original lets the bosses be heard even without any volume
        if (volume <= 0 || loudest == 0) return null

        val isHere = dx == Fixed.ZERO && dy == Fixed.ZERO
        val turn = Angle.towards(dx, dy) - listener.angle
        return Hearing(volume, if (isHere) CENTER else CENTER - (SWING * turn.sin).toInt())
    }

    /** getsfx: one that this WAD does not have sounds as a shot. */
    private fun read(sound: Sound): SoundSamples? = (wad.find(sound.lump) ?: wad.find(Sound.PISTOL.lump))?.let(::read)

    private fun read(lump: Lump): SoundSamples? {
        if (lump.size < HEADER_SIZE) return null

        val data = lump.data()
        data.getShort()
        val rate = data.getShort().toUShort().toInt()
        val bytes = ByteArray(lump.size - HEADER_SIZE)
        data.position(HEADER_SIZE).get(bytes)
        return SoundSamples(bytes, rate)
    }
}

/** soundorg: a sector sounds in its middle. */
private val SoundSource.place: Point
    get() =
        when (this) {
            is Thing -> Point(x, y)
            is Sector -> with(box) { Point(middleOf(left, right), middleOf(bottom, top)) }
        }

private fun middleOf(one: Fixed, other: Fixed) = Fixed((one + other).bits / 2)
