package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class ItemsTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
    private val thing = player.thing
    private val arsenal = player.arsenal

    /** Puts an item before the player, and returns if it is picked up. */
    private fun offer(type: ThingType, vararg flags: ThingFlag): Boolean {
        val item = world.spawn(type, thing.x, thing.y)
        item.flags += flags
        player.touch(item)
        return item.isRemoved.also { if (!it) item.remove() }
    }

    @Test
    fun `an item is picked up by walking over it`() {
        val item = world.spawn(ThingType.HEALTH_BONUS, 40.toFixed(), 32.toFixed())
        val far = world.spawn(ThingType.HEALTH_BONUS, 100.toFixed(), 32.toFixed())
        thing.tryMove(24.toFixed(), 32.toFixed())

        assertEquals(101, thing.health)
        assertTrue(item.isRemoved)
        assertFalse(far.isRemoved)
        assertEquals(1, player.items)
        assertEquals(6, player.bonus)
    }

    @Test
    fun `several at once, and even if the way is blocked`() {
        val items = List(3) { world.spawn(ThingType.HEALTH_BONUS, 30.toFixed(), 32.toFixed()) }
        val [x, y] = thing.x to thing.y

        // There is a wall
        assertFalse(thing.tryMove(8.toFixed(), y))
        assertEquals(x, thing.x)
        assertTrue(items.all { it.isRemoved })
        assertEquals(103, thing.health)
    }

    @Test
    fun `the monsters and the dead leave the items alone`() {
        val item = world.spawn(ThingType.HEALTH_BONUS, 100.toFixed(), 32.toFixed())
        world.spawn(ThingType.TROOP, 100.toFixed(), 32.toFixed()).tryMove(101.toFixed(), 32.toFixed())
        assertFalse(item.isRemoved)

        thing.hurt(100, inflictor = null)
        assertFalse(offer(ThingType.HEALTH_BONUS))
    }

    @Test
    fun `what is too high or too low is out of reach`() {
        fun isTakenAt(z: Int): Boolean {
            val item = world.spawn(ThingType.HEALTH_BONUS, thing.x, thing.y, z.toFixed())
            player.touch(item)
            return item.isRemoved
        }

        assertEquals(listOf(false, true, true, false), listOf(-9, -8, 56, 57).map(::isTakenAt))
    }

    @Test
    fun `the medicines are left if they are not needed`() {
        assertFalse(offer(ThingType.STIMPACK))
        assertEquals(0, player.bonus)

        thing.health = 50
        assertTrue(offer(ThingType.STIMPACK))
        assertEquals(60, thing.health)
        assertTrue(offer(ThingType.MEDIKIT))
        assertTrue(offer(ThingType.MEDIKIT))
        assertEquals(100, thing.health)
    }

    @Test
    fun `the spheres go past the full health`() {
        assertTrue(offer(ThingType.SOUL_SPHERE))
        assertEquals(200, thing.health)
        assertTrue(offer(ThingType.HEALTH_BONUS))
        assertEquals(200, thing.health)

        thing.health = 1
        assertTrue(offer(ThingType.MEGA_SPHERE))
        assertEquals(200, thing.health)
        assertEquals(200, player.armor.points)
    }

    @Test
    fun `the armors`() {
        assertTrue(offer(ThingType.ARMOR_BONUS))
        assertEquals(1, player.armor.points)
        assertTrue(offer(ThingType.GREEN_ARMOR))
        assertFalse(offer(ThingType.GREEN_ARMOR))
        assertTrue(offer(ThingType.BLUE_ARMOR))
        assertEquals(200, player.armor.points)
    }

    @Test
    fun `each key is another one, and shines more`() {
        val keys =
            listOf(
                ThingType.BLUE_CARD,
                ThingType.YELLOW_CARD,
                ThingType.RED_CARD,
                ThingType.BLUE_SKULL,
                ThingType.YELLOW_SKULL,
                ThingType.RED_SKULL,
            )

        for ([index, key] in keys.withIndex()) {
            assertTrue(offer(key))
            assertEquals(DoorKey.entries.take(index + 1).toSet(), player.keys)
            assertEquals(12, player.bonus)
        }
    }

    @Test
    fun `the ammunition comes in clips and boxes, up to a limit`() {
        val small = listOf(ThingType.CLIP, ThingType.SHELLS, ThingType.CELL, ThingType.ROCKET_AMMO)
        val boxes = listOf(ThingType.AMMO_BOX, ThingType.SHELL_BOX, ThingType.CELL_PACK, ThingType.ROCKET_BOX)
        fun amounts() = Ammo.entries.map { arsenal[it] }

        assertTrue(small.all { offer(it) })
        assertEquals(listOf(60, 4, 20, 1), amounts())
        assertTrue(boxes.all { offer(it) })
        assertEquals(listOf(110, 24, 120, 6), amounts())

        repeat(20) { for (box in boxes) offer(box) }
        assertEquals(listOf(200, 50, 300, 50), amounts())
        assertTrue(boxes.none { offer(it) })
    }

    @Test
    fun `what a monster drops has less ammunition`() {
        offer(ThingType.CLIP, ThingFlag.DROPPED)
        assertEquals(55, arsenal[Ammo.CLIP])

        offer(ThingType.SHOTGUN, ThingFlag.DROPPED)
        assertEquals(4, arsenal[Ammo.SHELL])
        offer(ThingType.SHOTGUN)
        assertEquals(12, arsenal[Ammo.SHELL])
    }

    @Test
    fun `the backpack doubles what fits`() {
        assertTrue(offer(ThingType.BACKPACK))
        assertEquals(listOf(60, 4, 20, 1), Ammo.entries.map { arsenal[it] })
        assertEquals(listOf(400, 100, 600, 100), Ammo.entries.map(arsenal::limitOf))

        // The next one is only ammunition
        assertTrue(offer(ThingType.BACKPACK))
        assertEquals(400, arsenal.limitOf(Ammo.CLIP))
        assertEquals(70, arsenal[Ammo.CLIP])
    }

    @Test
    fun `the weapons that it does not have yet`() {
        val weapons =
            listOf(
                ThingType.SHOTGUN,
                ThingType.CHAINGUN,
                ThingType.ROCKET_LAUNCHER,
                ThingType.PLASMA_GUN,
                ThingType.BFG_WEAPON,
                ThingType.CHAINSAW,
                ThingType.SUPER_SHOTGUN,
            )
        assertTrue(weapons.all { offer(it) })

        assertEquals(Weapon.entries.toSet(), arsenal.owned)
        assertFalse(offer(ThingType.CHAINSAW))
    }

    @Test
    fun `the invisibility makes a shadow of the player for a minute`() {
        assertTrue(offer(ThingType.INVISIBILITY))
        assertTrue(ThingFlag.SHADOW in thing.flags)

        repeat(60 * 35) { world.tick() }
        assertFalse(ThingFlag.SHADOW in thing.flags)
    }

    @Test
    fun `the berserk also heals, and makes the punches ten times stronger`() {
        thing.health = 10
        assertTrue(offer(ThingType.BERSERK))
        assertEquals(100, thing.health)

        repeat(40) { world.tick() }
        assertEquals(Weapon.FIST, arsenal.current)

        val monster = world.spawn(ThingType.CYBORG, 80.toFixed(), 32.toFixed())
        player.command = Command(isShooting = true)
        repeat(12) { world.tick() }
        assertTrue(monster.health in 4000 - 200..4000 - 20)
        assertEquals(0, monster.health % 20)
    }

    @Test
    fun `only one map is needed, but the other powers start again`() {
        val others = listOf(ThingType.INVULNERABILITY, ThingType.RADIATION_SUIT, ThingType.LIGHT_GOGGLES)

        assertTrue(offer(ThingType.COMPUTER_MAP))
        assertFalse(offer(ThingType.COMPUTER_MAP))
        repeat(2) { assertTrue(others.all { offer(it) }) }
        assertEquals(4, Power.entries.count { it in player.powers })
    }

    @Test
    fun `all the items of the game do something`() {
        thing.health = 1

        for (type in ThingType.entries) {
            if (ThingFlag.SPECIAL in type.flags) offer(type)
        }
        assertFailsWith<IllegalStateException> { offer(ThingType.TROOP) }
    }

    @Test
    fun `the light of the items goes away`() {
        offer(ThingType.HEALTH_BONUS)
        offer(ThingType.HEALTH_BONUS)
        assertEquals(12, player.bonus)

        repeat(12) { world.tick() }
        assertEquals(0, player.bonus)
        assertEquals(Fixed.ZERO, thing.z)
    }

    @Test
    fun `it is told what it takes, and hears it`() {
        val heard = mutableListOf<Sound>()
        world.onSound = { sound, _ -> heard += sound }
        val texts = listOf(ThingType.CLIP, ThingType.SHOTGUN, ThingType.SOUL_SPHERE, ThingType.RED_CARD).map {
            offer(it)
            player.message?.text
        }

        assertEquals(
            listOf<String?>("Picked up a clip.", "You got the shotgun!", "Supercharge!", "Picked up a red keycard."),
            texts,
        )
        assertEquals(listOf(Sound.ITEMUP, Sound.WPNUP, Sound.GETPOW, Sound.ITEMUP), heard)
    }

    @Test
    fun `a key that it already has says nothing new`() {
        offer(ThingType.RED_CARD)
        offer(ThingType.CLIP)
        assertTrue(offer(ThingType.RED_CARD))
        assertEquals("Picked up a clip.", player.message?.text)
    }
}
