package doom

import doom.app.Arguments
import doom.app.Event
import doom.app.Key
import doom.app.TicClock
import doom.app.versionText
import doom.game.Controls
import doom.game.TURN_LEFT
import doom.game.TURN_RIGHT
import doom.math.toFixed
import doom.platform.Window
import doom.platform.toImage
import doom.play.Level
import doom.play.Life
import doom.play.PLAYER_1_START
import doom.play.buildLevel
import doom.play.isGhost
import doom.play.shootBullet
import doom.play.startWorld
import doom.play.subSectorAt
import doom.render.Renderer
import doom.render.View
import doom.render.Viewport
import doom.video.Palette
import doom.video.Patch
import doom.video.Screen
import doom.wad.MapData
import doom.wad.Wad
import java.nio.file.NoSuchFileException
import javax.imageio.ImageIO
import kotlin.io.path.Path

private const val DEFAULT_IWAD = "wads/doom1.wad"

/** Where Enter leads from the title, until there are menus. */
private const val FIRST_MAP = "E1M1"

/** While it is held, the player goes through the walls: the doors do not open yet. */
private val GHOST_KEY = Key('n')

/** The tics between two shots, until there are weapons. */
private const val PISTOL_TICS = 19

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
    val walk = arguments["-walk"]

    when {
        "-lumps" in arguments -> for ([index, lump] in wad.lumps.withIndex()) println("$index: $lump")
        map != null -> println(describe(buildLevel(MapData.read(wad, map))))
        picture != null -> savePicture(wad, picture)
        walk != null -> play(wad, map = walk)
        else -> showPages(wad)
    }
}

/** The pages of the title, turned with the left and right arrows, or with A and D. Enter leads to the first map. */
private fun showPages(wad: Wad) {
    val pages = listOf("TITLEPIC", "CREDIT", "HELP1", "HELP2").mapNotNull { wad.find(it) }.map { Patch.read(it) }
    var page = 0
    var isStarting = false

    everyTic(
        wad,
        onEvent = { event ->
            if (event is Event.KeyDown && event.key in TURN_LEFT) page--
            if (event is Event.KeyDown && event.key in TURN_RIGHT) page++
            if (event == Event.KeyDown(Key.ENTER)) isStarting = true
        },
        draw = { screen -> screen.draw(pages[page.mod(pages.size)]) },
        isOver = { isStarting },
    )
    if (isStarting) play(wad, FIRST_MAP)
}

/** Plays a level from its beginning, and again after each death. */
private fun play(wad: Wad, map: String) {
    fun begin() = startWorld(buildLevel(MapData.read(wad, map)))

    val renderer = Renderer(wad, Viewport(Screen.WIDTH, Screen.HEIGHT))
    val controls = Controls()
    var world = begin()

    everyTic(
        wad,
        onEvent = controls::handle,
        draw = { screen ->
            // As in the original, dying means losing all that happened in the level
            if (world.player?.life == Life.REBORN) world = begin()

            val player = checkNotNull(world.player) { "$map has no place for the player" }
            player.command = controls.command()
            player.thing.isGhost = GHOST_KEY in controls
            if (player.life == Life.ALIVE && player.command.isShooting && world.time % PISTOL_TICS == 0) {
                player.thing.shootBullet(isAccurate = false)
            }
            world.tick()

            renderer.draw(world.level, View(player), screen)
        },
    )
}

/** D_DoomLoop: until the window is closed or Escape pressed, gives the events to the caller and shows what it draws. */
private inline fun everyTic(
    wad: Wad,
    onEvent: (Event) -> Unit,
    draw: (Screen) -> Unit,
    isOver: () -> Boolean = { false }
) {
    val palette = Palette.readAll(wad["PLAYPAL"]).first()
    val screen = Screen()
    val clock = TicClock()

    Window("DOOM").use { window ->
        while (!isOver()) {
            val tic = clock.tics()

            for (event in window.events()) {
                if (event == Event.Quit || event == Event.KeyDown(Key.ESCAPE)) return
                onEvent(event)
            }

            draw(screen)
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
