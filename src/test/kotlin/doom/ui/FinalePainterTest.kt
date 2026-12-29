package doom.ui

import doom.testsupport.solidBytes
import doom.video.Screen
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Each letter is a block of 6x7 with its own code as its color. */
@Tag("ui")
class FinalePainterTest {
    private val lumps =
        ('!'..'_').map { "STCFN0${it.code}" to solidBytes(6, 7, it.code) } +
            listOf(
                "PFUB1" to solidBytes(320, 200, 1),
                "PFUB2" to solidBytes(320, 200, 2),
                "END3" to solidBytes(100, 60, 3),
                "VICTORY2" to solidBytes(320, 200, 4),
                "BOSSBACK" to solidBytes(320, 200, 5),
                "S_START" to ByteArray(0),
                "POSSA0" to solidBytes(10, 20, 200),
                "S_END" to ByteArray(0),
                "FLAT" to ByteArray(64 * 64) { (it / 64 + 100).toByte() },
            )
    private val wad = Wad(lumps.map { [name, bytes] -> Lump(name, ByteBuffer.wrap(bytes)) })
    private val painter = FinalePainter(wad, Font(wad))

    private fun draw(scene: Finale.Scene) = Screen().also { painter.draw(scene, it) }

    @Test
    fun `the text is over a floor that covers the screen`() {
        val screen = draw(Finale.Scene.Story("FLAT", "ab\n\nc"))
        assertEquals(listOf('A'.code, 'B'.code, 110), listOf(10, 16, 22).map { screen[it, 10] })
        assertEquals('C'.code, screen[10, 32])
        assertEquals(listOf(100, 163, 100, 100 + 199 - 192), listOf(0, 63, 64, 199).map { screen[319, it] })
    }

    @Test
    fun `a page is a picture`() {
        assertEquals(setOf<Byte>(4), draw(Finale.Scene.Page("VICTORY2")).pixels.toSet())
    }

    @Test
    fun `two pictures go by, and the end is written in the middle`() {
        val screen = draw(Finale.Scene.Panorama(scrolled = 100, end = "END3"))
        assertEquals(listOf(2, 2, 1, 1), listOf(0, 219, 220, 319).map { screen[it, 0] })
        assertEquals(listOf(2, 3), listOf(107, 108).map { screen[it, 68] })
    }

    @Test
    fun `each one is over its name`() {
        val screen = draw(Finale.Scene.Parade(Cast()))
        assertEquals(200, screen[160, 170])
        // 9 letters of 6 pixels
        assertEquals(listOf(5, 'Z'.code, 'N'.code, 5), listOf(132, 133, 186, 187).map { screen[it, 180] })
    }
}
