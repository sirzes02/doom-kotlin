package doom.ui

import doom.play.State
import doom.sound.Sound
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("ui")
class CastTest {
    private val sounds = mutableListOf<Sound>()
    private val cast = Cast { sounds += it }

    /** Kills the one who is there, and waits for the next one. */
    private fun bringNext() {
        val name = cast.name
        cast.kill()
        while (cast.name == name) cast.tick()
    }

    @Test
    fun `it walks, attacks, and walks again`() {
        val seen = buildList {
            repeat(200) {
                if (lastOrNull() != cast.state) add(cast.state)
                cast.tick()
            }
        }
        assertEquals(State.POSS_RUN1, seen.first())
        assertContains(seen, State.POSS_ATK2)
        assertTrue(seen.lastIndexOf(State.POSS_RUN1) > seen.indexOf(State.POSS_ATK2))
        assertContains(sounds, Sound.PISTOL)
        assertEquals("ZOMBIEMAN", cast.name)
    }

    @Test
    fun `who dies leaves its place to the next one`() {
        repeat(20) { cast.tick() }
        repeat(2) { cast.kill() }
        assertEquals(State.POSS_DIE1, cast.state)
        assertEquals(listOf(Sound.PODTH1), sounds)

        bringNext()
        assertEquals("SHOTGUN GUY", cast.name)
        assertEquals(State.SPOS_RUN1, cast.state)
    }

    @Test
    fun `the seventeen of them come, and then the first one again`() {
        val names = List(17) {
            // Enough to see how each one attacks
            repeat(500) { cast.tick() }
            cast.name.also { bringNext() }
        }
        assertEquals(17, names.toSet().size)
        assertEquals("OUR HERO", names.last())
        assertEquals("ZOMBIEMAN", cast.name)
    }
}
