package doom.play

import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class LightsTest {
    private val world = World(buildLevel(twoRooms()))
    private val room = world.level.sectors.first()

    /** The light of the first room in each of the next [tics], with the other one darker. */
    private fun lightsOf(special: Int, tics: Int): List<Int> {
        world.level.sectors.last().light = 96
        room.special = special
        world.startLights()
        return List(tics) {
            world.tick()
            room.light
        }
    }

    /** How many times in a row each light is seen. */
    private fun runsOf(lights: List<Int>): List<Pair<Int, Int>> =
        lights.fold(emptyList()) { runs, light ->
            val last = runs.lastOrNull()
            if (last?.first == light) runs.dropLast(1) + (light to last.second + 1) else runs + (light to 1)
        }

    @Test
    fun `a strobe light is on for 5 tics and off for 35`() {
        val lights = lightsOf(special = 12, tics = 80)

        assertEquals(listOf(96 to 35, 160 to 5, 96 to 35, 160 to 5), runsOf(lights))
    }

    @Test
    fun `a strobe light without darker rooms around goes off completely`() {
        room.special = 13
        world.level.sectors.last().light = 200
        world.startLights()

        world.tick()

        assertEquals(0, room.light)
    }

    @Test
    fun `a glowing light goes down and up without reaching the ends`() {
        val lights = lightsOf(special = 8, tics = 32)

        assertEquals(104, lights.min())
        assertEquals(152, lights.max())
        assertTrue(lights.zipWithNext().all { [before, after] -> before - after in setOf(-8, 0, 8) })
    }

    @Test
    fun `a fire changes every 4 tics`() {
        val lights = lightsOf(special = 17, tics = 400).drop(3)

        assertTrue(lights.chunked(4).all { it.distinct().size == 1 })
        assertEquals(setOf(112, 128, 144, 160), lights.toSet())
    }

    @Test
    fun `a broken light goes off for a moment`() {
        val off = runsOf(lightsOf(special = 1, tics = 1000)).filter { [light, _] -> light == 96 }

        assertTrue(off.all { [_, tics] -> tics in 1..8 })
    }

    @Test
    fun `the type of a sector is only kept if it also hurts`() {
        lightsOf(special = 4, tics = 1)
        assertEquals(4, room.special)

        lightsOf(special = 2, tics = 1)
        assertEquals(0, room.special)
    }

    @Test
    fun `a sector without a light does not think`() {
        lightsOf(special = 9, tics = 1)

        assertEquals(9, room.special)
        assertEquals(0, world.thinkers.count())
        assertEquals(1, world.time)
    }
}
