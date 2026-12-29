// Ported from linuxdoom-1.10/am_map.c (mpoint_t, AM_rotate)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.math

/** A place of the map. Both numbers travel in only one, and so it does not need an object. */
@JvmInline
value class Point private constructor(private val packed: Long) {
    constructor(x: Fixed, y: Fixed) : this((x.bits.toLong() shl 32) or y.bits.toUInt().toLong())

    val x: Fixed
        get() = Fixed((packed shr 32).toInt())

    val y: Fixed
        get() = Fixed(packed.toInt())

    operator fun component1(): Fixed = x

    operator fun component2(): Fixed = y

    operator fun plus(other: Point) = Point(x + other.x, y + other.y)

    /** AM_rotate: turns around (0, 0). */
    fun rotated(angle: Angle): Point {
        // The cosine of 0 in the table is a bit less than 1
        if (angle == Angle.ZERO) return this
        return Point(x * angle.cos - y * angle.sin, x * angle.sin + y * angle.cos)
    }

    override fun toString() = "($x, $y)"
}
