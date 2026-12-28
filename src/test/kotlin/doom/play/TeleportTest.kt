package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The line between both rooms, in x = 64, sends to the second one, whose floor is 8 units higher. */
@Tag("play")
class TeleportTest {
    private val heard = mutableListOf<Sound>()

    private inner class Game(special: Int = 97, spotX: Int? = 100, name: String = "TEST") {
        val world = World(buildLevel(twoRooms(middleSpecial = special, middleTag = 5, name = name)))
        val line = world.level.lines.first { it.left != null }

        init {
            if (spotX != null) spawn(ThingType.TELEPORT_SPOT, spotX, y = 40).angle = Angle.DEG_90
            world.onSound = { sound, _ -> heard += sound }
        }

        fun spawn(type: ThingType, x: Int, y: Int = 32) = world.spawn(type, x.toFixed(), y.toFixed())

        fun spawnPlayer(x: Int = 50) = world.spawnPlayer(x.toFixed(), 32.toFixed(), Angle.ZERO)

        fun fogs() = world.thinkers.filterIsInstance<Thing>().filter { it.type == ThingType.TELEPORT_FOG }
    }

    /** Its center crosses the line, from the first room to the second one. */
    private fun Thing.cross() = tryMove(66.toFixed(), 32.toFixed())

    private val Thing.place: Pair<Int, Int>
        get() = x.toInt() to y.toInt()

    @Test
    fun `it appears in the spot, looking where the spot does, and stands still`() {
        val game = Game()
        val thing = game.spawnPlayer().thing
        thing.momentumX = 10.toFixed()
        thing.momentumZ = 3.toFixed()
        thing.cross()

        assertEquals(100 to 40, thing.place)
        assertEquals(8.toFixed(), thing.z)
        assertEquals(Angle.DEG_90, thing.angle)
        assertEquals(listOf(Fixed.ZERO, Fixed.ZERO), listOf(thing.momentumX, thing.momentumZ))
        assertTrue(thing in game.world.level.sectors[1].things)
    }

    @Test
    fun `the player cannot walk for a moment, and its eyes arrive at once`() {
        val player = Game().spawnPlayer()
        player.thing.cross()

        assertEquals(18, player.thing.reactionTime)
        assertEquals((8 + 41).toFixed(), player.eyes)
    }

    @Test
    fun `there is a fog in the old place and another in front of the new one`() {
        val game = Game()
        game.spawnPlayer().thing.cross()

        // The cosine of 90 degrees in the table is a bit less than 0, and the sine a bit less than 1
        assertEquals(listOf(66 to 32, 99 to 59), game.fogs().map { it.place })
        assertEquals(listOf(Sound.TELEPT, Sound.TELEPT), heard)
    }

    @Test
    fun `who crosses the line from behind goes on walking`() {
        val game = Game(spotX = 30)
        val thing = game.spawnPlayer(x = 80).thing
        thing.tryMove(60.toFixed(), 32.toFixed())

        assertEquals(60 to 32, thing.place)
        assertEquals(0, game.fogs().size)
    }

    @Test
    fun `without a spot in the sector with the tag nothing happens`() {
        for (spotX in listOf(null, 30)) {
            val game = Game(spotX = spotX)
            val thing = game.spawnPlayer().thing
            thing.cross()

            assertEquals(66 to 32, thing.place)
        }
    }

    @Test
    fun `the player kills what is in its place`() {
        val game = Game()
        val monster = game.spawn(ThingType.TROOP, x = 108)
        val thing = game.spawnPlayer().thing
        thing.cross()

        assertEquals(100 to 40, thing.place)
        assertTrue(monster.health < 0)
    }

    @Test
    fun `a monster does not appear on top of somebody, but in the last level`() {
        for ([name, dares] in listOf("TEST" to false, "MAP30" to true)) {
            val game = Game(name = name)
            val other = game.spawn(ThingType.TROOP, x = 108)
            val monster = game.spawn(ThingType.TROOP, x = 40)
            monster.cross()

            assertEquals(if (dares) 100 to 40 else 66 to 32, monster.place, name)
            assertEquals(dares, other.health < 0, name)
        }
    }

    @Test
    fun `the monsters teleport too, but not the missiles`() {
        val game = Game()
        val monster = game.spawn(ThingType.TROOP, x = 40)
        monster.cross()
        assertEquals(100 to 40, monster.place)
        // That is only for the players
        assertEquals(ThingType.TROOP.reactionTime, monster.reactionTime)

        val missile = Game().spawn(ThingType.TRACER, x = 40)
        missile.z = 20.toFixed()
        missile.cross()
        assertEquals(66 to 32, missile.place)
    }

    @Test
    fun `some teleports are only for the monsters`() {
        for (special in listOf(125, 126)) {
            val game = Game(special)
            val thing = game.spawnPlayer().thing
            thing.cross()
            assertEquals(66 to 32, thing.place, "$special")
            assertEquals(special, game.line.special)
            thing.remove()

            val monster = game.spawn(ThingType.TROOP, x = 40)
            monster.cross()
            assertEquals(100 to 40, monster.place, "$special")
        }
    }

    @Test
    fun `some teleports work only once`() {
        for ([special, after] in listOf(39 to 0, 97 to 97, 125 to 0, 126 to 126)) {
            val game = Game(special)
            game.spawn(ThingType.TROOP, x = 40).cross()

            assertEquals(after, game.line.special)
        }
    }

    @Test
    fun `it does not feel the lines that it left behind`() {
        val game = Game(special = 39)
        val thing = game.spawnPlayer().thing
        val spot = thing.spotAt(66.toFixed(), 32.toFixed())
        // Another teleport in the same place. The last line is the first one that is felt
        val twin = with(game.line) { Line(start, end, flags = 4, special = 97, tag, right, left) }
        spot.add(twin, twin.right.sector, game.world.level.sectors[1])
        assertTrue(thing.tryMove(spot))

        assertEquals(2, game.fogs().size)
        assertEquals(39, game.line.special)
    }
}
