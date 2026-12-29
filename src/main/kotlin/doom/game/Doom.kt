// Ported from linuxdoom-1.10/d_main.c (D_DoomLoop, D_DoAdvanceDemo, D_StartTitle)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.Event
import doom.app.Key
import doom.play.Rules
import doom.video.Patch
import doom.wad.Wad

/** The tics that the title is seen, the same in DOOM II, and those of the other pages. */
private const val TITLE_TICS = 170
private const val LONG_TITLE_TICS = 385
private const val PAGE_TICS = 200

/** The whole program, without its window: goes from one [stage] to the next. */
class Doom(private val wad: Wad, private val textureHeight: (String?) -> Int) {
    private val edition = Edition.of(wad)

    /** demosequence. */
    private val titles = titleStages().iterator()

    var stage: Stage = titles.next()
        private set

    /** G_DeferedInitNew: leaves what is being done and starts a game. */
    fun play(map: MapName = firstMap(), rules: Rules = Rules()) {
        stage = Stage.Play(Game(wad, map, rules, textureHeight))
    }

    /** G_DeferedPlayDemo: tells if there is a demo with that name that can be played. */
    fun playDemo(name: String): Boolean {
        stage = playbackOf(name) ?: return false
        return true
    }

    /** Until there are menus, Enter starts a game from the title. */
    fun handle(event: Event) {
        if (stage !is Stage.Play && event == Event.KeyDown(Key.ENTER)) play() else stage.handle(event)
    }

    /** What ended in the last tic changes before anything moves. After a game, the title goes on where it was. */
    fun tick() {
        if (stage.isOver) stage = titles.next()
        stage.tick()
    }

    private fun firstMap(): MapName =
        if (edition == Edition.COMMERCIAL) MapName.Numbered(1) else MapName.InEpisode(episode = 1, number = 1)

    /** D_DoAdvanceDemo: pages and demos by turns, for ever. */
    private fun titleStages(): Sequence<Stage> = sequence {
        val titleTics = if (edition == Edition.COMMERCIAL) LONG_TITLE_TICS else TITLE_TICS

        while (true) {
            yieldPage("TITLEPIC", titleTics)
            yieldDemo("DEMO1")
            yieldPage("CREDIT", PAGE_TICS)
            yieldDemo("DEMO2")
            when (edition) {
                Edition.COMMERCIAL -> yieldPage("TITLEPIC", titleTics)
                Edition.RETAIL -> yieldPage("CREDIT", PAGE_TICS)
                else -> yieldPage("HELP2", PAGE_TICS)
            }
            yieldDemo("DEMO3")
            if (edition == Edition.RETAIL) yieldDemo("DEMO4")
        }
    }

    private suspend fun SequenceScope<Stage>.yieldPage(name: String, tics: Int) =
        yield(Stage.Page(Patch.read(wad[name]), tics))

    /** One that is not there, or that cannot be played, is left out. */
    private suspend fun SequenceScope<Stage>.yieldDemo(name: String) {
        playbackOf(name)?.let { yield(it) }
    }

    /** G_DoPlayDemo. */
    private fun playbackOf(name: String): Stage? {
        val demo = wad.find(name)?.let { Demo.read(it, edition) } ?: return null
        return Stage.Playback(Game(wad, demo.map, demo.rules, textureHeight), demo.commands)
    }
}
