package doom.game

import doom.play.Exit
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class MapNameTest {
    private fun next(name: String, exit: Exit = Exit.NORMAL): String? = MapName.parse(name)?.after(exit)?.toString()

    @Test
    fun `reads both kinds of names, in upper or lower case`() {
        assertEquals(MapName.InEpisode(episode = 1, number = 3), MapName.parse("E1M3"))
        assertEquals(MapName.InEpisode(episode = 4, number = 9), MapName.parse("e4m9"))
        assertEquals(MapName.Numbered(7), MapName.parse("map07"))
    }

    @Test
    fun `what is not the name of a map gives nothing`() {
        for (text in listOf("", "TITLEPIC", "E1", "E1M10", "XE1M1", "MAP7", "MAP007")) {
            assertNull(MapName.parse(text), text)
        }
    }

    @Test
    fun `its text is the name of the lump`() {
        for (name in listOf("E2M5", "MAP01", "MAP32")) assertEquals(name, MapName.parse(name).toString())
    }

    @Test
    fun `each map leads to the next one`() {
        assertEquals("E1M2", next("E1M1"))
        assertEquals("E3M8", next("E3M7"))
        assertEquals("MAP02", next("MAP01"))
        assertEquals("MAP16", next("MAP15"))
    }

    @Test
    fun `an episode ends in its eighth map, and DOOM II in the thirtieth`() {
        for (exit in Exit.entries) {
            assertNull(next("E1M8", exit))
            assertNull(next("MAP30", exit))
        }
    }

    @Test
    fun `the ninth map of an episode is hidden`() {
        assertEquals(listOf(9), (1..9).filter { MapName.InEpisode(episode = 1, number = it).isHidden })
    }

    @Test
    fun `the secret exit of an episode leads to its ninth map`() {
        assertEquals("E1M9", next("E1M3", Exit.SECRET))
        assertEquals("E2M9", next("E2M5", Exit.SECRET))
    }

    @Test
    fun `the hidden map gives back to a different place in each episode`() {
        assertEquals(listOf("E1M4", "E2M6", "E3M7", "E4M3"), (1..4).map { next("E${it}M9") })
    }

    @Test
    fun `the hidden maps of DOOM II are one after the other`() {
        assertEquals("MAP31", next("MAP15", Exit.SECRET))
        assertEquals("MAP32", next("MAP31", Exit.SECRET))
        assertEquals("MAP16", next("MAP31"))
        assertEquals("MAP16", next("MAP32"))
    }
}
