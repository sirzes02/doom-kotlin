package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The flags of the line between the two rooms: it has two sides, and it stops a part of the noise. */
private const val TWO_SIDED = 4
private const val SOUND_BLOCK = 64

@Tag("play")
class NoiseTest {
    private fun startWith(middleFlags: Int = TWO_SIDED): Pair<World, Player> {
        val world = World(buildLevel(twoRooms(middleFlags = middleFlags)))
        return world to world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)
    }

    @Test
    fun `a noise goes through the holes`() {
        val [world, player] = startWith()
        val [here, there] = world.level.sectors
        assertNull(here.noisyThing)

        player.thing.alertMonsters()
        assertSame(player.thing, here.noisyThing)
        assertSame(player.thing, there.noisyThing)
    }

    @Test
    fun `but not through a closed door`() {
        val [world, player] = startWith()
        val [here, there] = world.level.sectors
        there.ceilingHeight = there.floorHeight
        player.thing.alertMonsters()

        assertSame(player.thing, here.noisyThing)
        assertNull(there.noisyThing)
    }

    @Test
    fun `one line that blocks the sound is not enough`() {
        val [world, player] = startWith(middleFlags = TWO_SIDED or SOUND_BLOCK)
        player.thing.alertMonsters()

        assertSame(player.thing, world.level.sectors.last().noisyThing)
    }

    @Test
    fun `a shot of the player is a noise`() {
        val [world, player] = startWith()
        repeat(20) { world.tick() }
        assertNull(player.thing.sector.noisyThing)

        player.command = Command(isShooting = true)
        world.tick()
        assertSame(player.thing, player.thing.sector.noisyThing)
    }

    @Test
    fun `the soldiers have three voices, and the demons one`() {
        val [world, player] = startWith()
        val heard = mutableListOf<Sound>()
        world.onSound = { sound, thing ->
            heard += sound
            assertSame(player.thing, thing)
        }

        repeat(50) { player.thing.shout(Sound.POSIT2) }
        assertEquals(setOf(Sound.POSIT1, Sound.POSIT2, Sound.POSIT3), heard.toSet())

        heard.clear()
        repeat(10) { player.thing.shout(Sound.SGTSIT) }
        assertEquals(List(10) { Sound.SGTSIT }, heard)

        player.thing.shout(null)
        assertEquals(10, heard.size)
    }

    @Test
    fun `a big boss is heard everywhere`() {
        val [world, _] = startWith()
        val places = mutableListOf<SoundSource?>()
        world.onSound = { _, thing -> places += thing }
        world.spawn(ThingType.CYBORG, 100.toFixed(), 32.toFixed()).shout(Sound.CYBSIT)

        assertNull(places.single())
    }
}
