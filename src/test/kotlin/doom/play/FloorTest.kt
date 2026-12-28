package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The floor of the first room is at 0, and that of the second one, that moves, at 8. Both ceilings are at 128. */
@Tag("play")
class FloorTest {
    private val heard = mutableListOf<Sound>()
    private val world = World(buildLevel(twoRooms(middleTag = 5)), textureHeight = { if (it == null) 72 else 24 })
    private val line = world.level.lines.first { it.left != null }
    private val still = world.level.sectors[0]
    private val sector = world.level.sectors[1]

    init {
        world.onSound = { sound, _ -> heard += sound }
    }

    private fun waitUntilArrival(): Int {
        var tics = 0
        while (sector.mover != null) {
            world.tick()
            tics++
            check(tics < 2000) { "it does not arrive" }
        }
        return tics
    }

    /** Uses the line as if it had this [special], and tells where the floor of the second room ends. */
    private fun floorAfter(special: Int, floor: Int = 8): Int {
        sector.floorHeight = floor.toFixed()
        line.special = special
        val player = world.player ?: world.spawnPlayer(32.toFixed(), 32.toFixed(), Angle.ZERO)
        for (trigger in Trigger.entries) player.thing.turnOn(line, trigger)
        waitUntilArrival()
        return sector.floorHeight.toInt()
    }

    @Test
    fun `a floor goes to its place and sounds while it moves`() {
        assertTrue(world.moveFloors(line, speed = -1) { lowestFloorAround() })
        assertFalse(world.moveFloors(line, speed = -1) { lowestFloorAround() })

        // One more to see that it is there
        assertEquals(9, waitUntilArrival())
        assertEquals(Fixed.ZERO, sector.floorHeight)
        assertEquals(listOf(Sound.STNMOV, Sound.STNMOV, Sound.PSTOP), heard)
        assertTrue(world.thinkers.none())
    }

    @Test
    fun `each number has its place to go`() {
        still.floorHeight = 40.toFixed()
        still.ceilingHeight = 100.toFixed()

        assertEquals(40, floorAfter(special = 45, floor = 60))
        assertEquals(40, floorAfter(special = 60, floor = 60))
        assertEquals(48, floorAfter(special = 70, floor = 60))
        assertEquals(40, floorAfter(special = 70, floor = 40))
        assertEquals(100, floorAfter(special = 64))
        assertEquals(92, floorAfter(special = 65))
        assertEquals(40, floorAfter(special = 69))
        assertEquals(40, floorAfter(special = 132))
        assertEquals(32, floorAfter(special = 92))
        sector.ceilingHeight = 1000.toFixed()
        assertEquals(520, floorAfter(special = 140))
    }

    @Test
    fun `a floor that goes down to a higher one jumps up to it, as in the original`() {
        still.floorHeight = 40.toFixed()
        world.moveFloors(line, speed = -1) { highestFloorAround() }
        world.tick()

        assertEquals(40.toFixed(), sector.floorHeight)
        assertNull(sector.mover)
    }

    @Test
    fun `a floor goes up as much as the shortest texture`() {
        assertEquals(8 + 72, floorAfter(special = 96))

        line.right.bottomTexture = "STEP"
        assertEquals(8 + 24, floorAfter(special = 96))
    }

    @Test
    fun `a floor becomes like the other one when it begins, or when it arrives`() {
        still.floorFlat = "SLIME"
        still.special = 7
        world.lowerAndChangeFloors(line)
        assertEquals("FLOOR", sector.floorFlat)
        waitUntilArrival()
        assertEquals("SLIME", sector.floorFlat)
        assertEquals(7, sector.special)

        still.floorFlat = "GRASS"
        world.raiseAndChangeFloors(line)
        assertEquals("GRASS", sector.floorFlat)
        waitUntilArrival()
        assertEquals(24.toFixed(), sector.floorHeight)
    }

    @Test
    fun `a floor waits below somebody that does not fit, and crushes only if it has to`() {
        val barrel = world.spawn(ThingType.BARREL, 96.toFixed(), 32.toFixed())
        sector.ceilingHeight = 60.toFixed()

        world.moveFloors(line, speed = 1) { lowestCeiling() }
        repeat(40) { world.tick() }
        assertEquals(18.toFixed(), sector.floorHeight)
        assertEquals(20, barrel.health)

        sector.mover?.remove()
        world.moveFloors(line, speed = 1, isCrushing = true) { lowestCeiling() - 8.toFixed() }
        repeat(8) { world.tick() }
        assertTrue(barrel.health <= 0)
        assertTrue(world.thinkers.any { it is Thing && it.type == ThingType.BLOOD })
        assertTrue(sector.floorHeight > 18.toFixed())
    }

    @Test
    fun `the stairs go on behind the lines that have the step in front`() {
        // The first room is the first step, and the line between both has it in front
        val world = World(buildLevel(twoRooms()))
        val line = world.level.lines.first { it.left != null }
        val [first, second] = world.level.sectors
        second.floorHeight = 0.toFixed()
        assertTrue(world.buildStairs(line, height = 8, speed = Fixed.ONE))
        repeat(20) { world.tick() }

        assertEquals(8.toFixed(), first.floorHeight)
        assertEquals(16.toFixed(), second.floorHeight)
        assertTrue(world.thinkers.none())
    }

    @Test
    fun `the stairs end where the floor looks different`() {
        val world = World(buildLevel(twoRooms()))
        val [first, second] = world.level.sectors
        // So that it is not a first step
        second.mover = world.spawn(ThingType.BARREL, 96.toFixed(), 32.toFixed())
        second.floorFlat = "OTHER"
        world.buildStairs(world.level.lines.first { it.left != null }, height = 16, speed = Fixed.ONE)
        repeat(30) { world.tick() }

        assertEquals(16.toFixed(), first.floorHeight)
        assertEquals(8.toFixed(), second.floorHeight)
    }

    @Test
    fun `a donut without a ring or without an outside does nothing`() {
        // Behind the first line of the second room there is only a wall
        assertTrue(world.moveDonuts(line))
        assertNull(still.mover)
    }
}
