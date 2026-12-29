package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The line between both rooms, in x = 64, moves the second one, that is to the east. */
@Tag("play")
class LineActionTest {
    private val heard = mutableListOf<Sound>()

    private inner class Game(special: Int) {
        val world = World(buildLevel(twoRooms(middleSpecial = special, middleTag = 5)))
        val line = world.level.lines.first { it.left != null }
        val sector = world.level.sectors[1]
        val player = world.spawnPlayer(40.toFixed(), 32.toFixed(), Angle.ZERO)

        init {
            line.right.bottomTexture = "SW1COMP"
            world.onSound = { sound, _ -> heard += sound }
        }
    }

    @Test
    fun `a line that is crossed works from both sides, once or always`() {
        for ([special, after] in listOf(10 to 0, 88 to 88)) {
            val game = Game(special)
            game.player.thing.tryMove(60.toFixed(), 32.toFixed())
            assertNull(game.sector.mover, "it only touches the line")

            game.player.thing.tryMove(70.toFixed(), 32.toFixed())
            assertIs<Platform>(game.sector.mover)
            assertEquals(after, game.line.special)
        }

        val game = Game(special = 88)
        game.player.thing.moveTo(80.toFixed(), 32.toFixed(), 8.toFixed(), 128.toFixed())
        game.player.thing.tryMove(50.toFixed(), 32.toFixed())
        assertNotNull(game.sector.mover)
    }

    @Test
    fun `a line that is crossed is spent even if nothing moves`() {
        val game = Game(special = 10)
        game.world.lowerLifts(game.line)
        val lift = game.sector.mover
        game.player.thing.tryMove(70.toFixed(), 32.toFixed())

        assertEquals(0, game.line.special)
        assertEquals(lift, game.sector.mover)
        assertEquals("SW1COMP", game.line.right.bottomTexture)
    }

    @Test
    fun `who goes through the walls does not turn on anything`() {
        val game = Game(special = 88)
        game.player.thing.flags += ThingFlag.NO_CLIP
        game.player.thing.tryMove(70.toFixed(), 32.toFixed())

        assertNull(game.sector.mover)
    }

    @Test
    fun `the monsters turn on some lines, and their missiles almost none`() {
        /** Without the player in its way. */
        fun moverAfter(special: Int, type: ThingType): Thinker? {
            val game = Game(special).apply { player.thing.remove() }
            val thing = game.world.spawn(type, 40.toFixed(), 32.toFixed(), 20.toFixed())
            thing.tryMove(70.toFixed(), 32.toFixed())
            return game.sector.mover
        }
        for (special in listOf(4, 10, 88)) {
            assertNotNull(moverAfter(special, ThingType.TROOP), "$special")
            assertNull(moverAfter(special, ThingType.TROOP_SHOT), "$special")
            // The original forgot it
            assertNotNull(moverAfter(special, ThingType.TRACER), "$special")
        }
        for (special in listOf(2, 86, 120, 121)) assertNull(moverAfter(special, ThingType.TROOP), "$special")
    }

    @Test
    fun `a switch is pressed only if something begins to move`() {
        val game = Game(special = 62)
        game.player.thing.use(game.line)
        assertIs<Platform>(game.sector.mover)
        assertEquals("SW2COMP", game.line.right.bottomTexture)
        assertEquals(listOf(Sound.PSTART, Sound.SWTCHN), heard)

        game.player.thing.use(game.line)
        assertEquals("SW2COMP", game.line.right.bottomTexture)
        assertEquals(2, heard.size)
    }

    @Test
    fun `each number has only one way to turn it on`() {
        // A line to be crossed, that is used, and one to be used, that is crossed
        val first = Game(special = 88)
        first.player.thing.use(first.line)
        assertNull(first.sector.mover)

        val second = Game(special = 62)
        second.player.thing.tryMove(70.toFixed(), 32.toFixed())
        assertNull(second.sector.mover)
    }

    @Test
    fun `a shot opens a door, and goes on through the line`() {
        val game = Game(special = 46)
        game.sector.ceilingHeight = 100.toFixed()
        game.player.thing.shoot(Angle.ZERO, BULLET_RANGE, slope = 0.toFixed(), damage = 5)

        assertIs<Door>(game.sector.mover)
        assertEquals(46, game.line.special)
        assertEquals("SW2COMP", game.line.right.bottomTexture)
        val puff = game.world.thinkers.filterIsInstance<Thing>().single { it.type == ThingType.PUFF }
        // A bit before the wall, that is in x = 128
        assertTrue(puff.x.toInt() in 120..124)
    }

    @Test
    fun `the monsters only open one door with their shots`() {
        for ([special, isTurnedOn] in listOf(46 to true, 47 to false)) {
            val game = Game(special).apply { player.thing.remove() }
            val monster = game.world.spawn(ThingType.POSSESSED, 40.toFixed(), 32.toFixed())
            monster.shoot(Angle.ZERO, BULLET_RANGE, slope = 0.toFixed(), damage = 5)

            assertEquals(isTurnedOn, game.sector.mover != null, "$special")
        }
    }

    @Test
    fun `a shot spends its switch even if nothing moves`() {
        val game = Game(special = 47)
        game.world.lowerLifts(game.line)
        game.player.thing.shoot(Angle.ZERO, BULLET_RANGE, slope = 0.toFixed(), damage = 5)

        assertEquals(0, game.line.special)
        assertEquals("SW2COMP", game.line.right.bottomTexture)
    }

    @Test
    fun `a switch with a lock needs its key`() {
        val locks =
            mapOf(
                99 to DoorKey.BLUE_CARD,
                133 to DoorKey.BLUE_SKULL,
                134 to DoorKey.RED_CARD,
                135 to DoorKey.RED_SKULL,
                136 to DoorKey.YELLOW_CARD,
                137 to DoorKey.YELLOW_SKULL,
            )

        for ([special, key] in locks) {
            heard.clear()
            val game = Game(special)
            game.player.thing.use(game.line)
            assertNull(game.sector.mover)
            assertEquals(listOf(Sound.OOF), heard)

            game.player.keys += key
            game.player.thing.use(game.line)
            assertIs<Door>(game.sector.mover)
        }
    }

    @Test
    fun `the lines that change the lights`() {
        val lights = mapOf(12 to 200, 80 to 200, 13 to 255, 81 to 255, 35 to 35, 79 to 35, 104 to 160)

        for ([special, light] in lights) {
            val game = Game(special)
            game.world.level.sectors.first().light = 200
            game.player.thing.tryMove(70.toFixed(), 32.toFixed())

            assertEquals(light, game.sector.light, "$special")
        }
        for ([special, light] in listOf(138 to 255, 139 to 35)) {
            val game = Game(special)
            game.player.thing.use(game.line)

            assertEquals(light, game.sector.light, "$special")
            assertEquals("SW2COMP", game.line.right.bottomTexture)
        }
    }

    @Test
    fun `the exits end the level, once or always`() {
        for ([special, exit] in listOf(52 to Exit.NORMAL, 124 to Exit.SECRET)) {
            val game = Game(special)
            assertNull(game.world.exit)
            game.player.thing.tryMove(70.toFixed(), 32.toFixed())

            assertEquals(exit, game.world.exit)
            assertEquals(special, game.line.special)
        }

        for ([special, exit] in listOf(11 to Exit.NORMAL, 51 to Exit.SECRET)) {
            val game = Game(special)
            game.player.thing.use(game.line)

            assertEquals(exit, game.world.exit)
            assertEquals(0, game.line.special)
            assertEquals("SW2COMP", game.line.right.bottomTexture)
        }
    }

    @Test
    fun `the monsters do not leave the level`() {
        val game = Game(special = 52)
        game.world.spawn(ThingType.TROOP, 40.toFixed(), 32.toFixed()).tryMove(70.toFixed(), 32.toFixed())

        assertNull(game.world.exit)
    }
}
