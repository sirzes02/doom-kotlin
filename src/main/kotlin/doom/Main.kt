package doom

import doom.app.Arguments
import doom.app.Event
import doom.app.Key
import doom.app.TicClock
import doom.app.versionText
import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.platform.Window
import doom.platform.toImage
import doom.play.Level
import doom.play.Thing
import doom.play.ThingFlag
import doom.play.ThingType
import doom.play.World
import doom.play.buildLevel
import doom.play.push
import doom.play.shootBullet
import doom.play.spawn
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

/** The type of the thing that marks where the first player starts. */
private const val PLAYER_1_START = 1

/** VIEWHEIGHT: from the floor to the eyes of the player. */
private const val EYE_HEIGHT = 41

/** forwardmove: what the player pushes in each tic. With the friction, it ends up in 8 units per tic. */
private val WALK = Fixed(25 * 2048)

/** What it turns in a tic. */
private val TURN = Angle(0x0280_0000u)

/** The keys of each move: the arrows of the original, and WASD for the keyboards without them. */
private val FORWARD = setOf(Key.UP, Key('w'))
private val BACKWARD = setOf(Key.DOWN, Key('s'))
private val TURN_LEFT = setOf(Key.LEFT, Key('a'))
private val TURN_RIGHT = setOf(Key.RIGHT, Key('d'))

/** The tics between two shots. */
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
        walk != null -> walk(wad, startWorld(buildLevel(MapData.read(wad, walk))))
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
    if (isStarting) walk(wad, startWorld(buildLevel(MapData.read(wad, FIRST_MAP))))
}

/** Moves through a level with the arrows or WASD, until there is a player to do it. Shift goes through the walls. */
private fun walk(wad: Wad, world: World) {
    val level = world.level
    val start = level.things.first { it.type == PLAYER_1_START }
    val player = world.spawn(ThingType.PLAYER, start.x.toFixed(), start.y.toFixed())
    player.angle = Angle.ofDegrees(start.angle)

    val renderer = Renderer(wad, Viewport(Screen.WIDTH, Screen.HEIGHT))
    val held = mutableSetOf<Key>()

    everyTic(
        wad,
        onEvent = { event ->
            when (event) {
                is Event.KeyDown -> held += event.key
                is Event.KeyUp -> held -= event.key
                Event.Quit -> {}
            }
        },
        draw = { screen ->
            if (player.health > 0) player.obey(held)
            world.tick()

            val view = View(player.x, player.y, player.z + EYE_HEIGHT.toFixed(), player.angle)
            renderer.draw(level, view, screen)
        },
    )
}

/** What the player does in a tic with the keys that are [held]. */
private fun Thing.obey(held: Set<Key>) {
    if (held.any { it in TURN_LEFT }) angle += TURN
    if (held.any { it in TURN_RIGHT }) angle -= TURN
    // Until the doors open, there has to be another way
    if (Key.SHIFT in held) flags += ThingFlag.NO_CLIP else flags -= ThingFlag.NO_CLIP

    // In the air there is nothing to push against
    if (z <= floorZ) {
        if (held.any { it in FORWARD }) push(angle, WALK)
        if (held.any { it in BACKWARD }) push(angle, -WALK)
    }
    // As fast as the pistol, until there are weapons
    if (Key('f') in held && world.time % PISTOL_TICS == 0) shootBullet(isAccurate = false)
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
