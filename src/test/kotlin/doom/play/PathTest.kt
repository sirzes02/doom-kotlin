package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The line 3 is the step between the rooms, in x = 64, and the 5 is the wall of the end, in x = 128. */
@Tag("play")
class PathTest {
    private val level = buildLevel(twoRooms())
    private val step = level.lines[3]

    private fun path(fromX: Int, dx: Int) = Path(fromX.toFixed(), 32.toFixed(), dx.toFixed(), 1.toFixed())

    private fun crossings(fromX: Int, toX: Int) =
        level.crossings(fromX.toFixed(), 32.toFixed(), toX.toFixed(), 33.toFixed())

    @Test
    fun `measures the distance in parts of the path`() {
        assertEquals(Fixed.ONE shr 1, path(fromX = 32, dx = 64).distanceTo(step))
        assertEquals(Fixed.ONE shr 1, path(fromX = 60, dx = 8).distanceTo(step))
    }

    @Test
    fun `does not see what it does not cross`() {
        assertNull(path(fromX = 32, dx = -20).distanceTo(step))
        assertNull(path(fromX = 32, dx = -8).distanceTo(step))
    }

    @Test
    fun `finds the lines from the nearest one, once each`() {
        assertEquals(listOf(step, level.lines[5]), crossings(fromX = 32, toX = 140).map { it.obstacle })
        assertEquals(listOf(level.lines[5], step), crossings(fromX = 140, toX = 32).map { it.obstacle })
    }

    @Test
    fun `leaves out what is farther than the end`() {
        assertEquals(listOf(step), crossings(fromX = 32, toX = 100).map { it.obstacle })
        assertEquals(emptyList(), crossings(fromX = 8, toX = 40))
    }

    @Test
    fun `the squares of a path are those that it goes through`() {
        // The corner of the map is in (-8, -8), and the second square begins in x = 120
        assertEquals(8, level.blockMap.linesAlong(path(fromX = 32, dx = 20)).count())
        assertEquals(16, level.blockMap.linesAlong(path(fromX = 32, dx = 100)).count())
        assertEquals(16, level.blockMap.linesAlong(path(fromX = 130, dx = -100)).count())
    }

    @Test
    fun `moves away from the edge of a square`() {
        assertEquals(121.toFixed(), level.blockMap.awayFromEdgeX(120.toFixed()))
        assertEquals(119.toFixed(), level.blockMap.awayFromEdgeX(119.toFixed()))
        assertEquals((-7).toFixed(), level.blockMap.awayFromEdgeY((-8).toFixed()))
    }

    @Test
    fun `the edges are counted from the corner of the map`() {
        val map = BlockMap(left = Fixed.ZERO, bottom = 10.toFixed(), width = 1, height = 1, lines = listOf(emptyList()))

        assertEquals(Fixed.ONE, map.awayFromEdgeX(Fixed.ZERO))
        assertEquals(Fixed.ZERO, map.awayFromEdgeY(Fixed.ZERO))
        assertEquals(11.toFixed(), map.awayFromEdgeY(10.toFixed()))
    }

    @Test
    fun `the length of a move is approximate`() {
        assertEquals(10.toFixed(), approximateLength((-10).toFixed(), Fixed.ZERO))
        assertEquals(5.toFixed() + (Fixed.ONE shr 1), approximateLength(3.toFixed(), (-4).toFixed()))
    }

    @Test
    fun `also finds the things, among the lines`() {
        val world = World(level)
        val barrel = world.spawn(ThingType.BARREL, 80.toFixed(), 32.toFixed())
        val found = level.obstacles(path(fromX = 32, dx = 108)).map { it.obstacle }

        assertEquals(listOf(step, barrel, level.lines[5]), found)
    }
}
