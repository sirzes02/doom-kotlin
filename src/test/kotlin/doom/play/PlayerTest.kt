package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.render.View
import doom.testsupport.twoRooms
import doom.wad.MapThing
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class PlayerTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
    private val thing = player.thing

    private fun order(command: Command, tics: Int = 1) {
        player.command = command
        repeat(tics) { world.tick() }
    }

    /** From the feet to the eyes. */
    private val eyeHeight: Fixed
        get() = player.eyes - thing.z

    @Test
    fun `the player starts in its place of the map`() {
        val start = MapThing(x = 96, y = 32, angle = 90, type = 1, options = 0)
        val world = startWorld(buildLevel(twoRooms(listOf(start))))
        val player = assertNotNull(world.player)

        assertEquals(96.toFixed(), player.thing.x)
        assertEquals(Angle.DEG_90, player.angle)
        assertSame(player, player.thing.player)
    }

    @Test
    fun `a level without a place for it has no player`() {
        assertNull(startWorld(buildLevel(twoRooms())).player)
    }

    @Test
    fun `it looks where its thing does`() {
        player.angle = Angle.DEG_90
        assertEquals(Angle.DEG_90, thing.angle)

        thing.angle = Angle.DEG_180
        assertEquals(Angle.DEG_180, player.angle)
    }

    @Test
    fun `the view is that of its eyes`() {
        val view = View(player)

        assertEquals(thing.x, view.x)
        assertEquals(thing.y, view.y)
        assertEquals(41.toFixed(), view.z)
        assertEquals(player.angle, view.angle)
    }

    @Test
    fun `it goes forward and aside`() {
        order(Command(forward = 25))
        // The cosine of 0 in the table is a bit less than 1
        assertEquals(Fixed(25 * 2048 - 1), thing.x - 20.toFixed())
        assertEquals(32, thing.y.toInt())

        thing.momentumX = Fixed.ZERO
        order(Command(side = 24))
        assertTrue(thing.y < 32.toFixed())
    }

    @Test
    fun `it turns to the left with positive numbers`() {
        order(Command(turn = 640))

        assertEquals(Angle(640u shl 16), player.angle)
    }

    @Test
    fun `it does not turn nor walk while it waits`() {
        thing.reactionTime = 2
        order(Command(forward = 25, turn = 640), tics = 2)
        assertEquals(20.toFixed(), thing.x)
        assertEquals(Angle.ZERO, player.angle)

        world.tick()
        assertTrue(thing.x > 20.toFixed())
    }

    @Test
    fun `in the air it turns but does not walk`() {
        thing.z = 40.toFixed()
        order(Command(forward = 25, turn = 640))

        assertEquals(Fixed.ZERO, thing.momentumX)
        assertEquals(Angle(640u shl 16), player.angle)
    }

    @Test
    fun `it runs while it walks, and then stands still`() {
        order(Command(forward = 25))
        assertEquals(State.PLAY_RUN1, thing.state)

        order(Command(), tics = 100)
        assertEquals(State.PLAY, thing.state)
        assertEquals(Fixed.ZERO, thing.momentumX)
    }

    @Test
    fun `the view goes up and down with the steps`() {
        order(Command(), tics = 5)
        assertEquals(41.toFixed(), eyeHeight)
        assertEquals(Fixed.ZERO, player.bob)

        thing.momentumX = 4.toFixed()
        player.think()
        assertEquals(4.toFixed(), player.bob)
        // A quarter of a step: at the highest point
        assertTrue(eyeHeight > 42.toFixed())

        thing.momentumX = 30.toFixed()
        player.think()
        assertEquals(16.toFixed(), player.bob)
    }

    @Test
    fun `the eyes go up a step little by little`() {
        thing.moveTo(96.toFixed(), 32.toFixed(), 8.toFixed(), 128.toFixed())
        world.tick()
        assertEquals(8.toFixed(), thing.z)

        world.tick()
        assertEquals(34.toFixed(), eyeHeight)

        repeat(20) { world.tick() }
        assertEquals(41.toFixed(), eyeHeight)
    }

    @Test
    fun `after a fall it bends its legs`() {
        thing.momentumZ = (-16).toFixed()
        world.tick()
        world.tick()
        assertEquals(39.toFixed(), eyeHeight)

        repeat(30) { world.tick() }
        assertEquals(41.toFixed(), eyeHeight)
    }

    @Test
    fun `it only bends its legs if it falls faster than 8`() {
        thing.momentumZ = (-8).toFixed()
        repeat(2) { world.tick() }
        assertEquals(41.toFixed(), eyeHeight)

        thing.momentumZ = (-8).toFixed() - Fixed(1)
        repeat(2) { world.tick() }
        assertTrue(eyeHeight < 41.toFixed())
    }

    @Test
    fun `the eyes do not go through the ceiling`() {
        thing.moveTo(thing.x, thing.y, Fixed.ZERO, 40.toFixed())
        player.think()

        assertEquals(36.toFixed(), player.eyes)
    }

    @Test
    fun `the pain has a limit, and goes away`() {
        thing.hurt(30, inflictor = null)
        assertEquals(30, player.pain)
        world.tick()
        assertEquals(29, player.pain)

        thing.hurt(5000, inflictor = null)
        assertEquals(100, player.pain)
    }

    @Test
    fun `a dead player falls, and turns towards the one that killed it`() {
        thing.angle = Angle.DEG_90
        thing.hurt(100, inflictor = null, source = world.spawn(ThingType.TROOP, 100.toFixed(), 32.toFixed()))
        assertEquals(Life.DEAD, player.life)

        order(Command(forward = 50))
        assertEquals(40.toFixed(), eyeHeight)
        assertTrue(player.angle < Angle.DEG_90)
        // Until it sees who did it, the red does not go away
        assertEquals(100, player.pain)

        repeat(60) { world.tick() }
        assertEquals(Angle.ZERO, player.angle)
        assertTrue(eyeHeight < 7.toFixed())
        assertTrue(player.pain < 100)
    }

    @Test
    fun `a dead player starts again when it wants`() {
        thing.hurt(100, inflictor = null)
        order(Command(isShooting = true))
        assertEquals(Life.DEAD, player.life)

        order(Command(isUsing = true))
        assertEquals(Life.REBORN, player.life)
    }

    @Test
    fun `counts the monsters that die, but not the barrels`() {
        world.spawn(ThingType.TROOP, 100.toFixed(), 32.toFixed()).hurt(1000, inflictor = null)
        world.spawn(ThingType.BARREL, 100.toFixed(), 32.toFixed()).hurt(1000, inflictor = null)

        assertEquals(1, player.kills)
    }

    @Test
    fun `a flag can be seen as a property`() {
        assertFalse(thing.isGhost)
        thing.isGhost = true
        assertTrue(ThingFlag.NO_CLIP in thing.flags)

        thing.isGhost = false
        assertFalse(ThingFlag.NO_CLIP in thing.flags)
    }

    /** The health that the player loses in the first room, if it is of that type, in the next [tics]. */
    private fun damageOf(special: Int, tics: Int = 32): Int {
        world.level.sectors.first().special = special
        val before = thing.health
        repeat(tics) { world.tick() }
        return before - thing.health
    }

    @Test
    fun `some floors hurt about once a second`() {
        for ([special, damage] in listOf(5 to 10, 7 to 5, 16 to 20, 4 to 20, 11 to 20, 0 to 0)) {
            assertEquals(damage, damageOf(special), "$special")
        }
        assertEquals(10, damageOf(special = 7, tics = 64))
    }

    @Test
    fun `the slime does not hurt who is over it`() {
        thing.flags += ThingFlag.NO_GRAVITY
        thing.z = 10.toFixed()

        assertEquals(0, damageOf(special = 5))
    }

    @Test
    fun `the suit protects from the slime, but it leaks in the worst one`() {
        player.powers.start(Power.RADIATION_SUIT)
        assertEquals(0, damageOf(special = 5))
        assertEquals(0, damageOf(special = 7))
        assertEquals(20, damageOf(special = 11))

        // It looks at the random numbers in every tic, but it only hurts in one of each 32
        thing.health = 10_000
        val hits =
            (0..<60).count {
                player.powers.start(Power.RADIATION_SUIT)
                damageOf(special = 16) > 0
            }
        assertTrue(hits in 0..10, "$hits")
    }

    @Test
    fun `a secret is only found once`() {
        assertEquals(0, player.secrets)
        world.level.sectors.first().special = 9
        repeat(3) { world.tick() }

        assertEquals(1, player.secrets)
        assertEquals(0, world.level.sectors.first().special)
    }

    @Test
    fun `the first episode ends with the player almost dead`() {
        assertEquals(20, damageOf(special = 11))
        assertNull(world.exit)

        thing.health = 30
        damageOf(special = 11)
        assertEquals(Exit.NORMAL, world.exit)
    }

    @Test
    fun `between two levels it only counts a key once, and none that was already held`() {
        fun press(isShooting: Boolean = false, isUsing: Boolean = false): Boolean {
            player.command = Command(isShooting = isShooting, isUsing = isUsing)
            return player.pressesAgain()
        }

        assertFalse(press(isShooting = true, isUsing = true))
        assertFalse(press(isShooting = true))
        assertTrue(press(isShooting = true, isUsing = true))
        assertFalse(press())
        assertTrue(press(isShooting = true))
    }
}
