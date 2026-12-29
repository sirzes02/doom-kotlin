package doom.game

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class TracksTest {
    private fun trackOf(map: String): String? = MapName.parse(map)?.track?.name

    @Test
    fun `each map has its music, and the fourth episode that of the others`() {
        assertEquals(
            listOf<String?>("E1M1", "E3M9", "E3M4", "E1M9"),
            listOf("E1M1", "E3M9", "E4M1", "E4M9").map(::trackOf)
        )
        assertEquals(listOf<String?>("RUNNIN", "ULTIMA"), listOf("MAP01", "MAP32").map(::trackOf))
        assertNull(MapName.InEpisode(episode = 7, number = 1).track)
        assertNull(MapName.InEpisode(episode = 1, number = 10).track)
    }

    @Test
    fun `idmus takes an episode and a map, or a number`() {
        val [shareware, commercial] =
            listOf(Edition.SHAREWARE, Edition.COMMERCIAL).map { edition ->
                listOf("11", "39", "41", "35", "00", "99", "1x").map { edition.trackFor(it)?.name }
            }
        assertEquals(listOf("E1M1", "E3M9", "INTER", "E3M5", null, null, null), shareware)
        assertEquals(listOf("STLKS2", null, null, "DM2INT", null, null, null), commercial)
    }

    @Test
    fun `the title is only heard once`() {
        assertEquals(listOf("INTRO" to false, "DM2TTL" to false), listOf(Edition.RETAIL, Edition.COMMERCIAL).map {
            it.titleTrack.name to it.titleTrack.isLooping
        })
        assertEquals("INTER", Edition.REGISTERED.intermissionTrack.name)
    }
}
