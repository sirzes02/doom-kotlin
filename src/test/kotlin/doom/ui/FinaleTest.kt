package doom.ui

import doom.app.Event
import doom.app.Key
import doom.game.Edition
import doom.game.MapName
import doom.play.Command
import doom.play.Exit
import doom.sound.Sound
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The text of the tests has 10 letters: 30 tics to write it, and 250 more to read it. */
@Tag("ui")
class FinaleTest {
    private val sounds = mutableListOf<Sound>()

    private fun finale(map: String, edition: Edition = Edition.REGISTERED) =
        Finale(Chapter("FLAT", "0123456789"), checkNotNull(MapName.parse(map)), edition) { sounds += it }

    private fun Finale.tick(tics: Int, command: Command = Command()) = repeat(tics) { tick(command) }

    private fun Finale.text(): String = assertIs<Finale.Scene.Story>(scene).text

    private val Finale.panorama: Finale.Scene.Panorama
        get() = assertIs<Finale.Scene.Panorama>(scene)

    @Test
    fun `the text is written letter by letter`() {
        val finale = finale("E1M8")
        val seen = listOf(12, 1, 2, 1, 100).map { tics ->
            finale.tick(tics)
            finale.text()
        }
        assertEquals(listOf("", "0", "0", "01", "0123456789"), seen)
        assertEquals("VICTOR", finale.track.name)
    }

    @Test
    fun `after the text of an episode comes its picture, for ever`() {
        val pictures =
            listOf("E1M8", "E2M8", "E4M8").map { map ->
                val finale = finale(map)
                finale.tick(280)
                assertEquals(Finale.Phase.STORY, finale.phase)
                finale.tick(1, Command(isUsing = true))
                finale.tick(1000, Command(isUsing = true))
                assertFalse(finale.isOver)
                assertIs<Finale.Scene.Page>(finale.scene).picture
            }
        assertEquals(listOf("HELP2", "VICTORY2", "ENDPIC"), pictures)

        val retail = finale("E1M8", Edition.RETAIL).apply { tick(281) }
        assertEquals(Finale.Scene.Page("CREDIT"), retail.scene)
    }

    @Test
    fun `the third episode ends with two pictures that move, and some shots`() {
        val finale = finale("E3M8").apply { tick(281) }
        assertEquals(Finale.Scene.Panorama(scrolled = 320, end = null), finale.scene)
        assertEquals("BUNNY", finale.track.name)

        finale.tick(232)
        assertEquals(319, finale.panorama.scrolled)
        finale.tick(1129 - 232)
        assertEquals(Finale.Scene.Panorama(scrolled = 0, end = null), finale.scene)
        finale.tick(1)
        assertEquals("END0", finale.panorama.end)
        assertTrue(sounds.isEmpty())

        finale.tick(1185 - 1130)
        assertEquals("END1", finale.panorama.end)
        finale.tick(100)
        assertEquals("END6", finale.panorama.end)
        assertEquals(List(6) { Sound.PISTOL }, sounds)
    }

    @Test
    fun `in DOOM II a button leaves the text, but not at once`() {
        val finale = finale("MAP06", Edition.COMMERCIAL)
        finale.tick(51, Command(isShooting = true))
        assertFalse(finale.isOver)
        finale.tick(1000)
        assertFalse(finale.isOver)
        finale.tick(1, Command(isShooting = true))
        assertTrue(finale.isOver)
    }

    @Test
    fun `after the last map all of them come`() {
        val finale = finale("MAP30", Edition.COMMERCIAL)
        assertFalse(finale.handle(Event.KeyDown(Key.ENTER)))
        finale.tick(52, Command(isShooting = true))
        assertEquals("ZOMBIEMAN", assertIs<Finale.Scene.Parade>(finale.scene).cast.name)
        assertEquals("EVIL", finale.track.name)

        assertFalse(finale.handle(Event.KeyUp(Key.ENTER)))
        assertTrue(finale.handle(Event.KeyDown(Key.ENTER)))
        assertEquals(Sound.PODTH1, sounds.single())
    }

    @Test
    fun `the story goes on after some maps`() {
        fun flatAfter(map: String, exit: Exit = Exit.NORMAL): String? =
            checkNotNull(MapName.parse(map)).chapterAfter(exit)?.flat

        assertEquals(listOf<String?>("FLOOR4_8", "SFLR6_1", "MFLR8_4", "MFLR8_3"), (1..4).map { flatAfter("E${it}M8") })
        assertNull(flatAfter("E1M7"))
        val told = (1..32).filter { flatAfter("MAP%02d".format(it)) != null }
        assertEquals(listOf(6, 11, 20, 30), told)
        assertEquals(listOf<String?>("RROCK13", "RROCK19"), listOf("MAP15", "MAP31").map { flatAfter(it, Exit.SECRET) })
        assertNotNull(flatAfter("E5M8"))
    }
}
