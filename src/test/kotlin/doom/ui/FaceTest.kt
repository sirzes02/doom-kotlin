package doom.ui

import doom.math.Angle
import doom.math.toFixed
import doom.play.Cheat
import doom.play.Command
import doom.play.ThingType
import doom.play.Weapon
import doom.play.World
import doom.play.buildLevel
import doom.play.hurt
import doom.play.spawn
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The player looks to the north, from the middle of the first room. */
@Tag("ui")
class FaceTest {
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(32.toFixed(), 32.toFixed(), Angle.DEG_90)
    private val face = Face(player)

    /** The picture after each tic, without those that repeat the one before. */
    private fun watch(tics: Int, random: Int = 0): List<String> = buildList {
        repeat(tics) {
            face.tick(random)
            if (lastOrNull() != face.picture) add(face.picture)
        }
    }

    private fun attackFrom(x: Int, y: Int, damage: Int = 10) =
        player.thing.hurt(damage, world.spawn(ThingType.TROOP, x.toFixed(), y.toFixed()))

    @Test
    fun `it looks somewhere else every half a second`() {
        assertEquals(listOf("STFST02"), watch(17, random = 5))
        assertEquals(listOf("STFST01"), watch(17, random = 4))
        assertEquals(listOf("STFST00"), watch(1, random = 3))
    }

    @Test
    fun `the less health, the more blood`() {
        val pictures =
            listOf(200, 80, 79, 60, 40, 20, 1).map { health ->
                player.thing.health = health
                Face(player).apply { tick(0) }.picture
            }
        val levels = listOf(0, 0, 1, 1, 2, 3, 4)
        assertEquals(levels.map { "STFST${it}0" }, pictures)
    }

    @Test
    fun `it looks at the one who attacks, for a second`() {
        val seen =
            listOf(60 to 32, 4 to 32, 32 to 60).map { [x, y] ->
                val fresh = Face(player)
                player.thing.health = 100
                fresh.tick(0)
                attackFrom(x, y)
                fresh.tick(0)
                fresh.picture
            }
        assertEquals(listOf("STFTR00", "STFTL00", "STFKILL0"), seen)
    }

    @Test
    fun `the face comes back when the pain is over`() {
        face.tick(0)
        attackFrom(60, 32)
        repeat(9) {
            face.tick(0)
            world.tick()
        }
        assertEquals("STFTR00", face.picture)
        repeat(20) { world.tick() }
        assertEquals(listOf("STFTR00", "STFST00"), watch(40))
    }

    @Test
    fun `without anybody to look at it is only angry`() {
        face.tick(0)
        player.thing.hurt(30, inflictor = null)
        face.tick(0)
        assertEquals("STFKILL1", face.picture)
    }

    @Test
    fun `it is aghast if it gains a lot of health with pain`() {
        face.tick(0)
        player.thing.hurt(50, inflictor = null)
        face.tick(0)
        player.thing.health = 100
        face.tick(0)
        assertEquals("STFOUCH0", face.picture)
    }

    @Test
    fun `a new weapon makes it smile, but only if it was picked up`() {
        player.arsenal.owned += Weapon.SHOTGUN
        assertEquals(listOf("STFST00"), watch(20))

        player.bonus = 6
        assertEquals(listOf("STFEVL0"), watch(70))
        assertEquals(listOf("STFST00"), watch(1))
    }

    @Test
    fun `it gets angry after shooting for two seconds`() {
        // The weapon has to come up first, and then the key is released and pressed
        repeat(40) { world.tick() }
        assertEquals(listOf("STFST00"), watch(40))

        player.command = Command(isShooting = true)
        world.tick()
        assertEquals(listOf("STFST00"), watch(70))
        assertEquals(listOf("STFKILL0"), watch(30))
    }

    @Test
    fun `the gods have their own eyes, and the dead none`() {
        player.cheats += Cheat.GOD_MODE
        assertEquals(listOf("STFGOD0"), watch(40))

        player.thing.hurt(10_000, inflictor = null)
        assertEquals(listOf("STFDEAD0"), watch(40))
    }
}
