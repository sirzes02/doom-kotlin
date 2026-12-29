package doom.ui

import doom.game.MapName
import doom.game.Results
import doom.math.Angle
import doom.math.toFixed
import doom.play.Command
import doom.play.Kit
import doom.play.World
import doom.play.buildLevel
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("ui")
class IntermissionTest {
    private val player =
        World(buildLevel(twoRooms())).spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO, Kit(wasUsing = false))

    private fun intermission(map: String = "E1M1", next: String? = "E1M2", seconds: Int = 7) =
        Intermission(
            Results(
                map = checkNotNull(MapName.parse(map)),
                next = next?.let { MapName.parse(it) },
                kills = 5,
                items = 0,
                secrets = 100,
                seconds = seconds,
            ),
            player,
        )

    private fun Intermission.tick(tics: Int) = repeat(tics) { tick() }

    /** Presses the key in one tic, and releases it in the next one. */
    private fun Intermission.press(command: Command = Command(isUsing = true)) {
        player.command = command
        tick()
        player.command = Command()
    }

    private val Intermission.values: List<Int?>
        get() = listOf(kills, items, secrets, seconds, par).map { it.value }

    @Test
    fun `it counts the results one after another, with a pause before each one`() {
        val seen = intermission()
        seen.tick(35)
        assertEquals(listOf<Int?>(null, null, null, null, null), seen.values)

        val kills = List(4) { seen.tick().let { seen.kills.value } }
        assertEquals(listOf<Int?>(1, 3, 5, 5), kills)
        // The pause had already begun
        seen.tick(34)
        assertEquals(null, seen.items.value)
        seen.tick()
        assertEquals(0, seen.items.value)
    }

    @Test
    fun `the time and that of the authors go up together`() {
        val seen = intermission()
        while (seen.seconds.value == null) seen.tick()
        assertEquals(listOf<Int?>(2, 2), listOf(seen.seconds.value, seen.par.value))
        seen.tick(3)
        assertEquals(listOf<Int?>(7, 11), listOf(seen.seconds.value, seen.par.value))
    }

    @Test
    fun `without a key it waits for ever`() {
        val seen = intermission()
        seen.tick(5000)

        assertEquals(listOf<Int?>(5, 0, 100, 7, 30), seen.values)
        assertFalse(seen.isShowingNext)
    }

    @Test
    fun `one key shows all the results, and another one the next level`() {
        val seen = intermission()
        seen.press()
        assertEquals(listOf<Int?>(5, 0, 100, 7, 30), seen.values)
        assertFalse(seen.isShowingNext)

        seen.press()
        assertFalse(seen.isShowingNext, "it is the same key that is still held")
        seen.tick()
        seen.press(Command(isShooting = true))
        assertTrue(seen.isShowingNext)
    }

    /** Goes to the second part, and leaves the key free. */
    private fun Intermission.skipResults() {
        repeat(2) {
            press()
            if (!isShowingNext) tick()
        }
        assertTrue(isShowingNext)
    }

    @Test
    fun `the arrow blinks for four seconds, and stays for a moment`() {
        val seen = intermission()
        seen.skipResults()
        val pointer = List(140) { seen.isPointerOn.also { seen.tick() } }

        // From 140 down to 1: the last tics of each 32 are those in which it is seen
        assertEquals((140 downTo 1).map { it % 32 < 20 }, pointer)
        assertTrue(seen.isPointerOn)
        seen.tick(9)
        assertFalse(seen.isOver)
        seen.tick()
        assertTrue(seen.isOver)
    }

    @Test
    fun `another key leaves the arrow`() {
        val seen = intermission()
        seen.skipResults()
        seen.tick(5)
        seen.press()
        seen.tick(9)
        assertFalse(seen.isOver)
        seen.tick()
        assertTrue(seen.isOver)
    }

    @Test
    fun `DOOM II does not stop to show the next place`() {
        val seen = intermission("MAP01", "MAP02")
        seen.skipResults()
        assertTrue(seen.decorations.isEmpty())
        seen.tick(9)
        assertFalse(seen.isOver)
        seen.tick()
        assertTrue(seen.isOver)
    }

    @Test
    fun `the animations begin in the first eleven tics, and then never stop`() {
        val seen = intermission()
        assertTrue(seen.decorations.isEmpty())
        seen.tick(11)
        assertEquals(10, seen.decorations.size)

        val pictures = List(33) { seen.decorations.first().picture.also { seen.tick() } }
        assertEquals(setOf("WIA00000", "WIA00001", "WIA00002"), pictures.toSet())
        assertEquals(pictures.first(), seen.decorations.first().picture)
    }

    @Test
    fun `in the second episode the next level says what is seen`() {
        val seen = intermission("E2M7", "E2M8")
        seen.tick(100)
        assertEquals(listOf("WIA10600"), seen.decorations.map { it.picture })

        val last = intermission("E2M5", "E2M9")
        last.tick(20)
        assertEquals(listOf("WIA10400"), last.decorations.map { it.picture })
        last.skipResults()
        last.tick(100)
        assertEquals(listOf("WIA10702", "WIA10400"), last.decorations.map { it.picture })
    }
}
