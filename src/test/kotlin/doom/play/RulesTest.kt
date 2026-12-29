package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.testsupport.twoRooms
import doom.wad.MapThing
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class RulesTest {
    private fun worldWith(skill: Skill) = World(buildLevel(twoRooms()), rules = Rules(skill))

    private fun World.newPlayer() = spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)

    private fun typesWith(rules: Rules, vararg things: MapThing): List<ThingType> =
        startWorld(buildLevel(twoRooms(things.toList())), rules = rules).thinkers.filterIsInstance<Thing>()
            .map { it.type }

    private fun thing(type: Int, options: Int = 7) = MapThing(x = 32, y = 32, angle = 0, type, options)

    @Test
    fun `only a nightmare is fast and brings back the dead by itself`() {
        for (skill in Skill.entries) {
            assertEquals(skill == Skill.NIGHTMARE, Rules(skill).isFast)
            assertEquals(skill == Skill.NIGHTMARE, Rules(skill).hasReturns)
        }
    }

    @Test
    fun `both things can be asked for with another skill`() {
        val fast = Rules(Skill.EASY, wantsSpeed = true)
        assertTrue(fast.isFast)
        assertFalse(fast.hasReturns)

        val returning = Rules(Skill.EASY, wantsReturns = true)
        assertFalse(returning.isFast)
        assertTrue(returning.hasReturns)
    }

    @Test
    fun `a copy with another skill has its rules`() {
        assertTrue(Rules().copy(skill = Skill.NIGHTMARE).isFast)
        assertFalse(Rules(Skill.NIGHTMARE).copy(skill = Skill.HARD).isFast)
    }

    @Test
    fun `each skill has its own things`() {
        val things = arrayOf(thing(3001, options = 1), thing(3002, options = 2), thing(9, options = 4))
        val expected =
            listOf(
                ThingType.TROOP,
                ThingType.TROOP,
                ThingType.SERGEANT,
                ThingType.SHOTGUN_GUY,
                ThingType.SHOTGUN_GUY,
            )

        assertEquals(expected, Skill.entries.map { typesWith(Rules(it), *things).single() })
    }

    @Test
    fun `without monsters the items are still there`() {
        val things = arrayOf(thing(3001), thing(3006), thing(2011), thing(2035))

        assertEquals(listOf(ThingType.STIMPACK, ThingType.BARREL), typesWith(Rules(hasMonsters = false), *things))
    }

    @Test
    fun `the easiest and the hardest give twice as much ammunition`() {
        for ([skill, expected] in Skill.entries.zip(listOf(20, 10, 10, 10, 20))) {
            val arsenal = worldWith(skill).newPlayer().arsenal
            arsenal.load(Ammo.CLIP)

            assertEquals(50 + expected, arsenal[Ammo.CLIP], "$skill")
        }
    }

    @Test
    fun `a baby only feels half of the damage, but its enemies all of it`() {
        for ([skill, expected] in listOf(Skill.BABY to 85, Skill.EASY to 69)) {
            val world = worldWith(skill)
            val player = world.newPlayer()
            player.thing.hurt(31, inflictor = null)
            assertEquals(expected, player.thing.health)

            val demon = world.spawn(ThingType.SERGEANT, 100.toFixed(), 32.toFixed())
            demon.hurt(31, inflictor = null)
            assertEquals(150 - 31, demon.health)
        }
    }

    @Test
    fun `with the easy skills the last boss throws half of the cubes`() {
        for ([skill, expected] in Skill.entries.zip(listOf(2, 2, 4, 4, 4))) {
            val world = worldWith(skill)
            world.spawn(ThingType.BOSS_TARGET, 100.toFixed(), 50.toFixed())
            val boss = world.spawn(ThingType.BOSS_SPIT, 20.toFixed(), 10.toFixed())
            world.findCubeTargets()
            repeat(4) { boss.throwCube() }

            assertEquals(expected, world.thinkers.count { it is Thing && it.type == ThingType.SPAWN_SHOT }, "$skill")
        }
    }
}
