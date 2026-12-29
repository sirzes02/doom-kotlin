// Ported from linuxdoom-1.10/f_finale.c (F_StartFinale, F_Ticker, F_Responder, F_BunnyScroll)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.Event
import doom.game.Edition
import doom.game.MapName
import doom.play.Command
import doom.sound.Sound
import doom.sound.Track

/** TEXTSPEED: the tics of each letter. */
private const val LETTER_TICS = 3

/** The tics before the first letter. */
private const val FIRST_LETTER = 10

/** TEXTWAIT: how long the whole text is seen. */
private const val TEXT_WAIT = 250

/** From here on, in DOOM II, a button leaves the text. */
private const val SKIP_TICS = 50

/** The pictures of the third episode begin to move after a while, a pixel every two tics. */
private const val SCROLL_START = 230

/** When the end is written there, and when it is shot, a bit more every few tics. */
private const val END_START = 1130
private const val SHOTS_START = 1180
private const val SHOT_TICS = 5
private const val LAST_SHOT = 6

/** What is seen at the end of a part of the story, or of all of it, after the [map] where it happens. */
class Finale(
    private val chapter: Chapter,
    private val map: MapName,
    private val edition: Edition,
    private val onSound: (Sound) -> Unit = {},
) {
    /** What there is on the screen now. */
    sealed interface Scene {
        /** The part of a [text] that is already written. */
        data class Story(val flat: String, val text: String) : Scene

        data class Page(val picture: String) : Scene

        /** Two pictures side by side, and how much of the first one is out of sight. Over them, maybe an [end]. */
        data class Panorama(val scrolled: Int, val end: String?) : Scene

        /** All those of the game, one by one. */
        class Parade(val cast: Cast) : Scene
    }

    /** finalestage. Each time that it changes, the screen melts. */
    enum class Phase {
        STORY,
        PICTURE,
        CAST,
    }

    var phase = Phase.STORY
        private set

    /** finalecount: the tics of this phase. */
    private var time = 0

    private var cast = Cast(onSound)

    /** If it is time for the next level. The end of an episode stays there for ever. */
    var isOver = false
        private set

    /** What should be heard. */
    val track: Track
        get() =
            when {
                phase == Phase.CAST -> Track("EVIL")
                map is MapName.Numbered -> Track("READ_M")
                phase == Phase.PICTURE && isPanorama -> Track("BUNNY", isLooping = false)
                else -> Track("VICTOR")
            }

    private val isPanorama: Boolean
        get() = (map as? MapName.InEpisode)?.episode == 3

    /** F_Drawer, without drawing anything. */
    val scene: Scene
        get() =
            when (phase) {
                Phase.STORY -> {
                    val letters = (time - FIRST_LETTER).coerceAtLeast(0) / LETTER_TICS
                    Scene.Story(chapter.flat, chapter.text.take(letters))
                }

                Phase.PICTURE -> pictureOf((map as? MapName.InEpisode)?.episode)
                Phase.CAST -> Scene.Parade(cast)
            }

    private fun pictureOf(episode: Int?): Scene =
        when (episode) {
            2 -> Scene.Page("VICTORY2")
            3 -> Scene.Panorama(scrolled = 320 - ((time - SCROLL_START) / 2).coerceIn(0, 320), endAt(time))
            4 -> Scene.Page("ENDPIC")
            else -> Scene.Page(if (edition == Edition.RETAIL) "CREDIT" else "HELP2")
        }

    private fun endAt(time: Int): String? =
        if (time < END_START) null else "END${((time - SHOTS_START) / SHOT_TICS).coerceIn(0, LAST_SHOT)}"

    /** F_Ticker: the [command] of the player is only for its buttons. */
    fun tick(command: Command) {
        val isPressing = command.isShooting || command.isUsing || command.weapon != null
        if (map is MapName.Numbered && time > SKIP_TICS && isPressing) leaveStory()

        time++
        when (phase) {
            Phase.CAST -> cast.tick()
            Phase.STORY -> if (map is MapName.InEpisode && time > textTics) showPicture()
            Phase.PICTURE -> if (isPanorama && endAt(time) != endAt(time - 1) && time > SHOTS_START) shoot()
        }
    }

    private val textTics: Int
        get() = chapter.text.length * LETTER_TICS + TEXT_WAIT

    /** After the last map there is no next one, but all the monsters come to say goodbye. */
    private fun leaveStory() {
        if (map.isLast) {
            phase = Phase.CAST
            cast = Cast(onSound)
        } else {
            isOver = true
        }
    }

    private fun showPicture() {
        phase = Phase.PICTURE
        time = 0
    }

    private fun shoot() = onSound(Sound.PISTOL)

    /** F_Responder: tells if the event was for it. Any key kills the one who is on the screen. */
    fun handle(event: Event): Boolean {
        if (phase != Phase.CAST || event !is Event.KeyDown) return false

        cast.kill()
        return true
    }
}
