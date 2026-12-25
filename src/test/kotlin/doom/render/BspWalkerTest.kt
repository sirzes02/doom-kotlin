package doom.render

import doom.math.Angle
import doom.math.toFixed
import doom.play.buildLevel
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class BspWalkerTest {
    private val level = buildLevel(twoRooms())
    private val viewport = Viewport(320, 200)

    /** The numbers of the lines that are seen from ([x], 32), in order, with their columns. */
    private fun linesSeen(x: Int, angle: Angle): List<Pair<Int, IntRange>> = buildList {
        val view = View(x.toFixed(), 32.toFixed(), 41.toFixed(), angle)
        val painter = WallPainter { seg, first, last -> add(level.lines.indexOf(seg.line) to first..last) }
        BspWalker(view, viewport, painter).walk(level.bsp)
    }

    @Test
    fun `a wall in front hides everything else`() {
        assertEquals(listOf(0 to 0..319), linesSeen(x = 16, Angle.DEG_180))
    }

    @Test
    fun `through an open line the other room is seen`() {
        val seen = linesSeen(x = 48, Angle.ZERO)

        assertEquals(3, seen.first().first)
        assertEquals(setOf(3, 4, 5, 6), seen.map { it.first }.toSet())
    }

    @Test
    fun `solid walls fill the view without overlapping`() {
        val solid = linesSeen(x = 48, Angle.ZERO).filter { [line] -> line != 3 }.flatMap { [_, columns] -> columns }

        assertEquals((0..319).toList(), solid.sorted())
    }
}
