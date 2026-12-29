package doom.video

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("video")
class ScreenTest {
    private val screen = Screen()

    /** Two columns: 1 above 2, and a 3 one row below the top. */
    private fun patch(leftOffset: Int = 0, topOffset: Int = 0) =
        Patch(
            leftOffset,
            topOffset,
            height = 2,
            columns = listOf(listOf(Post(0, byteArrayOf(1, 2))), listOf(Post(1, byteArrayOf(3)))),
        )

    @Test
    fun `reads and writes a pixel without sign`() {
        screen[319, 199] = 200

        assertEquals(200, screen[319, 199])
    }

    @Test
    fun `draws the posts and leaves the holes as they were`() {
        screen[11, 20] = 9

        screen.draw(patch(), x = 10, y = 20)

        assertEquals(listOf(1, 9), listOf(screen[10, 20], screen[11, 20]))
        assertEquals(listOf(2, 3), listOf(screen[10, 21], screen[11, 21]))
    }

    @Test
    fun `the offsets move the picture up and left`() {
        screen.draw(patch(leftOffset = 4, topOffset = 5), x = 10, y = 20)

        assertEquals(1, screen[6, 15])
    }

    @Test
    fun `draws the columns the other way round`() {
        screen.draw(patch(), flipped = true)

        assertEquals(listOf(3, 2), listOf(screen[0, 1], screen[1, 1]))
    }

    @Test
    fun `ignores a picture that does not fit`() {
        screen.draw(patch(), x = 319)
        screen.draw(patch(), y = -1)

        assertTrue(screen.pixels.all { it == 0.toByte() })
    }

    @Test
    fun `a floor covers the rows that it is told`() {
        screen.fill(ByteArray(64 * 64) { (it % 64).toByte() }, rows = 100)
        assertEquals(listOf(0, 63, 0, 63), listOf(0, 63, 64, 319).map { screen[it, 99] })
        assertEquals(0, screen[63, 100])
    }

    @Test
    fun `a single column of a picture can be anywhere`() {
        screen.drawColumn(patch(), column = 1, x = 30, top = 5)
        assertEquals(listOf(0, 3), listOf(screen[30, 5], screen[30, 6]))
    }
}
