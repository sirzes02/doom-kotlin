package doom

import doom.app.Event
import doom.app.Key
import doom.game.Doom
import doom.game.MapName
import doom.game.Settings
import doom.game.Stage
import doom.math.toFixed
import doom.play.hurt
import doom.play.tryMove
import doom.testsupport.solidBytes
import doom.testsupport.toLumps
import doom.testsupport.twoRooms
import doom.ui.StatusBar
import doom.video.Screen
import doom.wad.Lump
import doom.wad.MapThing
import doom.wad.Wad
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The colors of the pictures of the test. */
private const val TITLE = 1
private const val VIEW = 2
private const val BAR = 3
private const val STORY = 4
private const val PAUSE = 5
private const val FRAME = 6
private const val LETTER = 7
private const val SKULL = 8

/** Every picture is of one color, and so is the level: its walls, its floor and its ceiling. */
@Tag("display")
class DisplayTest {
    private fun flat(color: Int) = ByteArray(64 * 64) { color.toByte() }

    /** TEXTURE1, with only one texture that is the picture number 0. */
    private fun texture(): ByteArray =
        ByteBuffer.allocate(40).order(ByteOrder.LITTLE_ENDIAN).run {
            putInt(1).putInt(8).put("BRICK".toByteArray().copyOf(12))
            putShort(64).putShort(128).putInt(0).putShort(1)
            putInt(0).putShort(0).putInt(0)
            array()
        }

    private val wad: Wad = run {
        val statusBar =
            listOf("STTNUM", "STYSNUM", "STGNUM").flatMap { name -> List(10) { "$name$it" to solidBytes(4, 6, BAR) } } +
                listOf("STARMS", "STTPRCNT").map { it to solidBytes(4, 6, BAR) } +
                List(3) { "STFST0$it" to solidBytes(4, 6, BAR) }
        val frame = listOf("T", "B", "L", "R", "TL", "TR", "BL", "BR").map { "BRDR_$it" to solidBytes(8, 8, FRAME) }
        val menus =
            listOf("M_DOOM", "M_SKULL1", "M_SKULL2", "M_NGAME", "M_OPTION", "M_LOADG", "M_SAVEG", "M_RDTHIS", "M_QUITG")
        val lumps =
            listOf(
                "PLAYPAL" to ByteArray(14 * 768) { (it / 768).toByte() },
                "COLORMAP" to ByteArray(34 * 256) { it.toByte() },
                "PNAMES" to byteArrayOf(1, 0, 0, 0) + "WALL".toByteArray().copyOf(8),
                "WALL" to solidBytes(64, 128, VIEW),
                "TEXTURE1" to texture(),
                "S_START" to ByteArray(0),
                "PISGA0" to solidBytes(4, 6, VIEW),
                "S_END" to ByteArray(0),
                "FLOOR" to flat(VIEW),
                "CEILING" to flat(VIEW),
                "FLOOR7_2" to flat(FRAME),
                "FLOOR4_8" to flat(STORY),
                "TITLEPIC" to solidBytes(320, 200, TITLE),
                "HELP2" to solidBytes(320, 200, TITLE),
                "STBAR" to solidBytes(320, 32, BAR),
                "M_PAUSE" to solidBytes(68, 15, PAUSE),
            ) + ('!'..'_').map { "STCFN0${it.code}" to solidBytes(4, 7, LETTER) }
        val start = MapThing(x = 40, y = 32, angle = 0, type = 1, options = 0)
        val maps = listOf("E1M1", "E1M8").flatMap { twoRooms(listOf(start), name = it, middleSpecial = 52).toLumps() }
        Wad(
            (lumps + statusBar + frame + menus.map { it to solidBytes(4, 6, SKULL) }).map { [name, bytes] ->
                Lump(name, ByteBuffer.wrap(bytes))
            } + maps
        )
    }
    private val settings = Settings()
    private val display = Display(wad, settings)
    private val doom = Doom(wad, settings) { 128 }

    private fun press(key: Key) = doom.handle(Event.KeyDown(key))

    private fun Screen.colors(rows: IntRange): Set<Int> =
        rows.flatMap { y -> (0..<Screen.WIDTH).map { this[it, y] } }.toSet()

    private val view: Set<Int>
        get() = display.screen.colors(0..<StatusBar.TOP)

    private val bar: Set<Int>
        get() = display.screen.colors(StatusBar.TOP..<Screen.HEIGHT)

    /** Draws until nothing melts. */
    private fun draw() {
        do display.draw(doom) while (display.isWiping)
        display.draw(doom)
    }

    private fun playUntilSeen() {
        doom.play()
        doom.tick()
        display.tick(doom.stage)
        draw()
    }

    @Test
    fun `the title fills the screen from the beginning`() {
        display.draw(doom)
        assertFalse(display.isWiping)
        assertEquals(setOf(TITLE), view + bar)
    }

    @Test
    fun `between the title and the level the screen melts`() {
        display.draw(doom)
        doom.play()
        display.draw(doom)
        assertTrue(display.isWiping)
        repeat(20) { display.draw(doom) }
        assertEquals(setOf(TITLE, VIEW), view)

        draw()
        assertEquals(setOf(VIEW), view)
        assertEquals(setOf(BAR), bar)
    }

    @Test
    fun `the biggest view has no status bar, and a small one has a frame`() {
        settings.viewSize = 11
        playUntilSeen()
        assertEquals(setOf(VIEW), view + bar)

        settings.viewSize = 6
        draw()
        assertEquals(setOf(VIEW, FRAME), view)
        assertEquals(setOf(BAR), bar)
    }

    @Test
    fun `the pause and the menus are over the view`() {
        playUntilSeen()
        press(Key.PAUSE)
        draw()
        assertEquals(setOf(VIEW, PAUSE), view)

        press(Key.ESCAPE)
        draw()
        assertEquals(setOf(VIEW, PAUSE, SKULL), view)
    }

    @Test
    fun `the automap takes the place of the view, with the name of the map`() {
        playUntilSeen()
        press(Key.TAB)
        doom.tick()
        draw()
        assertTrue(LETTER in view)
        assertFalse(VIEW in view)
        assertEquals(setOf(BAR), bar)
    }

    @Test
    fun `the pain and the brightness change the palette`() {
        playUntilSeen()
        val usual = display.palette
        settings.brightness = 1
        draw()
        assertNotSame(usual, display.palette)

        settings.brightness = 0
        assertIs<Stage.Play>(doom.stage).game.player.thing.hurt(99, inflictor = null)
        draw()
        assertEquals(8 * 0x010101, display.palette.colors[0] - usual.colors[0])
    }

    @Test
    fun `the end of the episode is read, and then seen`() {
        doom.play(MapName.InEpisode(episode = 1, number = 8))
        doom.tick()
        draw()
        val game = assertIs<Stage.Play>(doom.stage).game
        game.player.thing.tryMove(70.toFixed(), 32.toFixed())
        repeat(40) { doom.tick() }
        assertNotNull(game.finale)
        draw()
        assertEquals(setOf(STORY, LETTER), view + bar)

        repeat(3000) { doom.tick() }
        display.draw(doom)
        assertTrue(display.isWiping)
        draw()
        assertEquals(setOf(TITLE), view + bar)
    }
}
