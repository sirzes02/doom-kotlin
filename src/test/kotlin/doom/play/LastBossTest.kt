package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class LastBossTest {
    private val heard = mutableListOf<Pair<Sound, SoundSource?>>()

    private inner class Game(name: String = "MAP30") {
        val world = World(buildLevel(twoRooms(name = name)))
        val boss = spawn(ThingType.BOSS_SPIT, x = 32, y = 4)

        init {
            world.onSound = { sound, from -> heard += sound to from }
        }

        fun spawn(type: ThingType, x: Int, y: Int) = world.spawn(type, x.toFixed(), y.toFixed())

        fun things(type: ThingType) = world.thinkers.filterIsInstance<Thing>().filter { it.type == type }

        fun tick(tics: Int) = repeat(tics) { world.tick() }
    }

    @Test
    fun `the places of the cubes take turns without end`() {
        val game = Game()
        val spots = List(2) { game.spawn(ThingType.BOSS_TARGET, x = 20 + it * 80, y = 60) }
        game.world.findCubeTargets()
        repeat(5) { game.boss.throwCube() }

        assertEquals(List(5) { spots[it % 2] }, game.things(ThingType.SPAWN_SHOT).map { it.target })
        // They are heard everywhere, and also where they start, as any other missile
        val everywhere = heard.filter { [_, from] -> from == null }.map { [sound, _] -> sound }
        assertEquals(listOf(Sound.BOSSIT) + List(5) { Sound.BOSPIT }, everywhere)
        assertEquals(List(5) { Sound.BOSPIT }, heard.filter { [_, from] -> from != null }.map { [sound, _] -> sound })
    }

    @Test
    fun `without a place there are no cubes`() {
        val game = Game()
        game.boss.throwCube()
        game.world.findCubeTargets()
        game.boss.throwCube()

        assertEquals(0, game.things(ThingType.SPAWN_SHOT).size)
    }

    @Test
    fun `a cube counts its states until it arrives`() {
        val game = Game()
        val spot = game.spawn(ThingType.BOSS_TARGET, x = 32, y = 604)
        game.world.findCubeTargets()
        game.boss.throwCube()

        // 600 units, 10 in each tic and 3 tics in each state. The table does not get to 1, and the rest is lost
        val cube = game.things(ThingType.SPAWN_SHOT).single()
        assertEquals(20, cube.reactionTime)
        assertEquals(spot, cube.target)
    }

    @Test
    fun `a cube that would never arrive does not break the game`() {
        val game = Game()
        game.spawn(ThingType.BOSS_TARGET, x = 100, y = 4)
        game.world.findCubeTargets()
        game.boss.throwCube()
        game.tick(100)

        assertEquals(1, game.things(ThingType.SPAWN_SHOT).size)
    }

    @Test
    fun `the cube becomes a monster in its place`() {
        val game = Game()
        val spot = game.spawn(ThingType.BOSS_TARGET, x = 32, y = 60)
        game.world.findCubeTargets()
        game.boss.throwCube()
        game.tick(6)

        assertEquals(0, game.things(ThingType.SPAWN_SHOT).size)
        val fire = game.things(ThingType.SPAWN_FIRE).single()
        assertTrue(Sound.TELEPT to fire in heard)

        val monster = game.world.thinkers.filterIsInstance<Thing>().single { ThingFlag.COUNT_KILL in it.flags }
        assertEquals(listOf(spot.x, spot.y), listOf(monster.x, monster.y))
    }

    @Test
    fun `the monster kills who is in its place, but only in the last level`() {
        for ([name, isDeadly] in listOf("MAP30" to true, "MAP07" to false)) {
            val game = Game(name)
            val player = game.world.spawnPlayer(32.toFixed(), 40.toFixed(), Angle.ZERO)
            val cube = game.spawn(ThingType.SPAWN_SHOT, x = 32, y = 40)
            cube.target = game.spawn(ThingType.BOSS_TARGET, x = 32, y = 40)
            cube.reactionTime = 1
            cube.hatch()

            assertEquals(isDeadly, player.thing.health <= 0, name)
            assertTrue(cube.isRemoved)
        }
    }

    @Test
    fun `the monster wakes up if it sees the player`() {
        val game = Game("MAP07")
        val player = game.world.spawnPlayer(32.toFixed(), 32.toFixed(), Angle.ZERO)
        val spot = game.spawn(ThingType.BOSS_TARGET, x = 100, y = 32)
        repeat(20) {
            val cube = game.spawn(ThingType.SPAWN_SHOT, x = 32, y = 4)
            cube.target = spot
            cube.reactionTime = 1
            cube.hatch()
        }

        val [awake, asleep] =
            game.world.thinkers.filterIsInstance<Thing>().filter { ThingFlag.COUNT_KILL in it.flags }.partition {
                it.state == it.type.seeState
            }
        assertTrue(awake.all { it.target === player.thing })
        // The first look of some of them is lost
        assertTrue(awake.size > asleep.size)
    }

    @Test
    fun `it dies behind a row of explosions, that go on`() {
        val game = Game()
        game.spawn(ThingType.BOSS_BRAIN, x = 32, y = 32).blowUpWall()

        val blasts = game.things(ThingType.ROCKET)
        assertEquals(65, blasts.size)
        assertEquals((-164).toFixed() to (-288).toFixed(), blasts.first().x to blasts.first().y)
        assertTrue(blasts.all { it.state == State.BRAINEXPLODE1 && it.tics in 3..10 && it.z >= Fixed(128) })
        assertEquals(listOf<Pair<Sound, SoundSource?>>(Sound.BOSDTH to null), heard)

        game.world.spawn(ThingType.ROCKET, 32.toFixed(), 32.toFixed()).blowUpAgain()
        assertTrue(game.things(ThingType.ROCKET).last().x.toInt() in 24..40)
    }

    @Test
    fun `the level ends when it dies`() {
        val game = Game()
        val brain = game.spawn(ThingType.BOSS_BRAIN, x = 32, y = 32)
        brain.hurt(1000, inflictor = null)
        // Its last explosion takes 120 tics, or up to 3 less
        game.tick(116)
        assertNull(game.world.exit)

        game.tick(4)
        assertEquals(Exit.NORMAL, game.world.exit)
    }
}
