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
        val world = startWorld(buildLevel(twoRooms(things.toList())))
        return world.level.sectors.map { it.things }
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

    private val world = World(buildLevel(twoRooms()))
    private val room = world.level.sectors.first()

    @Test
    fun `a thing goes from a state to the next one when its tics are over`() {
        val monster = world.spawn(ThingType.TROOP, 32.toFixed(), 32.toFixed())

        repeat(9) { world.tick() }
        assertEquals(State.TROO_STND, monster.state)
        world.tick()
        assertEquals(State.TROO_STND2, monster.state)
        assertEquals(10, monster.tics)
    }

    @Test
    fun `a thing without a next state leaves the level`() {
        val puff = world.spawn(ThingType.PUFF, 32.toFixed(), 32.toFixed(), z = 50.toFixed())
        assertEquals(listOf(puff), room.things)

        repeat(16) { world.tick() }

        assertEquals(emptyList(), room.things)
        assertEquals(emptyList(), world.thinkers.toList())
    }

    @Test
    fun `a state without tics leads at once to the next one`() {
        val thing = world.spawn(ThingType.TROOP, 32.toFixed(), 32.toFixed())

        thing.enter(State.CHAIN3)

        assertEquals(State.CHAIN, thing.state)
    }
}
