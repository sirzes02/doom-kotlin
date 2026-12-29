package doom.video

import doom.wad.Lump
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("video")
class PaletteTest {
    @Test
    fun `reads every palette, with the dark values one step brighter`() {
        val bytes = ByteArray(768 * 2)
        byteArrayOf(0, 127, -1).copyInto(bytes, destinationOffset = 768)

        val palettes = Palette.readAll(Lump("PLAYPAL", ByteBuffer.wrap(bytes)))

        assertEquals(2, palettes.size)
        assertEquals(0x010101, palettes[0].colors[0])
        assertEquals(0x0180ff, palettes[1].colors[0])
    }

    @Test
    fun `the brightness makes the dark colors clearer`() {
        val lump = Lump("PLAYPAL", ByteBuffer.wrap(ByteArray(768) { if (it < 3) 63 else -1 }))
        val [dark, white] = listOf(0, 1).map { color ->
            (0..Palette.MAX_BRIGHTNESS).map { Palette.readAll(lump, it).single().colors[color] and 255 }
        }
        assertEquals(listOf(64, 76, 90, 107, 128), dark)
        assertEquals(List(5) { 255 }, white)
    }
}
