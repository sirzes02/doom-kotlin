package doom.game

import doom.app.Event
import doom.app.Key
import doom.play.Command
import doom.play.Weapon
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class ControlsTest {
    private val controls = Controls()

    private fun press(keys: List<Key>) = keys.forEach { controls.handle(Event.KeyDown(it)) }

    @Test
    fun `without keys there is nothing to do`() {
        assertEquals(Command(), controls.command())
        assertFalse(controls.command().isWalking)
    }

    @Test
    fun `a key counts until it is released`() {
        press(listOf(Key.UP))
        assertTrue(Key.UP in controls)
        assertEquals(Command(forward = 25), controls.command())

        controls.handle(Event.KeyUp(Key.UP))
        assertFalse(Key.UP in controls)
        assertEquals(Command(), controls.command())
    }

    @Test
    fun `two keys for the same move are not faster`() {
        press(listOf(Key.UP, Key('w')))

        assertEquals(25, controls.command().forward)
    }

    @Test
    fun `opposite keys cancel each other`() {
        press(listOf(Key.UP, Key.DOWN, Key.LEFT, Key.RIGHT, Key(','), Key('.')))

        assertEquals(Command(), controls.command())
    }

    @Test
    fun `with Shift it runs`() {
        press(listOf(Key.SHIFT, Key('s'), Key('q')))

        assertEquals(Command(forward = -50, side = -40), controls.command())
    }

    @Test
    fun `it turns slowly at first`() {
        press(listOf(Key.LEFT))
        assertEquals(List(5) { 320 } + 640, List(6) { controls.command().turn })

        press(listOf(Key.SHIFT))
        assertEquals(1280, controls.command().turn)

        controls.handle(Event.KeyUp(Key.LEFT))
        controls.command()
        press(listOf(Key.RIGHT))
        assertEquals(-320, controls.command().turn)
    }

    @Test
    fun `with Alt the keys that turn take steps aside`() {
        press(listOf(Key.ALT, Key.RIGHT))
        assertEquals(Command(side = 24), controls.command())

        // Two ways of going aside at once, up to the limit
        press(listOf(Key.SHIFT, Key('.')))
        assertEquals(Command(side = 50), controls.command())
    }

    @Test
    fun `the numbers choose a weapon`() {
        press(listOf(Key('1')))
        assertEquals(Weapon.FIST, controls.command().weapon)

        controls.handle(Event.KeyUp(Key('1')))
        press(listOf(Key('8')))
        assertEquals(Weapon.CHAINSAW, controls.command().weapon)
    }

    @Test
    fun `there are keys to shoot and to use`() {
        press(listOf(Key.CONTROL, Key(' ')))

        assertEquals(Command(isShooting = true, isUsing = true), controls.command())
    }
}
