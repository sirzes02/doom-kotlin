package doom.ui

import doom.render.Viewport
import doom.testsupport.solidBytes
import doom.video.Screen
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("ui")
class ViewBorderTest {
    private val pictures =
        listOf("T", "B", "L", "R", "TL", "TR", "BL", "BR").mapIndexed { index, name ->
            "BRDR_$name" to solidBytes(8, 8, index + 1)
        }

    private fun draw(size: Int, vararg flats: Pair<String, Int>): Screen {
        val lumps = pictures + flats.map { [name, color] -> name to ByteArray(64 * 64) { color.toByte() } }
        val wad = Wad(lumps.map { [name, bytes] -> Lump(name, ByteBuffer.wrap(bytes)) })
        return Screen().also { ViewBorder(wad).draw(Viewport.ofSize(size), it) }
    }

    @Test
    fun `around the view there is a frame, and then a floor`() {
        // From (16, 12) to (304, 156)
        val screen = draw(size = 9, "FLOOR7_2" to 50)

        assertEquals(listOf(50, 5, 1, 1, 6, 50), listOf(7, 8, 16, 303, 304, 312).map { screen[it, 4] })
        assertEquals(listOf(3, 3, 7), listOf(12, 155, 156).map { screen[8, it] })
        assertEquals(listOf(4, 4, 8), listOf(12, 155, 156).map { screen[304, it] })
        assertEquals(2, screen[100, 156])
        assertEquals(listOf(50, 0), listOf(167, 168).map { screen[0, it] })
    }

    @Test
    fun `DOOM II has another floor`() {
        assertEquals(60, draw(size = 3, "FLOOR7_2" to 50, "GRNROCK" to 60)[0, 0])
    }

    @Test
    fun `a view as wide as the screen has no frame`() {
        for (size in 10..11) assertEquals(setOf<Byte>(0), draw(size).pixels.toSet())
    }
}
