package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64). The second one, from there to (128, 64), is a closed door. */
@Tag("play")
class UseTest {
    private val heard = mutableListOf<Sound>()

    private fun startWith(special: Int, flags: Int = 4): World =
        World(buildLevel(twoRooms(middleSpecial = special, middleFlags = flags))).also { world ->
            world.level.sectors[1].let { it.ceilingHeight = it.floorHeight }
            world.onSound = { sound, _ -> heard += sound }
        }

    private val World.door: Thinker?
        get() = level.sectors[1].mover

    private val World.middle: Line
        get() = level.lines.first { it.left != null }

    @Test
    fun `a wall only answers with a grunt`() {
        val world = startWith(special = 1)
        world.spawnPlayer(32.toFixed(), 32.toFixed(), Angle.DEG_90).thing.useLineAhead()

        assertEquals(listOf(Sound.NOWAY), heard)
        assertNull(world.door)
    }

    @Test
    fun `it goes through a hole that does nothing, and does not get farther than the arm`() {
        val world = startWith(special = 0)
        world.level.sectors[1].ceilingHeight = 128.toFixed()
        world.spawnPlayer(40.toFixed(), 32.toFixed(), Angle.ZERO).thing.useLineAhead()

        assertTrue(heard.isEmpty())
    }

    @Test
    fun `a door does not open from behind`() {
        val world = startWith(special = 1)
        world.spawnPlayer(90.toFixed(), 32.toFixed(), Angle.DEG_180).thing.useLineAhead()

        assertNull(world.door)
        assertTrue(heard.isEmpty())
    }

    @Test
    fun `the key has to be pressed again to use something else`() {
        val world = startWith(special = 1)
        val player = world.spawnPlayer(40.toFixed(), 32.toFixed(), Angle.ZERO)

        // It was already pressed when the level began
        player.command = Command(isUsing = true)
        world.tick()
        assertNull(world.door)

        player.command = Command()
        world.tick()
        player.command = Command(isUsing = true)
        repeat(3) { world.tick() }
        assertEquals(DoorPhase.Opening, (world.door as Door).phase)
    }

    @Test
    fun `the monsters only use some doors`() {
        for (special in listOf(26, 27, 28, 31, 117, 118)) {
            val world = startWith(special)
            assertFalse(world.spawn(ThingType.TROOP, 32.toFixed(), 32.toFixed()).use(world.middle))
            assertNull(world.door)
        }

        // They believe that these ones open too, but they have no keys
        for (special in listOf(32, 33, 34)) {
            val world = startWith(special)
            assertTrue(world.spawn(ThingType.TROOP, 32.toFixed(), 32.toFixed()).use(world.middle))
            assertNull(world.door)
        }
        assertTrue(heard.isEmpty())
    }

    @Test
    fun `the monsters do not know the secret doors`() {
        val world = startWith(special = 1, flags = 4 or LineFlag.SECRET.bit)

        assertFalse(world.spawn(ThingType.TROOP, 32.toFixed(), 32.toFixed()).use(world.middle))
        assertNull(world.door)
    }

    @Test
    fun `a monster opens the door that it walks into, and waits`() {
        val world = startWith(special = 1)
        val imp = world.spawn(ThingType.TROOP, 42.toFixed(), 32.toFixed())
        imp.target = world.spawn(ThingType.BARREL, 100.toFixed(), 32.toFixed())
        imp.direction = Direction.EAST
        imp.stepsLeft = 5
        imp.act(Action.CHASE)

        assertNotNull(world.door)
        assertNull(imp.direction)
        assertEquals(42.toFixed(), imp.x)
    }
}
