package doom

import doom.app.Arguments
import doom.app.TicClock
import doom.app.versionText
import doom.game.Doom
import doom.game.MapName
import doom.game.Stage
import doom.game.title
import doom.math.toFixed
import doom.platform.Window
import doom.platform.toImage
import doom.play.Level
import doom.play.PLAYER_1_START
import doom.play.Rules
import doom.play.Skill
import doom.play.buildLevel
import doom.play.subSectorAt
import doom.render.Renderer
import doom.render.Viewport
import doom.render.tint
import doom.ui.AutomapPainter
import doom.ui.Font
import doom.ui.Hud
import doom.ui.MenuPainter
import doom.ui.StatusBar
import doom.video.Palette
import doom.video.Patch
import doom.video.Screen
import doom.wad.MapData
import doom.wad.Wad
import java.nio.file.NoSuchFileException
import javax.imageio.ImageIO
import kotlin.io.path.Path

private const val DEFAULT_IWAD = "wads/doom1.wad"

/** Starts the port. It grows lesson by lesson, as d_main.c and i_main.c are ported (docs/ROADMAP.md). */
fun main(args: Array<String>) {
    val arguments = Arguments(args.toList())
    println("DOOM v${versionText()} (Kotlin port)")

    val files = listOf(arguments["-iwad"] ?: DEFAULT_IWAD) + arguments.list("-file")
    val wad = files.map(::openFile).reduce(Wad::plus)
    println("${wad.lumps.size} lumps")

    // Only -playdemo is in the original
    val map = arguments["-map"]
    val picture = arguments["-picture"]
    val walk = arguments["-walk"]
    val demo = arguments["-playdemo"]

    when {
        "-lumps" in arguments -> for ([index, lump] in wad.lumps.withIndex()) println("$index: $lump")
        map != null -> println(describe(buildLevel(MapData.read(wad, map))))
        picture != null -> savePicture(wad, picture)
        walk != null -> start(wad) { play(mapNamed(walk), rulesOf(arguments)) }
        "-skill" in arguments -> start(wad) { play(rules = rulesOf(arguments)) }
        demo != null -> start(wad) { require(playDemo(demo)) { "not a demo that can be played: $demo" } }
        else -> start(wad)
    }
}

private fun mapNamed(name: String): MapName =
    requireNotNull(MapName.parse(name)) { "not the name of a map: $name" }

/** The part of D_DoomMain for `-skill`, from 1 to 5, `-nomonsters`, `-fast` and `-respawn`. */
private fun rulesOf(arguments: Arguments) =
    Rules(
        skill = arguments.number("-skill")?.let { Skill.entries.getOrNull(it - 1) } ?: Skill.MEDIUM,
        hasMonsters = "-nomonsters" !in arguments,
        wantsSpeed = "-fast" in arguments,
        wantsReturns = "-respawn" in arguments,
    )

/** D_DoomLoop: from the [first] thing that it has to do, until somebody wants to quit. */
private fun start(wad: Wad, first: Doom.() -> Unit = {}) {
    val display = Display(wad)
    val doom = Doom(wad, display.renderer.textures::heightOf).apply(first)
    val clock = TicClock()

    Window("DOOM").use { window ->
        while (!doom.isOver) {
            val tic = clock.tics()

            for (event in window.events()) doom.handle(event)
            doom.tick()
            display.tick(doom.stage)
            window.show(display.screen, display.draw(doom))

            while (clock.tics() == tic) Thread.sleep(1)
        }
    }
}

/** All that draws something, and the [screen] where it does it. */
private class Display(wad: Wad) {
    val screen = Screen()
    val renderer = Renderer(wad, Viewport(Screen.WIDTH, StatusBar.TOP))
    private val automapPainter = AutomapPainter(wad)
    private val statusBar = StatusBar(wad)
    private val hud = Hud(Font(wad))
    private val menuPainter = MenuPainter(wad)
    private val palettes = Palette.readAll(wad["PLAYPAL"])

    fun tick(stage: Stage) {
        if (stage is Stage.InLevel) statusBar.tick(stage.game.player)
    }

    /** D_Display: draws what the program is doing, and returns its palette. */
    fun draw(doom: Doom): Palette {
        val tint =
            when (val stage = doom.stage) {
                is Stage.Page -> {
                    screen.draw(stage.picture)
                    0
                }

                is Stage.InLevel -> {
                    drawLevel(stage)
                    stage.game.player.tint
                }
            }
        menuPainter.draw(doom.menus, screen, doom.time)
        return palettes[tint]
    }

    private fun drawLevel(stage: Stage.InLevel) {
        val player = stage.game.player
        // While the automap is open, what is before the player is not marked in it
        val automap = (stage as? Stage.Play)?.automap?.takeIf { it.isOpen }
        if (automap == null) {
            renderer.draw(player, screen)
        } else {
            automapPainter.draw(automap, player, screen)
            hud.drawTitle(stage.game.map.title, screen)
        }

        statusBar.draw(player, screen)
        hud.draw(player, screen)
    }
}

/** As in the original, a file that is not there is only reported. */
private fun openFile(name: String): Wad =
    try {
        Wad.read(Path(name)).also { println(" adding $name") }
    } catch (_: NoSuchFileException) {
        println(" couldn't open $name")
        Wad(emptyList())
    }

private fun describe(level: Level): String {
    (val x, val y) = level.things.first { it.type == PLAYER_1_START }
    val room = level.bsp.subSectorAt(x.toFixed(), y.toFixed()).sector

    return """
    ${level.name}
      ${level.things.size} things
      ${level.lines.size} lines, ${level.lines.count { it.left == null }} of them with one side
      ${level.sectors.size} sectors
      the player starts at ($x, $y), in a sector with ${room.lines.size} lines,
      with the floor at ${room.floorHeight.toInt()} and the ceiling at ${room.ceilingHeight.toInt()}
    """
        .trimIndent()
}

private fun savePicture(wad: Wad, name: String) {
    val screen = Screen().apply { draw(Patch.read(wad[name])) }
    val palette = Palette.readAll(wad["PLAYPAL"]).first()
    val file = Path("build", "${name.lowercase()}.png").toFile()

    ImageIO.write(screen.toImage(palette), "png", file)
    println("Saved $file")
}
