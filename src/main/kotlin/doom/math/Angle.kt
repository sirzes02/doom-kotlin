// Ported from linuxdoom-1.10/tables.h, tables.c and r_main.c (R_PointToAngle)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.math

/** An angle in 32 bits: the whole range of [UInt] is one turn, so going past 360 degrees starts again at 0. */
@JvmInline
value class Angle(val bits: UInt) : Comparable<Angle> {
    /** The position of this angle in the tables, which split the turn into 8192 parts. */
    val fineIndex: Int
        get() = (bits shr FINE_SHIFT).toInt()

    val sin: Fixed
        get() = Fixed(SINE[fineIndex])

    /** The sine a quarter of a turn later: the table is a quarter longer than a turn to allow it. */
    val cos: Fixed
        get() = Fixed(SINE[fineIndex + FINE_ANGLES / 4])

    /**
     * Only for angles between -90 and 90 degrees: the table has nothing else.
     *
     * But a wall seen from its very edge asks for more. The original reads what is next in memory, the sines, and so
     * does this.
     */
    val tan: Fixed
        get() {
            val index = (this + DEG_90).fineIndex
            return Fixed(if (index < TANGENT.size) TANGENT[index] else SINE[index - TANGENT.size])
        }

    operator fun plus(other: Angle) = Angle(bits + other.bits)

    operator fun minus(other: Angle) = Angle(bits - other.bits)

    operator fun unaryMinus() = Angle(0u - bits)

    override operator fun compareTo(other: Angle): Int = bits.compareTo(other.bits)

    companion object {
        val ZERO = Angle(0u)
        val DEG_45 = Angle(0x2000_0000u)
        val DEG_90 = Angle(0x4000_0000u)
        val DEG_180 = Angle(0x8000_0000u)
        val DEG_270 = Angle(0xc000_0000u)

        /** The smallest angle there is. */
        private val STEP = Angle(1u)

        /** The things of a map have their angle in degrees; the game only uses the multiples of 45. */
        fun ofDegrees(degrees: Int) = Angle(DEG_45.bits * (degrees / 45).toUInt())

        /** The angle at a position of the tables. After the last one they start again. */
        fun ofFineIndex(index: Int) = Angle(index.toUInt() shl FINE_SHIFT)

        /** The angle, up to 45 degrees, whose tangent is [slope]. */
        fun ofSlope(slope: Fixed) = Angle(ARC_TANGENT[slope.bits shr 5].toUInt())

        /** R_PointToAngle: the direction of the point ([x], [y]) seen from the origin. */
        fun towards(x: Fixed, y: Fixed): Angle {
            if (x == Fixed.ZERO && y == Fixed.ZERO) return ZERO

            val east = x >= Fixed.ZERO
            val north = y >= Fixed.ZERO
            val width = if (east) x else -x
            val height = if (north) y else -y

            return if (width > height) {
                val slope = arcTangent(height, width)
                when {
                    east && north -> slope
                    east -> -slope
                    north -> DEG_180 - STEP - slope
                    else -> DEG_180 + slope
                }
            } else {
                val slope = arcTangent(width, height)
                when {
                    east && north -> DEG_90 - STEP - slope
                    east -> DEG_270 + slope
                    north -> DEG_90 + slope
                    else -> DEG_270 - STEP - slope
                }
            }
        }
    }
}

private const val FINE_ANGLES = 8192
private const val FINE_SHIFT = 19
private const val SLOPE_RANGE = 2048u

private val SINE = readTable("finesine")
private val TANGENT = readTable("finetangent")
private val ARC_TANGENT = readTable("tantoangle")

/** The angle, up to 45 degrees, whose tangent is [opposite] / [adjacent]. */
private fun arcTangent(opposite: Fixed, adjacent: Fixed) =
    Angle(ARC_TANGENT[slopeIndex(opposite.bits.toUInt(), adjacent.bits.toUInt())].toUInt())

/** SlopeDiv: the quotient in 2048 parts. */
private fun slopeIndex(numerator: UInt, denominator: UInt): Int {
    if (denominator < 512u) return SLOPE_RANGE.toInt()
    return minOf((numerator shl 3) / (denominator shr 8), SLOPE_RANGE).toInt()
}

/** Reads a table written by scripts/generate-tables.sh. */
private fun readTable(name: String): IntArray {
    val stream = checkNotNull(Angle::class.java.getResourceAsStream("${name}.txt")) { "missing table: $name" }
    return stream.bufferedReader().useLines { lines -> lines.map { it.toInt() }.toList().toIntArray() }
}
