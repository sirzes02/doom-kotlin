package doom.ui

import doom.app.Event
import doom.app.Key
import doom.sound.Sound
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("ui")
class MenuPanelTest {
    private val done = mutableListOf<String>()
    private val sounds = mutableListOf<Sound>()

    private val main = menu(x = 0, y = 0) {
        submenu("MORE", 'm', x = 5, y = 5) {
            item("DEEP", 'd') {
                done += "deep"
                close()
            }
            item("HOME", 'h') { goHome() }
        }
        item("TELL", 't') { tell("hello") }
        item("ASK", 'a') { ask("sure?") { done += "yes" } }
        item("NOTHING", 'n')
    }
    private val panel =
        menuPanel(main) { shortcut(Key.function(1)) { ask("quick?") { done += "quick" } } }
            .apply { onSound = { sounds += it } }

    private fun press(keys: List<Key>): List<Boolean> = keys.map { panel.handle(Event.KeyDown(it)) }

    @Test
    fun `escape opens and closes, and the other keys are for the game`() {
        assertEquals(listOf(false, false), press(listOf(Key.ENTER, Key('m'))))
        assertFalse(panel.isOpen)

        assertEquals(listOf(true), press(listOf(Key.ESCAPE)))
        assertSame(main, panel.current)
        press(listOf(Key.ESCAPE))
        assertFalse(panel.isOpen)
        assertEquals(listOf(Sound.SWTCHN, Sound.SWTCHX), sounds)
    }

    @Test
    fun `only the keys that go down are for the menus`() {
        panel.open()
        assertFalse(panel.handle(Event.KeyUp(Key.ESCAPE)))
        assertFalse(panel.handle(Event.Quit))
        assertTrue(panel.isOpen)
    }

    @Test
    fun `the arrows and the letters move the skull`() {
        panel.open()
        press(listOf(Key.DOWN, Key.DOWN, Key.UP))
        assertEquals("TELL", main.chosen.picture)
        press(listOf(Key('n')))
        assertEquals("NOTHING", main.chosen.picture)
        assertEquals(List(4) { Sound.PSTOP }, sounds)

        assertEquals(listOf(false), press(listOf(Key('z'))))
        assertEquals(listOf(true, true), press(listOf(Key.LEFT, Key.RIGHT)))
        assertEquals("NOTHING", main.chosen.picture)
    }

    @Test
    fun `enter goes to the next menu, and backspace to the one before`() {
        panel.open()
        press(listOf(Key.BACKSPACE))
        assertSame(main, panel.current)

        press(listOf(Key.ENTER))
        assertEquals("DEEP", panel.current?.chosen?.picture)
        press(listOf(Key.BACKSPACE))
        assertSame(main, panel.current)
        assertEquals(listOf(Sound.PISTOL, Sound.SWTCHN), sounds)
    }

    @Test
    fun `an item does what is written in it`() {
        panel.open()
        press(listOf(Key.ENTER, Key.ENTER))

        assertEquals(listOf("deep"), done)
        assertFalse(panel.isOpen)
    }

    @Test
    fun `an item without an action does nothing`() {
        panel.open()
        press(listOf(Key('n')))
        sounds.clear()

        assertEquals(listOf(true), press(listOf(Key.ENTER)))
        assertTrue(sounds.isEmpty())
        assertSame(main, panel.current)
    }

    @Test
    fun `each menu remembers where the skull was`() {
        panel.open()
        press(listOf(Key.ENTER, Key.DOWN, Key.ESCAPE, Key.ESCAPE, Key.ENTER))
        assertEquals("HOME", panel.current?.chosen?.picture)
    }

    @Test
    fun `home is the main menu, with nothing before it`() {
        panel.open()
        press(listOf(Key.ENTER, Key('h'), Key.ENTER))
        assertSame(main, panel.current)
        press(listOf(Key.BACKSPACE))
        assertSame(main, panel.current)
    }

    @Test
    fun `any key closes a message, and the menus with it`() {
        panel.open()
        press(listOf(Key('t'), Key.ENTER))
        assertEquals("hello", panel.message?.text)

        assertEquals(listOf(true), press(listOf(Key('z'))))
        assertNull(panel.message)
        assertFalse(panel.isOpen)
    }

    @Test
    fun `a question waits for an answer, and only a yes does something`() {
        for ([key, expected] in listOf(Key('n') to 0, Key(' ') to 0, Key.ESCAPE to 0, Key('y') to 1)) {
            done.clear()
            panel.open()
            press(listOf(Key('a'), Key.ENTER))

            assertEquals(listOf(false, false), press(listOf(Key('z'), Key.ENTER)))
            assertNotNull(panel.message)
            press(listOf(key))
            assertEquals(expected, done.size)
            assertFalse(panel.isOpen)
        }
    }

    @Test
    fun `a shortcut works only if no menu is open`() {
        press(listOf(Key.function(1)))
        assertEquals("quick?", panel.message?.text)
        press(listOf(Key('y')))
        assertEquals(listOf("quick"), done)

        panel.open()
        assertEquals(listOf(false), press(listOf(Key.function(1))))
        assertNull(panel.message)
    }

    @Test
    fun `a menu that is opened directly goes back to the main one`() {
        panel.open(menu(x = 0, y = 0) { item("ALONE") })
        press(listOf(Key.BACKSPACE))
        assertSame(main, panel.current)
    }
}
