package doom.play

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class ArmorTest {
    private val armor = Armor()

    @Test
    fun `without it all is felt`() {
        assertEquals(0, armor.absorb(100))
        assertEquals(0, armor.points)
    }

    @Test
    fun `the green one takes a third and the blue one a half`() {
        armor.wear(Armor.Kind.GREEN)
        assertEquals(10, armor.absorb(30))
        assertEquals(90, armor.points)

        armor.wear(Armor.Kind.BLUE)
        assertEquals(15, armor.absorb(30))
        assertEquals(185, armor.points)
    }

    @Test
    fun `it is only changed for one with more points than are left`() {
        assertTrue(armor.wear(Armor.Kind.BLUE))
        assertFalse(armor.wear(Armor.Kind.BLUE))
        assertFalse(armor.wear(Armor.Kind.GREEN))

        armor.absorb(202)
        assertEquals(99, armor.points)
        assertTrue(armor.wear(Armor.Kind.GREEN))
        assertEquals(100, armor.points)
        assertEquals(1, armor.absorb(3))
    }

    @Test
    fun `it wears out, and then the bonuses begin a green one`() {
        armor.wear(Armor.Kind.BLUE)
        assertEquals(200, armor.absorb(1000))
        assertEquals(0, armor.points)

        repeat(10) { armor.repair() }
        assertEquals(10, armor.points)
        assertEquals(3, armor.absorb(9))
    }

    @Test
    fun `the bonuses go up to 200`() {
        repeat(300) { armor.repair() }

        assertEquals(200, armor.points)
    }
}
