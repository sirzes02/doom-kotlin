package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class MomentumTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = spawn(ThingType.PLAYER, x = 32)

    private fun spawn(type: ThingType, x: Int) = world.spawn(type, x.toFixed(), 32.toFixed())

    @Test
    fun `a push moves it, and the friction stops it`() {
        player.push(Angle.ZERO, 2.toFixed())
        world.tick()
        assertEquals(33, player.x.toInt())
        assertTrue(player.momentumX < 2.toFixed())

        repeat(100) { world.tick() }
        assertEquals(Fixed.ZERO, player.momentumX)
    }

    @Test
    fun `the speed has a limit`() {
        val clip = spawn(ThingType.CLIP, x = 20)
        clip.momentumX = 100.toFixed()
        // The player is in the way
        player.remove()
        world.tick()

        assertEquals(50.toFixed(), clip.x)
    }

    @Test
    fun `the player slides along a wall and the rest stop`() {
        player.momentumX = (-20).toFixed()
        player.momentumY = 4.toFixed()
        val barrel = spawn(ThingType.BARREL, x = 110)
        barrel.momentumX = 15.toFixed()
        barrel.momentumY = 4.toFixed()
        world.tick()

        assertEquals(Fixed.ZERO, player.momentumX)
        assertTrue(player.x < 17.toFixed() && player.y > 35.toFixed())
        assertEquals(110.toFixed() to 32.toFixed(), barrel.x to barrel.y)
        assertEquals(Fixed.ZERO to Fixed.ZERO, barrel.momentumX to barrel.momentumY)
    }

    @Test
    fun `climbs the step when it walks`() {
        player.momentumX = 20.toFixed()
        repeat(3) { world.tick() }

        assertEquals(8.toFixed(), player.z)
    }

    @Test
    fun `falls faster and faster until the floor`() {
        player.z = 10.toFixed()
        val heights = List(5) { world.tick().let { player.z.toInt() } }

        assertEquals(listOf(10, 8, 5, 1, 0), heights)
        assertEquals(Fixed.ZERO, player.momentumZ)
    }

    @Test
    fun `does not go through the ceiling`() {
        player.momentumZ = 100.toFixed()
        world.tick()

        assertEquals(128.toFixed() - player.type.height, player.z)
        assertEquals(Fixed.ZERO, player.momentumZ)
    }

    @Test
    fun `there is no friction in the air`() {
        player.z = 40.toFixed()
        player.momentumX = Fixed.ONE
        world.tick()

        assertEquals(Fixed.ONE, player.momentumX)
    }
}
