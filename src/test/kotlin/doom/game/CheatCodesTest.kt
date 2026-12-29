package doom.game

import doom.app.Key
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class CheatCodesTest {
    /** What the code returns for each key: a dash if it is not complete. */
    private fun CheatCode.typeAll(text: String): List<String> = text.map { type(Key(it)) ?: "-" }

    private fun code(word: String, parameters: Int = 0) = CheatCode(word, parameters) { null }

    @Test
    fun `a word is complete with its last letter, as many times as it is typed`() {
        val code = code("abc")
        assertEquals(listOf("-", "-", "", "-", "-", ""), code.typeAll("abcabc"))
    }

    @Test
    fun `a wrong key begins it again, and is not the first one of another try`() {
        assertEquals(List(4) { "-" }, code("abc").typeAll("abxc"))
        assertEquals(List(4) { "-" }, code("abc").typeAll("aabc"))
        assertEquals("", code("abc").typeAll("abxabc").last())
    }

    @Test
    fun `what comes after the word can be anything`() {
        assertEquals(listOf("-", "-", "-", "12"), code("ab", parameters = 2).typeAll("ab12"))
        assertEquals(listOf("-", "-", "-", "ab", "-"), code("ab", parameters = 2).typeAll("ababa"))
    }

    @Test
    fun `the arrows are not letters`() {
        val code = code("ab")
        code.type(Key('a'))
        assertNull(code.type(Key.UP))
        assertNull(code.type(Key('b')))
    }
}
