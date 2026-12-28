package doom.play

import doom.math.BoundingBox
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class BlockMapTest {
    private val world = World(buildLevel(twoRooms()))
    private val blockMap = world.level.blockMap

    private fun around(x: Int, y: Int) = BoundingBox.around(x.toFixed(), y.toFixed(), 16.toFixed())

    private fun thingsNear(x: Int, y: Int): List<Thing> = buildList {
        blockMap.forEachThingNear(around(x, y)) { add(it) }
    }

    @Test
    fun `there is nothing out of the map`() {
        assertNull(blockMap.thingsAt((-9).toFixed(), 32.toFixed()))
        assertNull(blockMap.thingsAt(32.toFixed(), 121.toFixed()))
        assertEquals(emptyList(), thingsNear(x = 1000, y = 1000))
    }

    @Test
    fun `gives the lines of a square, with the first one repeated`() {
        val lines = buildList { blockMap.forEachLineNear(around(32, 32)) { add(it) } }

        assertEquals(listOf(world.level.lines.first()) + world.level.lines, lines)
    }

    @Test
    fun `a line that is in two squares comes twice`() {
        var count = 0
        blockMap.forEachLineNear(around(120, 32)) { if (it === world.level.lines.last()) count++ }

        assertEquals(2, count)
    }

    @Test
    fun `gives the things from the last to the first`() {
        val lamp = world.spawn(ThingType.FLOOR_LAMP, 20.toFixed(), 20.toFixed())
        val barrel = world.spawn(ThingType.BARREL, 40.toFixed(), 40.toFixed())

        assertEquals(listOf(barrel, lamp), thingsNear(x = 32, y = 32))
    }

    @Test
    fun `also gives the things of the next square, that could reach this one`() {
        val barrel = world.spawn(ThingType.BARREL, 124.toFixed(), 32.toFixed())

        assertEquals(listOf(barrel), thingsNear(x = 80, y = 32))
        assertEquals(emptyList(), thingsNear(x = 32, y = 32))
    }

    @Test
    fun `a thing can leave the map while it is being looked at`() {
        repeat(3) { world.spawn(ThingType.CLIP, 32.toFixed(), 32.toFixed()) }

        blockMap.forEachThingNear(around(32, 32)) { it.remove() }

        assertEquals(emptyList(), thingsNear(x = 32, y = 32))
    }

    @Test
    fun `one that goes to the next square meanwhile comes twice, as in the original`() {
        val lamp = world.spawn(ThingType.FLOOR_LAMP, 40.toFixed(), 32.toFixed())
        val barrel = world.spawn(ThingType.BARREL, 100.toFixed(), 32.toFixed())
        val seen = mutableListOf<Thing>()

        for (thing in blockMap.thingsAround(BoundingBox.around(100.toFixed(), 32.toFixed(), 64.toFixed()))) {
            seen += thing
            if (seen.size == 1) thing.moveTo(124.toFixed(), 32.toFixed(), thing.floorZ, thing.ceilingZ)
        }

        // The lamp was the next one in the square that the barrel left
        assertEquals(listOf(barrel, barrel), seen)
        assertEquals<List<Thing>?>(listOf(lamp), blockMap.thingsAt(40.toFixed(), 32.toFixed()))
    }

    @Test
    fun `one that is removed meanwhile does not hide the others`() {
        val lamp = world.spawn(ThingType.FLOOR_LAMP, 40.toFixed(), 32.toFixed())
        val clip = world.spawn(ThingType.CLIP, 32.toFixed(), 32.toFixed())

        val seen = blockMap.thingsNear(around(32, 32)).onEach { if (it === clip) it.remove() }.toList()
        assertEquals(listOf(clip, lamp), seen)
    }
}
