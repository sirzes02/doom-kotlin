package doom.play

import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class ClampedTest {
    private var percent: Int by Clamped(50, 0..100)

    @Test
    fun `inside the range it is a property like any other`() {
        assertEquals(50, percent)
        percent += 20
        assertEquals(70, percent)
    }

    @Test
    fun `it stays at the ends`() {
        percent += 5000
        assertEquals(100, percent)

        percent = 0
        percent--
        assertEquals(0, percent)
    }
}
