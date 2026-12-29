package doom.ui

import doom.video.Screen
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Each row of the first picture has its number as its color, and the second one is all of 255. */
@Tag("ui")
class WipeTest {
    private val before = ByteArray(Screen.WIDTH * Screen.HEIGHT) { (it / Screen.WIDTH).toByte() }
    private val after = ByteArray(before.size) { -1 }
    private val wipe = Wipe(before, after)
    private val screen = Screen()

    /** How many rows each column has fallen. */
    private fun fallen(): List<Int> {
        wipe.draw(screen)
        return (0..<Screen.WIDTH).map { x -> (0..<Screen.HEIGHT).count { screen[x, it] == 255 } }
    }

    @Test
    fun `at first nothing has changed`() {
        assertEquals(setOf(0), fallen().toSet())
        assertTrue(before.contentEquals(screen.pixels))
    }

    @Test
    fun `the columns fall by pairs, near those next to them`() {
        repeat(18) { wipe.tick() }
        val rows = fallen()
        assertTrue(rows.toSet().size > 3)
        assertEquals(
            rows.filterIndexed { index, _ -> index % 2 == 0 },
            rows.filterIndexed { index, _ -> index % 2 == 1 })
        // What is seen there is the top of the picture
        for ([x, fallen] in rows.withIndex()) if (fallen < Screen.HEIGHT) assertEquals(0, screen[x, fallen])
    }

    @Test
    fun `each one goes faster and faster, and then always the same`() {
        repeat(40) { if (fallen()[0] == 0) wipe.tick() }
        val seen = List(7) { fallen()[0].also { wipe.tick() } }
        assertEquals(listOf(1, 3, 7, 15, 31, 39, 47), seen)
    }

    @Test
    fun `it ends when nothing of the first picture is left`() {
        var tics = 0
        while (!wipe.isOver) {
            assertFalse(tics > 50)
            wipe.tick()
            tics++
        }
        assertEquals(setOf(Screen.HEIGHT), fallen().toSet())
    }
}
