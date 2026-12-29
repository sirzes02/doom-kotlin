package doom.game

import doom.app.Event
import doom.app.Key
import doom.math.toFixed
import doom.testsupport.demoBytes
import doom.testsupport.patchBytes
import doom.testsupport.toLumps
import doom.testsupport.twoRooms
import doom.ui.Automap
import doom.wad.Lump
import doom.wad.MapThing
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Each page has a different width, and each demo a different number of tics, to tell them apart. */
@Tag("game")
class DoomTest {
    private val start = MapThing(x = 40, y = 32, angle = 0, type = 1, options = 0)

    private fun wadOf(vararg maps: String, demos: Int = 3): Wad {
        val pages = listOf("TITLEPIC", "CREDIT", "HELP2").mapIndexed { index, name -> name to patchBytes(index + 1) }
        val recorded =
            (1..demos).map { number ->
                "DEMO$number" to demoBytes(*Array(number * 10) { listOf(0, 24, 0, 0) })
            }
        val lumps = (pages + recorded).map { [name, bytes] -> Lump(name, ByteBuffer.wrap(bytes)) }
        return Wad(lumps + maps.flatMap { twoRooms(listOf(start), name = it, middleSpecial = 52).toLumps() })
    }

    private fun Wad.begin() = Doom(this) { 128 }

    /** What is seen from the beginning, and for how many tics more: all but the first have already had one. */
    private fun titleOf(wad: Wad, count: Int): List<String> = buildList {
        val doom = wad.begin()
        repeat(count) {
            val seen = doom.stage
            var tics = 0
            while (!seen.isOver) {
                seen.tick()
                tics++
            }
            add(if (seen is Stage.Page) "page ${seen.picture.width}: $tics" else "demo: $tics")
            doom.tick()
        }
    }

    private val Doom.game: Game
        get() = assertIs<Stage.InLevel>(stage).game

    @Test
    fun `pages and demos take turns for ever`() {
        val expected =
            listOf("page 1: 171", "demo: 9", "page 2: 200", "demo: 19", "page 3: 200", "demo: 29", "page 1: 170")
        assertEquals(expected, titleOf(wadOf("E1M1"), count = 7))
    }

    @Test
    fun `the other editions have their own pages`() {
        val retail = listOf("page 1: 171", "demo: 9", "page 2: 200", "demo: 19", "page 2: 200", "demo: 29", "demo: 39")
        assertEquals(retail, titleOf(wadOf("E1M1", "E4M1", demos = 4), count = 7))

        val commercial = listOf("page 1: 386", "demo: 9", "page 2: 200", "demo: 19", "page 1: 385", "demo: 29")
        assertEquals(commercial, titleOf(wadOf("MAP01"), count = 6))
    }

    @Test
    fun `without demos there are only pages`() {
        val expected = listOf("page 1: 171", "page 2: 200", "page 3: 200", "page 1: 170")
        assertEquals(expected, titleOf(wadOf("E1M1", demos = 0), count = 4))
    }

    @Test
    fun `a demo moves the player`() {
        val doom = wadOf("E1M1").begin()
        assertTrue(doom.playDemo("demo2"))
        repeat(5) { doom.tick() }

        assertIs<Stage.Playback>(doom.stage)
        assertEquals(5, doom.game.world.time)
        assertTrue(doom.game.player.thing.y < 32.toFixed())
    }

    @Test
    fun `a demo that is not there changes nothing`() {
        val doom = wadOf("E1M1").begin()
        val before = doom.stage

        assertFalse(doom.playDemo("DEMO9"))
        assertSame(before, doom.stage)
    }

    @Test
    fun `any key opens the menus from a page and from a demo, and there they go on`() {
        val doom = wadOf("E1M1").begin()
        doom.handle(Event.KeyUp(Key(' ')))
        assertFalse(doom.menus.isOpen)
        doom.handle(Event.KeyDown(Key(' ')))
        assertTrue(doom.menus.isOpen)

        doom.menus.close()
        doom.playDemo("DEMO1")
        doom.handle(Event.KeyDown(Key(' ')))
        assertTrue(doom.menus.isOpen)
        repeat(3) { doom.tick() }
        assertEquals(3, doom.game.world.time)
    }

    @Test
    fun `the menus stop a game, but not before its first tic`() {
        val doom = wadOf("E1M1").begin()
        doom.play()
        doom.handle(Event.KeyDown(Key.ESCAPE))
        repeat(5) { doom.tick() }
        assertEquals(1, doom.game.world.time)
        assertEquals(5, doom.time)

        doom.handle(Event.KeyDown(Key.ESCAPE))
        repeat(5) { doom.tick() }
        assertEquals(6, doom.game.world.time)
    }

    @Test
    fun `closing the window ends the program`() {
        val doom = wadOf("E1M1").begin()
        assertFalse(doom.isOver)
        doom.handle(Event.Quit)
        assertTrue(doom.isOver)
    }

    @Test
    fun `the keys move the player, and enter does not open the menus`() {
        val doom = wadOf("E1M1").begin()
        doom.play(MapName.InEpisode(episode = 1, number = 1))
        val game = doom.game
        doom.handle(Event.KeyDown(Key.UP))
        doom.handle(Event.KeyDown(Key.ENTER))
        doom.tick()

        assertSame(game, doom.game)
        assertTrue(game.player.thing.x > 40.toFixed())
    }

    @Test
    fun `the automap keeps its keys, but the player can still walk`() {
        val doom = wadOf("E1M1").begin()
        doom.play(MapName.InEpisode(episode = 1, number = 1))
        val automap = assertIs<Stage.Play>(doom.stage).automap
        for (letter in "iddt") doom.handle(Event.KeyDown(Key(letter)))
        assertEquals(Automap.Detail.KNOWN, automap.detail)

        doom.handle(Event.KeyDown(Key.TAB))
        for (letter in "iddt") doom.handle(Event.KeyDown(Key(letter)))
        assertEquals(Automap.Detail.LINES, automap.detail)

        for (letter in "iddt") doom.handle(Event.KeyUp(Key(letter)))
        doom.handle(Event.KeyDown(Key.UP))
        repeat(5) { doom.tick() }
        assertTrue(doom.game.player.thing.x > 40.toFixed())
    }

    @Test
    fun `after the last map comes the title again`() {
        val doom = wadOf("E1M1", "E1M8").begin()
        doom.play(MapName.InEpisode(episode = 1, number = 8))
        val played = doom.stage
        doom.handle(Event.KeyDown(Key.SHIFT))
        doom.handle(Event.KeyDown(Key.UP))
        repeat(100) { doom.tick() }

        assertTrue(played.isOver)
        assertNotSame(played, doom.stage)
    }
}
