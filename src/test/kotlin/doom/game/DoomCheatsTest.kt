package doom.game

import doom.app.Event
import doom.app.Key
import doom.play.Ammo
import doom.play.Armor
import doom.play.Cheat
import doom.play.DoorKey
import doom.play.Life
import doom.play.Power
import doom.play.Rules
import doom.play.Skill
import doom.play.Weapon
import doom.play.hurt
import doom.testsupport.toLumps
import doom.testsupport.twoRooms
import doom.wad.MapThing
import doom.wad.Wad
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class DoomCheatsTest {
    private val start = MapThing(x = 40, y = 32, angle = 90, type = 1, options = 0)

    private fun gameOf(vararg maps: String): Game {
        val wad = Wad(maps.flatMap { twoRooms(listOf(start), name = it).toLumps() })
        return Game(wad, checkNotNull(MapName.parse(maps.first())), Rules(Skill.HARD)) { 128 }
    }

    private val game = gameOf("E1M1", "E1M2", "E1M3")
    private val stage = Stage.Play(game)
    private val player = game.player

    /** Presses and releases each key, and lets a tic go by at the end. */
    private fun Stage.Play.type(text: String) {
        for (char in text) {
            handle(Event.KeyDown(Key(char)))
            handle(Event.KeyUp(Key(char)))
        }
        tick()
    }

    @Test
    fun `iddqd makes a god, until it is typed again`() {
        player.thing.health = 5
        stage.type("iddqd")
        assertEquals("Degreelessness Mode On", player.message?.text)
        player.thing.hurt(500, inflictor = null)
        assertEquals(100, player.thing.health)

        stage.type("iddqd")
        assertEquals("Degreelessness Mode Off", player.message?.text)
        player.thing.hurt(30, inflictor = null)
        assertEquals(70, player.thing.health)
    }

    @Test
    fun `not even a god survives a teleport over it`() {
        stage.type("iddqd")
        player.thing.hurt(10_000, inflictor = null)
        assertEquals(Life.DEAD, player.life)
    }

    @Test
    fun `there are no gods where the first episode ends`() {
        stage.type("iddqd")
        player.thing.sector.special = 11
        stage.tick()
        assertFalse(Cheat.GOD_MODE in player.cheats)
    }

    @Test
    fun `idfa gives all but the keys, and idkfa the keys too`() {
        stage.type("idfa")
        assertEquals(200, player.armor.points)
        assertEquals(Armor.Kind.BLUE, player.armor.kind)
        assertEquals(Ammo.entries.map { it.limit }, Ammo.entries.map { player.arsenal[it] })
        assertTrue(player.keys.isEmpty())

        stage.type("idkfa")
        assertEquals(DoorKey.entries.toSet(), player.keys)
        assertEquals("Very Happy Ammo Added", player.message?.text)
    }

    @Test
    fun `there are only weapons that can be drawn`() {
        val missing = { game: Game ->
            Stage.Play(game).type("idfa")
            Weapon.entries - game.player.arsenal.owned
        }
        assertEquals(setOf(Weapon.PLASMA_RIFLE, Weapon.BFG, Weapon.SUPER_SHOTGUN), missing(game).toSet())
        assertEquals(listOf(Weapon.SUPER_SHOTGUN), missing(gameOf("E3M1")))
        assertEquals(emptyList(), missing(gameOf("MAP01")))
    }

    @Test
    fun `both words go through the walls, and either of them turns it off`() {
        stage.type("idclip")
        assertEquals("No Clipping Mode ON", player.message?.text)
        stage.handle(Event.KeyDown(Key.UP))
        repeat(60) { stage.tick() }
        assertTrue(player.thing.y.toInt() > 64)

        stage.type("idspispopd")
        assertEquals("No Clipping Mode OFF", player.message?.text)
        assertTrue(player.cheats.isEmpty())
    }

    @Test
    fun `idbehold gives each power, and the same word takes it away`() {
        for ([letter, power] in "vsiral".toList().zip(Power.entries)) {
            stage.type("idbehold$letter")
            assertTrue(power in player.powers, "$power on")
            assertEquals("Power-up Toggled", player.message?.text)

            stage.type("idbehold$letter")
            // The map stays, as in the original
            assertEquals(power == Power.COMPUTER_MAP, power in player.powers, "$power off")
        }
    }

    @Test
    fun `the strength of a cheat does not put the weapon away`() {
        stage.type("idbeholds")
        repeat(60) { stage.tick() }
        assertEquals(Weapon.PISTOL, player.arsenal.current)
    }

    @Test
    fun `idbehold alone says what can come after it`() {
        stage.type("idbehold")
        assertEquals("inVuln, Str, Inviso, Rad, Allmap, or Lite-amp", player.message?.text)
    }

    @Test
    fun `idchoppers gives the chainsaw`() {
        stage.type("idchoppers")
        assertTrue(Weapon.CHAINSAW in player.arsenal.owned)
        assertFalse(Power.INVULNERABILITY in player.powers)
    }

    @Test
    fun `idmypos says where it is`() {
        stage.type("idmypos")
        assertEquals("ang=0x40000000;x,y=(0x280000,0x200000)", player.message?.text)
    }

    @Test
    fun `idclev starts a new game in another map`() {
        stage.type("idkfa")
        stage.type("idclev13")
        assertEquals("E1M3", game.map.toString())
        assertNotSame(player, game.player)
        assertEquals("Changing Level...", game.player.message?.text)
        assertEquals(setOf(Weapon.FIST, Weapon.PISTOL), game.player.arsenal.owned)
        assertEquals(Skill.HARD, game.world.rules.skill)

        val doom2 = gameOf("MAP01", "MAP12")
        Stage.Play(doom2).type("idclev12")
        assertEquals("MAP12", doom2.map.toString())
    }

    @Test
    fun `a map that is not there changes nothing`() {
        for (number in listOf("19", "31", "00", "xy")) stage.type("idclev$number")
        assertSame(player, game.player)
        assertNull(player.message)
    }

    @Test
    fun `the cheats go to the next level`() {
        stage.type("iddqd")
        game.world.complete()
        stage.tick()
        while (game.intermission != null) {
            for (event in listOf(Event.KeyDown(Key(' ')), Event.KeyUp(Key(' ')))) {
                stage.handle(event)
                stage.tick()
            }
        }
        assertNotSame(player, game.player)
        assertTrue(Cheat.GOD_MODE in game.player.cheats)
    }

    @Test
    fun `who is born again is not a god`() {
        stage.type("iddqd")
        player.thing.hurt(10_000, inflictor = null)
        stage.handle(Event.KeyDown(Key(' ')))
        repeat(2) { stage.tick() }
        assertNotSame(player, game.player)
        assertTrue(game.player.cheats.isEmpty())
    }

    @Test
    fun `idmus changes the music until the level ends`() {
        assertEquals("E1M1", game.track?.name)
        stage.type("idmus13")
        assertEquals("E1M3", game.track?.name)
        assertEquals("Music Change", player.message?.text)

        stage.type("idmus00")
        assertEquals("IMPOSSIBLE SELECTION", player.message?.text)
        assertEquals("E1M3", game.track?.name)
        stage.type("idclev12")
        assertEquals("E1M2", game.track?.name)
    }
}
