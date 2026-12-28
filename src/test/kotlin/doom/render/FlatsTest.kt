package doom.render

import doom.testsupport.wadBytes
import doom.wad.Wad
import kotlin.test.assertEquals
import kotlin.test.assertSame
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class FlatsTest {
    private fun flat(color: Int) = ByteArray(64 * 64) { color.toByte() }

    private val flats =
        Flats(
            Wad.parse(
                wadBytes(
                    "OTHER" to ByteArray(0),
                    "F_START" to ByteArray(0),
                    "NUKAGE1" to flat(1),
                    "NUKAGE2" to flat(2),
                    "NUKAGE3" to flat(3),
                    "FLOOR" to flat(9),
                )
            )
        )

    @Test
    fun `each flat is read once`() {
        assertEquals(9, flats["FLOOR"].last())
        assertSame(flats["FLOOR"], flats["FLOOR"])
    }

    @Test
    fun `the slime moves, counting from the beginning of the flats`() {
        assertEquals(listOf<Byte>(1, 2, 3, 1), listOf(0, 8, 16, 24).map { flats["NUKAGE1", it][0] })
        assertEquals(1, flats["NUKAGE1"][0])
        assertSame(flats["FLOOR"], flats["FLOOR", 8])
    }
}
