package doom.ui

import doom.app.Event
import doom.app.Key
import doom.math.Angle
import doom.math.Point
import doom.math.toFixed
import doom.play.Power
import doom.play.World
import doom.play.buildLevel
import doom.play.togglePower
import doom.play.tryMove
import doom.testsupport.solidBytes
import doom.testsupport.twoRooms
import doom.video.Screen
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The floor of the second room is higher. */
@Tag("ui")
class AutomapPainterTest {
    private val numbers = List(10) { Lump("AMMNUM$it", ByteBuffer.wrap(solidBytes(3, 5, 50 + it))) }
    private val painter = AutomapPainter(Wad(numbers))
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(32.toFixed(), 32.toFixed(), Angle.ZERO)
    private val automap = Automap { player }.apply {
        handle(Event.KeyDown(Key.TAB))
        handle(Event.KeyDown(Key('0')))
    }

    private fun draw() = Screen().also { painter.draw(automap, player, it) }

    /** The color of a place of the map. */
    private fun Screen.colorAt(x: Int, y: Int): Int {
        val [column, row] = automap.pixelOf(Point(x.toFixed(), y.toFixed()))
        return this[column, row]
    }

    /** The left wall, and the line between both rooms. */
    private fun Screen.walls(): List<Int> = listOf(colorAt(0, 50), colorAt(64, 50))

    @Test
    fun `only the lines that were seen are there`() {
        assertEquals(listOf(0, 0), draw().walls())

        for (line in world.level.lines) line.markAsMapped()
        assertEquals(listOf(176, 64), draw().walls())
    }

    @Test
    fun `the computer map shows the others in gray`() {
        player.togglePower(Power.COMPUTER_MAP)
        assertEquals(listOf(99, 99), draw().walls())

        world.level.lines.first().markAsMapped()
        assertEquals(listOf(176, 99), draw().walls())
    }

    @Test
    fun `the cheat shows all of it, and then the things`() {
        world.level.sectors[1].things.clear()
        automap.showMore()
        assertEquals(listOf(176, 64), draw().walls())
        assertTrue(112.toByte() !in draw().pixels)

        automap.showMore()
        assertTrue(112.toByte() in draw().pixels)
        automap.showMore()
        assertEquals(listOf(0, 0), draw().walls())
    }

    @Test
    fun `the player is an arrow`() {
        val screen = draw()
        assertEquals(listOf(209, 209, 0), listOf(25, 45, 60).map { screen.colorAt(it, 32) })
    }

    @Test
    fun `the grid is that of the block map`() {
        player.thing.tryMove(100.toFixed(), 32.toFixed())
        automap.tick()
        automap.handle(Event.KeyDown(Key('g')))
        assertEquals(104, draw().colorAt(120, 50))
        assertEquals(0, draw().colorAt(110, 50))
    }

    @Test
    fun `a mark is a number`() {
        automap.handle(Event.KeyDown(Key('m')))
        val [x, y] = automap.pixelOf(automap.marks.getValue(0))
        assertEquals(50, draw()[x + 1, y + 1])
    }

    @Test
    fun `it leaves the status bar alone`() {
        val screen = Screen().apply { pixels.fill(7) }
        painter.draw(automap, player, screen)
        assertEquals(listOf(0, 7), listOf(167, 168).map { screen[0, it] })
    }
}
