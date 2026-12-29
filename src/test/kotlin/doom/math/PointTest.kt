package doom.math

import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("math")
class PointTest {
    @Test
    fun `both numbers come back as they were, negative ones too`() {
        val numbers = listOf(Fixed.ZERO, Fixed(1), Fixed(-1), Fixed.MIN, Fixed.MAX)
        for (x in numbers) {
            for (y in numbers) {
                val [first, second] = Point(x, y)
                assertEquals(listOf(x, y), listOf(first, second))
            }
        }
    }

    @Test
    fun `two points are added by parts`() {
        val sum = Point(3.toFixed(), 7.toFixed()) + Point((-2).toFixed(), (-9).toFixed())
        assertEquals(Point(1.toFixed(), (-2).toFixed()), sum)
    }

    @Test
    fun `a point turns around the origin`() {
        val east = Point(100.toFixed(), Fixed.ZERO)
        assertEquals(east, east.rotated(Angle.ZERO))

        val [x, y] = east.rotated(Angle.DEG_90)
        assertEquals(0, x.absoluteValue.toInt())
        assertEquals(99, y.toInt())
    }
}
