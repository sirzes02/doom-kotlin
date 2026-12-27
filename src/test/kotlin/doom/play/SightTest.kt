package doom.play

import doom.math.toFixed
import doom.testsupport.twoRooms
import doom.wad.Lump
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class SightTest {
    private val world = World(buildLevel(twoRooms()))
    private val rooms = world.level.sectors
    private val player = world.spawn(ThingType.PLAYER, 32.toFixed(), 32.toFixed())
    private val monster = world.spawn(ThingType.TROOP, 96.toFixed(), 40.toFixed())

    @Test
    fun `sees through the hole between two sectors`() {
        assertTrue(player.sees(monster))
        assertTrue(monster.sees(player))
    }

    @Test
    fun `does not see through a closed door`() {
        rooms.last().ceilingHeight = rooms.last().floorHeight

        assertFalse(player.sees(monster))
    }

    @Test
    fun `sees over a step while something of the other one shows`() {
        rooms.last().floorHeight = 60.toFixed()
        assertFalse(player.sees(monster))

        // The monster is still in the floor of before: now it goes up with it
        monster.z = 60.toFixed()
        assertTrue(player.sees(monster))
    }

    @Test
    fun `does not see through a wall`() {
        val outside = world.spawn(ThingType.TROOP, 200.toFixed(), 32.toFixed())

        assertFalse(player.sees(outside))
    }

    @Test
    fun `the reject table has a bit for each pair of sectors`() {
        // From the first sector to the second one is the bit 1
        val reject = Reject.read(Lump("REJECT", ByteBuffer.wrap(byteArrayOf(0b0010))), sectorCount = 2)

        assertTrue(reject[rooms.first(), rooms.last()])
        assertFalse(reject[rooms.last(), rooms.first()])
    }

    @Test
    fun `knows the side of a point and when it is on the line`() {
        val step = world.level.lines[3]
        val sides = listOf(32, 64, 96).map { step.sideOf(it.toFixed(), 32.toFixed()) }

        assertEquals(LineSide.ON, sides[1])
        assertEquals(setOf(LineSide.LEFT, LineSide.RIGHT), setOf(sides.first(), sides.last()))
    }
}
