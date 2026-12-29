package doom.game

import doom.app.Event
import doom.app.Key
import doom.math.toFixed
import doom.play.Rules
import doom.play.Skill
import doom.play.tryMove
import doom.sound.Sound
import doom.testsupport.RecordedOutput
import doom.testsupport.demoBytes
import doom.testsupport.patchBytes
import doom.testsupport.songBytes
import doom.testsupport.soundBytes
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
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Each page has a different width, and each demo a different number of tics, to tell them apart. */
@Tag("game")
class DoomTest {
    private val output = RecordedOutput()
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
    fun `after the last map comes the end, and it stays`() {
        val doom = wadOf("E1M1", "E1M8").begin()
        doom.play(MapName.InEpisode(episode = 1, number = 8))
        val played = doom.stage
        doom.handle(Event.KeyDown(Key.SHIFT))
        doom.handle(Event.KeyDown(Key.UP))
        repeat(100) { doom.tick() }

        assertSame(played, doom.stage)
        assertNotNull(doom.game.finale)
        repeat(5000) { doom.tick() }
        assertSame(played, doom.stage)
    }

    @Test
    fun `the results of a level go on under the menus, and forget the cheats`() {
        val doom = wadOf("E1M1", "E1M2").begin()
        doom.play()
        val stage = assertIs<Stage.Play>(doom.stage)
        doom.tick()
        doom.handle(Event.KeyDown(Key.TAB))
        doom.game.player.thing.tryMove(70.toFixed(), 32.toFixed())
        doom.tick()
        val intermission = assertNotNull(doom.game.intermission)

        doom.handle(Event.KeyDown(Key('i')))
        for (letter in "ddqd") doom.handle(Event.KeyDown(Key(letter)))
        assertTrue(doom.game.player.cheats.isEmpty())

        doom.handle(Event.KeyDown(Key.ESCAPE))
        // A pause of a second, and the first number
        repeat(35) { doom.tick() }
        assertEquals(0, intermission.kills.value)
        assertTrue(stage.automap.isOpen)
        doom.handle(Event.KeyDown(Key.ESCAPE))
        while (doom.game.intermission != null) {
            for (event in listOf(Event.KeyDown(Key(' ')), Event.KeyUp(Key(' ')))) {
                doom.handle(event)
                doom.tick()
            }
        }
        assertEquals("E1M2", doom.game.map.toString())
        assertFalse(stage.automap.isOpen)
    }

    @Test
    fun `the pause stops the level, but not the menus`() {
        val doom = Doom(wadOf("E1M1"), output = output) { 128 }
        doom.play()
        repeat(3) { doom.tick() }
        doom.handle(Event.KeyDown(Key.PAUSE))
        repeat(3) { doom.tick() }
        assertEquals(3, doom.game.world.time)
        doom.handle(Event.KeyDown(Key.ESCAPE))
        assertTrue(doom.menus.isOpen)
        doom.handle(Event.KeyDown(Key.ESCAPE))

        doom.handle(Event.KeyDown(Key.PAUSE))
        doom.tick()
        assertEquals(4, doom.game.world.time)
        assertEquals(listOf(true, false), output.pauses)
    }

    @Test
    fun `what is recorded is a demo that goes to the same place`() {
        val doom = wadOf("E1M1").begin()
        assertNull(doom.recording)
        doom.record(rules = Rules(Skill.HARD))
        for (key in listOf(Key.UP, Key.LEFT)) doom.handle(Event.KeyDown(key))
        repeat(12) { doom.tick() }
        val recorded = doom.game.player.thing

        val demo = Lump("MINE", ByteBuffer.wrap(assertNotNull(doom.recording).toBytes()))
        val other = (wadOf("E1M1") + Wad(listOf(demo))).begin()
        assertTrue(other.playDemo("MINE", isSingle = true))
        repeat(12) { other.tick() }
        val played = other.game.player.thing
        assertEquals(recorded.x to recorded.y, played.x to played.y)
        assertEquals(recorded.angle, played.angle)

        // It was the only thing to do
        assertFalse(other.isOver)
        other.tick()
        assertTrue(other.isOver)
    }

    @Test
    fun `there is music in the title and in each map, as loud as it is set`() {
        val songs = listOf("D_INTRO", "D_E1M1").map { Lump(it, ByteBuffer.wrap(songBytes(0x60))) }
        val settings = Settings().apply { musicVolume = 4 }
        val doom = Doom(wadOf("E1M1") + Wad(songs), settings, output = output) { 128 }
        assertEquals(listOf(32), output.volumes)
        doom.play()
        repeat(3) { doom.tick() }

        // The title is only heard once
        assertEquals(listOf(false, true), output.songs.map { it.second })
        settings.musicVolume = 15
        doom.tick()
        assertEquals(listOf(32, 120), output.volumes)
    }

    @Test
    fun `the menus and the game are heard, and another level begins in silence`() {
        val sound = Lump("DSPISTOL", ByteBuffer.wrap(soundBytes(List(5000) { 255 })))
        val doom = Doom(wadOf("E1M1") + Wad(listOf(sound)), output = output) { 128 }
        doom.handle(Event.KeyDown(Key.ESCAPE))
        assertEquals(1, output.voices.size)

        doom.play()
        assertTrue(output.voices.single().isOver)
        doom.game.onSound(Sound.OOF, null)
        assertEquals(2, output.voices.size)
    }
}
