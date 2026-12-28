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
class DamageTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = spawn(ThingType.PLAYER, x = 20)

    private fun spawn(type: ThingType, x: Int) = world.spawn(type, x.toFixed(), 32.toFixed())

    private fun things(type: ThingType) = world.thinkers.filterIsInstance<Thing>().filter { it.type == type }

    @Test
    fun `a hit takes health away and pushes it`() {
        val monster = spawn(ThingType.TROOP, x = 100)
        monster.hurt(10, inflictor = player)

        assertEquals(50, monster.health)
        assertTrue(monster.momentumX > Fixed.ONE)
        assertTrue(monster.momentumY.absoluteValue < Fixed(0x100))
    }

    @Test
    fun `the heavy ones are pushed less`() {
        val imp = spawn(ThingType.TROOP, x = 100)
        val demon = spawn(ThingType.SERGEANT, x = 100)
        for (monster in listOf(imp, demon)) monster.hurt(10, inflictor = player)

        assertTrue(demon.momentumX < imp.momentumX)
    }

    @Test
    fun `the slime does not push nor has anybody to blame`() {
        player.hurt(10, inflictor = null)

        assertEquals(90, player.health)
        assertEquals(Fixed.ZERO, player.momentumX)
        assertNull(player.target)
    }

    @Test
    fun `what cannot be shot is not hurt`() {
        val clip = spawn(ThingType.CLIP, x = 100)
        clip.hurt(5000, inflictor = player)

        assertEquals(1000, clip.health)
        assertEquals(State.CLIP, clip.state)
    }

    @Test
    fun `a monster goes after the one that hits it, and not after another one for a while`() {
        val monster = spawn(ThingType.TROOP, x = 100)
        val other = spawn(ThingType.POSSESSED, x = 60)
        monster.hurt(5, inflictor = player)
        monster.hurt(5, inflictor = other)

        assertEquals(player, monster.target)
        assertEquals(0, monster.reactionTime)

        monster.threshold = 0
        monster.hurt(5, inflictor = other)
        assertEquals(other, monster.target)
    }

    @Test
    fun `a hit can hurt so much that it stops`() {
        // 200 out of 256 for this one
        val monsters = List(10) { spawn(ThingType.POSSESSED, x = 100) }
        for (monster in monsters) monster.hurt(1, inflictor = player)
        val [inPain, awake] = monsters.partition { ThingFlag.JUST_HIT in it.flags }

        assertTrue(inPain.isNotEmpty() && inPain.all { it.state == State.POSS_PAIN || it.state == State.POSS_RUN1 })
        // These are already on their way, or shoot back
        assertTrue(awake.none { it.state == State.POSS_STND || it.state == State.POSS_PAIN })
    }

    @Test
    fun `a dead monster lies on the floor, and the others walk over it`() {
        val monster = spawn(ThingType.TROOP, x = 100)
        monster.hurt(70, inflictor = player)

        assertEquals(State.TROO_DIE1, monster.state)
        assertEquals(14.toFixed(), monster.height)
        assertTrue(ThingFlag.CORPSE in monster.flags)
        assertFalse(ThingFlag.SHOOTABLE in monster.flags)
        assertNull(player.aim(Angle.ZERO, BULLET_RANGE))

        repeat(40) { world.tick() }
        assertEquals(State.TROO_DIE5, monster.state)
        assertFalse(ThingFlag.SOLID in monster.flags)
    }

    @Test
    fun `with much more damage than its health it is blown up`() {
        val monster = spawn(ThingType.TROOP, x = 100)
        monster.hurt(60 + 61, inflictor = player)

        assertEquals(State.TROO_XDIE1, monster.state)
    }

    @Test
    fun `the soldiers leave what they carry`() {
        spawn(ThingType.POSSESSED, x = 100).hurt(20, inflictor = player)
        spawn(ThingType.SHOTGUN_GUY, x = 40).hurt(30, inflictor = player)
        spawn(ThingType.TROOP, x = 60).hurt(60, inflictor = player)

        assertTrue(ThingFlag.DROPPED in things(ThingType.CLIP).single().flags)
        assertEquals(40.toFixed(), things(ThingType.SHOTGUN).single().x)
        assertEquals(6, world.thinkers.count())
    }

    @Test
    fun `a corpse on the edge of a step goes on until it falls`() {
        val monster = spawn(ThingType.TROOP, x = 60)
        monster.hurt(60, inflictor = null)
        monster.moveTo(monster.x, monster.y, floorZ = 8.toFixed(), ceilingZ = 128.toFixed())
        monster.z = 8.toFixed()
        monster.momentumX = -Fixed.ONE
        world.tick()

        assertEquals(-Fixed.ONE, monster.momentumX)
    }

    @Test
    fun `a bullet hurts`() {
        val monster = spawn(ThingType.TROOP, x = 100)
        player.shootBullet(isAccurate = true)

        assertTrue(monster.health in listOf(45, 50, 55))
        assertEquals(player, monster.target)
    }

    @Test
    fun `a barrel explodes some tics after it is hit, and hurts more what is near`() {
        val barrel = spawn(ThingType.BARREL, x = 100)
        val near = spawn(ThingType.BRUISER, x = 60)
        // It only knows who is to blame if it does not break with the first hit
        repeat(2) { barrel.hurt(10, inflictor = player) }
        assertEquals(1000, near.health)

        repeat(20) { world.tick() }
        // 40 units away, less the 24 of its radius, and what the hits have moved the barrel
        assertTrue(near.health in 1000 - (128 - 16)..1000 - 80)
        assertTrue(player.health < 100 && player.health > 100 - (1000 - near.health))
        assertEquals(player, near.target)
    }

    @Test
    fun `a wall protects from an explosion, and being a big boss too`() {
        val barrel = spawn(ThingType.BARREL, x = 100)
        val boss = spawn(ThingType.CYBORG, x = 100)
        world.level.sectors.first().apply { ceilingHeight = floorHeight }
        barrel.explode(128, source = null)

        assertEquals(100, player.health)
        assertEquals(4000, boss.health)
        assertTrue(barrel.health < 0)
    }

    @Test
    fun `as in the original, an explosion forgets what is only a bit inside its reach`() {
        // The squares of the map are cut at 120, and the explosion ends before
        val barrel = spawn(ThingType.BARREL, x = 95)
        val wide = spawn(ThingType.BRUISER, x = 121)
        barrel.explode(20, source = null)
        assertEquals(1000, wide.health)

        barrel.explode(26, source = null)
        assertTrue(wide.health < 1000)
    }

    @Test
    fun `the armor takes a part of the damage of a player`() {
        val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
        player.armor.wear(Armor.Kind.GREEN)
        player.thing.hurt(30, inflictor = null)

        assertEquals(80, player.thing.health)
        assertEquals(90, player.armor.points)
        assertEquals(20, player.pain)
    }

    @Test
    fun `an invulnerable player is only pushed, but nothing saves it from a teleport`() {
        val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
        player.powers.start(Power.INVULNERABILITY)
        player.thing.hurt(999, inflictor = spawn(ThingType.TROOP, x = 100))
        assertEquals(100, player.thing.health)
        assertEquals(0, player.pain)
        assertTrue(player.thing.momentumX < Fixed.ZERO)

        player.thing.hurt(1000, inflictor = null)
        assertEquals(Life.DEAD, player.life)
    }

    @Test
    fun `nobody dies in the floor where the first episode ends, but the monsters`() {
        world.level.sectors.first().special = 11
        val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
        val monster = spawn(ThingType.TROOP, x = 40)
        for (thing in listOf(player.thing, monster)) thing.hurt(10_000, inflictor = null)

        assertEquals(1, player.thing.health)
        assertEquals(Life.ALIVE, player.life)
        assertTrue(monster.health < 0)
    }
}
