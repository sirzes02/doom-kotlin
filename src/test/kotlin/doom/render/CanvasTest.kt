package doom.render

import doom.math.Fixed
import doom.math.toFixed
import doom.video.Post
import doom.video.Screen
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class CanvasTest {
    private val screen = Screen()
    private val canvas = Canvas(screen, Viewport(320, 200), Fuzz(ByteArray(256) { (it + 1).toByte() }))
    private val source = ByteArray(128) { it.toByte() }

    /** Adds 100, so the colors go past 127. */
    private val colors = ByteArray(256) { (it + 100).toByte() }

    private fun draw(top: Int, bottom: Int, middle: Fixed, step: Fixed): List<Int> {
        canvas.drawColumn(x = 5, top, bottom, source, colors, middle, step)
        return (top..bottom).map { screen[5, it] }
    }

    @Test
    fun `stretches the source and changes its colors`() {
        assertEquals(listOf(140, 140, 141, 141), draw(top = 100, bottom = 103, 40.toFixed(), Fixed.ONE / 2.toFixed()))
        assertEquals(0, screen[5, 99])
        assertEquals(0, screen[5, 104])
        assertEquals(0, screen[6, 100])
    }

    @Test
    fun `the source repeats every 128 pixels, up and down`() {
        assertEquals(listOf(226, 227, 100, 101), draw(top = 98, bottom = 101, Fixed.ZERO, Fixed.ONE))
    }

    @Test
    fun `draws nothing when there are no rows`() {
        assertEquals(emptyList(), draw(top = 100, bottom = 99, Fixed.ZERO, Fixed.ONE))
        assertEquals(0, screen[5, 100])
    }

    @Test
    fun `a shadow changes what was there and leaves the edges alone`() {
        for (row in 0..199) screen[5, row] = 10
        canvas.drawShadow(x = 5, top = 0, bottom = 199)

        assertEquals(listOf(10, 10), listOf(screen[5, 0], screen[5, 199]))
        assertEquals(11, screen[5, 1])
        assertTrue((1..198).all { screen[5, it] > 10 })
        assertEquals(0, screen[6, 100])
    }

    @Test
    fun `without colors only the shadow of a post is drawn`() {
        val posts = listOf(Post(top = 0, pixels = ByteArray(4)))
        val one = Fixed.ONE
        canvas.drawPosts(x = 5, posts, colors = null, Fixed.ZERO, one, one, ceilingClip = -1, floorClip = 102)

        assertEquals(listOf(0, 1, 1, 0), (99..102).map { screen[5, it] }.map { minOf(it, 1) })
    }

    @Test
    fun `a span crosses the flat in any direction`() {
        val flat = ByteArray(64 * 64) { (it / 64).toByte() }

        canvas.drawSpan(9, 5, 8, flat, colors, x = Fixed.ZERO, y = 62.toFixed(), stepX = Fixed.ONE, stepY = Fixed.ONE)

        assertEquals(listOf(0, 162, 163, 100, 101, 0), (4..9).map { screen[it, 9] })
    }
}
