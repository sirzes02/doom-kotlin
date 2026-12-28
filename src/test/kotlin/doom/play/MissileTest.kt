package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.render.SKY_FLAT
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class MissileTest {
    private var world = World(buildLevel(twoRooms()))
    private val shooter = spawn(ThingType.PLAYER, x = 20)

    private fun spawn(type: ThingType, x: Int) = world.spawn(type, x.toFixed(), 32.toFixed())

    private fun all(type: ThingType) = world.thinkers.filterIsInstance<Thing>().filter { it.type == type }

    private fun Thing.launched(type: ThingType): Thing = launch(type).let { all(type).last() }

    private val Thing.hasBurst: Boolean
        get() = ThingFlag.MISSILE !in flags

    /** The sines of the tables are not exact, so neither are the moves. */
    private fun assertNear(expected: Int, actual: Fixed) =
        assertTrue((actual - expected.toFixed()).absoluteValue < Fixed.ONE shr 4, "$expected, not $actual")

    @Test
    fun `it leaves from the hands of the shooter`() {
        val rocket = shooter.launched(ThingType.ROCKET)

        // Half of its first step is already done
        assertNear(30, rocket.x)
        assertNear(32, rocket.y)
        assertEquals(32.toFixed(), rocket.z)
        assertNear(20, rocket.momentumX)
        assertEquals(shooter, rocket.target)
        assertFalse(rocket.hasBurst)
    }

    @Test
    fun `flies without friction until a wall and explodes`() {
        val rocket = shooter.launched(ThingType.ROCKET)
        world.tick()
        assertNear(20, rocket.momentumX)

        repeat(5) { world.tick() }
        assertTrue(rocket.hasBurst)
        assertEquals(State.EXPLODE1, rocket.state)
        assertEquals(Fixed.ZERO, rocket.momentumX)

        repeat(30) { world.tick() }
        assertTrue(rocket.isRemoved)
    }

    @Test
    fun `hurts what it hits, and the shooter is to blame`() {
        val monster = spawn(ThingType.SERGEANT, x = 100)
        val plasma = shooter.launched(ThingType.PLASMA)
        repeat(4) { world.tick() }

        assertTrue(plasma.hasBurst)
        assertTrue(150 - monster.health in 5..40 step 5)
        assertEquals(shooter, monster.target)
    }

    @Test
    fun `goes up to what it aims at`() {
        spawn(ThingType.SERGEANT, x = 100).z = 60.toFixed()

        assertTrue(shooter.launched(ThingType.ROCKET).momentumZ > Fixed.ZERO)
    }

    @Test
    fun `aims a bit to the sides`() {
        val monster = spawn(ThingType.SERGEANT, x = 100)
        shooter.angle = Angle(0x1800_0000u)

        // It goes 5.6 degrees to one side, and not exactly to the monster
        assertEquals(Angle(0x1400_0000u), shooter.launched(ThingType.ROCKET).angle)
        monster.remove()
        assertEquals(shooter.angle, shooter.launched(ThingType.ROCKET).angle)
    }

    @Test
    fun `passes below what is high enough`() {
        val monster = spawn(ThingType.SKULL, x = 70)
        monster.z = 72.toFixed()
        shooter.angle = Angle.ZERO
        val rocket = world.spawn(ThingType.ROCKET, 30.toFixed(), 32.toFixed(), 32.toFixed())

        assertFalse(rocket.isStoppedBy(monster))
        monster.z = 40.toFixed()
        assertTrue(rocket.isStoppedBy(monster))
    }

    @Test
    fun `explodes at once if something is too near`() {
        val barrel = spawn(ThingType.BARREL, x = 48)
        val plasma = shooter.launched(ThingType.PLASMA)

        assertTrue(plasma.hasBurst)
        assertTrue(barrel.health < 20)
    }

    @Test
    fun `the monsters do not hurt those of their kind`() {
        fun damageOf(shooterType: ThingType, victimType: ThingType, missile: ThingType): Int {
            world = World(buildLevel(twoRooms()))
            val victim = spawn(victimType, x = 90)
            val plasma = spawn(shooterType, x = 25).launched(missile)
            repeat(6) { world.tick() }

            assertTrue(plasma.hasBurst)
            return victimType.health - victim.health
        }

        assertEquals(0, damageOf(ThingType.TROOP, ThingType.TROOP, ThingType.TROOP_SHOT))
        assertEquals(0, damageOf(ThingType.KNIGHT, ThingType.BRUISER, ThingType.BRUISER_SHOT))
        assertTrue(damageOf(ThingType.TROOP, ThingType.SERGEANT, ThingType.TROOP_SHOT) > 0)
        assertTrue(damageOf(ThingType.PLAYER, ThingType.PLAYER, ThingType.PLASMA) > 0)
    }

    @Test
    fun `is lost in the sky`() {
        fun fateUnder(ceiling: String): Thing {
            world = World(buildLevel(twoRooms(ceiling = ceiling)))
            world.level.sectors.last().ceilingHeight = 36.toFixed()
            return spawn(ThingType.PLAYER, x = 20).launched(ThingType.ROCKET).also { repeat(3) { world.tick() } }
        }

        val inTheSky = fateUnder(SKY_FLAT)
        assertTrue(inTheSky.isRemoved)
        assertFalse(inTheSky.hasBurst)
        assertTrue(fateUnder("CEILING").hasBurst)
    }

    @Test
    fun `explodes on the floor and on the ceiling`() {
        for (speed in listOf(-20, 60)) {
            val rocket = shooter.launched(ThingType.ROCKET)
            rocket.momentumX = Fixed.ZERO
            rocket.momentumZ = speed.toFixed()
            repeat(2) { world.tick() }

            assertTrue(rocket.hasBurst)
        }
    }

    @Test
    fun `the BFG hurts all that the shooter sees`() {
        val ball = shooter.launched(ThingType.BFG)
        val near = spawn(ThingType.SPIDER, x = 60)
        near.angle = Angle.DEG_180
        val behind = spawn(ThingType.SERGEANT, x = 4)
        // It does not matter where the ball is
        ball.spray()

        val rays = all(ThingType.EXTRA_BFG).size
        assertTrue(rays > 1)
        assertTrue(3000 - near.health in rays * 15..rays * 15 * 8)
        assertEquals(150, behind.health)
        assertEquals(shooter, near.target)
    }
}
