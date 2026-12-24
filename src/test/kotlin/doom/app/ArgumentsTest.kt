package doom.app

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("app")
class ArgumentsTest {
    private fun arguments(line: String) = Arguments(line.split(" "))

    @Test
    fun `finds a parameter in upper or lower case`() {
        assertTrue("-fast" in arguments("-nomonsters -FAST"))
        assertFalse("-respawn" in arguments("-nomonsters -FAST"))
    }

    @Test
    fun `gives the word after a parameter`() {
        assertEquals("demo1", arguments("-playdemo demo1")["-playdemo"])
    }

    @Test
    fun `gives null without the parameter or its value`() {
        assertNull(arguments("-fast")["-playdemo"])
        assertNull(arguments("-fast -playdemo")["-playdemo"])
    }

    @Test
    fun `reads numbers`() {
        assertEquals(4, arguments("-skill 4").number("-skill"))
        assertNull(arguments("-skill hard").number("-skill"))
        assertNull(arguments("-fast").number("-skill"))
    }

    @Test
    fun `lists the words up to the next parameter`() {
        val arguments = arguments("-file one.wad two.wad -skill 4")

        assertEquals(listOf("one.wad", "two.wad"), arguments.list("-file"))
        assertEquals(emptyList(), arguments.list("-warp"))
    }
}
