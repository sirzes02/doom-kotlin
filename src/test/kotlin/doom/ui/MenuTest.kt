package doom.ui

import doom.app.Key
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("ui")
class MenuTest {
    private val letters = menu(x = 10, y = 20, firstItem = 1) {
        decoration("TITLE", x = 1, y = 2)
        for (letter in "abcb") item("M_$letter", letter)
    }

    @Test
    fun `a menu is what is written between its braces, in order`() {
        assertEquals(listOf(10, 20), listOf(letters.x, letters.y))
        assertEquals(listOf("TITLE"), letters.decorations.map { it.picture })
        assertEquals(listOf<String?>("M_a", "M_b", "M_c", "M_b"), letters.items.map { it.picture })
        assertEquals("M_b", letters.chosen.picture)
    }

    @Test
    fun `an item can have nothing at all`() {
        val item = menu(x = 0, y = 0) { item() }.chosen

        assertNull(item.picture)
        assertNull(item.key)
        assertNull(item.action)
    }

    @Test
    fun `the cursor goes around`() {
        val seen = List(4) { letters.cursor.also { letters.move(1) } }
        assertEquals(listOf(1, 2, 3, 0), seen)

        repeat(2) { letters.move(-1) }
        assertEquals(3, letters.cursor)
    }

    @Test
    fun `a key looks for its item after the cursor, and then from the beginning`() {
        assertTrue(letters.jumpTo(Key('b')))
        assertEquals(3, letters.cursor)
        assertTrue(letters.jumpTo(Key('b')))
        assertEquals(1, letters.cursor)

        assertFalse(letters.jumpTo(Key('z')))
        assertEquals(1, letters.cursor)
    }

    @Test
    fun `an item is found even if it is the one that is chosen`() {
        letters.jumpTo(Key('c'))
        assertTrue(letters.jumpTo(Key('c')))
        assertEquals(2, letters.cursor)
    }
}
