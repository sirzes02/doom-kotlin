package doom.video

import doom.wad.Lump
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("video")
class PatchTest {
    @Test
    fun `reads the header and the posts of each column`() {
        val buffer = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN)
        // Width, height and offsets; where the two columns start; the columns
        for (value in listOf(2, 130, -3, 4)) buffer.putShort(value.toShort())
        buffer.putInt(16).putInt(28)
        for (value in listOf(0, 2, 0, 11, 12, 0, 129, 1, 0, 13, 0, 255, 255)) buffer.put(value.toByte())

        val patch = Patch.read(Lump("TEST", buffer))

        assertEquals(listOf(2, 130, -3, 4), listOf(patch.width, patch.height, patch.leftOffSet, patch.topOffset))
        assertEquals(listOf(0, 129), patch.columns[0].map { it.top })
        assertContentEquals(byteArrayOf(11, 12), patch.columns[0][0].pixels)
        assertEquals(emptyList(), patch.columns[1])
    }
}
