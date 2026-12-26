package doom.play

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class ThinkersTest {
    private val thinkers = Thinkers()
    private val turns = mutableListOf<String>()

    /** Writes its name when it is its turn, and then does [action]. */
    private inner class Named(private val name: String, private val action: Named.() -> Unit = {}) : Thinker() {
        override fun think() {
            turns += name
            action()
        }

        override fun toString() = name
    }

    @Test
    fun `all think in the order in which they came`() {
        for (name in listOf("a", "b", "c")) thinkers += Named(name)

        thinkers.run()

        assertEquals(listOf("a", "b", "c"), turns)
    }

    @Test
    fun `one that is removed does not think again`() {
        thinkers += Named("a") { remove() }
        thinkers += Named("b")

        repeat(2) { thinkers.run() }

        assertEquals(listOf("a", "b", "b"), turns)
    }

    @Test
    fun `one that is removed before its turn loses it`() {
        val last = Named("b")
        thinkers += Named("a") { last.remove() }
        thinkers += last

        thinkers.run()

        assertEquals(listOf("a"), turns)
    }

    @Test
    fun `one that comes during the tic thinks in the same tic`() {
        thinkers += Named("a") { if (turns.size == 1) thinkers += Named("b") }

        thinkers.run()

        assertEquals(listOf("a", "b"), turns)
    }

    @Test
    fun `it can be used as any other collection`() {
        thinkers += Named("a")
        thinkers += Named("b").apply { remove() }

        assertEquals(listOf("a"), thinkers.map { it.toString() })
        assertEquals(0, thinkers.filterIsInstance<Thing>().size)
    }

    @Test
    fun `there is nothing after the last one`() {
        assertFailsWith<NoSuchElementException> { thinkers.iterator().next() }
    }
}
