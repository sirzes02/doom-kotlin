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
import java.nio.file.Path
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@Tag("game")
class DoomMenusTest {
    @TempDir
    private lateinit var folder: Path
    private val start = MapThing(x = 40, y = 32, angle = 0, type = 1, options = 0)

    /** A program with those maps, that tell which edition it is. */
    private fun doomWith(vararg maps: String): Doom {
        val pages = listOf("TITLEPIC", "CREDIT", "HELP2").map { Lump(it, ByteBuffer.wrap(patchBytes(1))) }
        val wad = Wad(pages + maps.flatMap { twoRooms(listOf(start), name = it).toLumps() })
        return Doom(wad, saves = SaveSlots(folder)) { 128 }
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
        assertFalse(doom.isOver)
        // The time of the last sound
        repeat(53) { doom.tick() }
        assertTrue(doom.isOver)
    }

    @Test
    fun `the options change the settings`() {
        val doom = doomWith("E1M1")
        val options = listOf(Key.ESCAPE, Key('o'), Key.ENTER)
        // The size, the mouse, and the two volumes
        doom.press(options + listOf(Key('s'), Key.LEFT, Key.LEFT, Key.DOWN, Key.RIGHT, Key.DOWN, Key.ENTER))
        doom.press(listOf(Key.RIGHT, Key.DOWN) + List(20) { Key.LEFT })

        assertEquals(
            listOf(8, 6, 9, 0),
            with(doom.settings) { listOf(viewSize, mouseSensitivity, soundVolume, musicVolume) },
        )
    }

    @Test
    fun `the messages can be turned off, and that is still said`() {
        val doom = doomWith("E1M1").apply { play() }
        doom.press(listOf(Key.function(8)))
        assertFalse(doom.settings.showsMessages)
        assertEquals("Messages OFF", doom.game.player.message?.text)
        assertEquals(true, doom.game.player.message?.isAlwaysSeen)
    }

    @Test
    fun `F11 changes the brightness, and after the last one comes the first one`() {
        val doom = doomWith("E1M1").apply { play() }
        val seen = List(5) {
            doom.press(listOf(Key.function(11)))
            doom.settings.brightness to doom.game.player.message?.text
        }
        assertEquals(listOf(1, 2, 3, 4, 0), seen.map { it.first })
        assertEquals("Gamma correction OFF", seen.last().second)
    }

    @Test
    fun `the size changes with its keys, but they are for the automap if it is open`() {
        val doom = doomWith("E1M1").apply { play() }
        doom.press(listOf(Key('-'), Key('-'), Key('=')))
        assertEquals(9, doom.settings.viewSize)
        doom.press(listOf(Key.TAB, Key('-')))
        assertEquals(9, doom.settings.viewSize)
    }

    @Test
    fun `a game is saved with a name, and goes on later`() {
        val doom = doomWith("E1M1").apply { play() }
        repeat(10) { doom.tick() }
        doom.press(listOf(Key.function(2), Key('3'), Key.ENTER, Key('m'), Key('e'), Key.ENTER))
        assertFalse(doom.menus.isOpen)
        assertEquals("game saved.", doom.game.player.message?.text)
        assertEquals("ME", doom.saves.names[2])

        doom.showTitles()
        doom.press(listOf(Key.function(3), Key('3'), Key.ENTER))
        assertEquals(10, doom.game.world.time)
    }

    @Test
    fun `an empty slot cannot be loaded, nor a game of other maps`() {
        val doom = doomWith("E1M1").apply { play() }
        doom.press(listOf(Key.function(2), Key.ENTER, Key('a'), Key.ENTER))

        val other = doomWith("MAP01")
        other.press(listOf(Key.function(3), Key('2'), Key.ENTER))
        assertTrue(other.menus.isOpen)
        assertNull(other.menus.message)
        other.press(listOf(Key('1'), Key.ENTER))
        assertContains(other.menus.message?.text.orEmpty(), "cannot go on")
        assertIs<Stage.Page>(other.stage)
    }

    @Test
    fun `without a game there is nothing to save`() {
        val doom = doomWith("E1M1")
        doom.press(listOf(Key.function(2)))
        assertContains(doom.menus.message?.text.orEmpty(), "can't save")
        doom.press(listOf(Key.ENTER, Key.function(9)))
        assertContains(doom.menus.message?.text.orEmpty(), "quicksave slot")
    }

    @Test
    fun `the quick keys only ask for the slot once`() {
        val doom = doomWith("E1M1").apply { play() }
        repeat(5) { doom.tick() }
        doom.press(listOf(Key.function(6), Key('4'), Key.ENTER, Key('q'), Key.ENTER))
        assertEquals("Q", doom.saves.names[3])

        repeat(5) { doom.tick() }
        doom.press(listOf(Key.function(6)))
        assertContains(doom.menus.message?.text.orEmpty(), "'Q'")
        doom.press(listOf(Key('y')))
        repeat(5) { doom.tick() }
        doom.press(listOf(Key.function(9), Key('y')))
        assertEquals(10, doom.game.world.time)
    }
}
