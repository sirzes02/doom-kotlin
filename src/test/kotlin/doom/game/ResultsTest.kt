package doom.game

import doom.math.toFixed
import doom.play.Exit
import doom.play.ThingType
import doom.play.World
import doom.play.buildLevel
import doom.play.hurt
import doom.play.spawn
import doom.play.startWorld
import doom.testsupport.twoRooms
import doom.wad.MapThing
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** In the level there are three soldiers, a flying skull, and two bottles of health. */
@Tag("game")
class ResultsTest {
    private val numbers = listOf(1 to 20, 3004 to 40, 3004 to 80, 3004 to 100, 3006 to 60, 2014 to 110, 2014 to 120)
    private val things = numbers.map { [type, x] -> MapThing(x, y = 32, angle = 0, type, options = 7) }
    private val first = MapName.InEpisode(episode = 1, number = 1)

    private fun begin(things: List<MapThing> = this.things): World = startWorld(buildLevel(twoRooms(things)))

    private fun World.results(map: MapName = first) = resultsOf(map, map.after(Exit.NORMAL))

    @Test
    fun `it counts what there was at the beginning, without the flying skulls`() {
        val totals = begin().totals
        assertEquals(listOf(3, 2, 0), listOf(totals.kills, totals.items, totals.secrets))
    }

    @Test
    fun `the secrets are the sectors with their number`() {
        val level = buildLevel(twoRooms(things))
        level.sectors.first().special = 9
        assertEquals(1, startWorld(level).totals.secrets)
    }

    @Test
    fun `the results are so many of each hundred`() {
        val world = begin()
        val soldier = world.level.sectors.flatMap { it.things }.first { it.type == ThingType.POSSESSED }
        soldier.hurt(1000, inflictor = null)
        checkNotNull(world.player).items = 1

        val results = world.results()
        assertEquals(listOf(33, 50, 0), listOf(results.kills, results.items, results.secrets))
    }

    @Test
    fun `there can be more dead than monsters at the beginning`() {
        val world = begin(things.take(2))
        repeat(2) { world.spawn(ThingType.POSSESSED, 100.toFixed(), 32.toFixed()).hurt(1000, inflictor = null) }

        assertEquals(200, world.results().kills)
    }

    @Test
    fun `where there is nothing, nothing is found`() {
        val results = begin(things.take(1)).results()
        assertEquals(listOf(0, 0, 0), listOf(results.kills, results.items, results.secrets))
    }

    @Test
    fun `it has the seconds of the player and those of the authors`() {
        val world = begin(things.take(1))
        repeat(80) { world.tick() }

        assertEquals(2, world.results().seconds)
        assertEquals(30, world.results().par)
        assertEquals(135, world.results(MapName.InEpisode(episode = 3, number = 9)).par)
        assertEquals(30, world.results(MapName.Numbered(32)).par)
        assertNull(world.results(MapName.InEpisode(episode = 4, number = 1)).par)
    }
}
