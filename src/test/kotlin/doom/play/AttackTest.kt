package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class AttackTest {
    private val world = World(buildLevel(twoRooms()))
    private val rooms = world.level.sectors
    private val player = world.spawn(ThingType.PLAYER, 20.toFixed(), 32.toFixed())

    private fun spawn(type: ThingType, x: Int) = world.spawn(type, x.toFixed(), 32.toFixed())

    private fun things(type: ThingType) = world.thinkers.filterIsInstance<Thing>().filter { it.type == type }

    @Test
    fun `aims at the first thing that can be shot`() {
        spawn(ThingType.CLIP, x = 50)
        val near = spawn(ThingType.BARREL, x = 80)
        spawn(ThingType.TROOP, x = 100)

        assertEquals(near, player.aim(Angle.ZERO, BULLET_RANGE)?.target)
        assertNull(player.aim(Angle.DEG_180, BULLET_RANGE))
        assertNull(player.aim(Angle.ZERO, 30.toFixed()))
    }

    @Test
    fun `aims lower at something low`() {
        spawn(ThingType.BARREL, x = 100)
        val slope = assertNotNull(player.aim(Angle.ZERO, BULLET_RANGE)).slope

        assertTrue(slope < Fixed.ZERO)
    }

    @Test
    fun `does not aim through a closed door`() {
        spawn(ThingType.TROOP, x = 100)
        rooms.last().ceilingHeight = rooms.last().floorHeight

        assertNull(player.aim(Angle.ZERO, BULLET_RANGE))
    }

    @Test
    fun `a bullet in the wall gives off smoke, a bit before it`() {
        player.shoot(Angle.ZERO, BULLET_RANGE, Fixed.ZERO, damage = 5)
        val puff = things(ThingType.PUFF).single()

        assertTrue(puff.x > 123.toFixed() && puff.x < 125.toFixed())
        // As high as the gun, up to 4 units higher or lower
        assertTrue(puff.z > 32.toFixed() && puff.z < 40.toFixed())
        assertEquals(Fixed.ONE, puff.momentumZ)
        assertTrue(puff.tics in 1..State.PUFF1.tics)
    }

    @Test
    fun `a bullet stops at a step that is too high for it`() {
        rooms.last().floorHeight = 50.toFixed()
        player.shoot(Angle.ZERO, BULLET_RANGE, Fixed.ZERO, damage = 5)

        assertTrue(things(ThingType.PUFF).single().x < 64.toFixed())
    }

    @Test
    fun `a punch gives off less smoke`() {
        player.shoot(Angle.DEG_180, MELEE_RANGE, Fixed.ZERO, damage = 5)

        assertEquals(State.PUFF3, things(ThingType.PUFF).single().state)
    }

    @Test
    fun `monsters bleed, more with more damage, and barrels do not`() {
        val monster = spawn(ThingType.TROOP, x = 100)
        for (damage in listOf(5, 10, 15)) player.shoot(Angle.ZERO, BULLET_RANGE, Fixed.ZERO, damage)
        assertEquals(listOf(State.BLOOD3, State.BLOOD2, State.BLOOD1), things(ThingType.BLOOD).map { it.state })

        monster.remove()
        spawn(ThingType.BARREL, x = 100)
        player.shoot(Angle.ZERO, BULLET_RANGE, slope = Fixed(-0x3000), damage = 5)
        assertEquals(1, things(ThingType.PUFF).size)
    }

    @Test
    fun `a bullet aims by itself at what is a bit to one side`() {
        spawn(ThingType.TROOP, x = 100)
        player.angle = Angle(0x1000_0000u)
        assertNull(player.aim(player.angle, BULLET_RANGE))

        player.shootBullet(isAccurate = true)
        assertEquals(1, things(ThingType.PUFF).size)
    }

    @Test
    fun `the bullets go into the sky`() {
        val outside = World(buildLevel(twoRooms(ceiling = "F_SKY1")))
        val shooter = outside.spawn(ThingType.PLAYER, 20.toFixed(), 32.toFixed())
        shooter.shoot(Angle.ZERO, BULLET_RANGE, slope = Fixed.ONE + Fixed.ONE, damage = 5)

        assertEquals(listOf(shooter), outside.thinkers.filterIsInstance<Thing>())
    }
}
