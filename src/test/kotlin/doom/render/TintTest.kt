package doom.render

import doom.math.Angle
import doom.math.toFixed
import doom.play.Power
import doom.play.ThingType
import doom.play.World
import doom.play.buildLevel
import doom.play.hurt
import doom.play.spawn
import doom.play.tryMove
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class TintTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(32.toFixed(), 32.toFixed(), Angle.ZERO)
    private val thing = player.thing

    private fun take(type: ThingType) {
        world.spawn(type, thing.x, thing.y)
        thing.tryMove(thing.x, thing.y)
    }

    private fun pass(tics: Int) = repeat(tics) { world.tick() }

    @Test
    fun `the normal palette is the first one`() {
        assertEquals(0, player.tint)
    }

    @Test
    fun `the pain is red, and goes away`() {
        thing.hurt(20, inflictor = null)
        assertEquals(1 + 3, player.tint)

        pass(10)
        assertEquals(1 + 2, player.tint)
        pass(10)
        assertEquals(0, player.tint)

        thing.hurt(79, inflictor = null)
        assertEquals(8, player.tint)
    }

    @Test
    fun `an item is golden, but less than the pain`() {
        take(ThingType.HEALTH_BONUS)
        assertEquals(9 + 1, player.tint)
        repeat(9) { take(ThingType.HEALTH_BONUS) }
        assertEquals(12, player.tint)

        thing.hurt(1, inflictor = null)
        assertEquals(1 + 1, player.tint)
    }

    @Test
    fun `the suit is green until it ends`() {
        take(ThingType.RADIATION_SUIT)
        pass(100)
        assertEquals(13, player.tint)

        pass(60 * 35 - 100 - 128)
        assertEquals(128, player.powers[Power.RADIATION_SUIT])
        assertEquals(0, player.tint)
        pass(1)
        assertEquals(13, player.tint)
    }

    @Test
    fun `the red of the berserk lasts for some seconds`() {
        take(ThingType.BERSERK)
        assertEquals(1 + 2, player.tint)

        pass(64 * 4)
        assertEquals(1 + 1, player.tint)
        pass(64 * 8)
        assertEquals(0, player.tint)
    }
}
