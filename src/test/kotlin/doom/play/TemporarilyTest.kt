package doom.play

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class TemporarilyTest {
    private var number = 1

    @Test
    fun `the property only has the other value while the action runs`() {
        val double = temporarily(::number, 5) { number * 2 }

        assertEquals(10, double)
        assertEquals(1, number)
    }

    @Test
    fun `its old value comes back even if something goes wrong`() {
        assertFailsWith<IllegalStateException> { temporarily(::number, 5) { error("no") } }
        assertEquals(1, number)
    }

    @Test
    fun `the action can leave the function that calls it`() {
        fun leave(): Int = temporarily(::number, 5) { return number }

        assertEquals(5, leave())
        assertEquals(1, number)
    }
}
