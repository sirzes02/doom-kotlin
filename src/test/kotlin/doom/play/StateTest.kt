package doom.play

import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class StateTest {
    @Test
    fun `after a state comes the one written below`() {
        assertEquals(State.TROO_STND2, State.TROO_STND.next)
    }

    @Test
    fun `a state can jump to another one or to itself`() {
        assertEquals(State.TROO_STND, State.TROO_STND2.next)
        assertEquals(State.PUNCH, State.PUNCH.next)
    }

    @Test
    fun `a missile disappears after its last state`() {
        val explosion = generateSequence(State.TBALLX1, State::next).toList()

        assertEquals(listOf(State.TBALLX1, State.TBALLX2, State.TBALLX3), explosion)
    }

    @Test
    fun `a dead monster stays on the floor`() {
        val last = generateSequence(State.TROO_DIE1, State::next).last()

        assertEquals(State.TROO_DIE5, last)
        assertEquals(-1, last.tics)
        assertNull(last.next)
    }

    @Test
    fun `every state with an end knows what comes next or disappears`() {
        val last = State.entries.last()

        assertNotNull(last.next)
        assertEquals(967, State.entries.size)
    }

    @Test
    fun `every frame is a sprite and a letter`() {
        val frame = Regex("[A-Z0-9]{4}[A-Z\\[\\\\\\]]")

        assertTrue(State.entries.all { frame.matches(it.frame) })
    }
}
