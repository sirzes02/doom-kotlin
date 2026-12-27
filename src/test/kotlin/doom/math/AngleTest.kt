package doom.math

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("math")
class AngleTest {
    @Test
    fun `a full turn comes back to zero`() {
        assertEquals(Angle.ZERO, Angle.DEG_270 + Angle.DEG_90)
        assertEquals(Angle.DEG_270, Angle.ZERO - Angle.DEG_90)
        assertEquals(Angle.DEG_270, -Angle.DEG_90)
    }

    @Test
    fun `compares without sign`() {
        assertTrue(Angle.DEG_270 > Angle.DEG_90)
    }

    @Test
    fun `sine and cosine have the values of the original table`() {
        assertEquals(Fixed(25), Angle.ZERO.sin)
        assertEquals(Fixed(65535), Angle.DEG_90.sin)
        assertEquals(Fixed(-65535), Angle.DEG_270.sin)
        assertEquals(Fixed(65535), Angle.ZERO.cos)
        assertEquals(Fixed(46358), Angle.DEG_45.sin)
        assertEquals(Fixed(46323), Angle.DEG_45.cos)
    }

    @Test
    fun `the tangent covers half a turn`() {
        assertEquals(Fixed(25), Angle.ZERO.tan)
        assertEquals(Fixed(-170910304), (-Angle.DEG_90).tan)
        // Past the end of the table come the sines
        assertEquals(Angle.ZERO.sin, Angle.DEG_90.tan)
        assertEquals(Angle.DEG_90.sin, Angle.DEG_180.tan)
    }

    @Test
    fun `finds the direction of a point`() {
        val one = Fixed.ONE

        assertEquals(Angle.ZERO, Angle.towards(Fixed.ZERO, Fixed.ZERO))
        assertEquals(Angle.ZERO, Angle.towards(one, Fixed.ZERO))
        assertEquals(Angle.DEG_180 - Angle(1u), Angle.towards(-one, Fixed.ZERO))
        assertEquals(Angle.DEG_270, Angle.towards(Fixed.ZERO, -one))
        assertEquals(Angle.DEG_45 - Angle(1u), Angle.towards(one, one))
    }
}
