package doom.game

import doom.app.Event
import doom.app.Key
import doom.math.toFixed
import doom.play.Ammo
import doom.play.Command
import doom.play.Rules
import doom.play.Skill
import doom.play.Thing
import doom.play.Weapon
import doom.play.tryMove
import doom.testsupport.toLumps
import doom.testsupport.twoRooms
import doom.wad.MapThing
import doom.wad.Wad
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/** There is an imp in the second room, that looks at the player. */
@Tag("game")
class SavedGameTest {
    @TempDir
    private lateinit var folder: Path

    private val things =
        listOf(
            MapThing(x = 20, y = 32, angle = 0, type = 1, options = 7),
            MapThing(x = 106, y = 32, angle = 180, type = 3001, options = 7),
        )

    private fun wadOf(vararg maps: String, special: Int = 0) =
        Wad(maps.flatMap { twoRooms(things, name = it, middleSpecial = special).toLumps() })

    private val wad = wadOf("E1M1", "E1M2")
    private val rules = Rules(Skill.HARD, wantsSpeed = true)

    private fun Wad.begin() = Game(this, MapName.InEpisode(1, 1), rules) { 128 }

    /** Something different in each tic. */
    private fun Game.playFor(tics: Int) = repeat(tics) {
        tick(
            Command(
                forward = it % 50 - 25,
                side = it % 7,
                turn = it * 100 % 3000 - 1500,
                isShooting = it % 40 > 20,
                isUsing = it % 9 == 0,
                weapon = Weapon.FIST.takeIf { _ -> it == 60 },
            )
        )
    }

    private fun SavedGame.toBytes() = ByteArrayOutputStream().also(::write).toByteArray()

    private fun ByteArray.read() = SavedGame.read(ByteArrayInputStream(this))

    private fun SavedGame.resume(wad: Wad) = resume(wad) { 128 }

    /** All that can be known of the player and of what is around it. */
    private fun Game.state(): List<Any?> {
        val things = world.thinkers.filterIsInstance<Thing>()
        return listOf(map, Checkpoint.of(this), player.arsenal[Ammo.CLIP]) +
            things.map { listOf(it.type, it.x, it.y, it.health, it.state) }
    }

    @Test
    fun `a game goes on where it was, and then in the same way`() {
        val game = wad.begin().apply { playFor(tics = 150) }
        val loaded = assertNotNull(SavedGame("MINE", game).toBytes().read().resume(wad))
        assertEquals(game.state(), loaded.state())
        assertEquals(rules.isFast, loaded.world.rules.isFast)

        for (each in listOf(game, loaded)) each.playFor(tics = 50)
        assertEquals(game.state(), loaded.state())
    }

    @Test
    fun `it can be saved again after it is loaded`() {
        val game = wad.begin().apply { playFor(tics = 30) }
        val loaded = assertNotNull(SavedGame("", game).resume(wad)).apply { playFor(tics = 30) }
        assertEquals(loaded.state(), SavedGame("", loaded).toBytes().read().resume(wad)?.state())
    }

    @Test
    fun `in another level it begins with what the player had`() {
        val wad = wadOf("E1M1", "E1M2", special = 52)
        val game = wad.begin()
        game.player.arsenal.owned += Weapon.SHOTGUN
        game.player.thing.health = 77
        game.player.thing.tryMove(30.toFixed(), 32.toFixed())
        game.player.thing.tryMove(66.toFixed(), 32.toFixed())
        game.tick(Command())
        while (!game.isInLevel) for (isUsing in listOf(true, false)) game.tick(Command(isUsing = isUsing))
        assertEquals("E1M2", game.map.toString())
        game.playFor(tics = 20)

        val loaded = assertNotNull(SavedGame("", game).toBytes().read().resume(wad))
        assertEquals(game.state(), loaded.state())
        assertEquals(game.player.arsenal.owned, loaded.player.arsenal.owned)
    }

    @Test
    fun `the cheats are a part of it`() {
        val game = wad.begin()
        val stage = Stage.Play(game)
        for (word in listOf("idfa", "iddqd", "idclev12", "idkfa")) {
            for (char in word) stage.handle(Event.KeyDown(Key(char)))
            game.playFor(tics = 10)
        }
        assertEquals("E1M2", game.map.toString())

        val loaded = assertNotNull(SavedGame("", game).toBytes().read().resume(wad))
        assertEquals(game.state(), loaded.state())
        assertEquals(game.player.keys, loaded.player.keys)
        assertEquals(game.player.cheats, loaded.player.cheats)
    }

    @Test
    fun `with other maps it does not go on`() {
        val saved = SavedGame("", wad.begin().apply { playFor(tics = 60) })
        assertNull(saved.resume(wadOf("MAP01")))
        // The same, but without the monster
        assertNull(saved.resume(Wad(twoRooms(things.take(1), name = "E1M1").toLumps())))
    }

    @Test
    fun `another file is not a game`() {
        assertFailsWith<IOException> { "anything".toByteArray().read() }
        val bytes = SavedGame("MINE", wad.begin()).toBytes()
        assertEquals("MINE", SavedGame.readDescription(ByteArrayInputStream(bytes)))
        assertFailsWith<IOException> { bytes.copyOf(bytes.size - 20).read() }
    }

    @Test
    fun `the slots have the names of what is in them`() {
        val slots = SaveSlots(folder.resolve("saves"))
        slots.refresh()
        assertEquals(List<String?>(6) { null }, slots.names)
        assertNull(slots.read(2))

        val game = wad.begin().apply { playFor(tics = 5) }
        assertTrue(slots.write(2, SavedGame("MINE", game)))
        slots.refresh()
        assertEquals(listOf(null, null, "MINE", null, null, null), slots.names)
        assertEquals(game.state(), slots.read(2)?.resume(wad)?.state())
    }

    @Test
    fun `a file that is not a game leaves its slot empty`() {
        folder.resolve("doomsav0.dsg").writeText("not a game")
        val slots = SaveSlots(folder).apply { refresh() }
        assertNull(slots.names[0])
        assertNull(slots.read(0))
    }

    @Test
    fun `it tells if it could not be written`() {
        folder.resolve("doomsav1.dsg").createDirectories()
        assertFalse(SaveSlots(folder).write(1, SavedGame("", wad.begin())))
    }
}
