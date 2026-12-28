package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class ArsenalTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
    private val thing = player.thing
    private val arsenal = player.arsenal
    private val gun = arsenal.overlays.first()
    private val flash = arsenal.overlays.last()

    /** The tics that a weapon takes to come up, or to go down. */
    private val changeTics = 16

    private fun order(command: Command, tics: Int = 1) {
        player.command = command
        repeat(tics) { world.tick() }
    }

    /** One that does not see the player. */
    private fun spawnMonster(x: Int) =
        world.spawn(ThingType.SERGEANT, x.toFixed(), 32.toFixed()).also { it.tics = FOREVER }

    private fun puffs() = world.thinkers.filterIsInstance<Thing>().filter { it.type == ThingType.PUFF }

    /** Takes a new weapon, and waits until it is ready. */
    private fun take(weapon: Weapon) {
        arsenal.owned += weapon
        order(Command(weapon = weapon))
        order(Command(), tics = 2 * changeTics + 2)
        assertEquals(weapon, arsenal.current)
        assertEquals(32.toFixed(), gun.y)
    }

    @Test
    fun `starts with the pistol coming from below`() {
        assertEquals(setOf(Weapon.FIST, Weapon.PISTOL), arsenal.owned)
        assertEquals(50, arsenal[Ammo.CLIP])
        assertEquals(State.PISTOLUP, gun.state)
        assertEquals(122.toFixed(), gun.y)

        order(Command(), tics = changeTics)
        assertEquals(State.PISTOL, gun.state)
        assertEquals(32.toFixed(), gun.y)
        assertNull(flash.state)
    }

    @Test
    fun `a shot uses a bullet and lights up the room`() {
        order(Command(), tics = changeTics)
        order(Command(isShooting = true))
        assertEquals(State.PISTOL1, gun.state)
        assertEquals(State.PLAY_ATK1, thing.state)

        order(Command(), tics = 4)
        assertEquals(49, arsenal[Ammo.CLIP])
        assertEquals(State.PISTOLFLASH, flash.state)
        assertEquals(1, arsenal.extraLight)
        assertEquals(1, puffs().size)

        order(Command(), tics = 20)
        assertNull(flash.state)
        assertEquals(0, arsenal.extraLight)
        assertEquals(State.PISTOL, gun.state)
        assertEquals(State.PLAY, thing.state)
    }

    @Test
    fun `it goes on shooting while the key is held`() {
        order(Command(), tics = changeTics)
        order(Command(isShooting = true), tics = 14 * 3)

        assertEquals(47, arsenal[Ammo.CLIP])
    }

    @Test
    fun `changes to another weapon if it has it`() {
        order(Command(), tics = changeTics)
        order(Command(weapon = Weapon.SHOTGUN), tics = 40)
        assertEquals(Weapon.PISTOL, arsenal.current)

        take(Weapon.SHOTGUN)
    }

    @Test
    fun `a key can be for two weapons`() {
        order(Command(), tics = changeTics)
        arsenal.owned += Weapon.CHAINSAW
        order(Command(weapon = Weapon.FIST))
        order(Command(), tics = 40)

        assertEquals(Weapon.CHAINSAW, arsenal.current)
    }

    @Test
    fun `without ammunition it takes the best of the rest`() {
        order(Command(), tics = changeTics)
        arsenal.owned += setOf(Weapon.SHOTGUN, Weapon.SUPER_SHOTGUN)
        arsenal[Ammo.CLIP] = 1
        // Enough for a shot of the super shotgun, but it asks for more
        arsenal[Ammo.SHELL] = 2
        order(Command(isShooting = true))
        order(Command(), tics = 60)

        assertEquals(0, arsenal[Ammo.CLIP])
        assertEquals(Weapon.SHOTGUN, arsenal.current)
    }

    @Test
    fun `with nothing left there are always the fists`() {
        order(Command(), tics = changeTics)
        arsenal[Ammo.CLIP] = 0
        order(Command(isShooting = true))
        order(Command(), tics = 40)

        assertEquals(Weapon.FIST, arsenal.current)
    }

    @Test
    fun `each weapon shoots its own`() {
        order(Command(), tics = changeTics)
        arsenal[Ammo.SHELL] = 10

        fun hitsOf(weapon: Weapon, tics: Int): Int {
            take(weapon)
            order(Command(isShooting = true))
            order(Command(), tics)
            return puffs().size.also { repeat(60) { world.tick() } }
        }

        assertEquals(7, hitsOf(Weapon.SHOTGUN, tics = 3))
        assertEquals(20, hitsOf(Weapon.SUPER_SHOTGUN, tics = 3))
        assertEquals(10 - 1 - 2, arsenal[Ammo.SHELL])

        // The chaingun shoots at once, and two bullets each time
        assertEquals(2, hitsOf(Weapon.CHAINGUN, tics = 4))
        assertEquals(48, arsenal[Ammo.CLIP])
    }

    @Test
    fun `the double barrel can shoot again as soon as it is closed`() {
        arsenal[Ammo.SHELL] = 10
        order(Command(), tics = changeTics)
        take(Weapon.SUPER_SHOTGUN)

        val seen = List(100) { gun.also { order(Command(isShooting = true)) }.state }
        assertTrue(State.DSGUN8 in seen)
        // It does not get to the end of its states
        assertFalse(State.DSGUN10 in seen)
    }

    @Test
    fun `the last bullet of the chaingun goes alone`() {
        order(Command(), tics = changeTics)
        take(Weapon.CHAINGUN)
        arsenal[Ammo.CLIP] = 1
        order(Command(isShooting = true), tics = 6)

        assertEquals(0, arsenal[Ammo.CLIP])
        assertEquals(1, puffs().size)
    }

    @Test
    fun `three weapons shoot missiles`() {
        order(Command(), tics = changeTics)
        arsenal[Ammo.MISSILE] = 5
        arsenal[Ammo.CELL] = 100

        fun launchedBy(weapon: Weapon, tics: Int): List<ThingType> {
            // The one before can be still shooting
            order(Command(), tics = 40)
            take(weapon)
            val before = world.thinkers.toSet()
            repeat(tics) {
                order(Command(isShooting = true))
                // Before it hits something
                val missiles = (world.thinkers - before).filterIsInstance<Thing>().map { it.type }
                if (missiles.isNotEmpty()) return missiles
            }
            return emptyList()
        }

        assertEquals(listOf(ThingType.PLASMA), launchedBy(Weapon.PLASMA_RIFLE, tics = 5))
        assertTrue(flash.state in setOf(State.PLASMAFLASH1, State.PLASMAFLASH2))
        assertEquals(99, arsenal[Ammo.CELL])
        assertEquals(listOf(ThingType.BFG), launchedBy(Weapon.BFG, tics = 40))
        assertEquals(59, arsenal[Ammo.CELL])
        assertEquals(listOf(ThingType.ROCKET), launchedBy(Weapon.ROCKET_LAUNCHER, tics = 15))
        assertEquals(4, arsenal[Ammo.MISSILE])
    }

    @Test
    fun `a punch turns the player to its victim`() {
        val monster = spawnMonster(x = 70)
        order(Command(), tics = changeTics)
        take(Weapon.FIST)
        thing.angle = Angle(0x0800_0000u)
        order(Command(isShooting = true))
        order(Command(), tics = 4)

        assertTrue(monster.health < 150)
        assertEquals(Angle.towards(monster.x - thing.x, monster.y - thing.y), thing.angle)
    }

    @Test
    fun `the chainsaw pulls the player and does not push the victim`() {
        val monster = spawnMonster(x = 70)
        order(Command(), tics = changeTics)
        take(Weapon.CHAINSAW)
        // It only looks at the key every 4 tics
        repeat(4) { if (gun.state != State.SAW1) order(Command(isShooting = true)) }

        assertTrue(monster.health < 150)
        assertEquals(Fixed.ZERO, monster.momentumX)
        assertTrue(ThingFlag.JUST_ATTACKED in thing.flags)

        // As if it went forward twice as fast as it can run
        order(Command(forward = -50, isUsing = true))
        assertEquals(Command(forward = 100, isUsing = true), player.command)
        assertTrue(thing.momentumX > Fixed.ZERO)
        assertFalse(ThingFlag.JUST_ATTACKED in thing.flags)
    }

    @Test
    fun `the weapon moves with the steps`() {
        order(Command(), tics = changeTics)
        order(Command(forward = 25), tics = 5)

        assertTrue(gun.y > 32.toFixed())
        assertEquals(gun.x, flash.x)
        assertEquals(gun.y, flash.y)
    }

    @Test
    fun `a dead player puts the weapon away`() {
        order(Command(), tics = changeTics)
        thing.hurt(100, inflictor = null)
        order(Command(isShooting = true, weapon = Weapon.FIST), tics = 60)

        assertEquals(State.PISTOLDOWN, gun.state)
        assertEquals(128.toFixed(), gun.y)
        assertEquals(Weapon.PISTOL, arsenal.current)
    }

    @Test
    fun `new ammunition brings back the best weapon for it`() {
        fun weaponAfter(current: Weapon, ammo: Ammo): Weapon {
            order(Command(weapon = current))
            order(Command(), tics = 2 * changeTics + 2)
            arsenal[ammo] = 0
            arsenal.load(ammo)
            order(Command(), tics = 2 * changeTics + 2)
            return arsenal.current
        }

        assertEquals(Weapon.PISTOL, weaponAfter(Weapon.FIST, Ammo.CLIP))
        // It does not have any other
        assertEquals(Weapon.PISTOL, weaponAfter(Weapon.PISTOL, Ammo.SHELL))

        arsenal.owned += Weapon.entries.filter { it != Weapon.CHAINSAW && it != Weapon.SUPER_SHOTGUN }
        assertEquals(Weapon.CHAINGUN, weaponAfter(Weapon.FIST, Ammo.CLIP))
        assertEquals(Weapon.ROCKET_LAUNCHER, weaponAfter(Weapon.FIST, Ammo.MISSILE))
        assertEquals(Weapon.PISTOL, weaponAfter(Weapon.PISTOL, Ammo.MISSILE))
        assertEquals(Weapon.SHOTGUN, weaponAfter(Weapon.PISTOL, Ammo.SHELL))
        assertEquals(Weapon.PLASMA_RIFLE, weaponAfter(Weapon.PISTOL, Ammo.CELL))
        assertEquals(Weapon.CHAINGUN, weaponAfter(Weapon.CHAINGUN, Ammo.SHELL))
    }

    @Test
    fun `ammunition that was not over does not change the weapon`() {
        arsenal.owned += Weapon.SHOTGUN
        arsenal[Ammo.SHELL] = 1
        assertTrue(arsenal.load(Ammo.SHELL))
        order(Command(), tics = 2 * changeTics + 2)

        assertEquals(Weapon.PISTOL, arsenal.current)
    }

    @Test
    fun `a new weapon is used at once`() {
        assertTrue(arsenal.take(Weapon.CHAINGUN))
        order(Command(), tics = 2 * changeTics + 2)

        assertEquals(Weapon.CHAINGUN, arsenal.current)
        assertEquals(70, arsenal[Ammo.CLIP])
    }

    @Test
    fun `with the strength the chainsaw can be changed for the fists`() {
        order(Command(), tics = changeTics)
        take(Weapon.CHAINSAW)
        order(Command(weapon = Weapon.FIST))
        order(Command(), tics = 2 * changeTics + 2)
        assertEquals(Weapon.CHAINSAW, arsenal.current)

        player.powers.start(Power.STRENGTH)
        order(Command(weapon = Weapon.FIST))
        order(Command(), tics = 2 * changeTics + 2)
        assertEquals(Weapon.FIST, arsenal.current)
    }
}
