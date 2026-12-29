package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64). The second one, from there to (128, 64), is a closed door. */
@Tag("play")
class DoorTest {
    private val heard = mutableListOf<Sound>()

    /** The [special] is that of the line between both rooms. */
    private inner class Game(special: Int) {
        val world = World(buildLevel(twoRooms(middleSpecial = special)))
        val player = world.spawnPlayer(40.toFixed(), 32.toFixed(), Angle.ZERO)
        val line = world.level.lines.first { it.left != null }
        val sector = world.level.sectors[1].also { it.ceilingHeight = it.floorHeight }
        val phase get() = (sector.mover as Door).phase

        init {
            world.onSound = { sound, _ -> heard += sound }
        }

        /** The tics until something happens. */
        fun waitUntil(condition: () -> Boolean): Int {
            var tics = 0
            while (!condition()) {
                world.tick()
                tics++
                check(tics < 20_000) { "it does not happen" }
            }
            return tics
        }

        fun use() = player.thing.useLineAhead()
    }

    @Test
    fun `a door opens, waits and closes`() {
        val game = Game(special = 1)
        game.use()
        assertEquals(DoorPhase.Opening, game.phase)

        // From 8 to 124, that is 4 less than the ceiling of the other room
        assertEquals(59, game.waitUntil { game.phase is DoorPhase.Waiting })
        assertEquals(124.toFixed(), game.sector.ceilingHeight)
        assertEquals(150, game.waitUntil { game.phase == DoorPhase.Closing })
        assertEquals(59, game.waitUntil { game.sector.mover == null })

        assertEquals(8.toFixed(), game.sector.ceilingHeight)
        assertEquals(listOf(Sound.DOROPN, Sound.DORCLS), heard)
        assertTrue(game.world.thinkers.none { it is Door })
    }

    @Test
    fun `a fast door has its own sounds`() {
        val game = Game(special = 117)
        game.use()

        assertEquals(15, game.waitUntil { game.phase is DoorPhase.Waiting })
        game.waitUntil { game.sector.mover == null }
        assertEquals(listOf(Sound.BDOPN, Sound.BDCLS, Sound.BDCLS), heard)
    }

    @Test
    fun `some doors open only once, and stay open`() {
        for (special in listOf(31, 118)) {
            val game = Game(special)
            game.use()
            game.waitUntil { game.sector.mover == null }

            assertEquals(124.toFixed(), game.sector.ceilingHeight)
            assertEquals(0, game.line.special)
        }
    }

    @Test
    fun `a lock needs one of its two keys`() {
        val locks =
            mapOf(
                26 to listOf(DoorKey.BLUE_CARD, DoorKey.BLUE_SKULL),
                27 to listOf(DoorKey.YELLOW_CARD, DoorKey.YELLOW_SKULL),
                28 to listOf(DoorKey.RED_CARD, DoorKey.RED_SKULL),
                32 to listOf(DoorKey.BLUE_CARD, DoorKey.BLUE_SKULL),
                33 to listOf(DoorKey.RED_CARD, DoorKey.RED_SKULL),
                34 to listOf(DoorKey.YELLOW_CARD, DoorKey.YELLOW_SKULL),
            )

        for ([special, keys] in locks) {
            for (key in DoorKey.entries) {
                heard.clear()
                val game = Game(special)
                game.player.keys += key
                game.use()

                assertEquals(key in keys, game.sector.mover != null, "$key in $special")
                assertEquals(listOf(if (key in keys) Sound.DOROPN else Sound.OOF), heard)
                val color = keys.first().name.substringBefore('_').lowercase()
                val text = if (key in keys) null else "You need a $color key to open this door"
                assertEquals(text, game.world.player?.message?.text)
            }
        }
    }

    @Test
    fun `the player can turn it back, and the monsters only open it`() {
        val game = Game(special = 1)
        val imp = game.world.spawn(ThingType.TROOP, 20.toFixed(), 32.toFixed())
        game.use()
        repeat(10) { game.world.tick() }

        imp.use(game.line)
        assertEquals(DoorPhase.Opening, game.phase)
        game.use()
        assertEquals(DoorPhase.Closing, game.phase)
        imp.use(game.line)
        assertEquals(DoorPhase.Opening, game.phase)
    }

    @Test
    fun `one that stays open is forgotten below if it is turned back, as in the original`() {
        val game = Game(special = 31)
        game.use()
        repeat(10) { game.world.tick() }
        game.line.special = 1
        game.use()

        repeat(100) { game.world.tick() }
        assertEquals(8.toFixed(), game.sector.ceilingHeight)
        assertEquals(DoorPhase.Closing, game.phase)

        game.use()
        game.waitUntil { game.sector.mover == null }
        assertEquals(124.toFixed(), game.sector.ceilingHeight)
    }

    @Test
    fun `it opens again if somebody is below`() {
        val game = Game(special = 1)
        game.use()
        game.waitUntil { game.phase is DoorPhase.Waiting }
        val imp = game.world.spawn(ThingType.TROOP, 100.toFixed(), 32.toFixed())
        game.waitUntil { game.phase == DoorPhase.Closing }
        game.waitUntil { game.phase == DoorPhase.Opening }

        assertEquals(imp.type.health, imp.health)
        assertEquals(64.toFixed(), game.sector.ceilingHeight)
        assertEquals(listOf(Sound.DOROPN, Sound.DORCLS, Sound.DOROPN), heard.filter { it.name.startsWith("DOR") })
    }

    @Test
    fun `it crushes the corpses and what they dropped`() {
        val game = Game(special = 1)
        game.use()
        game.waitUntil { game.phase is DoorPhase.Waiting }
        val soldier = game.world.spawn(ThingType.POSSESSED, 100.toFixed(), 32.toFixed())
        soldier.hurt(20, inflictor = null)
        val clip = game.world.thinkers.filterIsInstance<Thing>().single { it.type == ThingType.CLIP }
        val stimpack = game.world.spawn(ThingType.STIMPACK, 100.toFixed(), 32.toFixed())
        game.waitUntil { game.sector.mover == null }

        assertEquals(State.GIBS, soldier.state)
        assertEquals(Fixed.ZERO, soldier.height)
        assertEquals(Fixed.ZERO, soldier.radius)
        assertTrue(clip.isRemoved)
        assertFalse(stimpack.isRemoved)
    }

    @Test
    fun `some doors move on their own`() {
        val closing = Game(special = 0)
        closing.sector.special = 10
        closing.sector.ceilingHeight = 124.toFixed()
        closing.world.startDoors()
        assertEquals(0, closing.sector.special)
        assertEquals(30 * 35, closing.waitUntil { closing.phase == DoorPhase.Closing })

        val opening = Game(special = 0)
        opening.sector.special = 14
        opening.world.startDoors()
        assertEquals(5 * 60 * 35, opening.waitUntil { opening.phase == DoorPhase.Opening })
        assertEquals(listOf(Sound.DORCLS, Sound.DOROPN), heard)
    }

    @Test
    fun `its sound comes from its sector`() {
        val game = Game(special = 1)
        var source: SoundSource? = null
        game.world.onSound = { _, from -> source = from }
        game.use()

        assertSame(game.sector, source)
        assertNotNull(game.sector.mover)
        assertNull(game.world.level.sectors[0].mover)
    }

    @Test
    fun `a line moves the doors with its tag, and says if any began`() {
        val game = Game(special = 0)
        assertTrue(game.player.thing.moveDoors(game.line, DoorType(cycle = DoorCycle.OPEN)))
        assertFalse(game.player.thing.moveDoors(game.line, DoorType(cycle = DoorCycle.OPEN)))

        game.waitUntil { game.sector.mover == null }
        assertEquals(124.toFixed(), game.sector.ceilingHeight)
        // Both rooms have the tag 0, but the ceiling of the other one was already there
        assertEquals(Sound.DOROPN, heard.first())
    }

    @Test
    fun `an open door is not heard when it opens`() {
        val game = Game(special = 0)
        game.world.level.sectors[0].ceilingHeight = 128.toFixed()
        game.sector.ceilingHeight = 124.toFixed()
        // Only the second one: the first one already moves
        game.world.level.sectors[0].mover = game.player.thing
        game.player.thing.moveDoors(game.line, DoorType(isFast = true))

        assertTrue(heard.isEmpty())
        assertEquals(DoorPhase.Opening, game.phase)
    }

    @Test
    fun `a door that only closes goes on pushing`() {
        val game = Game(special = 0)
        game.sector.ceilingHeight = 128.toFixed()
        val barrel = game.world.spawn(ThingType.BARREL, 96.toFixed(), 32.toFixed())
        game.world.level.sectors[0].mover = game.player.thing
        game.player.thing.moveDoors(game.line, DoorType(cycle = DoorCycle.CLOSE))

        repeat(200) { game.world.tick() }
        assertEquals(DoorPhase.Closing, game.phase)
        assertEquals(50.toFixed(), game.sector.ceilingHeight)

        barrel.remove()
        game.waitUntil { game.sector.mover == null }
        assertEquals(8.toFixed(), game.sector.ceilingHeight)
        assertEquals(listOf(Sound.DORCLS), heard)
    }

    @Test
    fun `a door closes for half a minute and goes back to its height`() {
        val game = Game(special = 0)
        game.sector.ceilingHeight = 100.toFixed()
        game.world.level.sectors[0].mover = game.player.thing
        game.player.thing.moveDoors(game.line, DoorType(cycle = DoorCycle.CLOSE_AND_OPEN))

        game.waitUntil { game.phase is DoorPhase.Waiting }
        assertEquals(1050, game.waitUntil { game.phase == DoorPhase.Opening })
        game.waitUntil { game.sector.mover == null }
        assertEquals(100.toFixed(), game.sector.ceilingHeight)
        assertEquals(listOf(Sound.DORCLS, Sound.DOROPN), heard)
    }
}
