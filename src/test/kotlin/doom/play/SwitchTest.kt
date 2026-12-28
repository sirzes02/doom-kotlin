package doom.play

import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class SwitchTest {
    private val world = World(buildLevel(twoRooms()))
    private val line = world.level.lines.first { it.left != null }
    private val heard = mutableListOf<Pair<Sound, SoundSource?>>()

    init {
        world.onSound = { sound, source -> heard += sound to source }
    }

    @Test
    fun `a switch stays pressed`() {
        line.right.topTexture = "SW1EXIT"
        world.flipSwitch(line, comesBack = false)
        repeat(100) { world.tick() }

        assertEquals("SW2EXIT", line.right.topTexture)
        assertEquals(listOf<Pair<Sound, SoundSource?>>(Sound.SWTCHN to line.right.sector), heard)
    }

    @Test
    fun `a button comes back after a second`() {
        line.right.middleTexture = "SW1BRN1"
        world.flipSwitch(line, comesBack = true)
        repeat(34) { world.tick() }
        assertEquals("SW2BRN1", line.right.middleTexture)

        world.tick()
        assertEquals("SW1BRN1", line.right.middleTexture)
        assertEquals(2, heard.size)
        assertTrue(world.thinkers.none())
    }

    @Test
    fun `a button that is pressed twice still ends as it was`() {
        line.right.bottomTexture = "SW1SKULL"
        world.flipSwitch(line, comesBack = true)
        repeat(10) { world.tick() }
        world.flipSwitch(line, comesBack = true)
        assertEquals("SW1SKULL", line.right.bottomTexture)

        repeat(25) { world.tick() }
        assertEquals("SW1SKULL", line.right.bottomTexture)
        assertEquals(3, heard.size)
    }

    @Test
    fun `only the names of the list are switches`() {
        line.right.topTexture = "SW1NONE"
        line.right.middleTexture = "STONE"
        line.right.bottomTexture = "SW3COMP"
        world.flipSwitch(line, comesBack = true)

        assertEquals("SW1NONE", line.right.topTexture)
        assertEquals("STONE", line.right.middleTexture)
        assertEquals("SW3COMP", line.right.bottomTexture)
        assertTrue(heard.isEmpty())
    }
}
