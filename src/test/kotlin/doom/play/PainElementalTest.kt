package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class PainElementalTest {
    private val world = World(buildLevel(twoRooms()))
    private val prey = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO).thing
    private fun spawnPain(x: Int) =
        world.spawn(ThingType.PAIN, x.toFixed(), 32.toFixed()).also { it.target = prey }

    private fun skulls() = world.thinkers.filterIsInstance<Thing>().filter { it.type == ThingType.SKULL }

    @Test
    fun `it spits skulls that fly to its enemy`() {
        prey.moveTo(16.toFixed(), 32.toFixed(), Fixed.ZERO, 128.toFixed())
        spawnPain(x = 124).act(Action.PAIN_ATTACK)
        val skull = skulls().single()

        assertSame(prey, skull.target)
        assertTrue(ThingFlag.SKULL_FLY in skull.flags)
        assertTrue(skull.momentumX < (-19).toFixed())
        // 4 units, and one and a half times both radii
        assertEquals(124 - 4 - 70.5, skull.x.bits / 65536.0, absoluteTolerance = 0.01)
    }

    @Test
    fun `a skull without a place dies at once`() {
        spawnPain(x = 80).act(Action.PAIN_ATTACK)

        assertTrue(skulls().single().health <= 0)
        assertEquals(100, prey.health)
    }

    @Test
    fun `when it dies three skulls come out, but not towards its enemy`() {
        val pain = spawnPain(x = 80)
        pain.act(Action.PAIN_DIE)

        assertFalse(ThingFlag.SOLID in pain.flags)
        assertEquals(3, skulls().size)
    }

    @Test
    fun `there are not too many skulls`() {
        repeat(20) { world.spawn(ThingType.SKULL, 100.toFixed(), 32.toFixed()) }
        val pain = spawnPain(x = 80)
        pain.act(Action.PAIN_DIE)
        assertEquals(21, skulls().size)
    }

    @Test
    fun `without an enemy it does not spit`() {
        val pain = spawnPain(x = 80)
        pain.target = null
        pain.act(Action.PAIN_ATTACK)
        assertTrue(skulls().isEmpty())
        assertEquals(Fixed.ZERO, pain.momentumX)
    }
}
