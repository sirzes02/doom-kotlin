package doom.play

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class PowerTest {
    private val powers = Powers()

    private fun pass(tics: Int) = repeat(tics) { powers.tick() }

    @Test
    fun `at first there are none`() {
        assertTrue(Power.entries.none { it in powers || powers.isShown(it) })
        assertEquals(0, powers[Power.INFRARED])
    }

    @Test
    fun `most of them end by themselves`() {
        powers.start(Power.INVULNERABILITY)
        pass(30 * 35 - 1)
        assertEquals(1, powers[Power.INVULNERABILITY])
        assertTrue(Power.INVULNERABILITY in powers)

        pass(1)
        assertFalse(Power.INVULNERABILITY in powers)
    }

    @Test
    fun `the strength and the map last until the end of the level`() {
        powers.start(Power.STRENGTH)
        powers.start(Power.COMPUTER_MAP)
        pass(10_000)

        assertEquals(10_001, powers[Power.STRENGTH])
        assertEquals(1, powers[Power.COMPUTER_MAP])
    }

    @Test
    fun `the last tics are seen now and then`() {
        powers.start(Power.RADIATION_SUIT)
        pass(60 * 35 - 129)
        assertTrue(powers.isShown(Power.RADIATION_SUIT))

        // With 128 left it is not seen, with 127 to 120 it is, and so on until 8
        pass(1)
        val shown = (0..<128).count { powers.isShown(Power.RADIATION_SUIT).also { pass(1) } }
        assertEquals(64, shown)
        assertFalse(Power.RADIATION_SUIT in powers)
    }

    @Test
    fun `another one of the same starts again and does not add up`() {
        powers.start(Power.INFRARED)
        pass(100)
        powers.start(Power.INFRARED)

        assertEquals(120 * 35, powers[Power.INFRARED])
    }
}
