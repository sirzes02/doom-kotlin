package doom.play

import doom.math.Angle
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

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class MonsterAttackTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
    private val prey = player.thing
    private val heard = mutableListOf<Sound>()

    init {
        world.onSound = { sound, _ -> heard += sound }
    }

    private fun spawnMonster(type: ThingType, x: Int): Thing =
        world.spawn(type, x.toFixed(), 32.toFixed()).also { it.target = prey }

    private fun things(type: ThingType) = world.thinkers.filterIsInstance<Thing>().filter { it.type == type }

    @Test
    fun `it looks at its enemy, and not so well if it is a shadow`() {
        val monster = spawnMonster(ThingType.TROOP, x = 100)
        monster.flags += ThingFlag.AMBUSH
        monster.faceTarget()
        assertEquals(monster.angleTo(prey), monster.angle)
        assertFalse(ThingFlag.AMBUSH in monster.flags)

        prey.flags += ThingFlag.SHADOW
        val angles = List(20) { monster.also { it.faceTarget() }.angle }.toSet()
        assertTrue(angles.size > 10)
    }

    @Test
    fun `the soldiers shoot bullets`() {
        val monster = spawnMonster(ThingType.SHOTGUN_GUY, x = 100)
        // The player is so near that some of them hit
        repeat(5) { monster.act(Action.SPOS_ATTACK) }

        assertTrue(prey.health < 100)
        assertEquals(List(5) { Sound.SHOTGN }, heard)

        monster.act(Action.POS_ATTACK)
        assertEquals(Sound.PISTOL, heard.last())
    }

    @Test
    fun `without anybody to attack nothing happens`() {
        val monster = spawnMonster(ThingType.TROOP, x = 100)
        monster.target = null
        val count = world.thinkers.count()
        val attacks =
            listOf(
                Action.POS_ATTACK,
                Action.TROOP_ATTACK,
                Action.SARG_ATTACK,
                Action.HEAD_ATTACK,
                Action.BRUIS_ATTACK,
                Action.CYBER_ATTACK,
                Action.SKULL_ATTACK,
                Action.FACE_TARGET,
            )
        for (attack in attacks) monster.act(attack)

        assertEquals(100, prey.health)
        assertEquals(count, world.thinkers.count())
        assertTrue(heard.isEmpty())
    }

    @Test
    fun `an imp uses its claws from near and fire from far away`() {
        val monster = spawnMonster(ThingType.TROOP, x = 104)
        monster.act(Action.TROOP_ATTACK)
        val ball = things(ThingType.TROOP_SHOT).single()
        assertSame(monster, ball.target)
        assertTrue(ball.momentumX < Fixed.ZERO)
        assertEquals(100, prey.health)

        spawnMonster(ThingType.TROOP, x = 60).act(Action.TROOP_ATTACK)
        assertEquals(1, things(ThingType.TROOP_SHOT).size)
        assertTrue(prey.health in 100 - 24..100 - 3)
        assertEquals(listOf(Sound.FIRSHT, Sound.CLAW), heard)
    }

    @Test
    fun `each monster has its own missile`() {
        val missiles =
            mapOf(
                Action.HEAD_ATTACK to ThingType.HEAD_SHOT,
                Action.BRUIS_ATTACK to ThingType.BRUISER_SHOT,
                Action.CYBER_ATTACK to ThingType.ROCKET,
            )
        val monster = spawnMonster(ThingType.TROOP, x = 104)

        for ([action, missile] in missiles) {
            monster.act(action)
            assertEquals(1, things(missile).size)
        }
        monster.act(Action.SARG_ATTACK)
        assertEquals(100, prey.health)
    }

    @Test
    fun `a missile goes up or down to where its enemy is`() {
        val monster = spawnMonster(ThingType.TROOP, x = 104)
        prey.z = 60.toFixed()
        val ball = monster.launchAt(prey, ThingType.TROOP_SHOT)

        // 52 units up in the 8 tics that it takes to go through 84
        assertEquals(Fixed(52.toFixed().bits / 8), ball.momentumZ)
    }

    @Test
    fun `it goes on shooting while it sees its enemy`() {
        val monster = spawnMonster(ThingType.CHAINGUN_GUY, x = 100)
        repeat(20) { monster.act(Action.CPOS_REFIRE) }
        assertEquals(State.CPOS_STND, monster.state)

        // It cannot see through a closed door
        monster.sector.ceilingHeight = monster.sector.floorHeight
        repeat(5) { monster.act(Action.CPOS_REFIRE) }
        assertEquals(State.CPOS_RUN1, monster.state)
    }

    @Test
    fun `a skull flies and hits`() {
        val skull = spawnMonster(ThingType.SKULL, x = 100)
        skull.act(Action.SKULL_ATTACK)
        assertTrue(ThingFlag.SKULL_FLY in skull.flags)
        assertTrue(skull.momentumX < (-19).toFixed())

        repeat(4) { world.tick() }
        assertTrue(prey.health in 100 - 24..100 - 3)
        assertFalse(ThingFlag.SKULL_FLY in skull.flags)
        assertEquals(Fixed.ZERO, skull.momentumX)
    }

    @Test
    fun `a skull that flies also hits what it walks into`() {
        val skull = spawnMonster(ThingType.SKULL, x = 100)
        skull.flags += ThingFlag.SKULL_FLY

        assertFalse(skull.tryMove(prey.x, prey.y))
        assertTrue(prey.health in 100 - 24..100 - 3)
        assertFalse(ThingFlag.SKULL_FLY in skull.flags)
    }

    @Test
    fun `a skull that is woken up by its own hit goes to the height of its last step`() {
        prey.moveTo(110.toFixed(), 32.toFixed(), 8.toFixed(), 128.toFixed())
        world.spawn(ThingType.BARREL, 40.toFixed(), 32.toFixed())
        val skull = spawnMonster(ThingType.SKULL, x = 70)
        skull.flags += ThingFlag.SKULL_FLY
        skull.direction = Direction.WEST
        skull.stepsLeft = 5
        skull.z = 4.toFixed()
        skull.act(Action.CHASE)

        // It hit the barrel over the low floor, but then it went to the player, over the high one
        assertTrue(skull.x > 70.toFixed())
        assertEquals(8.toFixed(), skull.z)
    }

    @Test
    fun `against a wall it only stops, and an item is also something to hit`() {
        val skull = spawnMonster(ThingType.SKULL, x = 100)
        skull.flags += ThingFlag.SKULL_FLY
        skull.momentumX = 14.toFixed()
        repeat(2) { world.tick() }
        assertFalse(ThingFlag.SKULL_FLY in skull.flags)

        val medikit = world.spawn(ThingType.MEDIKIT, 70.toFixed(), 32.toFixed())
        skull.flags += ThingFlag.SKULL_FLY
        skull.momentumX = (-10).toFixed()
        world.tick()
        assertFalse(ThingFlag.SKULL_FLY in skull.flags)
        assertFalse(medikit.isRemoved)
    }

    @Test
    fun `a flying skull bounces on the floor`() {
        val skull = spawnMonster(ThingType.SKULL, x = 100)
        skull.flags += ThingFlag.SKULL_FLY
        skull.z = 9.toFixed()
        skull.momentumX = -Fixed.ONE
        skull.momentumZ = (-4).toFixed()
        world.tick()

        assertEquals(8.toFixed(), skull.z)
        assertEquals(4.toFixed(), skull.momentumZ)
    }

    @Test
    fun `a skull that wakes up a monster leaves it asleep, as in the original`() {
        prey.hurt(1000, inflictor = null)
        val skull = spawnMonster(ThingType.SKULL, x = 100)
        val demons = List(10) { world.spawn(ThingType.SERGEANT, 40.toFixed(), 32.toFixed()) }

        // Some of them stop because of the pain, and do not take the step
        val asleep =
            demons.filter { demon ->
                skull.flags += ThingFlag.SKULL_FLY
                skull.spotAt(skull.x, skull.y)
                skull.slam(demon)
                ThingFlag.SKULL_FLY in skull.flags
            }

        assertTrue(asleep.isNotEmpty() && asleep.size < demons.size)
        assertTrue(asleep.all { it.state == State.SARG_STND && it.target === skull })
    }

    @Test
    fun `an arachnotron walks with noise and shoots plasma`() {
        val monster = spawnMonster(ThingType.BABY, x = 90)
        monster.act(Action.BABY_METAL)
        assertEquals(Sound.BSPWLK, heard.first())

        monster.act(Action.BSPI_ATTACK)
        assertSame(monster, things(ThingType.BABY_SHOT).single().target)
    }

    @Test
    fun `pain and death are heard`() {
        val monster = spawnMonster(ThingType.SERGEANT, x = 100)
        for (action in listOf(Action.PAIN, Action.SCREAM, Action.X_SCREAM, Action.PLAYER_SCREAM)) monster.act(action)
        monster.act(Action.HOOF)

        assertEquals(listOf(Sound.DMPAIN, Sound.SGTDTH, Sound.SLOP, Sound.PLDETH, Sound.HOOF), heard.take(5))
    }
}
