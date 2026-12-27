// Ported from linuxdoom-1.10/m_fixed.h and m_fixed.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.math

import kotlin.math.abs

/** A 16.16 fixed-point number: the high 16 bits of [bits] are the integer part, the low 16 the fraction. */
@JvmInline
value class Fixed(val bits: Int) : Comparable<Fixed> {
    operator fun plus(other: Fixed) = Fixed(bits + other.bits)

    operator fun minus(other: Fixed) = Fixed(bits - other.bits)

    operator fun unaryMinus() = Fixed(-bits)

    /** FixedMul: multiplies in 64 bits, so the product does not overflow before the shift. */
    operator fun times(other: Fixed) = Fixed(((bits.toLong() * other.bits) shr FRACTION_BITS).toInt())

    /** FixedDiv: a quotient that does not fit, division by zero included, gives [MAX] or [MIN]. */
    operator fun div(other: Fixed): Fixed =
        when {
            (abs(bits) shr 14) < abs(other.bits) -> Fixed(((bits.toLong() shl FRACTION_BITS) / other.bits).toInt())
            (bits xor other.bits) < 0 -> MIN
            else -> MAX
        }

    /** Divides by a power of two, rounding down. Not as [div], that drops the fraction: -3 bits shr 1 are -2. */
    infix fun shr(bitCount: Int) = Fixed(bits shr bitCount)

    val absoluteValue: Fixed
        get() = Fixed(abs(bits))

    override operator fun compareTo(other: Fixed): Int = bits.compareTo(other.bits)

    /** The integer part, rounded down: -0.5 gives -1. */
    fun toInt(): Int = bits shr FRACTION_BITS

    companion object {
        const val FRACTION_BITS = 16

        val ZERO = Fixed(0)
        val ONE = Fixed(1 shl FRACTION_BITS)
        val MIN = Fixed(Int.MIN_VALUE)
        val MAX = Fixed(Int.MAX_VALUE)
    }
}

/** 3.toFixed() is 3.0, while Fixed(3) is 3/65536. */
fun Int.toFixed() = Fixed(this shl Fixed.FRACTION_BITS)
