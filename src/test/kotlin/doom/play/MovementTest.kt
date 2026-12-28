package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class MovementTest {
    private val world = World(buildLevel(twoRooms()))
    private val rooms = world.level.sectors
    private val player = spawn(ThingType.PLAYER, x = 32)

    private fun spawn(type: ThingType, x: Int) = world.spawn(type, x.toFixed(), 32.toFixed())

    private fun Thing.tryMove(x: Int, y: Int) = tryMove(x.toFixed(), y.toFixed())

    @Test
    fun `moves inside a room`() {
        assertTrue(player.tryMove(x = 40, y = 24))

        assertEquals(40.toFixed() to 24.toFixed(), player.x to player.y)
    }

    @Test
    fun `a wall stops its side and not its center`() {
        assertTrue(player.tryMove(x = 16, y = 32))
        assertFalse(player.tryMove(x = 15, y = 32))

        assertEquals(16.toFixed(), player.x)
    }

    @Test
    fun `climbs a low step and changes sector`() {
        assertTrue(player.tryMove(x = 96, y = 32))

        assertEquals(8.toFixed(), player.floorZ)
        assertEquals(listOf(player), rooms.last().things)
        assertEquals(emptyList(), rooms.first().things)
    }

    @Test
    fun `is on the highest floor that it touches`() {
        player.tryMove(x = 56, y = 32)

        assertEquals(rooms.first(), player.sector)
        assertEquals(8.toFixed(), player.floorZ)
    }

    @Test
    fun `does not climb a high step`() {
        rooms.last().floorHeight = 24.toFixed()
        assertTrue(player.tryMove(x = 56, y = 32))

        player.tryMove(x = 32, y = 32)
        rooms.last().floorHeight = 25.toFixed()
        assertFalse(player.tryMove(x = 56, y = 32))
    }

    @Test
    fun `needs room for its height`() {
        rooms.last().ceilingHeight = (8 + 55).toFixed()
        assertFalse(player.tryMove(x = 96, y = 32))

        rooms.last().ceilingHeight = (8 + 56).toFixed()
        assertTrue(player.tryMove(x = 96, y = 32))
    }

    @Test
    fun `the player goes down any step and a monster does not`() {
        rooms.first().floorHeight = (-100).toFixed()
        val monster = spawn(ThingType.TROOP, x = 100)
        assertFalse(monster.tryMove(x = 80, y = 32))
        monster.remove()

        player.tryMove(x = 32, y = 32)
        player.moveTo(100.toFixed(), 32.toFixed(), floorZ = 8.toFixed(), ceilingZ = 128.toFixed())
        player.z = player.floorZ
        assertTrue(player.tryMove(x = 32, y = 32))
    }

    @Test
    fun `solid things stop it and items do not`() {
        val clip = spawn(ThingType.CLIP, x = 96)
        assertTrue(player.tryMove(x = 90, y = 32))
        clip.remove()
        player.tryMove(x = 32, y = 32)

        spawn(ThingType.BARREL, x = 96)
        assertFalse(player.tryMove(x = 71, y = 32))
        assertTrue(player.tryMove(x = 70, y = 32))
    }

    @Test
    fun `tells which thing is in the way`() {
        val barrel = spawn(ThingType.BARREL, x = 96)

        assertEquals(barrel, player.spotAt(80.toFixed(), 32.toFixed()).thing)
        assertNull(player.spotAt(40.toFixed(), 32.toFixed()).thing)
        assertNull(player.spotAt(2.toFixed(), 32.toFixed()).thing)
    }

    @Test
    fun `goes through everything without clipping`() {
        spawn(ThingType.BARREL, x = 96)
        player.flags += ThingFlag.NO_CLIP

        assertTrue(player.tryMove(x = 96, y = 32))
        assertTrue(player.tryMove(x = 500, y = 500))
        assertFalse(ThingFlag.NO_CLIP in ThingType.PLAYER.flags)
    }

    @Test
    fun `remembers the special lines that it would cross`() {
        val step = world.level.lines[3]
        step.special = 1

        assertEquals(listOf(step), player.spotAt(64.toFixed(), 32.toFixed()).specialLines)
        assertEquals(emptyList(), player.spotAt(32.toFixed(), 32.toFixed()).specialLines)
    }

    @Test
    fun `knows the lowest floor and the heights of a place`() {
        val spot = player.spotAt(64.toFixed(), 32.toFixed())

        assertEquals(listOf(Fixed.ZERO, 8.toFixed(), 128.toFixed()), listOf(spot.lowestFloor, spot.floor, spot.ceiling))
    }
}
