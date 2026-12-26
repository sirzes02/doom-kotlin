package doom.render

import doom.math.toFixed
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class PlanesTest {
    private val planes = Planes(320)
    private val floor = planes.find(8.toFixed(), "FLOOR", light = 160)

    @Test
    fun `floors that look the same share a plane`() {
        assertSame(floor, planes.find(8.toFixed(), "FLOOR", light = 160))
        assertNotSame(floor, planes.find(0.toFixed(), "FLOOR", light = 160))
        assertNotSame(floor, planes.find(8.toFixed(), "FLOOR", light = 144))
        assertEquals(3, planes.all.size)
    }

    @Test
    fun `there is only one sky`() {
        assertSame(planes.find(8.toFixed(), SKY_FLAT, light = 160), planes.find(0.toFixed(), SKY_FLAT, light = 0))
    }

    @Test
    fun `a plane grows while its columns are free`() {
        assertSame(floor, planes.reserve(floor, 10, 19))
        assertSame(floor, planes.reserve(floor, 100, 109))
        assertEquals(10..109, floor.columns)
    }

    @Test
    fun `with a column taken there is another plane`() {
        planes.reserve(floor, 10, 19)
        floor.mark(15, top = 120, bottom = 130)

        val other = planes.reserve(floor, 15, 24)

        assertNotSame(floor, other)
        assertEquals(floor.height, other.height)
        assertEquals(10..19, floor.columns)
        assertEquals(15..24, other.columns)
    }

    @Test
    fun `rows that are not there are not marked`() {
        floor.mark(15, top = 120, bottom = 119)

        assertEquals(Plane.NOTHING, floor.bottomAt(15))
    }
}
