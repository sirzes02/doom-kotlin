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
import doom.ui.Finale
import doom.wad.MapThing
import doom.wad.Wad
import doom.wad.WadException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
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

    /** Presses and releases a key until the next level begins. Its first tic has already passed then. */
    private fun Game.hurry() {
        var isUsing = false
        while (intermission != null) {
            isUsing = !isUsing
            tick(Command(isUsing = isUsing))
        }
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
    fun `the exit leads to the next map`() {
        val game = wadOf("E1M1", "E1M2").begin("E1M1")
        val first = game.world
        game.crossExit()
        assertSame(first, game.world)

        game.tick()
        game.hurry()
        assertEquals("E1M2", game.map.toString())
        assertEquals("E1M2", game.world.level.name)
        assertEquals(1, game.world.time)
        assertEquals(40, game.position)
        assertNull(game.finale)
    }

    @Test
    fun `the secret exit leads to the hidden map`() {
        val game = wadOf("E1M3", "E1M9", exit = 124).begin("E1M3")
        game.crossExit()
        game.tick()
        game.hurry()

        assertEquals("E1M9", game.map.toString())
    }

    @Test
    fun `without the hidden maps of DOOM II, their exit is one more`() {
        for ([hidden, next] in listOf("MAP31" to "MAP31", "MAP32" to "MAP16")) {
            val game = wadOf("MAP15", "MAP16", hidden, exit = 124).begin("MAP15")
            game.crossExit()
            game.tick()
            game.hurry()
            // The hidden exit has its own story
            if (game.finale != null) game.tick(tics = 60, Command(isUsing = true))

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
        game.hurry()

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
        game.hurry()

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
        game.hurry()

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
        game.hurry()

        assertSame(random, game.world.random)
        assertTrue(random.index > index)
    }

    @Test
    fun `after the last map of an episode comes its story, without results`() {
        val game = wadOf("E1M8").begin("E1M8")
        game.crossExit()
        game.tick(tics = 3)

        assertNotNull(game.finale)
        assertNull(game.intermission)
        assertEquals("E1M8", game.map.toString())
        assertEquals(0, game.world.time)

        game.tick(tics = 5000, Command(isUsing = true))
        assertEquals(Finale.Phase.PICTURE, game.finale?.phase)
    }

    @Test
    fun `some maps of DOOM II have a story before the next one`() {
        val game = wadOf("MAP06", "MAP07").begin("MAP06")
        game.crossExit()
        game.tick()
        game.hurry()
        assertEquals("MAP06", game.map.toString())
        assertNotNull(game.finale)
        assertEquals("READ_M", game.track?.name)

        // For a second and a half no button leaves it
        game.tick(tics = 40, Command(isUsing = true))
        assertNotNull(game.finale)
        game.tick(tics = 20, Command(isUsing = true))
        assertNull(game.finale)
        assertEquals("MAP07", game.map.toString())
    }

    @Test
    fun `a map has to be in the WAD, and have a place for the player`() {
        assertFailsWith<WadException> { wadOf("E1M1").begin("E1M2") }

        val game = wadOf("E1M1", things = emptyList()).begin("E1M1")
        val error = assertFailsWith<IllegalStateException> { game.tick() }
        assertEquals("E1M1 has no place for the player", error.message)
    }

    @Test
    fun `between two levels the results are seen, and nothing moves`() {
        val game = wadOf("E1M1", "E1M2").begin("E1M1")
        game.tick(tics = 70)
        game.crossExit()
        assertNull(game.intermission)
        game.tick()

        val results = assertNotNull(game.intermission).results
        assertEquals(listOf("E1M1", "E1M2"), listOf(results.map, results.next).map { it.toString() })
        assertEquals(2, results.seconds)
        game.tick(tics = 20)
        assertEquals(70, game.world.time)
        assertEquals("E1M1", game.map.toString())
    }

    @Test
    fun `who has been in the hidden map remembers it, until it dies`() {
        val game = wadOf("E1M9", "E1M4", "E1M5", "E1M6").begin("E1M9")
        val known = List(3) { turn ->
            if (turn == 2) game.player.thing.hurt(1000, inflictor = null)
            game.crossExit()
            game.tick()
            game.intermission?.results?.knowsHidden.also { game.hurry() }
        }

        // The dead still see it once
        assertEquals(listOf<Boolean?>(true, true, true), known)
        assertFalse(game.player.knowsHidden)
    }

    @Test
    fun `the end of DOOM II has its results too`() {
        val game = wadOf("MAP30").begin("MAP30")
        game.crossExit()
        game.tick()
        assertNull(assertNotNull(game.intermission).results.next)
        assertNull(game.finale)

        game.hurry()
        assertEquals(Finale.Phase.STORY, game.finale?.phase)
        game.tick(tics = 60, Command(isShooting = true))
        assertEquals(Finale.Phase.CAST, game.finale?.phase)
        assertEquals("MAP30", game.map.toString())
    }
}
