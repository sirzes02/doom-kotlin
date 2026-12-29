package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.testsupport.twoRooms
import doom.wad.MapThing
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** In a nightmare, with a demon that looks to the north from the second room, and waits in ambush. */
@Tag("play")
class NightmareTest {
    private val place = MapThing(x = 96, y = 32, angle = 90, type = 3002, options = 7 + 8)

    private fun start(rules: Rules = Rules(Skill.NIGHTMARE)): World =
        startWorld(buildLevel(twoRooms(listOf(place))), rules = rules)

    private val World.demons: List<Thing>
        get() = thinkers.filterIsInstance<Thing>().filter { it.type == ThingType.SERGEANT }

    /** More than enough for one that died to come back, if it can. */
    private fun World.waitLong() = repeat(20_000) { tick() }

    @Test
    fun `the demons walk and bite in half of the time`() {
        val rules = Rules(Skill.NIGHTMARE)
        assertEquals(1, rules.ticsOf(State.SARG_RUN1))
        assertEquals(4, rules.ticsOf(State.SARG_ATK2))
        assertEquals(1, rules.ticsOf(State.SARG_PAIN2))

        assertEquals(10, rules.ticsOf(State.SARG_STND))
        assertEquals(8, rules.ticsOf(State.SARG_DIE1))
        assertEquals(2, Rules(Skill.HARD).ticsOf(State.SARG_RUN1))
        assertEquals(FOREVER, rules.ticsOf(State.SARG_DIE6))
    }

    @Test
    fun `a thing has the tics of the rules`() {
        for ([rules, tics] in listOf(Rules() to 8, Rules(wantsSpeed = true) to 4)) {
            val demon = start(rules).demons.single()
            demon.enter(State.SARG_ATK1)

            assertEquals(tics, demon.tics)
        }
    }

    @Test
    fun `some missiles fly faster`() {
        val speeds = listOf(ThingType.TROOP_SHOT, ThingType.HEAD_SHOT, ThingType.BRUISER_SHOT, ThingType.ROCKET)
        fun World.speedsOf() = speeds.map { spawn(it, 32.toFixed(), 32.toFixed()).speed }

        assertEquals(listOf(10, 10, 15, 20), start(Rules(Skill.HARD)).speedsOf())
        assertEquals(listOf(20, 20, 20, 20), start().speedsOf())
    }

    @Test
    fun `nobody waits before the first attack`() {
        assertEquals(0, start().demons.single().reactionTime)
        assertEquals(8, start(Rules(Skill.HARD, wantsSpeed = true)).demons.single().reactionTime)
    }

    @Test
    fun `a dead monster comes back to its place, as it was at the beginning`() {
        val world = start()
        val dead = world.demons.single()
        dead.moveTo(20.toFixed(), 20.toFixed(), 0.toFixed(), 128.toFixed())
        dead.hurt(1000, inflictor = null)

        repeat(12 * 35) { world.tick() }
        assertSame(dead, world.demons.single())

        world.waitLong()
        val monster = world.demons.single()
        assertNotSame(dead, monster)
        assertTrue(dead.isRemoved)
        assertEquals(96.toFixed(), monster.x)
        assertEquals(Angle.DEG_90, monster.angle)
        assertEquals(150, monster.health)
        assertTrue(ThingFlag.AMBUSH in monster.flags)
    }

    @Test
    fun `it comes back every time that it dies`() {
        val world = start()
        repeat(3) {
            val dead = world.demons.single()
            dead.hurt(1000, inflictor = null)
            world.waitLong()

            assertNotSame(dead, world.demons.single())
        }
    }

    @Test
    fun `it leaves some fog in both places, and waits a moment`() {
        val world = start()
        val dead = world.demons.single()
        dead.moveTo(20.toFixed(), 20.toFixed(), 0.toFixed(), 128.toFixed())
        dead.hurt(1000, inflictor = null)
        while (!dead.isRemoved) world.tick()

        val fogs = world.thinkers.filterIsInstance<Thing>().filter { it.type == ThingType.TELEPORT_FOG }
        assertEquals(listOf(20, 96), fogs.map { it.x.toInt() })
        assertEquals(listOf(0, 8), fogs.map { it.z.toInt() })
        assertEquals(18, world.demons.single().reactionTime)
    }

    @Test
    fun `it does not come back if somebody is in its place`() {
        val world = start()
        val dead = world.demons.single()
        dead.hurt(1000, inflictor = null)
        repeat(100) { world.tick() }
        world.spawn(ThingType.BARREL, 96.toFixed(), 32.toFixed())
        world.waitLong()

        assertSame(dead, world.demons.single())
    }

    @Test
    fun `with other rules the dead go on being dead`() {
        val world = start(Rules(Skill.HARD))
        val dead = world.demons.single()
        dead.hurt(1000, inflictor = null)
        world.waitLong()

        assertSame(dead, world.demons.single())
    }

    @Test
    fun `the things that are not monsters do not come back`() {
        val world = start()
        val lamp = world.spawn(ThingType.TALL_TECH_LAMP, 20.toFixed(), 20.toFixed())
        repeat(1000) { lamp.rest() }

        assertFalse(lamp.isRemoved)
    }

    @Test
    fun `the fast ones shoot again without looking for another way`() {
        for ([rules, isSame] in listOf(Rules(Skill.HARD) to false, Rules(Skill.NIGHTMARE) to true)) {
            val world = World(buildLevel(twoRooms()), rules = rules)
            val imp = world.spawn(ThingType.TROOP, 32.toFixed(), 32.toFixed())
            imp.target = world.spawn(ThingType.BARREL, 110.toFixed(), 32.toFixed())
            imp.direction = null
            imp.flags += ThingFlag.JUST_ATTACKED
            imp.chase()

            assertEquals(isSame, imp.direction == null)
            assertFalse(ThingFlag.JUST_ATTACKED in imp.flags)
        }
    }
}
