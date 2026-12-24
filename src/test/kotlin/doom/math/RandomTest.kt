package doom.math

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("math")
class RandomTest {
    @Test
    fun `starts at the second number of the table`() {
        val random = Random()

        assertEquals(listOf(8, 109, 220, 222, 241), List(5) { random.next() })
    }

    @Test
    fun `repeats after 256 numbers`() {
        val random = Random()
        val first = List(256) { random.next() }

        assertEquals(0, random.index)
        assertEquals(first, List(256) { random.next() })
    }

    @Test
    fun `the table is the original one`() {
        val random = Random()

        assertEquals(32_986, (1..256).sumOf { random.next() })
    }

    @Test
    fun `two sequences do not affect each other`() {
        val play = Random()
        val menu = Random()
        repeat(10) { menu.next() }

        assertEquals(8, play.next())
    }

    @Test
    fun `can start at any position and be reset`() {
        val random = Random(index = 255)
        assertEquals(0, random.next())

        random.next()
        random.reset()
        assertEquals(0, random.index)
    }

    @Test
    fun `rejects a position outside the table`() {
        assertFailsWith<IllegalArgumentException> { Random(index = 256) }
    }
}
