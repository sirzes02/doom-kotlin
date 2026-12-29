package doom.testsupport

import doom.wad.Lump
import doom.wad.MapBox
import doom.wad.MapData
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The lumps of a map as they are in a WAD, for what reads it from there. */
fun MapData.toLumps(): List<Lump> =
    listOf(
        Lump(name, ByteBuffer.allocate(0)),
        records("THINGS", things) { shorts(it.x, it.y, it.angle, it.type, it.options) },
        records("LINEDEFS", lines) { shorts(it.start, it.end, it.flags, it.special, it.tag, it.right, it.left ?: -1) },
        records("SIDEDEFS", sides) {
            shorts(it.textureOffset, it.rowOffset)
            for (texture in listOf(it.topTexture, it.bottomTexture, it.middleTexture)) name(texture)
            shorts(it.sector)
        },
        records("VERTEXES", vertexes) { shorts(it.x, it.y) },
        records("SEGS", segs) { shorts(it.start, it.end, it.angle, it.line, it.side, it.offset) },
        records("SSECTORS", subSectors) { shorts(it.segCount, it.firstSeg) },
        records("NODES", nodes) {
            shorts(it.x, it.y, it.dx, it.dy)
            box(it.rightBox)
            box(it.leftBox)
            shorts(it.rightChild, it.leftChild)
        },
        records("SECTORS", sectors) {
            shorts(it.floorHeight, it.ceilingHeight)
            name(it.floorFlat)
            name(it.ceilingFlat)
            shorts(it.light, it.special, it.tag)
        },
        Lump("REJECT", reject.data()),
        Lump("BLOCKMAP", blockMap.data()),
    )

/** No record is longer than this. */
private const val LONGEST_RECORD = 30

private fun <T> records(name: String, items: List<T>, write: ByteBuffer.(T) -> Unit): Lump {
    val data = ByteBuffer.allocate(items.size * LONGEST_RECORD).order(ByteOrder.LITTLE_ENDIAN)
    for (item in items) data.write(item)
    return Lump(name, data.flip().slice())
}

private fun ByteBuffer.shorts(vararg values: Int) {
    for (value in values) putShort(value.toShort())
}

private fun ByteBuffer.name(text: String) {
    put(text.toByteArray().copyOf(8))
}

private fun ByteBuffer.box(box: MapBox) = shorts(box.top, box.bottom, box.left, box.right)
