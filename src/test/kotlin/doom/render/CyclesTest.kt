package doom.render

import doom.wad.WadException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class CyclesTest {
    private val names = listOf("WALL", "FIRE1", "FIRE2", "FIRE3", "DOOR")

    private val cycles = Cycles(names, listOf("FIRE1" to "FIRE3", "WATER1" to "WATER4"))

    @Test
    fun `each picture is seen for 8 tics`() {
        val seen = (0..<32).map { cycles.nameAt("FIRE1", time = it) }

        // FIRE1 is the picture 1 of the list, so it begins with the second one of its cycle
        assertEquals(listOf("FIRE2", "FIRE3", "FIRE1", "FIRE2"), seen.chunked(8).map { it.distinct().single() })
    }

    @Test
    fun `the pictures of a cycle are never the same at the same time`() {
        for (time in 0..<48) {
            val seen = listOf("FIRE1", "FIRE2", "FIRE3").map { cycles.nameAt(it, time) }
            assertEquals(3, seen.toSet().size)
        }
    }

    @Test
    fun `the others do not change`() {
        for (name in listOf("WALL", "DOOR", "WATER1", "other")) assertEquals(name, cycles.nameAt(name, time = 100))
    }

    @Test
    fun `the name can be in lower case`() {
        assertEquals("FIRE2", cycles.nameAt("fire1", time = 0))
    }

    @Test
    fun `a cycle needs at least two pictures, in order`() {
        for (last in listOf("FIRE1", "WALL", "OTHER")) {
            assertFailsWith<WadException>(last) { Cycles(names, listOf("FIRE1" to last)) }
        }
    }
}
