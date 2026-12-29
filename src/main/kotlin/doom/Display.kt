// Ported from linuxdoom-1.10/d_main.c (D_Display)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom

import doom.game.Doom
import doom.game.Settings
import doom.game.Stage
import doom.game.title
import doom.play.Player
import doom.render.Renderer
import doom.render.Viewport
import doom.render.tint
import doom.ui.AutomapPainter
import doom.ui.FinalePainter
import doom.ui.Font
import doom.ui.Hud
import doom.ui.IntermissionPainter
import doom.ui.MenuPainter
import doom.ui.StatusBar
import doom.ui.ViewBorder
import doom.ui.Wipe
import doom.video.Palette
import doom.video.Pictures
import doom.video.Screen
import doom.wad.Wad

/** What the picture of the pause measures, and how far it is from the top of the view. */
private const val PAUSE_WIDTH = 68
private const val PAUSE_Y = 4

/** All that draws something, and the [screen] where it does it. */
class Display(wad: Wad, private val settings: Settings) {
    val screen = Screen()

    /** The colors of the last picture. */
    var palette: Palette
        private set

    val renderer = Renderer(wad, Viewport.ofSize(settings.viewSize))
    private var viewSize = settings.viewSize

    private val font = Font(wad)
    private val pictures = Pictures(wad)
    private val border = ViewBorder(wad)
    private val automapPainter = AutomapPainter(wad)
    private val statusBar = StatusBar(wad)
    private val hud = Hud(font)
    private val intermissionPainter = IntermissionPainter(wad)
    private val finalePainter = FinalePainter(wad, font)
    private val menuPainter = MenuPainter(wad)

    /** For each brightness, all the palettes. */
    private val palettes = List(Palette.MAX_BRIGHTNESS + 1) { lazy { Palette.readAll(wad["PLAYPAL"], it) } }

    init {
        palette = palettes[settings.brightness].value.first()
    }

    /** The last picture melts, and the game waits until it ends. */
    private var wipe: Wipe? = null
    val isWiping: Boolean
        get() = wipe != null

    /** wipegamestate: what was seen in the last picture. */
    private var scene: Any = Stage.Page::class

    /** What is seen: if it is not the same as before, the screen melts. Each level is another one, and also its end. */
    private fun sceneOf(stage: Stage): Any =
        when (stage) {
            // From a page to the next, nothing melts
            is Stage.Page -> Stage.Page::class
            is Stage.InLevel -> {
                val game = stage.game
                game.finale?.let { it to it.phase } ?: game.intermission ?: game.world
            }
        }

    fun tick(stage: Stage) {
        if (stage is Stage.InLevel && stage.game.isInLevel) statusBar.tick(stage.game.player)
    }

    /** D_Display: draws what the program is doing, or the next moment of the wipe. */
    fun draw(doom: Doom) {
        val melting = wipe
        if (melting == null) drawScene(doom.stage) else melt(melting)
        menuPainter.draw(doom.menus, screen, doom.time)
    }

    private fun drawScene(stage: Stage) {
        val next = sceneOf(stage)
        val before = if (next == scene) null else screen.pixels.copyOf()
        scene = next

        val tint = draw(stage)
        palette = palettes[settings.brightness].value[tint]
        if (before != null) wipe = Wipe(before, screen.pixels.copyOf()).also(::melt)
    }

    private fun melt(wipe: Wipe) {
        wipe.tick()
        wipe.draw(screen)
        if (wipe.isOver) this.wipe = null
    }

    /** Returns the number of the palette. */
    private fun draw(stage: Stage): Int {
        when (stage) {
            is Stage.Page -> screen.draw(stage.picture)
            is Stage.InLevel -> {
                val game = stage.game
                val finale = game.finale
                val intermission = game.intermission
                when {
                    finale != null -> finalePainter.draw(finale.scene, screen)
                    intermission != null -> intermissionPainter.draw(intermission, screen)
                    else -> {
                        drawLevel(stage)
                        return game.player.tint
                    }
                }
            }
        }
        return 0
    }

    private fun drawLevel(stage: Stage.InLevel) {
        val player = stage.game.player
        // While the automap is open, what is before the player is not marked in it
        val automap = (stage as? Stage.Play)?.automap?.takeIf { it.isOpen }
        if (automap == null) {
            drawView(player)
        } else {
            automapPainter.draw(automap, player, screen)
            hud.drawTitle(stage.game.map.title, screen)
        }

        // The biggest view leaves no room for it
        if (automap != null || renderer.viewport.height < Screen.HEIGHT) statusBar.draw(player, screen)
        hud.draw(player, screen, settings.showsMessages)

        if ((stage as? Stage.Play)?.isPaused == true) {
            val top = if (automap == null) renderer.viewport.top else 0
            screen.draw(pictures["M_PAUSE"], (Screen.WIDTH - PAUSE_WIDTH) / 2, top + PAUSE_Y)
        }
    }

    private fun drawView(player: Player) {
        // R_ExecuteSetViewSize
        if (viewSize != settings.viewSize) {
            viewSize = settings.viewSize
            renderer.viewport = Viewport.ofSize(viewSize)
        }
        border.draw(renderer.viewport, screen)
        renderer.draw(player, screen)
    }
}
