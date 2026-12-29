package doom.game

import doom.app.Event
import doom.app.Key
import doom.play.Skill
import doom.sound.Sound
import doom.testsupport.patchBytes
import doom.testsupport.toLumps
import doom.testsupport.twoRooms
import doom.wad.Lump
import doom.wad.MapThing
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class DoomMenusTest {
    private val start = MapThing(x = 40, y = 32, angle = 0, type = 1, options = 0)

    /** A program with those maps, that tell which edition it is. */
    private fun doomWith(vararg maps: String): Doom {
        val pages = listOf("TITLEPIC", "CREDIT", "HELP2").map { Lump(it, ByteBuffer.wrap(patchBytes(1))) }
        return Doom(Wad(pages + maps.flatMap { twoRooms(listOf(start), name = it).toLumps() })) { 128 }
    }

    private fun Doom.press(keys: List<Key>) = keys.forEach { handle(Event.KeyDown(it)) }

    private fun Doom.pictures() = menus.current?.items?.map { it.picture }

    private val Doom.game: Game
        get() = assertIs<Stage.Play>(stage).game

    @Test
    fun `a new game asks for the episode and the skill`() {
        val doom = doomWith("E1M1", "E2M1", "E3M1")
        doom.press(listOf(Key.ESCAPE, Key.ENTER))
        assertEquals(listOf<String?>("M_EPI1", "M_EPI2", "M_EPI3"), doom.pictures())

        doom.press(listOf(Key.DOWN, Key.ENTER))
        assertEquals("M_HURT", doom.menus.current?.chosen?.picture)
        doom.press(listOf(Key.DOWN, Key.ENTER))

        assertEquals("E2M1", doom.game.map.toString())
        assertEquals(Skill.HARD, doom.game.world.rules.skill)
        assertFalse(doom.menus.isOpen)
    }

    @Test
    fun `the shareware has only one episode`() {
        val doom = doomWith("E1M1")
        doom.press(listOf(Key.ESCAPE, Key.ENTER, Key.DOWN, Key.ENTER))
        assertContains(doom.menus.message?.text.orEmpty(), "shareware")

        doom.press(listOf(Key.ENTER))
        assertFalse(doom.menus.isOpen)
        assertIs<Stage.Page>(doom.stage)
    }

    @Test
    fun `the retail edition has four episodes`() {
        val doom = doomWith("E1M1", "E4M1")
        doom.press(listOf(Key.ESCAPE, Key.ENTER, Key.UP))
        assertEquals("M_EPI4", doom.menus.current?.chosen?.picture)
    }

    @Test
    fun `DOOM II goes straight to the skill, and has no second help`() {
        val doom = doomWith("MAP01")
        doom.press(listOf(Key.ESCAPE))
        assertEquals(listOf<String?>("M_NGAME", "M_OPTION", "M_LOADG", "M_SAVEG", "M_QUITG"), doom.pictures())

        doom.press(listOf(Key.ENTER, Key.ENTER))
        assertEquals("MAP01", doom.game.map.toString())
        assertEquals(Skill.MEDIUM, doom.game.world.rules.skill)
    }

    @Test
    fun `a nightmare has to be confirmed`() {
        val doom = doomWith("MAP01")
        doom.press(listOf(Key.ESCAPE, Key.ENTER, Key('n'), Key.ENTER, Key('n')))
        assertIs<Stage.Page>(doom.stage)

        doom.press(listOf(Key.ESCAPE, Key.ENTER, Key.ENTER, Key('y')))
        assertEquals(Skill.NIGHTMARE, doom.game.world.rules.skill)
    }

    @Test
    fun `the help has two pages, and then the main menu`() {
        val doom = doomWith("E1M1")
        val pages = List(3) { index ->
            doom.press(listOf(if (index == 0) Key.function(1) else Key.ENTER))
            doom.menus.current?.decorations?.single()?.picture
        }
        assertEquals(listOf<String?>("HELP1", "HELP2", "M_DOOM"), pages)

        val commercial = doomWith("MAP01").apply { press(listOf(Key.function(1))) }
        assertEquals("HELP", commercial.menus.current?.decorations?.single()?.picture)
        commercial.press(listOf(Key.ENTER))
        assertEquals("M_NGAME", commercial.menus.current?.chosen?.picture)
    }

    @Test
    fun `a game can be ended, but not the title`() {
        val doom = doomWith("E1M1")
        val sounds = mutableListOf<Sound>()
        doom.menus.onSound = { sounds += it }
        doom.press(listOf(Key.function(7)))
        assertNull(doom.menus.message)
        assertContains(sounds, Sound.OOF)

        doom.play()
        doom.press(listOf(Key.ESCAPE, Key('o'), Key.ENTER, Key.ENTER, Key('y')))
        assertIs<Stage.Page>(doom.stage)
    }

    @Test
    fun `to quit there is a question, that is not always the same`() {
        val doom = doomWith("E1M1")
        val farewells =
            List(8) {
                doom.press(listOf(Key.function(10)))
                val text = doom.menus.message?.text.orEmpty()
                doom.press(listOf(Key('n')))
                doom.tick()
                text
            }
        assertEquals(7, farewells.toSet().size)
        assertTrue(farewells.all { it.endsWith("(press y to quit)") })
        assertFalse(doom.isOver)

        doom.press(listOf(Key.ESCAPE, Key('q'), Key.ENTER, Key('y')))
        assertTrue(doom.isOver)
    }
}
