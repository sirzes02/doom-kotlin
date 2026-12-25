package doom.app

import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("app")
class TicClockTest {
    @Test
    fun `counts 35 tics per second from the moment it is made`() {
        var now = 5_000_000_000L
        val clock = TicClock { now }
        assertEquals(0, clock.tics())

        now += 28_571_428
        assertEquals(0, clock.tics())
        now += 1
        assertEquals(1, clock.tics())

        now = 65_000_000_000
        assertEquals(60 * 35, clock.tics())
    }
}
