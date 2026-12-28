package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The second room, that is 8 units higher than the first one, has the tag of the bosses. */
@Tag("play")
class BossDeathTest {
    private class Game(name: String, tag: Int = 666) {
        val world = World(buildLevel(twoRooms(name = name, middleTag = tag)))
        val sector = world.level.sectors[1]
        val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)

        fun spawn(type: ThingType) = world.spawn(type, 100.toFixed(), 32.toFixed())

        /** A boss that has just died. */
        fun kill(type: ThingType) = spawn(type).apply { health = 0 }.dieAsBoss()

        fun tick(tics: Int) = repeat(tics) { world.tick() }
    }

    @Test
    fun `in some levels a floor goes down`() {
        val bosses = listOf("E1M8" to ThingType.BRUISER, "E4M8" to ThingType.SPIDER, "MAP07" to ThingType.FATSO)
        for ([name, type] in bosses) {
            val game = Game(name)
            game.kill(type)
            assertIs<Floor>(game.sector.mover, name)

            game.tick(20)
            assertEquals(0.toFixed(), game.sector.floorHeight)
            assertFalse(game.world.isCompleted)
        }
    }

    @Test
    fun `in others the level ends`() {
        for ([name, type] in listOf("E2M8" to ThingType.CYBORG, "E3M8" to ThingType.SPIDER)) {
            val game = Game(name)
            assertFalse(game.world.isCompleted)
            game.kill(type)

            assertTrue(game.world.isCompleted, name)
            assertNull(game.sector.mover)
        }
    }

    @Test
    fun `a door opens fast`() {
        val game = Game("E4M6")
        game.sector.ceilingHeight = game.sector.floorHeight
        game.kill(ThingType.CYBORG)

        assertIs<Door>(game.sector.mover)
        game.tick(4)
        assertEquals((8 + 4 * 8).toFixed(), game.sector.ceilingHeight)
    }

    @Test
    fun `the two bosses of a level have their own floors`() {
        val game = Game("MAP07", tag = 667)
        game.kill(ThingType.FATSO)
        assertNull(game.sector.mover)

        game.kill(ThingType.BABY)
        assertIs<Floor>(game.sector.mover)
        game.tick(2)
        assertEquals(10.toFixed(), game.sector.floorHeight)
    }

    @Test
    fun `nothing happens in another level, nor with another monster`() {
        val others = listOf("E1M1" to ThingType.BRUISER, "E1M8" to ThingType.CYBORG, "MAP08" to ThingType.FATSO)
        for ([name, type] in others) {
            val game = Game(name)
            game.kill(type)

            assertNull(game.sector.mover, name)
        }
    }

    @Test
    fun `all of them have to be dead`() {
        val game = Game("E1M8")
        val last = game.spawn(ThingType.BRUISER)
        game.spawn(ThingType.TROOP)
        game.kill(ThingType.BRUISER)
        assertNull(game.sector.mover)

        last.health = 0
        last.dieAsBoss()
        assertNotNull(game.sector.mover)
    }

    @Test
    fun `a dead player does not win`() {
        val game = Game("E2M8")
        game.player.thing.hurt(1000, inflictor = null)
        game.kill(ThingType.CYBORG)

        assertFalse(game.world.isCompleted)
    }

    @Test
    fun `the last one falls down, and only then does it count`() {
        val game = Game("E1M8")
        game.spawn(ThingType.BRUISER).hurt(10_000, inflictor = null)
        assertNull(game.sector.mover)

        game.tick(60)
        assertEquals(0.toFixed(), game.sector.floorHeight)
    }

    @Test
    fun `the last Keen opens a door in any level`() {
        val game = Game("TEST")
        game.sector.ceilingHeight = game.sector.floorHeight
        val [first, second] = List(2) { game.world.spawn(ThingType.KEEN, 20.toFixed(), 32.toFixed()) }
        first.health = 0
        first.dieAsKeen()
        assertNull(game.sector.mover)
        assertFalse(ThingFlag.SOLID in first.flags)

        second.health = 0
        second.dieAsKeen()
        assertIs<Door>(game.sector.mover)
        game.tick(4)
        assertEquals((8 + 4 * 2).toFixed(), game.sector.ceilingHeight)
    }
}
