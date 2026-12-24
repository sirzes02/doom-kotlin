package doom.math

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("math")
class BoundingBoxTest {
    private fun box(left: Int, bottom: Int, right: Int, top: Int) =
        BoundingBox(left.toFixed(), bottom.toFixed(), right.toFixed(), top.toFixed())

    @Test
    fun `the first point is the whole box`() {
        assertEquals(box(5, -3, 5, -3), BoundingBox.EMPTY.including(5.toFixed(), (-3).toFixed()))
    }

    @Test
    fun `grows to hold every point`() {
        val points = listOf(10 to 0, 4 to 7, -2 to 3)

        val result = points.fold(BoundingBox.EMPTY) { box, (x, y) -> box.including(x.toFixed(), y.toFixed()) }

        assertEquals(box(left = -2, bottom = 0, right = 10, top = 7), result)
    }

    @Test
    fun `a point inside changes nothing`() {
        val room = box(0, 0, 64, 64)

        assertEquals(room, room.including(32.toFixed(), 32.toFixed()))
    }

    @Test
    fun `including gives a new box and keeps the old one`() {
        val room = box(0, 0, 64, 64)

        val bigger = room.including(100.toFixed(), 32.toFixed())

        assertEquals(64.toFixed(), room.right)
        assertEquals(room.copy(right = 100.toFixed()), bigger)
    }

    @Test
    fun `boxes that only touch do not overlap`() {
        val room = box(0, 0, 64, 64)

        assertTrue(room.overlaps(box(63, 63, 100, 100)))
        assertFalse(room.overlaps(box(64, 0, 100, 64)))
        assertFalse(room.overlaps(box(0, 64, 64, 100)))
    }

    @Test
    fun `around puts the point in the middle`() {
        assertEquals(box(84, 184, 116, 216), BoundingBox.around(100.toFixed(), 200.toFixed(), radius = 16.toFixed()))
    }
}
