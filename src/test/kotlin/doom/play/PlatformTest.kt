package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The floor of the first room is at 0, and that of the second one, the platform, at 8. */
@Tag("play")
class PlatformTest {
    private val world = World(buildLevel(twoRooms(middleTag = 5)))
    private val line = world.level.lines.first { it.left != null }
    private val sector = world.level.sectors[1]
    private val heard = mutableListOf<Sound>()

    private val platform get() = sector.mover as Platform
    private val floor get() = sector.floorHeight.toInt()

    init {
        world.onSound = { sound, _ -> heard += sound }
    }

    private fun waitUntil(condition: () -> Boolean): Int {
        var tics = 0
        while (!condition()) {
            world.tick()
            tics++
            check(tics < 2000) { "it does not happen" }
        }
        return tics
    }

    @Test
    fun `a lift goes down, waits and comes back`() {
        assertTrue(world.lowerLifts(line))

        assertEquals(3, waitUntil { platform.phase is PlatformPhase.Waiting })
        assertEquals(0, floor)
        assertEquals(105, waitUntil { platform.phase == PlatformPhase.Rising })
        assertEquals(3, waitUntil { sector.mover == null })

        assertEquals(8, floor)
        assertEquals(listOf(Sound.PSTART, Sound.PSTOP, Sound.PSTART, Sound.PSTOP), heard)
        assertTrue(world.thinkers.none { it is Platform })
    }

    @Test
    fun `there are lifts that are twice as fast`() {
        world.lowerLifts(line, isFast = true)

        assertEquals(2, waitUntil { platform.phase is PlatformPhase.Waiting })
    }

    @Test
    fun `it takes with it what is on it`() {
        val barrel = world.spawn(ThingType.BARREL, 96.toFixed(), 32.toFixed())
        world.lowerLifts(line)
        world.tick()

        assertEquals(4.toFixed(), barrel.z)
    }

    @Test
    fun `one that moves is not called again`() {
        world.lowerLifts(line)
        val first = platform

        assertFalse(world.lowerLifts(line))
        assertSame(first, platform)
    }

    @Test
    fun `it goes down again if somebody does not fit above`() {
        world.lowerLifts(line)
        waitUntil { platform.phase == PlatformPhase.Rising }
        // A barrel needs 42 units
        world.spawn(ThingType.BARREL, 96.toFixed(), 32.toFixed())
        sector.ceilingHeight = 42.toFixed()
        heard.clear()
        world.tick()

        assertEquals(PlatformPhase.Sinking, platform.phase)
        assertEquals(0, floor)
        assertEquals(listOf(Sound.PSTART), heard)
    }

    @Test
    fun `a floor goes up some units and takes the look of the one in front of the line`() {
        line.right.sector.floorFlat = "SLIME"
        sector.special = 7
        world.raisePlatforms(line, units = 24)
        assertEquals("SLIME", sector.floorFlat)
        assertEquals(7, sector.special)

        // Half a unit in each tic, and one more to see that it is there
        assertEquals(49, waitUntil { sector.mover == null })
        assertEquals(32, floor)
        assertEquals(Sound.PSTOP, heard.last())
        // At the beginning, and each 8 tics
        assertEquals(1 + 7, heard.count { it == Sound.STNMOV })
    }

    @Test
    fun `a floor goes up to the next one and does not hurt any more`() {
        line.right.sector.floorHeight = 20.toFixed()
        sector.special = 7
        world.raisePlatforms(line, units = null)
        assertEquals(0, sector.special)

        waitUntil { sector.mover == null }
        assertEquals(20, floor)
    }

    @Test
    fun `a floor that somebody turns back stays below`() {
        world.raisePlatforms(line, units = 24)
        world.spawn(ThingType.BARREL, 96.toFixed(), 32.toFixed())
        sector.ceilingHeight = 51.toFixed()

        waitUntil { platform.phase is PlatformPhase.Waiting }
        repeat(500) { world.tick() }
        assertEquals(8, floor)
    }

    @Test
    fun `a shuttle never ends, but it can be stopped and turned on again`() {
        world.startShuttles(line)
        val shuttle = platform
        waitUntil { floor == 4 }

        assertTrue(world.stop<Platform>(line))
        repeat(300) { world.tick() }
        assertEquals(4, floor)
        assertSame(shuttle, sector.mover)

        // It is the same one, so nothing new began
        assertFalse(world.startShuttles(line))
        waitUntil { floor == 0 }
        waitUntil { floor == 8 }
        waitUntil { floor == 0 }
    }

    @Test
    fun `nobody stops the platforms of another tag`() {
        val other = World(buildLevel(twoRooms(middleTag = 6))).level.lines.first { it.left != null }
        world.startShuttles(line)

        assertFalse(world.stop<Platform>(other))
        assertFalse(platform.isStopped)
    }

    @Test
    fun `a platform is not opened by hand`() {
        world.lowerLifts(line)
        val lift = platform
        line.special = 1
        world.spawnPlayer(40.toFixed(), 32.toFixed(), Angle.ZERO).thing.use(line)

        assertSame(lift, sector.mover)
    }

    @Test
    fun `without a higher floor around, the next one is its own`() {
        assertEquals(8.toFixed(), sector.nextFloorAbove())
        assertEquals(8.toFixed(), line.right.sector.nextFloorAbove())
        assertNull(sector.mover)
    }
}
