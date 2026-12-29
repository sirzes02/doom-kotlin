package doom

import doom.app.Arguments
import doom.app.Event
import doom.app.TicClock
import doom.app.versionText
import doom.game.Doom
import doom.game.Edition
import doom.game.MapName
import doom.game.SaveSlots
import doom.game.Settings
import doom.math.toFixed
import doom.platform.Speakers
import doom.platform.Window
import doom.platform.toImage
import doom.play.Level
import doom.play.PLAYER_1_START
import doom.play.Rules
import doom.play.Skill
import doom.play.buildLevel
import doom.play.subSectorAt
import doom.sound.NoSound
import doom.video.Palette
import doom.video.Patch
import doom.video.Screen
import doom.wad.MapData
import doom.wad.Wad
import java.nio.file.NoSuchFileException
import javax.imageio.ImageIO
import kotlin.io.path.Path
import kotlin.io.path.exists
import kotlin.io.path.name
import kotlin.io.path.writeBytes

private const val DEFAULT_IWAD = "wads/doom1.wad"

/** Where the saved games and the settings are, from the folder where the program begins. */
private const val SAVES = "saves"

/** Starts the port: the parts of D_DoomMain that are not in the other files (d_main.c, i_main.c). */
fun main(args: Array<String>) {
    val arguments = Arguments(args.toList())
    println("DOOM v${versionText()} (Kotlin port)")

    // A demo can also be a file
    val demoFiles = listOfNotNull(arguments["-playdemo"], arguments["-timedemo"]).map { "$it.lmp" }
    val files =
        listOf(arguments["-iwad"] ?: DEFAULT_IWAD) + arguments.list("-file") + demoFiles.filter { Path(it).exists() }
    val wad = files.map(::openFile).reduce(Wad::plus)
    println("${wad.lumps.size} lumps")

    // These are not in the original
    val map = arguments["-map"]
    val picture = arguments["-picture"]
    when {
        "-lumps" in arguments -> for ([index, lump] in wad.lumps.withIndex()) println("$index: $lump")
        map != null -> println(describe(buildLevel(MapData.read(wad, map))))
        picture != null -> savePicture(wad, picture)
        else -> play(wad, arguments)
    }
}

/** Plays until somebody wants to quit, with the settings and the sound ready. */
private fun play(wad: Wad, arguments: Arguments) {
    val settingsFile = arguments["-config"]?.let(::Path) ?: Path(SAVES, "doom.cfg")
    val settings = Settings().apply { load(settingsFile) }
    val display = Display(wad, settings)
    val sound = if ("-nosound" in arguments) NoSound else Speakers.open()
    val doom =
        Doom(
            wad,
            settings,
            SaveSlots(Path(SAVES)),
            sound,
            // Without a number, almost twice as fast
            turbo = if ("-turbo" in arguments) arguments.number("-turbo") ?: 200 else 100,
            display.renderer.textures::heightOf,
        )
    doom.begin(arguments, Edition.of(wad))

    try {
        Window("DOOM", hasMouse = "-grabmouse" in arguments).use { window ->
            if ("-timedemo" in arguments) time(doom, display, window) else run(doom, display, window)
        }
    } finally {
        (sound as? AutoCloseable)?.close()
    }

    settings.save(settingsFile)
    val name = arguments["-record"]
    if (name != null) saveDemo(doom, "$name.lmp")
}

/** What the program begins with. If nothing is asked for, the title. */
private fun Doom.begin(arguments: Arguments, edition: Edition) {
    val demo = arguments["-playdemo"] ?: arguments["-timedemo"]
    val slot = arguments.number("-loadgame")
    val map = mapOf(arguments, edition)
    val rules = rulesOf(arguments)

    when {
        demo != null ->
            require(playDemo(Path(demo).name, isSingle = true)) { "not a demo that can be played: $demo" }

        slot != null -> require(load(slot)) { "not a game that can go on: $slot" }
        "-record" in arguments -> if (map != null) record(map, rules) else record(rules = rules)
        map != null -> play(map, rules)
        "-skill" in arguments -> play(rules = rules)
    }
}

/** The map of `-warp 1 3` (`-warp 3` in DOOM II), of `-episode 1`, or of `-walk E1M3`, that is not in the original. */
private fun mapOf(arguments: Arguments, edition: Edition): MapName? {
    arguments["-walk"]?.let { name ->
        return requireNotNull(MapName.parse(name)) { "not the name of a map: $name" }
    }

    val numbers = arguments.list("-warp").mapNotNull { it.toIntOrNull() }
    val episode = arguments.number("-episode")
    return when {
        edition == Edition.COMMERCIAL -> numbers.firstOrNull()?.let { MapName.Numbered(it) }
        numbers.size >= 2 -> MapName.InEpisode(numbers[0], numbers[1])
        episode != null -> MapName.InEpisode(episode, number = 1)
        else -> null
    }
}

/** The rules of `-skill`, from 1 to 5, `-nomonsters`, `-fast` and `-respawn`. */
private fun rulesOf(arguments: Arguments) =
    Rules(
        skill = arguments.number("-skill")?.let { Skill.entries.getOrNull(it - 1) } ?: Skill.MEDIUM,
        hasMonsters = "-nomonsters" !in arguments,
        wantsSpeed = "-fast" in arguments,
        wantsReturns = "-respawn" in arguments,
    )

/** D_DoomLoop: a turn in each tic. While the screen melts nothing else moves, and the keys wait. */
private fun run(doom: Doom, display: Display, window: Window) {
    val clock = TicClock()

    while (!doom.isOver) {
        val tic = clock.tics()

        if (!display.isWiping) {
            for (event in window.events()) doom.handle(event)
            doom.tick()
            display.tick(doom.stage)
        }
        display.draw(doom)
        window.show(display.screen, display.palette)

        while (clock.tics() == tic) Thread.sleep(1)
    }
}

/** timingdemo: plays a demo as fast as it can, and says how long it took. */
private fun time(doom: Doom, display: Display, window: Window) {
    val clock = TicClock()
    while (!doom.isOver && Event.Quit !in window.events()) {
        doom.tick()
        display.tick(doom.stage)
        display.draw(doom)
        window.show(display.screen, display.palette)
    }
    println("timed ${doom.time} gametics in ${clock.tics()} realtics")
}

private fun saveDemo(doom: Doom, name: String) {
    val demo = doom.recording ?: return
    Path(name).writeBytes(demo.toBytes())
    println("Demo $name recorded")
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
