package doom.video

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("video")
class LinesTest {
    /** The pixels that a line paints, by rows. */
    private fun pixelsOf(start: Pixel, end: Pixel, height: Int = Screen.HEIGHT): List<Pair<Int, Int>> {
        val screen = Screen().apply { drawLine(start, end, color = 5, height) }
        return screen.pixels.indices
            .filter { screen.pixels[it].toInt() == 5 }
            .map { it % Screen.WIDTH to it / Screen.WIDTH }
    }

    @Test
    fun `a line has both of its ends`() {
        assertEquals(listOf(3 to 4), pixelsOf(Pixel(3, 4), Pixel(3, 4)))
        assertEquals((3..6).map { it to 4 }, pixelsOf(Pixel(3, 4), Pixel(6, 4)))
        assertEquals((4..7).map { 3 to it }, pixelsOf(Pixel(3, 7), Pixel(3, 4)))
    }

    @Test
    fun `it goes in any direction`() {
        assertEquals(listOf(0 to 0, 1 to 1, 2 to 2), pixelsOf(Pixel(0, 0), Pixel(2, 2)))
        assertEquals(listOf(2 to 0, 1 to 1, 0 to 2), pixelsOf(Pixel(0, 2), Pixel(2, 0)))
        assertEquals(listOf(0 to 0, 1 to 0, 2 to 1, 3 to 1), pixelsOf(Pixel(0, 0), Pixel(3, 1)))
    }

    @Test
    fun `what is out of the screen is cut`() {
        assertEquals((0..5).map { it to 9 }, pixelsOf(Pixel(-50, 9), Pixel(5, 9)))
        assertEquals((317..319).map { it to 9 }, pixelsOf(Pixel(400, 9), Pixel(317, 9)))
        assertEquals((0..2).map { 9 to it }, pixelsOf(Pixel(9, 2), Pixel(9, -70)))
        assertEquals((165..167).map { 9 to it }, pixelsOf(Pixel(9, 300), Pixel(9, 165), height = 168))
    }

    @Test
    fun `a line that crosses the whole screen is seen from side to side`() {
        val columns = pixelsOf(Pixel(-320, -200), Pixel(640, 400)).map { [x, _] -> x }
        assertEquals((0..319).toList(), columns.sorted())
    }

    @Test
    fun `a line that only passes near the screen is not seen`() {
        assertTrue(pixelsOf(Pixel(-10, 5), Pixel(-1, 90)).isEmpty())
        assertTrue(pixelsOf(Pixel(-100, 50), Pixel(50, -100)).isEmpty())
    }

    @Test
    fun `a line can be much longer than the screen`() {
        assertEquals(320, pixelsOf(Pixel(-1_000_000, 100), Pixel(1_000_000, 100)).size)
        val rows = pixelsOf(Pixel(-900_000, -900_000), Pixel(900_000, 900_000)).map { [_, y] -> y }
        assertEquals((0..199).toSet(), rows.toSet())
    }
}
