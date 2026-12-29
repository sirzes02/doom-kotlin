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

    @Test
    fun `a value goes up and down, and the skull does not stop under it`() {
        var value = 3
        val menu = menu(x = 0, y = 0) {
            gauge("SIZE", 's', width = 9, { value }) { value += it }
            choice("WORD", 'w', x = 50, { "YES" })
        }
        val panel = menuPanel(menu).apply { open() }
        panel.onSound = { sounds += it }
        fun press(keys: List<Key>) = keys.forEach { panel.handle(Event.KeyDown(it)) }

        press(listOf(Key.LEFT, Key.LEFT, Key.RIGHT, Key.ENTER))
        assertEquals(3, value)
        assertEquals(List(4) { Sound.STNMOV }, sounds)
        assertEquals(Readout.Gauge(width = 9, mark = 3), menu.items.first().readout?.invoke())

        press(listOf(Key.DOWN))
        assertEquals("WORD", menu.chosen.picture)
        assertEquals(Readout.Word("YES", x = 50), menu.chosen.readout?.invoke())
        press(listOf(Key.DOWN))
        assertEquals("SIZE", menu.chosen.picture)
    }

    /** The menu of the slots, where a name is being written. */
    private fun writeOver(text: String): MenuPanel =
        menuPanel(menu(x = 0, y = 0) { box('1', { text }) { write(text) { name -> done += name } } }).apply {
            open()
            handle(Event.KeyDown(Key.ENTER))
        }

    private fun MenuPanel.press(keys: List<Key>) = keys.forEach { handle(Event.KeyDown(it)) }

    @Test
    fun `a name is written with capital letters, until the enter`() {
        val panel = writeOver("OLD")
        panel.press(listOf(Key.BACKSPACE, Key('d'), Key('1'), Key(' '), Key.UP, Key.function(1)))
        assertEquals("OLD1 ", panel.writing?.text)

        panel.press(listOf(Key.ENTER))
        assertNull(panel.writing)
        assertEquals(listOf("OLD1 "), done)
    }

    @Test
    fun `a name that is too long is cut, and one that is empty does nothing`() {
        val panel = writeOver("")
        panel.press(listOf(Key.ENTER))
        assertTrue(done.isEmpty())

        panel.press(listOf(Key.ENTER) + List(30) { Key('a') } + Key.ENTER)
        assertEquals(23, done.single().length)
    }

    @Test
    fun `escape forgets what was written, and the menu is still there`() {
        val panel = writeOver("OLD")
        panel.press(listOf(Key('x'), Key.ESCAPE))
        assertNull(panel.writing)
        assertTrue(panel.isOpen)
        assertTrue(done.isEmpty())
    }

    @Test
    fun `a shortcut can leave its key to the game`() {
        var isFree = false
        val panel = menuPanel(main) { shortcut(Key('-'), Sound.STNMOV, { isFree }) { done += "less" } }
        assertFalse(panel.handle(Event.KeyDown(Key('-'))))
        isFree = true
        assertTrue(panel.handle(Event.KeyDown(Key('-'))))
        assertEquals(listOf("less"), done)
    }
}
