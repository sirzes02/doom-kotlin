// Ported from linuxdoom-1.10/d_main.c (D_DoomLoop, D_DoAdvanceDemo, D_StartTitle), g_game.c (G_DoSaveGame,
// G_DoLoadGame, G_RecordDemo, G_CheckDemoStatus) and m_menu.c (M_QuitResponse)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.Event
import doom.play.Rules
import doom.play.SoundSource
import doom.sound.Jukebox
import doom.sound.NoSound
import doom.sound.Sound
import doom.sound.SoundEffects
import doom.sound.SoundOutput
import doom.sound.Track
import doom.ui.MenuPanel
import doom.video.Patch
import doom.wad.Wad
import kotlin.io.path.Path

/** The tics that the title is seen, the same in DOOM II, and those of the other pages. */
private const val TITLE_TICS = 170
private const val LONG_TITLE_TICS = 385
private const val PAGE_TICS = 200

/** The tics that the last sound has to be heard: a second and a half. */
private const val FAREWELL_TICS = 53

/** quitsounds and quitsounds2: the last thing that is heard. */
private val LAST_SOUNDS =
    listOf(
        Sound.PLDETH,
        Sound.DMPAIN,
        Sound.POPAIN,
        Sound.SLOP,
        Sound.TELEPT,
        Sound.POSIT1,
        Sound.POSIT3,
        Sound.SGTATK,
    )
private val COMMERCIAL_LAST_SOUNDS =
    listOf(
        Sound.VILACT,
        Sound.GETPOW,
        Sound.BOSCUB,
        Sound.SLOP,
        Sound.SKESWG,
        Sound.KNTDTH,
        Sound.BSPACT,
        Sound.SGTATK,
    )

/** The whole program, without its window: goes from one [stage] to the next. */
class Doom(
    private val wad: Wad,
    val settings: Settings = Settings(),
    internal val saves: SaveSlots = SaveSlots(Path("saves")),
    output: SoundOutput = NoSound,
    /** The speed of the player, compared with the usual one. */
    private val turbo: Int = 100,
    private val textureHeight: (String?) -> Int,
) {
    private val edition = Edition.of(wad)
    private val effects = SoundEffects(wad, output, settings.soundChannels)
    private val jukebox = Jukebox(wad, output)

    /** demosequence. */
    private var titles = titleStages().iterator()

    var stage: Stage = titles.next()
        private set(value) {
            effects.stopAll()
            (value as? Stage.InLevel)?.game?.run {
                onSound = ::play
                onLevelStart = effects::stopAll
            }
            field = value
        }

    /** gametic: the tics since the program began. */
    var time = 0
        private set

    /** If it is time to close the window. */
    var isOver = false
        private set

    /** What is left of the last sound, once the player wants to leave. */
    private var farewell: Int? = null

    /** singledemo: the only thing to do is to play this demo. */
    private var isSingleDemo = false

    val menus: MenuPanel = doomMenus(edition).also { it.onSound = { sound -> play(sound) } }

    init {
        updateSound()
    }

    private fun play(sound: Sound, source: SoundSource? = null) =
        effects.play(sound, source, (stage as? Stage.InLevel)?.game?.player?.thing)

    /** G_DeferedInitNew: leaves what is being done and starts a game. */
    fun play(map: MapName = firstMap(), rules: Rules = Rules()) {
        begin(newGame(map, rules))
    }

    /** G_RecordDemo: the same, and what the player does can be asked for later, in [recording]. */
    fun record(map: MapName = firstMap(), rules: Rules = Rules()) {
        val recorded = begin(newGame(map, rules), isRecorded = true)
        takeRecording = { Demo(map, rules, recorded.commands) }
    }

    private var takeRecording: (() -> Demo)? = null

    /** What has been recorded until now, or null if nobody asked for it. */
    val recording: Demo?
        get() = takeRecording?.invoke()

    private fun newGame(map: MapName, rules: Rules) = Game(wad, map, rules, textureHeight = textureHeight)

    private fun begin(game: Game, isRecorded: Boolean = false): Stage.Play {
        val controls = Controls(turbo) { settings.mouseSensitivity }
        return Stage.Play(game, controls, isRecorded).also { stage = it }
    }

    /** G_DeferedPlayDemo: tells if there is a demo with that name that can be played. */
    fun playDemo(name: String, isSingle: Boolean = false): Boolean {
        stage = playbackOf(name) ?: return false
        isSingleDemo = isSingle
        return true
    }

    /** D_StartTitle: leaves what is being done and shows the title from the beginning. */
    fun showTitles() {
        titles = titleStages().iterator()
        stage = titles.next()
    }

    /** G_DoSaveGame: tells if the game could be saved. It is only possible in the middle of a level. */
    internal fun save(slot: Int, description: String): Boolean {
        val game = (stage as? Stage.Play)?.game?.takeIf { it.isInLevel } ?: return false
        if (!saves.write(slot, SavedGame(description, game))) return false

        saves.refresh()
        game.player.tell("game saved.")
        return true
    }

    /** G_DoLoadGame: tells if there is a game there that can go on. */
    fun load(slot: Int): Boolean {
        val game = saves.read(slot)?.resume(wad, textureHeight) ?: return false
        begin(game)
        return true
    }

    /** I_Quit. */
    fun quit() {
        isOver = true
    }

    /** M_QuitResponse: says goodbye with a sound, and then quits. */
    internal fun sayGoodbye() {
        val sounds = if (edition == Edition.COMMERCIAL) COMMERCIAL_LAST_SOUNDS else LAST_SOUNDS
        play(sounds[time / 4 % sounds.size])
        farewell = FAREWELL_TICS
    }

    /** D_ProcessEvents: first the menus, and then the game. In the title and in the demos, any key opens the menus. */
    fun handle(event: Event) {
        when {
            event == Event.Quit -> quit()
            menus.handle(event) -> {}
            stage !is Stage.Play && event is Event.KeyDown -> menus.open()
            else -> stage.handle(event)
        }
    }

    /** What ended in the last tic changes before anything moves. */
    fun tick() {
        farewell?.let {
            farewell = it - 1
            if (it <= 1) quit()
            return
        }

        time++
        if (!isStopped()) {
            if (stage.isOver) goOn()
            stage.tick()
        }
        updateSound()
    }

    /** G_CheckDemoStatus and D_AdvanceDemo. */
    private fun goOn() {
        if (isSingleDemo && stage is Stage.Playback) quit()
        stage = titles.next()
    }

    /** S_UpdateSounds, and what the menus may have changed. */
    private fun updateSound() {
        effects.volume = settings.soundVolume
        effects.update((stage as? Stage.InLevel)?.game?.player?.thing)

        if (jukebox.volume != settings.musicVolume) jukebox.volume = settings.musicVolume
        stage.track?.let(jukebox::play)
        jukebox.isPaused = (stage as? Stage.Play)?.isPaused == true
    }

    /** The beginning of P_Ticker: the menus stop the game, but not before its first tic, so that there is a view. */
    private fun isStopped(): Boolean {
        val game = (stage as? Stage.Play)?.game ?: return false
        return menus.isOpen && game.world.time > 0 && game.isInLevel
    }

    private fun firstMap(): MapName =
        if (edition == Edition.COMMERCIAL) MapName.Numbered(1) else MapName.InEpisode(episode = 1, number = 1)

    /** D_DoAdvanceDemo: pages and demos by turns, for ever. */
    private fun titleStages(): Sequence<Stage> = sequence {
        val titleTics = if (edition == Edition.COMMERCIAL) LONG_TITLE_TICS else TITLE_TICS

        while (true) {
            yieldPage("TITLEPIC", titleTics, edition.titleTrack)
            yieldDemo("DEMO1")
            yieldPage("CREDIT", PAGE_TICS)
            yieldDemo("DEMO2")
            when (edition) {
                Edition.COMMERCIAL -> yieldPage("TITLEPIC", titleTics, edition.titleTrack)
                Edition.RETAIL -> yieldPage("CREDIT", PAGE_TICS)
                else -> yieldPage("HELP2", PAGE_TICS)
            }
            yieldDemo("DEMO3")
            if (edition == Edition.RETAIL) yieldDemo("DEMO4")
        }
    }

    private suspend fun SequenceScope<Stage>.yieldPage(name: String, tics: Int, track: Track? = null) =
        yield(Stage.Page(Patch.read(wad[name]), tics, track))

    /** One that is not there, or that cannot be played, is left out. */
    private suspend fun SequenceScope<Stage>.yieldDemo(name: String) {
        playbackOf(name)?.let { yield(it) }
    }

    /** G_DoPlayDemo. */
    private fun playbackOf(name: String): Stage? {
        val demo = wad.find(name)?.let { Demo.read(it, edition) } ?: return null
        return Stage.Playback(newGame(demo.map, demo.rules), demo.commands)
    }
}
