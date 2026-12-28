package doom.play

import doom.math.Angle
import doom.math.Fixed
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class DirectionTest {
    @Test
    fun `they go around in eighths of a turn`() {
        assertEquals(Angle.ZERO, Direction.EAST.angle)
        assertEquals(Angle.DEG_90, Direction.NORTH.angle)
        assertEquals(Angle.DEG_270 + Angle.DEG_45, Direction.SOUTHEAST.angle)
    }

    @Test
    fun `the opposite one goes back`() {
        assertEquals(Direction.WEST, Direction.EAST.opposite)
        assertEquals(Direction.NORTHEAST, Direction.SOUTHWEST.opposite)

        for (direction in Direction.entries) {
            assertEquals(Fixed.ZERO, direction.x + direction.opposite.x)
            assertEquals(Fixed.ZERO, direction.y + direction.opposite.y)
        }
    }

    @Test
    fun `each one goes where its angle says`() {
        for (direction in Direction.entries) {
            assertTrue((direction.x - direction.angle.cos).absoluteValue < Fixed(0x400 * 2))
            assertTrue((direction.y - direction.angle.sin).absoluteValue < Fixed(0x400 * 2))
        }
    }
}
