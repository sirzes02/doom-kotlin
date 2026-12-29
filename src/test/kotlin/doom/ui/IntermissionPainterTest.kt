package doom.ui

import doom.game.MapName
import doom.game.Results
import doom.math.Angle
import doom.math.toFixed
import doom.play.Command
import doom.play.Kit
import doom.play.World
import doom.play.buildLevel
import doom.testsupport.solidBytes
import doom.testsupport.twoRooms
import doom.video.Screen
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** Each picture is of one color. Those of the digits are 10 and the digit. */
@Tag("ui")
class IntermissionPainterTest {
    private val pictures =
        List(10) { "WINUM$it" to solidBytes(10, 12, 10 + it) } +
            WORLD_MAPS.flatMap { it.animations }.flatMap { it.pictures }.distinct().map { it to solidBytes(2, 2, 9) } +
            listOf(
                "WIMAP0" to solidBytes(320, 200, 1),
                "INTERPIC" to solidBytes(320, 200, 2),
                "WIF" to solidBytes(100, 10, 31),
                "WIENTER" to solidBytes(100, 10, 32),
                "WIOSTK" to solidBytes(20, 12, 33),
                "WIOSTI" to solidBytes(20, 12, 34),
                "WISCRT2" to solidBytes(20, 12, 35),
                "WITIME" to solidBytes(20, 12, 36),
                "WIPAR" to solidBytes(20, 12, 37),
                "WIPCNT" to solidBytes(10, 12, 38),
                "WICOLON" to solidBytes(4, 12, 39),
                "WISUCKS" to solidBytes(40, 12, 40),
                "WISPLAT" to solidBytes(6, 6, 41),
                "WIURH0" to solidBytes(170, 4, 42),
                "WIURH1" to solidBytes(8, 4, 43),
                "WILV00" to solidBytes(60, 16, 50),
                "WILV01" to solidBytes(60, 16, 51),
                "WILV03" to solidBytes(60, 16, 52),
                "WILV08" to solidBytes(60, 16, 53),
                "WILV30" to solidBytes(60, 16, 54),
                "WILV31" to solidBytes(60, 16, 55),
                "CWILV00" to solidBytes(60, 16, 56),
                "CWILV29" to solidBytes(60, 16, 57),
            )
    private val painter =
        IntermissionPainter(Wad(pictures.map { [name, bytes] -> Lump(name, ByteBuffer.wrap(bytes)) }))
    private val player =
        World(buildLevel(twoRooms())).spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO, Kit(wasUsing = false))

    private fun intermission(map: String, next: String?, seconds: Int = 65, knowsHidden: Boolean = false) =
        Intermission(
            Results(
                map = checkNotNull(MapName.parse(map)),
                next = next?.let { MapName.parse(it) },
                kills = 100,
                items = 7,
                secrets = 0,
                seconds = seconds,
                knowsHidden = knowsHidden,
            ),
            player,
        )

    private fun Intermission.press(times: Int) = repeat(times) {
        for (isUsing in listOf(true, false)) {
            player.command = Command(isUsing = isUsing)
            if (!isShowingNext) tick()
        }
    }

    private fun Intermission.draw(): Screen = Screen().also { painter.draw(this, it) }

    /** The colors in the middle of the digits that end before the column [right]. */
    private fun Screen.digitsAt(right: Int, y: Int, count: Int): List<Int> =
        (count downTo 1).map { this[right - it * 10 + 5, y] }

    @Test
    fun `at first only the names are seen`() {
        val screen = intermission("E1M1", "E1M2").draw()

        assertEquals(listOf(50, 31), listOf(2, 22).map { screen[160, it] })
        assertEquals(listOf(33, 34, 35, 36), listOf(50, 68, 86).map { screen[50, it] } + screen[16, 168])
        assertEquals(37, screen[176, 168])
        assertEquals(1, screen[270, 50])
    }

    @Test
    fun `the numbers end before their sign`() {
        val screen = intermission("E1M1", "E1M2").apply { press(times = 1) }.draw()

        assertEquals(listOf(11, 10, 10), screen.digitsAt(270, 50, count = 3))
        assertEquals(listOf(1, 1, 17), screen.digitsAt(270, 68, count = 3))
        assertEquals(listOf(38, 38, 38), listOf(50, 68, 86).map { screen[270, it] })
    }

    @Test
    fun `the time has minutes only if there are any`() {
        val long = intermission("E1M1", "E1M2").apply { press(times = 1) }.draw()
        assertEquals(listOf(10, 15), long.digitsAt(144, 168, count = 2))
        assertEquals(39, long[122, 168])
        assertEquals(listOf(10, 11), long.digitsAt(120, 168, count = 2))

        // Those of the authors are 30 seconds
        assertEquals(listOf(13, 10), long.digitsAt(304, 168, count = 2))
        assertEquals(39, long[282, 168])
        assertEquals(1, long[275, 168])
    }

    @Test
    fun `after an hour it only says that it was a lot`() {
        val last = intermission("E1M1", "E1M2", seconds = 61 * 59).apply { press(times = 1) }.draw()
        assertEquals(39, last[122, 168])

        val more = intermission("E1M1", "E1M2", seconds = 61 * 59 + 1).apply { press(times = 1) }.draw()
        assertEquals(listOf(1, 40, 40), listOf(103, 104, 143).map { more[it, 168] })
    }

    @Test
    fun `the map has what is over and where the next level is`() {
        val screen = intermission("E1M1", "E1M2").apply { press(times = 2) }.draw()

        assertEquals(listOf(32, 51), listOf(2, 22).map { screen[160, it] })
        assertEquals(41, screen[185, 164])
        // The other levels, and the hidden one, are not over
        assertEquals(listOf(1, 1), listOf(screen[69, 122], screen[72, 27]))
        assertEquals(42, screen[148, 143])
    }

    @Test
    fun `next to the edge the arrow is another one`() {
        val screen = intermission("E1M3", "E1M4").apply { press(times = 2) }.draw()
        assertEquals(43, screen[209, 102])
    }

    @Test
    fun `from the hidden map one goes back to the middle of the episode`() {
        val screen = intermission("E1M9", "E1M4", knowsHidden = true).apply { press(times = 2) }.draw()

        assertEquals(listOf(41, 41, 41), listOf(screen[185, 164], screen[148, 143], screen[69, 122]))
        assertEquals(1, screen[116, 89])
        assertEquals(41, screen[74, 28])
    }

    @Test
    fun `the fourth episode has no map, nor the time of its authors`() {
        val seen = intermission("E4M1", "E4M2").apply { press(times = 1) }
        assertEquals(listOf(2, 2), seen.draw().let { listOf(it[0, 0], it[176, 168]) })

        seen.press(times = 1)
        val screen = seen.draw()
        assertEquals(55, screen[160, 22])
        assertEquals(2, screen[185, 164])
    }

    @Test
    fun `after the last map of DOOM II nothing comes`() {
        val seen = intermission("MAP30", next = null)
        assertEquals(57, seen.draw()[160, 2])

        seen.press(times = 2)
        assertEquals(setOf(2), seen.draw().pixels.map { it.toInt() }.toSet())
    }
}
