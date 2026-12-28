package doom.play

import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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

    /** The line between both rooms, that has the tag of the second one. */
    private val tagged = World(buildLevel(twoRooms(middleTag = 5)))
    private val line = tagged.level.lines.first { it.left != null }
    private val other = tagged.level.sectors.last()

    @Test
    fun `a line gives a light to the sectors with its tag`() {
        assertTrue(tagged.setLights(line, light = 35))

        assertEquals(listOf(160, 35), tagged.level.sectors.map { it.light })
    }

    @Test
    fun `without a light it is that of the brightest around, even if it is darker`() {
        for (light in listOf(200, 100)) {
            tagged.level.sectors.first().light = light
            tagged.setLights(line, light = null)

            assertEquals(light, other.light)
        }
    }

    @Test
    fun `the lights go down to the darkest around, but never up`() {
        for ([light, after] in listOf(200 to 160, 96 to 96)) {
            tagged.level.sectors.first().light = light
            other.light = 160
            tagged.dimLights(line)

            assertEquals(after, other.light)
        }
    }

    @Test
    fun `a line starts a strobe light, but not where something moves`() {
        tagged.level.sectors.first().light = 96
        other.special = 9
        assertTrue(tagged.startStrobes(line))
        assertEquals(0, other.special)

        repeat(8) { tagged.tick() }
        assertEquals(96, other.light)

        val busy = World(buildLevel(twoRooms(middleTag = 5)))
        val busyLine = busy.level.lines.first { it.left != null }
        busy.lowerLifts(busyLine)
        assertFalse(busy.startStrobes(busyLine))
    }
}
