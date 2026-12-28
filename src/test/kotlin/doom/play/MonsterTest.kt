package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import doom.wad.MapThing
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class MonsterTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
    private val prey = player.thing
    private val heard = mutableListOf<Sound>()

    init {
        world.onSound = { sound, _ -> heard += sound }
    }

    /** One that takes its turn to look at once. */
    private fun spawnMonster(type: ThingType, x: Int, angle: Angle = Angle.DEG_180): Thing =
        world.spawn(type, x.toFixed(), 32.toFixed()).also {
            it.angle = angle
            it.lastLook = 0
        }

    /** Only until the one that waits looks again. */
    private fun pass(tics: Int) = repeat(tics) { world.tick() }

    @Test
    fun `it wakes up when it sees the player`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100)
        assertNull(monster.target)

        pass(10)
        assertSame(prey, monster.target)
        assertEquals(State.SARG_RUN1, monster.state)
        assertEquals(Sound.SGTSIT, heard.first())
    }

    @Test
    fun `it does not see what is behind it, unless it is very near`() {
        val far = spawnMonster(ThingType.SERGEANT, x = 100, angle = Angle.ZERO)
        pass(30)
        assertNull(far.target)

        prey.tryMove(40.toFixed(), 32.toFixed())
        pass(10)
        assertSame(prey, far.target)
    }

    @Test
    fun `the turn of another player is lost`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100)
        monster.lastLook = 1
        monster.look()
        assertNull(monster.target)

        monster.look()
        assertSame(prey, monster.target)
    }

    @Test
    fun `it also wakes up with a noise, even if it does not see who made it`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100, angle = Angle.ZERO)
        prey.alertMonsters()
        pass(10)

        assertSame(prey, monster.target)
        assertEquals(State.SARG_RUN1, monster.state)
    }

    @Test
    fun `one in ambush only cares about the noise of those that it sees`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100, angle = Angle.ZERO)
        monster.flags += ThingFlag.AMBUSH
        // The step is now higher than both
        val step = monster.sector
        step.ceilingHeight = step.floorHeight
        monster.sector.noisyThing = prey
        monster.look()
        assertEquals(State.SARG_STND, monster.state)

        step.ceilingHeight = 128.toFixed()
        monster.look()
        assertEquals(State.SARG_RUN1, monster.state)
    }

    @Test
    fun `the map says who is in ambush`() {
        fun demon(options: Int) = MapThing(x = 96, y = 32, angle = 0, type = 3002, options)
        val world = startWorld(buildLevel(twoRooms(listOf(demon(options = 7), demon(options = 15)))))
        val monsters = world.thinkers.filterIsInstance<Thing>()

        assertEquals(listOf(false, true), monsters.map { ThingFlag.AMBUSH in it.flags })
    }

    @Test
    fun `it walks to the player and bites it`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100)
        pass(100)

        assertTrue(prey.health < 100)
        assertTrue(monster.x < 80.toFixed())
        assertEquals(monster.floorZ, monster.z)
        assertTrue(Sound.SGTATK in heard)
    }

    @Test
    fun `it turns little by little towards where it goes`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100, angle = Angle.ZERO)
        monster.target = prey
        monster.direction = Direction.NORTH
        monster.stepsLeft = 5
        monster.chase()
        assertEquals(Angle.DEG_45, monster.angle)
        monster.chase()
        assertEquals(Angle.DEG_90, monster.angle)
    }

    @Test
    fun `it does not turn back if there is another way`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 80)
        monster.target = prey
        monster.direction = Direction.EAST
        monster.chase()

        assertEquals(Direction.EAST, monster.direction)
    }

    @Test
    fun `without a way out it stays`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100)
        monster.target = prey
        // So low that it does not fit anywhere
        for (sector in world.level.sectors) sector.ceilingHeight = 40.toFixed()
        monster.chase()

        assertNull(monster.direction)
        assertEquals(100.toFixed(), monster.x)
    }

    @Test
    fun `when its enemy dies it goes back to sleep`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100)
        pass(10)
        prey.hurt(1000, inflictor = null)
        pass(10)

        assertEquals(State.SARG_STND, monster.state)
        assertEquals(0, monster.threshold)
    }

    @Test
    fun `those who fly go to the height of their enemy`() {
        val monster = spawnMonster(ThingType.HEAD, x = 100)
        monster.z = 60.toFixed()
        monster.target = prey
        world.tick()
        assertEquals(56.toFixed(), monster.z)

        monster.z = 12.toFixed()
        prey.z = 40.toFixed()
        monster.think()
        assertEquals(16.toFixed(), monster.z)
    }

    @Test
    fun `and over what is in their way`() {
        val monster = spawnMonster(ThingType.SKULL, x = 84)
        monster.target = prey
        monster.direction = Direction.WEST
        monster.stepsLeft = 5
        world.level.sectors.first().floorHeight = 40.toFixed()
        monster.chase()

        assertEquals(84.toFixed(), monster.x)
        assertEquals(12.toFixed(), monster.z)
        assertTrue(ThingFlag.IN_FLOAT in monster.flags)
    }

    @Test
    fun `it takes a step between two attacks`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 60)
        monster.target = prey
        monster.flags += ThingFlag.JUST_ATTACKED
        monster.chase()
        assertFalse(ThingFlag.JUST_ATTACKED in monster.flags)
        assertEquals(State.SARG_STND, monster.state)

        monster.chase()
        assertEquals(State.SARG_ATK1, monster.state)
    }

    @Test
    fun `the one that has just been hit shoots back at once`() {
        val monster = spawnMonster(ThingType.TROOP, x = 104)
        prey.tryMove(17.toFixed(), 32.toFixed())
        monster.target = prey
        monster.reactionTime = 100
        monster.chase()
        assertEquals(State.TROO_STND, monster.state)

        monster.stepsLeft = 0
        monster.flags += ThingFlag.JUST_HIT
        monster.chase()
        assertEquals(State.TROO_ATK1, monster.state)
        assertTrue(ThingFlag.JUST_ATTACKED in monster.flags)
        assertFalse(ThingFlag.JUST_HIT in monster.flags)
    }

    @Test
    fun `two monsters can fight`() {
        prey.hurt(1000, inflictor = null)
        val demon = spawnMonster(ThingType.SERGEANT, x = 100)
        val soldier = spawnMonster(ThingType.POSSESSED, x = 40)
        soldier.hurt(1, inflictor = demon)
        demon.hurt(1, inflictor = soldier)
        pass(200)

        assertEquals(Fixed.ZERO, soldier.momentumZ)
        assertTrue(soldier.health <= 0 || demon.health < 149)
    }
}
