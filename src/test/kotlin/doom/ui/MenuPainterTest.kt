package doom.ui

import doom.app.Event
import doom.app.Key
import doom.testsupport.solidBytes
import doom.video.Screen
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Each letter is a block of 6x7 with its own code as its color. */
@Tag("ui")
class MenuPainterTest {
    private val letters = ('!'..'_').map { "STCFN0${it.code}" to solidBytes(6, 7, it.code) }
    private val pictures =
        listOf("TITLE", "FIRST", "SECOND", "M_SKULL1", "M_SKULL2").mapIndexed { index, name ->
            name to solidBytes(10, 10, 200 + index)
        }
    private val wad = Wad((letters + pictures).map { [name, bytes] -> Lump(name, ByteBuffer.wrap(bytes)) })
    private val screen = Screen()

    /** The first and the last column of the row that have something, or null. */
    private fun extentOf(y: Int): Pair<Int, Int>? {
        val used = (0..<Screen.WIDTH).filter { screen[it, y] != 0 }
        return if (used.isEmpty()) null else used.first() to used.last()
    }

    @Test
    fun `small letters are written as capital ones, and what has no picture is a space`() {
        val font = Font(wad)
        assertEquals(7, font.height)
        assertEquals(6 + 4 + 6, font.widthOf("a b"))
        assertEquals(4, font.widthOf("~"))

        font.write(screen, "a b", x = 100, y = 50)
        val expected = List(6) { 'A'.code } + List(4) { 0 } + List(6) { 'B'.code } + 0
        assertEquals(expected, (100..116).map { screen[it, 50] })
        assertEquals(listOf(0, 'A'.code, 'A'.code, 0), listOf(49, 50, 56, 57).map { screen[100, it] })
    }

    @Test
    fun `what does not fit in the line is left out`() {
        Font(wad).write(screen, "abc", x = 307, y = 0)
        assertEquals(307 to 318, extentOf(0))
    }

    @Test
    fun `a menu has its decorations, its items and a skull`() {
        val main = menu(x = 100, y = 40) {
            decoration("TITLE", x = 5, y = 6)
            item("FIRST")
            item()
            item("SECOND")
        }
        val panel = menuPanel(main).apply { open() }
        repeat(2) { panel.handle(Event.KeyDown(Key.DOWN)) }
        MenuPainter(wad).draw(panel, screen, time = 0)

        assertEquals(200, screen[5, 6])
        assertEquals(201, screen[100, 40])
        assertEquals(0, screen[100, 56])
        assertEquals(202, screen[100, 72])
        assertEquals(203, screen[68, 67])
    }

    @Test
    fun `the skull changes every eight tics`() {
        val panel = menuPanel(menu(x = 100, y = 40) { item() }).apply { open() }
        val seen =
            listOf(0, 7, 8, 15, 16).map { time ->
                MenuPainter(wad).draw(panel, screen, time)
                screen[68, 35]
            }
        assertEquals(listOf(203, 203, 204, 204, 203), seen)
    }

    @Test
    fun `a message is in the middle, and there is no menu behind`() {
        val panel = menuPanel(menu(x = 100, y = 40) { item("FIRST") })
        panel.open()
        panel.tell("ab\n\nabcd")
        MenuPainter(wad).draw(panel, screen, time = 0)

        assertEquals(0, screen[100, 40])
        assertEquals(null, extentOf(89))
        assertEquals(154 to 165, extentOf(90))
        assertEquals(null, extentOf(97))
        assertEquals(148 to 171, extentOf(104))
        assertEquals(null, extentOf(111))
    }

    @Test
    fun `if they are closed nothing is drawn`() {
        MenuPainter(wad).draw(menuPanel(menu(x = 100, y = 40) { item("FIRST") }), screen, time = 0)
        assertEquals(setOf<Byte>(0), screen.pixels.toSet())
    }

    /** The same with what the values need. Each piece has its own color. */
    private fun painterOfValues(): MenuPainter {
        val names = listOf("M_THERML", "M_THERMM", "M_THERMR", "M_THERMO", "M_LSLEFT", "M_LSCNTR", "M_LSRGHT")
        val pieces = names.mapIndexed { index, name -> name to solidBytes(8, 8, index + 1) }
        return MenuPainter(wad + Wad(pieces.map { [name, bytes] -> Lump(name, ByteBuffer.wrap(bytes)) }))
    }

    @Test
    fun `a value is a mark in a bar, or a word`() {
        val panel = menuPanel(
            menu(x = 100, y = 40) {
                gauge("FIRST", 'f', width = 4, { 2 }) {}
                choice("FIRST", 's', x = 50, { "SECOND" })
            }
        )
        panel.open()
        painterOfValues().draw(panel, screen, time = 0)

        assertEquals(listOf(1, 2, 2, 4, 2, 3, 0), (0..6).map { screen[104 + it * 8, 60] })
        assertEquals(listOf(201, 202), listOf(100, 150).map { screen[it, 72] })
    }

    @Test
    fun `a text is in a box, and has a mark at its end while it is written`() {
        val panel = menuPanel(menu(x = 100, y = 40) { box('1', { "ab" }) { write("abc") {} } })
        panel.open()
        fun draw(): List<Int> {
            screen.pixels.fill(0)
            painterOfValues().draw(panel, screen, time = 0)
            return (0..4).map { screen[102 + it * 6, 40] }
        }

        assertEquals(listOf('A'.code, 'B'.code, 0, 0, 0), draw())
        assertEquals(listOf(5, 6, 6, 7, 0), listOf(92, 100, 291, 292, 300).map { screen[it, 54] })
        panel.handle(Event.KeyDown(Key.ENTER))
        assertEquals(listOf('A'.code, 'B'.code, 'C'.code, '_'.code, 0), draw())
    }
}
