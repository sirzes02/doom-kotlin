package doom.ui

import doom.app.Event
import doom.app.Key
import doom.math.Angle
import doom.math.Fixed
import doom.math.Point
import doom.math.toFixed
import doom.play.Player
import doom.play.World
import doom.play.buildLevel
import doom.play.tryMove
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The two rooms are 128 units wide and 64 high, and so it is their width that fills the screen. */
@Tag("ui")
class AutomapTest {
    private fun playerIn(map: String): Player =
        World(buildLevel(twoRooms(name = map))).spawnPlayer(32.toFixed(), 32.toFixed(), Angle.ZERO)

    private var player = playerIn("E1M1")
    private val automap = Automap { player }

    private fun press(key: Key): Boolean = automap.handle(Event.KeyDown(key))

    private fun release(key: Key): Boolean = automap.handle(Event.KeyUp(key))

    private fun tick(count: Int = 1) = repeat(count) { automap.tick() }

    private val width: Int
        get() = (automap.window.right - automap.window.left).toInt()

    /** Where the player is seen, by columns and rows. */
    private val placeOnScreen: List<Int>
        get() {
            val [x, y] = automap.pixelOf(Point(player.thing.x, player.thing.y))
            return listOf(x, y)
        }

    @Test
    fun `tab opens and closes it, and meanwhile the other keys are not for it`() {
        assertFalse(press(Key('g')))
        assertTrue(press(Key.TAB))
        assertTrue(automap.isOpen)
        assertTrue(press(Key('g')))
        assertFalse(press(Key('x')))

        assertTrue(press(Key.TAB))
        assertFalse(automap.isOpen)
    }

    @Test
    fun `the player is in the middle, and the map moves with it`() {
        press(Key.TAB)
        tick()
        assertEquals(listOf(160, 84), placeOnScreen)

        player.thing.tryMove(45.toFixed(), 20.toFixed())
        tick()
        assertEquals(listOf(160, 84), placeOnScreen)
    }

    @Test
    fun `the keys of the zoom work while they are held`() {
        press(Key.TAB)
        val first = width
        press(Key('='))
        tick(10)
        val near = width
        assertTrue(near < first)

        release(Key('='))
        tick(10)
        assertEquals(near, width)

        press(Key('-'))
        tick(200)
        // It ends where the whole level fits, a bit less with the rounding
        assertEquals(127, width)
        press(Key('='))
        tick(500)
        assertEquals(60, width)
    }

    @Test
    fun `the arrows are for the player until the map lets it go`() {
        press(Key.TAB)
        assertFalse(press(Key.RIGHT))

        press(Key('f'))
        assertEquals("Follow Mode OFF", player.message?.text)
        assertTrue(press(Key.RIGHT))
        tick(5)
        // Four pixels in each tic
        val moved = placeOnScreen
        assertTrue(moved.first() in 139..140)
        release(Key.RIGHT)
        tick(5)
        assertEquals(moved, placeOnScreen)

        press(Key('f'))
        tick()
        assertEquals(listOf(160, 84), placeOnScreen)
    }

    @Test
    fun `the map cannot be lost`() {
        press(Key.TAB)
        press(Key('f'))
        press(Key.LEFT)
        press(Key.UP)
        tick(500)

        val [left, bottom, right, top] = automap.window
        assertEquals(0, Fixed((left.bits + right.bits) / 2).toInt())
        assertEquals(64, Fixed((bottom.bits + top.bits) / 2).toInt())
    }

    @Test
    fun `the zero shows the whole level, and then what was before`() {
        press(Key.TAB)
        press(Key('f'))
        press(Key('='))
        tick(10)
        release(Key('='))
        val before = automap.window

        press(Key('0'))
        assertEquals(127, width)
        press(Key('0'))
        assertEquals(before, automap.window)
    }

    @Test
    fun `there are ten marks, and then they begin again`() {
        press(Key.TAB)
        press(Key('m'))
        assertEquals("Marked Spot 0", player.message?.text)
        val [x, y] = automap.marks.getValue(0)
        assertEquals(listOf(32, 32), listOf(x.toInt(), y.toInt()))

        repeat(10) { press(Key('m')) }
        assertEquals((0..9).toSet(), automap.marks.keys)
        assertEquals("Marked Spot 0", player.message?.text)

        press(Key('c'))
        assertTrue(automap.marks.isEmpty())
    }

    @Test
    fun `in a new level it is closed, and has no marks`() {
        press(Key.TAB)
        press(Key('m'))
        player = playerIn("E1M2")
        tick()
        assertFalse(automap.isOpen)

        press(Key.TAB)
        assertTrue(automap.marks.isEmpty())
    }

    @Test
    fun `it goes on if the player starts the same level again`() {
        press(Key.TAB)
        press(Key('m'))
        player = playerIn("E1M1")
        tick()
        assertTrue(automap.isOpen)
        assertEquals(setOf(0), automap.marks.keys)
    }
}
