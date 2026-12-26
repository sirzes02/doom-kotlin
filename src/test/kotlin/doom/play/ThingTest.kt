package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.testsupport.twoRooms
import doom.wad.MapThing
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class ThingTest {
    /** The things that stay in each of the two rooms. */
    private fun place(vararg things: MapThing): List<List<Thing>> {
        val level = buildLevel(twoRooms(things.toList()))
        placeThings(level)
        return level.sectors.map { it.things }
    }

    @Test
    fun `a thing stands on the floor of its sector`() {
        val [first, second] = place(MapThing(x = 96, y = 32, angle = 90, type = 3001, options = 7))
        val thing = second.single()

        assertEquals(emptyList(), first)
        assertEquals(ThingType.TROOP, thing.type)
        assertEquals(State.TROO_STND, thing.state)
        assertEquals(8.toFixed(), thing.z)
        assertEquals(Angle.DEG_90, thing.angle)
    }

    @Test
    fun `some things hang from the ceiling`() {
        val [first, _] = place(MapThing(x = 32, y = 32, angle = 0, type = 50, options = 7))

        assertEquals((128 - 84).toFixed(), first.single().z)
    }

    @Test
    fun `the place where a teleporter leads is not seen`() {
        val things = place(MapThing(x = 32, y = 32, angle = 0, type = 14, options = 7))

        assertEquals(emptyList(), things.flatten())
    }

    @Test
    fun `leaves out other skills, games with more players and unknown types`() {
        val things =
            place(
                MapThing(x = 32, y = 32, angle = 0, type = 3001, options = 4),
                MapThing(x = 32, y = 32, angle = 0, type = 3001, options = 7 + 16),
                MapThing(x = 32, y = 32, angle = 0, type = 1, options = 7),
            )

        assertEquals(emptyList(), things.flatten())
    }
}
