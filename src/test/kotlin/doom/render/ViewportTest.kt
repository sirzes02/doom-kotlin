package doom.render

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class ViewportTest {
    private val viewport = Viewport(320, 200)

    @Test
    fun `the view goes from left to right`() {
        assertEquals(0, viewport.columnAt(viewport.clipAngle))
        assertEquals(160, viewport.columnAt(Angle.ZERO))
        assertEquals(320, viewport.columnAt(-viewport.clipAngle))
    }

    @Test
    fun `every column has an angle that leads back to it`() {
        for (x in 0..<320) assertEquals(x, viewport.columnAt(viewport.angleAt(x)))
    }

    @Test
    fun `a wall twice as far is half as big`() {
        val near = viewport.scaleOf(Angle.ZERO, Angle.ZERO, distance = 160.toFixed())
        val far = viewport.scaleOf(Angle.ZERO, Angle.ZERO, distance = 320.toFixed())

        assertEquals(Fixed.ONE.bits.toDouble(), near.bits.toDouble(), absoluteTolerance = 64.0)
        assertEquals(near.bits / 2.0, far.bits.toDouble(), absoluteTolerance = 1.0)
    }

    @Test
    fun `measures the distance to a point`() {
        val view = View(Fixed.ZERO, Fixed.ZERO, Fixed.ZERO, Angle.ZERO)

        assertEquals(5, (view.distanceTo(3.toFixed(), (-4).toFixed()) + Fixed(0x8000)).toInt())
        assertEquals(Fixed.ZERO, view.distanceTo(Fixed.ZERO, Fixed.ZERO))
    }

    @Test
    fun `each size is in the middle of what the status bar leaves`() {
        fun sizeOf(number: Int) = with(Viewport.ofSize(number)) { listOf(left, top, width, height) }

        assertEquals(listOf(112, 60, 96, 48), sizeOf(3))
        assertEquals(listOf(16, 12, 288, 144), sizeOf(9))
        assertEquals(listOf(0, 0, 320, 168), sizeOf(10))
        assertEquals(listOf(0, 0, 320, 200), sizeOf(11))
        assertFailsWith<IllegalArgumentException> { sizeOf(12) }
    }
}
