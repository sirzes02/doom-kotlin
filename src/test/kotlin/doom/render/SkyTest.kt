package doom.render

import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class SkyTest {
    @Test
    fun `each episode has its sky`() {
        assertEquals(listOf("SKY1", "SKY3"), listOf("E1M9", "E3M1").map(::skyTextureOf))
    }

    @Test
    fun `the sky of DOOM II changes twice`() {
        val maps = listOf("MAP01", "MAP11", "MAP12", "MAP20", "MAP21", "MAP32")

        assertEquals(listOf("SKY1", "SKY1", "SKY2", "SKY2", "SKY3", "SKY3"), maps.map(::skyTextureOf))
    }
}
