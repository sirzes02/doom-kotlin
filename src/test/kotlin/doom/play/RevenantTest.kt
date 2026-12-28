package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class RevenantTest {
    private val world = World(buildLevel(twoRooms()))
    private val prey = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO).thing
    private val revenant = world.spawn(ThingType.UNDEAD, 100.toFixed(), 32.toFixed()).also { it.target = prey }
    private val heard = mutableListOf<Sound>()

    init {
        world.onSound = { sound, _ -> heard += sound }
    }

    private fun things(type: ThingType) = world.thinkers.filterIsInstance<Thing>().filter { it.type == type }

    /** A missile in the middle of the second room, that flies to the west. */
    private fun spawnTracer(): Thing =
        world.spawn(ThingType.TRACER, 96.toFixed(), 32.toFixed(), 40.toFixed()).also {
            it.target = revenant
            it.tracer = prey
            it.flyTowards(Angle.DEG_180)
        }

    @Test
    fun `its missile comes out of its shoulders and knows whom to follow`() {
        revenant.act(Action.SKEL_MISSILE)
        val missile = things(ThingType.TRACER).single()

        assertSame(prey, missile.tracer)
        assertSame(revenant, missile.target)
        assertEquals(8.toFixed(), revenant.z)
        assertTrue(missile.z > (8 + 32 + 14).toFixed())
        assertTrue(missile.x < 90.toFixed())
    }

    @Test
    fun `the missile turns a bit each time until it looks at its enemy`() {
        val missile = spawnTracer()
        missile.flyTowards(Angle.DEG_90)
        missile.followEnemy()
        assertEquals(Angle.DEG_90 + Angle(0xc00_0000u), missile.angle)
        assertTrue(missile.momentumX < Fixed.ZERO)

        repeat(10) { missile.followEnemy() }
        assertEquals(missile.angleTo(prey), missile.angle)
    }

    @Test
    fun `it turns to the nearest side`() {
        val missile = spawnTracer()
        missile.flyTowards(Angle.DEG_270)
        missile.followEnemy()
        assertEquals(Angle.DEG_270 - Angle(0xc00_0000u), missile.angle)

        // Right behind it, both sides are the same: it turns to the left
        missile.flyTowards(missile.angleTo(prey) - Angle.DEG_180)
        val before = missile.angle
        missile.followEnemy()
        assertEquals(before + Angle(0xc00_0000u), missile.angle)
    }

    @Test
    fun `it goes up or down little by little`() {
        val missile = spawnTracer()
        missile.z = 100.toFixed()
        missile.followEnemy()
        assertEquals(-Fixed(0x2000), missile.momentumZ)

        missile.z = 10.toFixed()
        missile.followEnemy()
        assertEquals(Fixed.ZERO, missile.momentumZ)
    }

    @Test
    fun `it only turns one of every four tics, and not after a dead enemy`() {
        val missile = spawnTracer()
        missile.flyTowards(Angle.DEG_90)
        prey.health = 0
        missile.followEnemy()
        assertEquals(Angle.DEG_90, missile.angle)
        assertEquals(1, things(ThingType.SMOKE).size)
        assertEquals(1, things(ThingType.PUFF).size)

        prey.health = 100
        world.tick()
        missile.followEnemy()
        assertEquals(1, things(ThingType.PUFF).size)
    }

    @Test
    fun `from near it uses its fists`() {
        revenant.act(Action.SKEL_WHOOSH)
        revenant.act(Action.SKEL_FIST)
        assertEquals(100, prey.health)

        prey.moveTo(60.toFixed(), 32.toFixed(), Fixed.ZERO, 128.toFixed())
        revenant.act(Action.SKEL_FIST)
        assertTrue(prey.health in 100 - 60..100 - 6)
        assertEquals(listOf(Sound.SKESWG, Sound.SKEPCH), heard.filter { it != Sound.PLPAIN })
    }

    @Test
    fun `without an enemy it does nothing`() {
        revenant.target = null
        for (action in listOf(Action.SKEL_WHOOSH, Action.SKEL_FIST, Action.SKEL_MISSILE)) revenant.act(action)

        assertTrue(heard.isEmpty())
        assertTrue(things(ThingType.TRACER).isEmpty())
    }
}
