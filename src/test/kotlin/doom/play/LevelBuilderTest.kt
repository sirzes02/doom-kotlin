package doom.play

import doom.math.Angle
import doom.math.BoundingBox
import doom.math.Fixed
import doom.math.toFixed
import doom.wad.Lump
import doom.wad.MapBox
import doom.wad.MapData
import doom.wad.MapLine
import doom.wad.MapNode
import doom.wad.MapSector
import doom.wad.MapSeg
import doom.wad.MapSide
import doom.wad.MapSubSector
import doom.wad.MapVertex
import java.nio.ByteBuffer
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

    private fun twoRooms(): MapData {
        val box = MapBox(top = 64, bottom = 0, left = 0, right = 128)
        val empty = Lump("EMPTY", ByteBuffer.allocate(0))

        fun wall(start: Int, end: Int, side: Int) =
            MapLine(start, end, flags = 1, special = 0, tag = 0, side, left = null)

        fun seg(start: Int, end: Int, line: Int, side: Int = 0, angle: Int = 0) =
            MapSeg(start, end, angle, line, side, offset = 0)

        return MapData(
            name = "TEST",
            things = emptyList(),
            lines =
                listOf(
                    wall(0, 1, side = 0),
                    wall(1, 2, side = 0),
                    wall(3, 0, side = 0),
                    MapLine(start = 2, end = 3, flags = 4, special = 0, tag = 0, right = 0, left = 1),
                    wall(2, 5, side = 1),
                    wall(5, 4, side = 1),
                    wall(4, 3, side = 1),
                ),
            sides = List(2) { sector -> MapSide(0, 0, "-", "-", middleTexture = "BRICK", sector) },
            vertexes =
                listOf(0 to 0, 0 to 64, 64 to 64, 64 to 0, 128 to 0, 128 to 64).map { [x, y] -> MapVertex(x, y) },
            segs =
                listOf(
                    seg(0, 1, line = 0),
                    seg(1, 2, line = 1),
                    seg(2, 3, line = 3),
                    seg(3, 0, line = 2),
                    seg(2, 5, line = 4),
                    seg(5, 4, line = 5),
                    seg(4, 3, line = 6),
                    seg(3, 2, line = 3, side = 1, angle = 0x4000),
                ),
            subSectors = listOf(MapSubSector(segCount = 4, firstSeg = 0), MapSubSector(segCount = 4, firstSeg = 4)),
            nodes = listOf(MapNode(64, 64, dx = 0, dy = -64, box, box, rightChild = 0x8000, leftChild = 0x8001)),
            sectors = List(2) { MapSector(it * 8, 128, "FLOOR", "CEILING", light = 160, special = 0, tag = 0) },
            reject = empty,
            blockMap = empty,
        )
    }
}
