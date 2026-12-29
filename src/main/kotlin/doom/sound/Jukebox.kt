// Ported from linuxdoom-1.10/s_sound.c (S_ChangeMusic, S_StartMusic, S_PauseSound, S_SetMusicVolume)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.sound

import doom.wad.Wad

/** What the 15 steps of the menu are worth. */
private const val VOLUME_STEP = 8

/** A song of the WAD, by its [name] without the D_, and if it begins again when it ends. */
data class Track(val name: String, val isLooping: Boolean = true)

/** The music. The game only says in each moment what should be heard: here is where it is seen if it changes. */
class Jukebox(private val wad: Wad, private val output: SoundOutput) {
    /** snd_MusicVolume, from 0 to 15. */
    var volume = 8
        set(value) {
            field = value
            output.setMusicVolume(value * VOLUME_STEP)
        }

    /** mus_playing. */
    var current: Track? = null
        private set

    /** mus_paused. */
    var isPaused = false
        set(value) {
            if (field != value) output.pauseMusic(value)
            field = value
        }

    /** S_ChangeMusic: the one that is already heard goes on, and one that is not in the WAD is only silence. */
    fun play(track: Track) {
        if (track.name == current?.name) return

        current = track
        output.play(wad.find("D_${track.name}")?.let(Song::read), track.isLooping)
    }
}
