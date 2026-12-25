package doom.app

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("app")
class EventTest {
    @Test
    fun `letters have their code in lower case`() {
        assertEquals(97, Key('A').code)
        assertEquals(Key('w'), Key('W'))
    }

    @Test
    fun `the function keys have the numbers of the original`() {
        assertEquals(listOf(0xbb, 0xc4, 0xd7, 0xd8), listOf(1, 10, 11, 12).map { Key.function(it).code })
        assertFailsWith<IllegalArgumentException> { Key.function(13) }
    }

    @Test
    fun `events with the same key are equal`() {
        assertEquals(Event.KeyDown(Key.ENTER), Event.KeyDown(Key(13)))
        assertEquals("Quit", Event.Quit.toString())
    }
}
