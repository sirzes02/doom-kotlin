package doom.video

import doom.testsupport.patchBytes
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import kotlin.test.assertSame
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("video")
class PicturesTest {
    @Test
    fun `each picture is read only once`() {
        val pictures = Pictures(Wad(listOf(Lump("DOOR", ByteBuffer.wrap(patchBytes(5))))))

        assertEquals(5, pictures["DOOR"].width)
        assertSame(pictures["DOOR"], pictures["DOOR"])
    }
}
