package doom.wad

import doom.testsupport.wadBytes
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("wad")
class MapDataTest {
    private fun shorts(vararg values: Int): ByteArray {
        val buffer = ByteBuffer.allocate(values.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (value in values) buffer.putShort(value.toShort())
        return buffer.array()
    }

    private fun name(text: String) = text.toByteArray().copyOf(8)

    private val lumps =
        arrayOf(
            "E1M1" to byteArrayOf(),
            "THINGS" to shorts(1056, -3616, 90, 1, 7),
            "LINEDEFS" to shorts(0, 1, 1, 0, 0, 0, -1) + shorts(1, 2, 4, 1, 5, 1, 2),
            "SIDEDEFS" to shorts(16, -8) + name("-") + name("STEP1") + name("STARTAN3") + shorts(3),
            "VERTEXES" to shorts(1088, -3680, 1024, -3680),
            "SEGS" to shorts(4, 5, 16384, 2, 1, 24),
            "SSECTORS" to shorts(4, 12),
            "NODES" to shorts(1552, -2432, 112, 0, 1, 2, 3, 4, 5, 6, 7, 8, 0x8001, 9),
            "SECTORS" to shorts(-8, 120) + name("FLOOR4_8") + name("CEIL3_5") + shorts(160, 9, 2),
            "REJECT" to byteArrayOf(0),
            "BLOCKMAP" to shorts(0, 0, 1, 1),
        )

    private val map = MapData.read(Wad.parse(wadBytes(*lumps)), "e1m1")

    @Test
    fun `reads each kind of record`() {
        assertEquals("E1M1", map.name)
        assertEquals(listOf(MapThing(x = 1056, y = -3616, angle = 90, type = 1, options = 7)), map.things)
        assertEquals(listOf(MapVertex(1088, -3680), MapVertex(1024, -3680)), map.vertexes)
        assertEquals(listOf(MapSide(16, -8, "-", "STEP1", "STARTAN3", sector = 3)), map.sides)
        assertEquals(listOf(MapSeg(4, 5, angle = 16384, line = 2, side = 1, offset = 24)), map.segs)
        assertEquals(listOf(MapSubSector(segCount = 4, firstSeg = 12)), map.subSectors)
        assertEquals(listOf(MapSector(-8, 120, "FLOOR4_8", "CEIL3_5", light = 160, special = 9, tag = 2)), map.sectors)
        assertEquals(8, map.blockMap.size)
    }

    @Test
    fun `a line without a left side has null there`() {
        assertNull(map.lines[0].left)
        assertEquals(2, map.lines[1].left)
    }

    @Test
    fun `the children of a node are read without sign`() {
        val node = map.nodes.single()

        assertEquals(0x8001, node.rightChild)
        assertEquals(9, node.leftChild)
        assertEquals(MapBox(top = 5, bottom = 6, left = 7, right = 8), node.leftBox)
    }

    @Test
    fun `rejects a map that is missing or not complete`() {
        val cut = Wad.parse(wadBytes(*lumps.copyOf(4).requireNoNulls()))

        assertEquals("map not found: E9M9", assertFailsWith<WadException> { MapData.read(cut, "E9M9") }.message)
        assertEquals(
            "the map E1M1 has no VERTEXES",
            assertFailsWith<WadException> { MapData.read(cut, "E1M1") }.message,
        )
    }
}
