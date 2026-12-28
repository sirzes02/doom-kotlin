package doom.render

import doom.testsupport.wadBytes
import doom.wad.Wad
import doom.wad.WadException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class TexturesTest {
    private fun bytes(size: Int, fill: ByteBuffer.() -> Unit): ByteArray =
        ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).apply(fill).array()

    private fun ByteBuffer.putShorts(vararg values: Int) = values.forEach { putShort(it.toShort()) }

    private fun ByteBuffer.putName(name: String) = put(name.toByteArray().copyOf(8))

    /** A patch with two columns, both with the same three [pixels]. */
    private fun patch(vararg pixels: Int) =
        bytes(32) {
            putShorts(2, 3, 0, 0)
            putInt(16).putInt(16)
            for (value in listOf(0, 3, 0, *pixels.toTypedArray(), 0, 255)) put(value.toByte())
        }

    /** A texture of 3 x 4: LEFT covers the columns 0 and 1, and RIGHT, a row lower, 1 and 2. */
    private val wad =
        Wad.parse(
            wadBytes(
                "LEFT" to patch(10, 11, 12),
                "RIGHT" to patch(20, 21, 22),
                "PNAMES" to
                    bytes(28) {
                        putInt(3)
                        for (name in listOf("left", "RIGHT", "MISSING")) putName(name)
                    },
                "TEXTURE1" to
                    bytes(50) {
                        putInt(1).putInt(8)
                        putName("WALL").putInt(0)
                        putShorts(3, 4, 0, 0, 2)
                        putShorts(0, 0, 0, 0, 0)
                        putShorts(1, 1, 1, 0, 0)
                    },
            )
        )

    private val texture = Textures.read(wad)["wall"]

    private fun rows(x: Int): List<Int> = texture.column(x).take(4).map { it.toInt() }

    @Test
    fun `the last patch covers the others`() {
        assertEquals(listOf(10, 20, 21, 22), rows(1))
    }

    @Test
    fun `a column with one patch is read from the lump as it is`() {
        assertEquals(listOf(10, 11, 12, 0), rows(0))
        assertEquals(128, texture.column(0).size)
    }

    @Test
    fun `a patch that begins above the texture loses its last pixels`() {
        val target = ByteArray(4)

        TexturePart(x = 0, y = -1, wad["LEFT"]).copyColumn(0, target, start = 0, height = 4)

        assertEquals(listOf<Byte>(10, 11, 0, 0), target.toList())
    }

    @Test
    fun `repeats every power of two`() {
        assertEquals(rows(0), rows(2))
        assertEquals(rows(1), rows(-1))
    }

    @Test
    fun `a texture that is not there is an error`() {
        assertFailsWith<WadException> { Textures.read(wad)["OTHER"] }
    }

    @Test
    fun `no texture measures as much as the first one`() {
        val textures = Textures.read(wad)

        assertEquals(4, textures.heightOf("WALL"))
        assertEquals(4, textures.heightOf(null))
    }

    @Test
    fun `the textures of a cycle take turns`() {
        val names = listOf("WALL", "BLODGR1", "BLODGR2", "BLODGR3", "BLODGR4")
        val textures = Textures(names.map { Texture(it, width = 1, height = 1, parts = emptyList()) })

        assertEquals("BLODGR2", textures["BLODGR1", 0].name)
        assertEquals("BLODGR3", textures["BLODGR1", 8].name)
        assertEquals("WALL", textures["WALL", 8].name)
        assertEquals("BLODGR1", textures["BLODGR1"].name)
    }
}
