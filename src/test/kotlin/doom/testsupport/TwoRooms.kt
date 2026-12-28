package doom.testsupport

import doom.wad.Lump
import doom.wad.MapBox
import doom.wad.MapData
import doom.wad.MapLine
import doom.wad.MapNode
import doom.wad.MapSector
import doom.wad.MapSeg
import doom.wad.MapSide
import doom.wad.MapSubSector
import doom.wad.MapThing
import doom.wad.MapVertex
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Two square rooms, side by side, with a line between them that can be crossed.
 *
 * [grating] is the texture that hangs over that line, a dash for none, [ceiling] the flat of both ceilings, and
 * [middleFlags] and [middleSpecial] are the flags and the special of that line, that moves the second room if there is a
 * [middleTag].
 */
fun twoRooms(
    things: List<MapThing> = emptyList(),
    grating: String = "-",
    ceiling: String = "CEILING",
    middleFlags: Int = 4,
    middleSpecial: Int = 0,
    middleTag: Int = 0,
    name: String = "TEST",
): MapData {
    val box = MapBox(top = 64, bottom = 0, left = 0, right = 128)
    val empty = Lump("EMPTY", ByteBuffer.allocate(0))

    fun wall(start: Int, end: Int, side: Int) =
        MapLine(start, end, flags = 1, special = 0, tag = 0, side, left = null)

    fun seg(start: Int, end: Int, angle: Int, line: Int, side: Int = 0) =
        MapSeg(start, end, angle, line, side, offset = 0)

    return MapData(
        name = name,
        things = things,
        lines =
            listOf(
                wall(0, 1, side = 0),
                wall(1, 2, side = 0),
                wall(3, 0, side = 0),
                MapLine(start = 2, end = 3, middleFlags, middleSpecial, middleTag, right = 2, left = 3),
                wall(2, 5, side = 1),
                wall(5, 4, side = 1),
                wall(4, 3, side = 1),
            ),
        sides = List(4) { MapSide(0, 0, "-", "-", middleTexture = if (it < 2) "BRICK" else grating, sector = it % 2) },
        vertexes =
            listOf(0 to 0, 0 to 64, 64 to 64, 64 to 0, 128 to 0, 128 to 64).map { [x, y] -> MapVertex(x, y) },
        segs =
            listOf(
                seg(0, 1, angle = 0x4000, line = 0),
                seg(1, 2, angle = 0, line = 1),
                seg(2, 3, angle = 0xc000, line = 3),
                seg(3, 0, angle = 0x8000, line = 2),
                seg(2, 5, angle = 0, line = 4),
                seg(5, 4, angle = 0xc000, line = 5),
                seg(4, 3, angle = 0x8000, line = 6),
                seg(3, 2, angle = 0x4000, line = 3, side = 1),
            ),
        subSectors = listOf(MapSubSector(segCount = 4, firstSeg = 0), MapSubSector(segCount = 4, firstSeg = 4)),
        nodes = listOf(MapNode(64, 64, dx = 0, dy = -64, box, box, rightChild = 0x8000, leftChild = 0x8001)),
        sectors =
            List(2) { MapSector(it * 8, 128, "FLOOR", ceiling, light = 160, special = 0, tag = it * middleTag) },
        reject = empty,
        blockMap = blockMap(lineCount = 7),
    )
}

/** Two squares of 128 units side by side from (-8, -8), with all the lines in both. */
private fun blockMap(lineCount: Int): Lump {
    val block = buildList {
        add(0)
        addAll(0..<lineCount)
        add(-1)
    }
    val firstLine = 6
    val numbers = listOf(-8, -8, 2, 1, firstLine, firstLine + block.size) + block + block
    val data = ByteBuffer.allocate(numbers.size * 2).order(ByteOrder.LITTLE_ENDIAN)

    for (number in numbers) data.putShort(number.toShort())
    return Lump("BLOCKMAP", data.flip())
}
