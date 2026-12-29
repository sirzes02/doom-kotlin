package doom.wad

import doom.testsupport.wadBytes
import java.nio.file.Path
import kotlin.io.path.writeBytes
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

@Tag("wad")
class WadTest {
    private val wad = Wad.parse(wadBytes("FIRST" to byteArrayOf(1, 2, 3, 4), "MARKER" to byteArrayOf()))

    @Test
    fun `reads the directory in order`() {
        assertEquals(listOf("FIRST", "MARKER"), wad.lumps.map { it.name })
        assertEquals(listOf(4, 0), wad.lumps.map { it.size })
    }

    @Test
    fun `reads the data as little endian and always from the start`() {
        assertEquals(0x04030201, wad["FIRST"].data().getInt())
        assertEquals(0x0201, wad["FIRST"].data().getShort())
    }

    @Test
    fun `finds a name in any case, by its first 8 letters`() {
        assertEquals("FIRST", wad["first"].name)
        assertEquals("LONGNAME", Wad.parse(wadBytes("LONGNAME" to byteArrayOf())).find("longname2")?.name)
    }

    @Test
    fun `a missing lump is null with find and an error with get`() {
        assertNull(wad.find("NOTHING"))
        assertFalse("NOTHING" in wad)
        assertTrue("first" in wad)
        val error = assertFailsWith<WadException> { wad["NOTHING"] }
        assertEquals("lump not found: NOTHING", error.message)
    }

    @Test
    fun `the lumps of a later file replace the others`() {
        val patch = Wad.parse(wadBytes("FIRST" to byteArrayOf(9)))

        val both = wad + patch

        assertEquals(3, both.lumps.size)
        assertEquals(9, both["FIRST"].data().get())
    }

    @Test
    fun `rejects what is not a complete WAD`() {
        val good = wadBytes("FIRST" to byteArrayOf(1, 2, 3, 4))

        assertFailsWith<WadException> { Wad.parse(byteArrayOf(1, 2, 3)) }
        assertFailsWith<WadException> { Wad.parse(wadBytes(identification = "ZWAD")) }
        assertFailsWith<WadException> { Wad.parse(good.copyOf(good.size - 1)) }
        assertFailsWith<WadException> { Wad.parse(good.copyOf().also { it[20] = 100 }) }
    }

    @Test
    fun `reads files from disk`(@TempDir folder: Path) {
        val wadFile = folder.resolve("small.WAD").apply { writeBytes(wadBytes("FIRST" to byteArrayOf(1))) }
        val demo = folder.resolve("demo1.lmp").apply { writeBytes(byteArrayOf(5, 6)) }

        assertEquals("FIRST", Wad.read(wadFile).lumps.single().name)
        assertEquals("DEMO1 (2 bytes)", Wad.read(demo).lumps.single().toString())
    }
}
