package doom.ui

import doom.math.Angle
import doom.math.toFixed
import doom.play.World
import doom.play.buildLevel
import doom.testsupport.solidBytes
import doom.testsupport.twoRooms
import doom.video.Screen
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("ui")
class HudTest {
    private val letters = ('!'..'_').map { Lump("STCFN0${it.code}", ByteBuffer.wrap(solidBytes(6, 7, it.code))) }
    private val hud = Hud(Font(Wad(letters)))
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)

    /** The color of the first pixel, that is the code of the first letter. */
    private fun firstLetter(): Int = Screen().also { hud.draw(player, it) }[0, 0]

    @Test
    fun `a message is seen for four seconds`() {
        assertEquals(0, firstLetter())

        world.tick()
        player.tell("hello")
        repeat(139) { world.tick() }
        assertEquals('H'.code, firstLetter())
        world.tick()
        assertEquals(0, firstLetter())
    }

    @Test
    fun `a new message takes the place of the last one`() {
        player.tell("hello")
        repeat(100) { world.tick() }
        player.tell("bye")
        repeat(100) { world.tick() }
        assertEquals('B'.code, firstLetter())
    }

    @Test
    fun `the title of the map is over the status bar`() {
        val screen = Screen().also { hud.drawTitle("map", it) }
        assertEquals(listOf(0, 'M'.code, 'M'.code, 0), listOf(159, 160, 166, 167).map { screen[0, it] })
    }

    @Test
    fun `who does not want messages only sees that they are off`() {
        fun firstLetter(): Int = Screen().also { hud.draw(player, it, showsMessages = false) }[0, 0]
        player.tell("hello")
        assertEquals(0, firstLetter())
        player.tell("off", isAlwaysSeen = true)
        assertEquals('O'.code, firstLetter())
    }
}
