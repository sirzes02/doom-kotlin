package doom.math

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("math")
class FixedTest {
    private val half = Fixed(0x8000)

    @Test
    fun `an integer keeps its value`() {
        assertEquals(1.toFixed(), Fixed.ONE)
        assertEquals(-7, (-7).toFixed().toInt())
    }

    @Test
    fun `toInt rounds down`() {
        assertEquals(1, (1.toFixed() + half).toInt())
        assertEquals(-1, (-half).toInt())
    }

    @Test
    fun `adds and subtracts`() {
        assertEquals(5.toFixed(), 2.toFixed() + 3.toFixed())
        assertEquals(half, Fixed.ONE - half)
    }

    @Test
    fun `addition wraps like a 32-bit int`() {
        assertEquals(Fixed.MIN, Fixed.MAX + Fixed(1))
    }

    @Test
    fun `multiplies through 64 bits`() {
        assertEquals(20_000.toFixed(), 200.toFixed() * 100.toFixed())
        assertEquals(Fixed(0x4000), half * half)
    }

    @Test
    fun `multiplication rounds down and division towards zero`() {
        assertEquals(Fixed(-1), Fixed(-1) * half)
        assertEquals(Fixed(-21845), (-1).toFixed() / 3.toFixed())
    }

    @Test
    fun `a quotient that does not fit saturates`() {
        assertEquals(Fixed.MAX, 1.toFixed() / Fixed.ZERO)
        assertEquals(Fixed.MIN, (-1).toFixed() / Fixed.ZERO)
        assertEquals(Fixed.MAX, 30_000.toFixed() / half)
    }

    @Test
    fun `compares with the usual operators`() {
        assertTrue(half < Fixed.ONE)
        assertTrue(-Fixed.ONE <= Fixed.ZERO)
    }

    @Test
    fun `shr rounds down and the division towards zero`() {
        assertEquals(Fixed(-2), Fixed(-3) shr 1)
        assertEquals(Fixed(-1), Fixed(-3) / 2.toFixed())
        assertEquals(Fixed.ONE, 4.toFixed() shr 2)
    }
}
