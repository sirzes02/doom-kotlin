// Ported from linuxdoom-1.10/doomdata.h, with the way p_setup.c finds and reads the lumps of a map
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.wad

import java.nio.ByteBuffer

data class MapThing(val x: Int, val y: Int, val angle: Int, val type: Int, val options: Int)

/** A line between two vertexes. [left] is null when the line has only one side. */
data class MapLine(
    val start: Int,
    val end: Int,
    val flags: Int,
    val special: Int,
    val tag: Int,
    val right: Int,
    val left: Int?,
)

data class MapSide(
    val textureOffset: Int,
    val rowOffset: Int,
    val topTexture: String,
    val bottomTexture: String,
    val middleTexture: String,
    val sector: Int,
)

data class MapVertex(val x: Int, val y: Int)

data class MapSeg(val start: Int, val end: Int, val angle: Int, val line: Int, val side: Int, val offset: Int)

data class MapSubSector(val segCount: Int, val firstSeg: Int)

data class MapBox(val top: Int, val bottom: Int, val left: Int, val right: Int)

/** A cut of the map in two. With the highest of its 16 bits set, a child is a subsector and not another node. */
data class MapNode(
    val x: Int,
    val y: Int,
    val dx: Int,
    val dy: Int,
    val rightBox: MapBox,
    val leftBox: MapBox,
    val rightChild: Int,
    val leftChild: Int,
)

data class MapSector(
    val floorHeight: Int,
    val ceilingHeight: Int,
    val floorFlat: String,
    val ceilingFlat: String,
    val light: Int,
    val special: Int,
    val tag: Int,
)

/** A map as the WAD stores it: the parts name each other by their number. */
class MapData(
    val name: String,
    val things: List<MapThing>,
    val lines: List<MapLine>,
    val sides: List<MapSide>,
    val vertexes: List<MapVertex>,
    val segs: List<MapSeg>,
    val subSectors: List<MapSubSector>,
    val nodes: List<MapNode>,
    val sectors: List<MapSector>,
    val reject: Lump,
    val blockMap: Lump,
) {
    companion object {
        /** P_SetupLevel: reads the lumps that follow the one with the name of the map, such as E1M1. */
        fun read(wad: Wad, name: String): MapData {
            val label = wad.lumps.indexOfLast { it.name.equals(name, ignoreCase = true) }

            if (label == -1) throw WadException("map not found: $name")

            fun part(part: MapPart): Lump =
                wad.lumps.getOrNull(label + 1 + part.ordinal)?.takeIf { it.name == part.name }
                    ?: throw WadException("the map $name has no $part")

            return MapData(
                name = wad.lumps[label].name,
                things = part(MapPart.THINGS).records(10) { readThings() },
                lines = part(MapPart.LINEDEFS).records(14) { readLine() },
                sides = part(MapPart.SIDEDEFS).records(30) { readSide() },
                vertexes = part(MapPart.VERTEXES).records(4) { MapVertex(x = short(), y = short()) },
                segs = part(MapPart.SEGS).records(12) { readSeg() },
                subSectors = part(MapPart.SSECTORS).records(4) { MapSubSector(segCount = short(), firstSeg = short()) },
                nodes = part(MapPart.NODES).records(28) { readNode() },
                sectors = part(MapPart.SECTORS).records(26) { readSector() },
                reject = part(MapPart.REJECT),
                blockMap = part(MapPart.BLOCKMAP),
            )
        }
    }
}

/** The lumps of a map, in the order they follow its name. */
private enum class MapPart {
    THINGS,
    LINEDEFS,
    SIDEDEFS,
    VERTEXES,
    SEGS,
    SSECTORS,
    NODES,
    SECTORS,
    REJECT,
    BLOCKMAP,
}

/** Splits the lump in records of [recordSize] bytes and reads each one with [read]. */
private inline fun <T> Lump.records(recordSize: Int, read: ByteBuffer.() -> T): List<T> {
    val data = data()
    return List(size / recordSize) { data.read() }
}

private fun ByteBuffer.short(): Int = getShort().toInt()

private fun ByteBuffer.unsignedShort(): Int = getShort().toUShort().toInt()

private fun ByteBuffer.readThings() =
    MapThing(x = short(), y = short(), angle = short(), type = short(), options = short())

private fun ByteBuffer.readLine() =
    MapLine(
        start = short(),
        end = short(),
        flags = short(),
        special = short(),
        tag = short(),
        right = short(),
        left = short().takeIf { it != -1 },
    )

private fun ByteBuffer.readSide() =
    MapSide(
        textureOffset = short(),
        rowOffset = short(),
        topTexture = readText(8),
        bottomTexture = readText(8),
        middleTexture = readText(8),
        sector = short(),
    )

private fun ByteBuffer.readSeg() =
    MapSeg(start = short(), end = short(), angle = short(), line = short(), side = short(), offset = short())

private fun ByteBuffer.readBox() = MapBox(top = short(), bottom = short(), left = short(), right = short())

private fun ByteBuffer.readNode() =
    MapNode(
        x = short(),
        y = short(),
        dx = short(),
        dy = short(),
        rightBox = readBox(),
        leftBox = readBox(),
        rightChild = unsignedShort(),
        leftChild = unsignedShort(),
    )

private fun ByteBuffer.readSector() =
    MapSector(
        floorHeight = short(),
        ceilingHeight = short(),
        floorFlat = readText(8),
        ceilingFlat = readText(8),
        light = short(),
        special = short(),
        tag = short(),
    )
