package doom.render

import doom.math.Angle
import doom.testsupport.wadBytes
import doom.wad.Wad
import doom.wad.WadException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class SpritesTest {
    /** The lumps have no pictures inside: they are only read when a sprite is drawn. */
    private fun spritesOf(vararg names: String): Sprites {
        val lumps = listOf("S_START", *names, "S_END").map { it to ByteArray(0) }
        return Sprites.read(Wad.parse(wadBytes(*lumps.toTypedArray())))
    }

    private val monster = spritesOf("TROOA1", "TROOA2A8", "TROOA3A7", "TROOA4A6", "TROOA5")["TROOA"]

    @Test
    fun `a sprite with one view is the same from everywhere`() {
        val item = spritesOf("MEDIA0")["MEDIA"]

        assertSame(item.seenFrom(Angle.ZERO, Angle.ZERO), item.seenFrom(Angle.DEG_90, Angle.ZERO))
    }

    @Test
    fun `one side is the other one flipped`() {
        val right = monster.seenFrom(toThing = Angle.DEG_270, facing = Angle.ZERO)
        val left = monster.seenFrom(toThing = Angle.DEG_90, facing = Angle.ZERO)

        assertEquals(listOf(false, true), listOf(right.isFlipped, left.isFlipped))
    }

    @Test
    fun `there are eight views`() {
        val views = List(8) { monster.seenFrom(Angle(it.toUInt() * Angle.DEG_45.bits), Angle.ZERO) }

        assertEquals(8, views.distinct().size)
        assertEquals(3, views.count { it.isFlipped })
    }

    @Test
    fun `a sprite with missing views is an error`() {
        val error = assertFailsWith<WadException> { spritesOf("TROOA1", "TROOA2A8") }

        assertTrue("[1, 2, 8]" in error.message.orEmpty())
    }
}
