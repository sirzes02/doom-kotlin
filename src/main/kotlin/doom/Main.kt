package doom

import doom.app.Arguments
import doom.app.versionText
import doom.platform.toImage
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

    // Not in the original: shows what the files hold
    if ("-lumps" in arguments) {
        for ([index, lump] in wad.lumps.withIndex()) println("$index: $lump")
    }

    arguments["-map"]?.let { println(describe(MapData.read(wad, it))) }
    arguments["-picture"]?.let { savePicture(wad, it) }
}

/** As in the original, a file that is not there is only reported. */
private fun openFile(name: String): Wad =
    try {
        Wad.read(Path(name)).also { println(" adding $name") }
    } catch (_: NoSuchFileException) {
        println(" couldn't open $name")
        Wad(emptyList())
    }

private fun describe(map: MapData): String =
    """
    ${map.name}
      ${map.things.size} things
      ${map.lines.size} lines, ${map.lines.count { it.left == null }} of them with one side
      ${map.sectors.size} sectors
      ${map.nodes.size} nodes and ${map.subSectors.size} subsectors
    """
        .trimIndent()

private fun savePicture(wad: Wad, name: String) {
    val screen = Screen().apply { draw(Patch.read(wad[name])) }
    var palette = Palette.readAll(wad["PLAYPAL"]).first()
    val file = Path("build", "${name.lowercase()}.png").toFile()

    ImageIO.write(screen.toImage(palette), "png", file)
    println("Saved $file")
}
