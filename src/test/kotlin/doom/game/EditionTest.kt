package doom.game

import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class EditionTest {
    private fun editionWith(vararg maps: String): Edition =
        Edition.of(Wad(maps.map { Lump(it, ByteBuffer.allocate(0)) }))

    @Test
    fun `the maps tell which game it is`() {
        assertEquals(Edition.SHAREWARE, editionWith("E1M1"))
        assertEquals(Edition.REGISTERED, editionWith("E1M1", "E2M1", "E3M1"))
        assertEquals(Edition.RETAIL, editionWith("E1M1", "E2M1", "E3M1", "E4M1"))
        assertEquals(Edition.COMMERCIAL, editionWith("MAP01"))
    }
}
