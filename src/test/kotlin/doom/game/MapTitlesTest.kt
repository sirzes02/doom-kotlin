package doom.game

import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class MapTitlesTest {
    private fun titleOf(name: String): String? = MapName.parse(name)?.title

    @Test
    fun `each map has its title`() {
        assertEquals("E1M1: Hangar", titleOf("E1M1"))
        assertEquals("E4M9: Fear", titleOf("E4M9"))
        assertEquals("level 1: entryway", titleOf("MAP01"))
        assertEquals("level 32: grosse", titleOf("MAP32"))
    }

    @Test
    fun `an unknown map has only its name`() {
        assertEquals(listOf<String?>("E5M1", "E1M0", "MAP33"), listOf("E5M1", "E1M0", "MAP33").map { titleOf(it) })
    }
}
