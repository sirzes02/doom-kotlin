package doom.play

import doom.math.Angle
import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Two square rooms, side by side, with a line between them that can be crossed. */
@Tag("play")
class LevelBuilderTest {
    private val level = buildLevel(twoRooms())
    private val west = level.sectors[0]
    private val east = level.sectors[1]

    @Test
    fun `a line knows its sides, its box and its slope`() {
        val middle = level.lines[3]

        assertSame(west, middle.right.sector)
        assertSame(east, middle.left?.sector)
        assertTrue(middle.has(LineFlag.TWO_SIDED))
        assertEquals(Slope.VERTICAL, middle.slope)
        assertEquals(listOf(0, 64), listOf(middle.box.bottom.toInt(), middle.box.top.toInt()))
        assertNull(level.lines[0].left)
    }

    @Test
    fun `a dash is no texture`() {
        assertEquals("BRICK", level.lines[0].right.middleTexture)
        assertNull(level.lines[0].right.topTexture)
    }

    @Test
    fun `both sectors have the line between them`() {
        assertEquals(level.lines.take(4), west.lines)
        assertEquals(level.lines.drop(3), east.lines)
    }

    @Test
    fun `finds the room of a point`() {
        assertSame(west, sectorAt(10, 10))
        assertSame(east, sectorAt(100, 50))
        // On the cut itself, the original chooses by the direction of the cut
        assertSame(west, sectorAt(64, 32))
    }

    @Test
    fun `a seg looks from its own side`() {
        val seg = level.bsp.subSectorAt(100.toFixed(), 50.toFixed()).segs.last()

        assertSame(east, seg.frontSector)
        assertSame(west, seg.backSector)
        assertEquals(Angle.DEG_90, seg.angle)
    }

    @Test
    fun `a slanted cut leaves the right side of its direction on the right`() {
        val right = level.bsp.subSectorAt(0.toFixed(), 0.toFixed())
        val left = level.bsp.subSectorAt(100.toFixed(), 0.toFixed())
        val box = BoundingBox.EMPTY
        val node = BspNode(Fixed.ZERO, Fixed.ZERO, 2.toFixed(), 1.toFixed(), right, left, box, box)

        assertSame(right, node.childAt(10.toFixed(), 4.toFixed()))
        assertSame(left, node.childAt(10.toFixed(), 6.toFixed()))
        assertSame(left, node.childAt((-10).toFixed(), 1.toFixed()))
    }

    private fun sectorAt(x: Int, y: Int) = level.bsp.subSectorAt(x.toFixed(), y.toFixed()).sector
}
