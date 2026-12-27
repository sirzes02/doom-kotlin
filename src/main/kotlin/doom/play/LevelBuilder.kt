// Ported from linuxdoom-1.10/p_setup.c (P_Load..., P_GroupLines)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Angle
import doom.math.BoundingBox
import doom.math.toFixed
import doom.wad.MapBox
import doom.wad.MapData
import doom.wad.MapLine
import doom.wad.MapSector
import doom.wad.MapSeg
import doom.wad.MapSide

/** Changes the numbers of the WAD into references. Each list needs the ones before it. */
fun buildLevel(map: MapData): Level {
    val vertexes = map.vertexes.map { (val x, val y) -> Vertex(x.toFixed(), y.toFixed()) }
    val sectors = map.sectors.mapIndexed(::sectorOf)
    val sides = map.sides.map { sideOf(it, sectors) }
    val lines = map.lines.map { lineOf(it, vertexes, sides) }
    val segs = map.segs.map { segOf(it, vertexes, lines) }
    val subSectors =
        map.subSectors.map { (val segCount, val firstSeg) -> SubSector(segs.subList(firstSeg, firstSeg + segCount)) }

    for (sector in sectors) {
        sector.lines = lines.filter { it.right.sector === sector || it.left?.sector === sector }
    }

    fun bspPart(child: Int): BspPart {
        if (child and SUBSECTOR_BIT != 0) return subSectors[child and SUBSECTOR_BIT.inv()]

        val node = map.nodes[child]

        return BspNode(
            x = node.x.toFixed(),
            y = node.y.toFixed(),
            dx = node.dx.toFixed(),
            dy = node.dy.toFixed(),
            right = bspPart(node.rightChild),
            left = bspPart(node.leftChild),
            rightBox = boxOf(node.rightBox),
            leftBox = boxOf(node.leftBox),
        )
    }

    // The first cut is the last node. A map with a single subsector has none
    val bsp = if (map.nodes.isEmpty()) subSectors.first() else bspPart(map.nodes.lastIndex)

    return Level(
        name = map.name,
        things = map.things,
        sectors = sectors,
        lines = lines,
        bsp = bsp,
        blockMap = BlockMap.read(map.blockMap, lines),
        reject = Reject.read(map.reject, sectors.size),
    )
}

/** NF_SUBSECTOR: tells the number of a subsector from the number of a node. */
private const val SUBSECTOR_BIT = 0x8000

private fun sectorOf(number: Int, data: MapSector) =
    Sector(
        number = number,
        floorHeight = data.floorHeight.toFixed(),
        ceilingHeight = data.ceilingHeight.toFixed(),
        floorFlat = data.floorFlat,
        ceilingFlat = data.ceilingFlat,
        light = data.light,
        special = data.special,
        tag = data.tag,
    )

private fun sideOf(data: MapSide, sectors: List<Sector>) =
    Side(
        textureOffset = data.textureOffset.toFixed(),
        rowOffset = data.rowOffset.toFixed(),
        topTexture = textureOf(data.topTexture),
        bottomTexture = textureOf(data.bottomTexture),
        middleTexture = textureOf(data.middleTexture),
        sector = sectors[data.sector],
    )

/** A name that starts with a dash means that there is no texture. */
private fun textureOf(name: String): String? = name.takeUnless { it.startsWith('-') }

private fun lineOf(data: MapLine, vertexes: List<Vertex>, sides: List<Side>) =
    Line(
        start = vertexes[data.start],
        end = vertexes[data.end],
        flags = data.flags,
        special = data.special,
        tag = data.tag,
        right = sides[data.right],
        left = data.left?.let { sides[it] },
    )

private fun segOf(data: MapSeg, vertexes: List<Vertex>, lines: List<Line>): Seg {
    val line = lines[data.line]
    val left = line.left
    // The original does not check that a seg on the left has a left side: it reads whatever is before the first one
    val [side, other] = if (data.side == 0) line.right to left else checkNotNull(left) to line.right

    return Seg(
        start = vertexes[data.start],
        end = vertexes[data.end],
        angle = Angle((data.angle shl 16).toUInt()),
        offset = data.offset.toFixed(),
        line = line,
        side = side,
        backSector = if (line.has(LineFlag.TWO_SIDED)) other?.sector else null,
    )
}

private fun boxOf(data: MapBox) =
    BoundingBox(
        left = data.left.toFixed(),
        bottom = data.bottom.toFixed(),
        right = data.right.toFixed(),
        top = data.top.toFixed(),
    )
