// Ported from linuxdoom-1.10/i_sound.h
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.sound

/** What makes the noise. The game only knows this, and not how it is done: see [doom.platform.Speakers]. */
interface SoundOutput {
    /** I_StartSound: begins to play a [voice], that can be changed and stopped later. */
    fun play(voice: Voice)

    /** I_PlaySong: leaves what was being played and begins a [song]. If it is null, there is silence. */
    fun play(song: Song?, isLooping: Boolean)

    /** I_SetMusicVolume, up to [MAX_VOLUME]. */
    fun setMusicVolume(volume: Int)

    /** I_PauseSong and I_ResumeSong. */
    fun pauseMusic(isPaused: Boolean)
}

/** For a computer without sound, and for the tests. */
object NoSound : SoundOutput {
    override fun play(voice: Voice) {}

    override fun play(song: Song?, isLooping: Boolean) {}

    override fun setMusicVolume(volume: Int) {}

    override fun pauseMusic(isPaused: Boolean) {}
}
