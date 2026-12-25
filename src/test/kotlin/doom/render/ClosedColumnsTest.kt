package doom.render

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class ClosedColumnsTest {
    private val columns = ClosedColumns(320)

    private fun open(first: Int, last: Int): List<IntRange> = buildList {
        columns.forEachOpen(first, last) { from, to -> add(from..to) }
    }

    @Test
    fun `everything is open at the start`() {
        assertEquals(listOf(0..319), open(0, 319))
    }

    @Test
    fun `gives the holes between what is closed`() {
        columns.close(100, 149)
        columns.close(10, 19)

        assertEquals(listOf(0..9, 20..99, 150..319), open(0, 319))
        assertEquals(listOf(20..29), open(15, 29))
        assertEquals(emptyList(), open(110, 120))
    }

    @Test
    fun `ranges that touch become one`() {
        columns.close(10, 19)
        columns.close(30, 39)
        assertFalse(columns.areClosed(15, 35))

        columns.close(20, 29)

        assertTrue(columns.areClosed(10, 39))
        assertEquals(listOf(0..9, 40..319), open(0, 319))
    }

    @Test
    fun `has room for every second column`() {
        for (x in 0..<320 step 2) columns.close(x, x)

        assertEquals(160, open(0, 319).size)
    }
}
