package doom.game

import doom.math.toFixed
import doom.play.Ammo
import doom.play.Command
import doom.play.DoorKey
import doom.play.Exit
import doom.play.Power
import doom.play.Rules
import doom.play.Skill
import doom.play.Weapon
import doom.play.hurt
import doom.play.tryMove
import doom.testsupport.toLumps
import doom.testsupport.twoRooms
import doom.wad.MapThing
import doom.wad.Wad
import doom.wad.WadException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** In all the maps, the line between both rooms, in x = 64, is an exit that is crossed. */
@Tag("game")
class GameTest {
    private val start = MapThing(x = 40, y = 32, angle = 0, type = 1, options = 0)

    private fun wadOf(vararg names: String, exit: Int = 52, things: List<MapThing> = listOf(start)) =
        Wad(names.flatMap { twoRooms(things, name = it, middleSpecial = exit).toLumps() })

    private fun Wad.begin(name: String) = Game(this, checkNotNull(MapName.parse(name))) { 128 }

    private fun Game.crossExit() {
        assertTrue(player.thing.tryMove(70.toFixed(), 32.toFixed()))
    }

    private fun Game.tick(tics: Int = 1, command: Command = Command()) = repeat(tics) { tick(command) }

    private val Game.position: Int
        get() = player.thing.x.toInt()

    @Test
    fun `the player obeys the commands`() {
        val game = wadOf("E1M1").begin("E1M1")
        game.tick(tics = 5, Command(side = 24))

        assertEquals(5, game.world.time)
        assertTrue(game.player.thing.y < 32.toFixed())
    }

    @Test
    fun `the exit leads to the next map, in the tic after`() {
        val game = wadOf("E1M1", "E1M2").begin("E1M1")
        val first = game.world
        game.crossExit()
        assertSame(first, game.world)

        game.tick()
        assertEquals("E1M2", game.map.toString())
        assertEquals("E1M2", game.world.level.name)
        assertEquals(1, game.world.time)
        assertEquals(40, game.position)
        assertFalse(game.isWon)
    }

    @Test
    fun `the secret exit leads to the hidden map`() {
        val game = wadOf("E1M3", "E1M9", exit = 124).begin("E1M3")
        game.crossExit()
        game.tick()

        assertEquals("E1M9", game.map.toString())
    }

    @Test
    fun `without the hidden maps of DOOM II, their exit is one more`() {
        for ([hidden, next] in listOf("MAP31" to "MAP31", "MAP32" to "MAP16")) {
            val game = wadOf("MAP15", "MAP16", hidden, exit = 124).begin("MAP15")
            game.crossExit()
            game.tick()

            assertEquals(next, game.map.toString())
        }
    }

    @Test
    fun `the player takes its things to the next map, but not the keys nor the powers`() {
        val game = wadOf("E1M1", "E1M2").begin("E1M1")
        val before = game.player
        before.thing.health = 63
        before.arsenal.owned += Weapon.SHOTGUN
        before.arsenal[Ammo.SHELL] = 17
        before.keys += DoorKey.entries.first()
        before.bonus = 10
        before.kills = 3
        game.crossExit()
        game.tick()

        val after = game.player
        assertNotSame(before, after)
        assertEquals(63, after.thing.health)
        assertEquals(17, after.arsenal[Ammo.SHELL])
        assertEquals(50, after.arsenal[Ammo.CLIP])
        assertTrue(Weapon.SHOTGUN in after.arsenal.owned)
        assertTrue(after.keys.isEmpty())
        assertTrue(Power.entries.none { it in after.powers })
        assertEquals(0, after.bonus)
        assertEquals(0, after.kills)
    }

    @Test
    fun `who dies starts the same map again, with nothing`() {
        val game = wadOf("E1M1").begin("E1M1")
        game.player.arsenal[Ammo.CLIP] = 180
        game.player.thing.hurt(1000, inflictor = null)
        val lost = game.world
        game.tick()
        assertSame(lost, game.world)

        // The first tic only asks to start again
        game.tick(tics = 2, Command(isUsing = true))
        assertNotSame(lost, game.world)
        assertEquals("E1M1", game.map.toString())
        assertEquals(100, game.player.thing.health)
        assertEquals(50, game.player.arsenal[Ammo.CLIP])
    }

    @Test
    fun `who leaves dead starts the next map with nothing`() {
        val game = wadOf("E1M1", "E1M2").begin("E1M1")
        game.player.arsenal[Ammo.CLIP] = 180
        game.crossExit()
        game.player.thing.hurt(1000, inflictor = null)
        game.tick()

        assertEquals("E1M2", game.map.toString())
        assertEquals(100, game.player.thing.health)
        assertEquals(50, game.player.arsenal[Ammo.CLIP])
    }

    @Test
    fun `all the maps have the same rules`() {
        val rules = Rules(Skill.HARD, hasMonsters = false)
        val game = Game(wadOf("E1M1", "E1M2"), MapName.InEpisode(episode = 1, number = 1), rules) { 128 }
        assertEquals(rules, game.world.rules)
        game.crossExit()
        game.tick()

        assertEquals("E1M2", game.map.toString())
        assertEquals(rules, game.world.rules)
    }

    @Test
    fun `the random numbers go on in the next map`() {
        val game = wadOf("E1M1", "E1M2").begin("E1M1")
        val random = game.world.random
        val index = random.index
        game.crossExit()
        game.tick()

        assertSame(random, game.world.random)
        assertTrue(random.index > index)
    }

    @Test
    fun `after the last map nothing moves any more`() {
        val game = wadOf("E1M8").begin("E1M8")
        game.crossExit()
        game.tick(tics = 3)

        assertTrue(game.isWon)
        assertEquals("E1M8", game.map.toString())
        assertEquals(0, game.world.time)
    }

    @Test
    fun `a map has to be in the WAD, and have a place for the player`() {
        assertFailsWith<WadException> { wadOf("E1M1").begin("E1M2") }

        val game = wadOf("E1M1", things = emptyList()).begin("E1M1")
        val error = assertFailsWith<IllegalStateException> { game.tick() }
        assertEquals("E1M1 has no place for the player", error.message)
    }
}
