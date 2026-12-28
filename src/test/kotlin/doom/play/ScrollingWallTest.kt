package doom.play

import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class ScrollingWallTest {
    @Test
    fun `only the front of its line moves, one unit in each tic`() {
        val level = buildLevel(twoRooms(middleSpecial = 48))
        val line = level.lines.first { it.left != null }
        val world = startWorld(level)
        repeat(10) { world.tick() }

        assertEquals(10.toFixed(), line.right.textureOffset)
        assertEquals(0.toFixed(), line.left?.textureOffset)
        assertEquals(1, world.thinkers.count())
    }
}
