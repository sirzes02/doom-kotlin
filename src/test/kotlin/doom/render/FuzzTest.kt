package doom.render

import doom.video.Screen
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class FuzzTest {
    /** Each row has its number, and the table adds 100. */
    private val pixels = ByteArray(Screen.WIDTH * Screen.HEIGHT) { (it / Screen.WIDTH).toByte() }
    private val fuzz = Fuzz(ByteArray(256) { (it + 100).toByte() })

    private fun colorsAt(row: Int, count: Int) = List(count) { fuzz.colorAt(row * Screen.WIDTH, pixels).toInt() }

    @Test
    fun `takes the colors from below and from above`() {
        assertEquals(listOf(111, 109, 111, 109, 111, 111, 109), colorsAt(row = 10, count = 7))
    }

    @Test
    fun `goes on where it was, and starts again after 50`() {
        val first = colorsAt(row = 10, count = 50)

        assertEquals(29, first.count { it == 111 })
        assertEquals(first, colorsAt(row = 10, count = 50))
        colorsAt(row = 10, count = 1)
        assertEquals(first.drop(1), colorsAt(row = 10, count = 49))
    }
}
