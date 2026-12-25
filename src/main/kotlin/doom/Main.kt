package doom

import doom.app.Arguments
import doom.app.Event
import doom.app.Key
import doom.app.TicClock
import doom.app.versionText
import doom.math.toFixed
import doom.platform.Window
import doom.platform.toImage
import doom.play.Level
import doom.play.buildLevel
import doom.play.subSectorAt
import doom.video.Palette
import doom.video.Patch
import doom.video.Screen
import doom.wad.MapData
import doom.wad.Wad
import java.nio.file.NoSuchFileException
import javax.imageio.ImageIO
import kotlin.io.path.Path

private const val DEFAULT_IWAD = "wads/doom1.wad"

/** The type of the thing that marks where the first player starts. */
private const val PLAYER_1_START = 1

/** Starts the port. It grows lesson by lesson, as d_main.c and i_main.c are ported (docs/ROADMAP.md). */
fun main(args: Array<String>) {
    val arguments = Arguments(args.toList())
    println("DOOM v${versionText()} (Kotlin port)")

    val files = listOf(arguments["-iwad"] ?: DEFAULT_IWAD) + arguments.list("-file")
    val wad = files.map(::openFile).reduce(Wad::plus)
    println("${wad.lumps.size} lumps")

    // Only the last one is in the original: the others show what the files hold
    val map = arguments["-map"]
    val picture = arguments["-picture"]
    when {
        "-lumps" in arguments -> for ([index, lump] in wad.lumps.withIndex()) println("$index: $lump")
        map != null -> println(describe(buildLevel(MapData.read(wad, map))))
        picture != null -> savePicture(wad, picture)
        else -> play(wad)
    }
}

/** D_DoomLoop, which for now only turns the pages of the title with the left and right arrows. */
private fun play(wad: Wad) {
    val pages = listOf("TITLEPIC", "CREDIT", "HELP1", "HELP2").mapNotNull { wad.find(it) }.map { Patch.read(it) }
    val palette = Palette.readAll(wad["PLAYPAL"]).first()
    val screen = Screen()
    val clock = TicClock()
    var page = 0

    Window("DOOM").use { window ->
        while (true) {
            val tic = clock.tics()

            for (event in window.events()) {
                when (event) {
                    is Event.KeyDown ->
                        when (event.key) {
                            Key.ESCAPE -> return
                            Key.LEFT -> page--
                            Key.RIGHT -> page++
                        }

                    is Event.KeyUp -> {}
                    Event.Quit -> return
                }
            }

            screen.draw(pages[page.mod(pages.size)])
            window.show(screen, palette)

            while (clock.tics() == tic) Thread.sleep(1)
        }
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
