package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The ceiling of the second room moves, from 128 to near its floor, that is at 8. */
@Tag("play")
class CeilingTest {
    private val heard = mutableListOf<Sound>()
    private val world = World(buildLevel(twoRooms(middleTag = 5)))
    private val line = world.level.lines.first { it.left != null }
    private val sector = world.level.sectors[1]

    private val ceiling get() = sector.ceilingHeight.toInt()

    init {
        world.onSound = { sound, _ -> heard += sound }
    }

    private fun waitUntil(condition: () -> Boolean): Int {
        var tics = 0
        while (!condition()) {
            world.tick()
            tics++
            check(tics < 5000) { "it does not happen" }
        }
        return tics
    }

    @Test
    fun `a ceiling goes down to the floor, or almost`() {
        for ([type, end] in listOf(CeilingType.LOWER to 8, CeilingType.LOWER_ALMOST to 16)) {
            sector.ceilingHeight = 128.toFixed()
            assertTrue(world.moveCeilings(line, type))
            waitUntil { sector.mover == null }
            assertEquals(end, ceiling)
        }
    }

    @Test
    fun `a ceiling goes up to the highest one around`() {
        sector.ceilingHeight = 40.toFixed()
        world.moveCeilings(line, CeilingType.RAISE)

        assertEquals(89, waitUntil { sector.mover == null })
        assertEquals(128, ceiling)
    }

    @Test
    fun `those that crush go down and up without end`() {
        world.moveCeilings(line, CeilingType.CRUSH)

        assertEquals(112, waitUntil { ceiling == 16 })
        waitUntil { ceiling == 128 }
        waitUntil { ceiling == 16 }
        assertTrue(Sound.PSTOP !in heard)
    }

    @Test
    fun `the silent one is only heard at the ends`() {
        world.moveCeilings(line, CeilingType.SILENT_CRUSH)
        repeat(250) { world.tick() }

        assertEquals(listOf(Sound.PSTOP, Sound.PSTOP), heard)
    }

    @Test
    fun `it can be stopped, and goes on where it was`() {
        world.moveCeilings(line, CeilingType.CRUSH)
        val mover = sector.mover
        waitUntil { ceiling == 100 }

        assertTrue(world.stop<Ceiling>(line))
        assertFalse(world.stop<Platform>(line), "it is not a platform")
        repeat(50) { world.tick() }
        assertEquals(100, ceiling)

        // Those that do not crush do not wake it up
        world.moveCeilings(line, CeilingType.LOWER)
        repeat(50) { world.tick() }
        assertEquals(100, ceiling)

        assertFalse(world.moveCeilings(line, CeilingType.FAST_CRUSH))
        assertSame(mover, sector.mover)
        world.tick()
        assertEquals(99, ceiling)
    }

    @Test
    fun `it hurts who does not fit each 4 tics, and most of them go slower`() {
        for ([type, step] in listOf(CeilingType.CRUSH to (Fixed.ONE shr 3), CeilingType.FAST_CRUSH to 2.toFixed())) {
            val world = World(buildLevel(twoRooms(middleTag = 5)))
            val sector = world.level.sectors[1]
            val demon = world.spawn(ThingType.SERGEANT, 96.toFixed(), 32.toFixed())
            val health = demon.health
            sector.ceilingHeight = sector.floorHeight + demon.height
            world.moveCeilings(world.level.lines.first { it.left != null }, type)

            world.tick()
            assertEquals(health - 10, demon.health)
            assertTrue(world.thinkers.any { it is Thing && it.type == ThingType.BLOOD })

            val before = sector.ceilingHeight
            repeat(4) { world.tick() }
            assertEquals(health - 20, demon.health)
            assertEquals(Fixed(step.bits * 4), before - sector.ceilingHeight)
        }
    }

    @Test
    fun `one that does not crush only pushes`() {
        val demon = world.spawn(ThingType.SERGEANT, 96.toFixed(), 32.toFixed())
        world.moveCeilings(line, CeilingType.LOWER)
        repeat(200) { world.tick() }

        assertEquals(8 + demon.height.toInt(), ceiling)
        assertEquals(demon.type.health, demon.health)
    }
}
