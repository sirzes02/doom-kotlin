package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class MancubusTest {
    private val world = World(buildLevel(twoRooms()))
    private val prey = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO).thing
    private val mancubus = world.spawn(ThingType.FATSO, 76.toFixed(), 32.toFixed()).also { it.target = prey }
    private val spread = Angle(Angle.DEG_90.bits / 8u)

    init {
        // So that the missiles do not explode at once
        prey.flags -= setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE)
    }

    private fun shots() =
        world.thinkers.filterIsInstance<Thing>().filter { it.type == ThingType.FAT_SHOT }.map { it.angle }

    @Test
    fun `the first time one goes straight and the other to the left`() {
        mancubus.act(Action.FAT_ATTACK1)
        val ahead = mancubus.angleTo(prey)

        assertEquals(listOf(ahead, ahead + spread), shots())
        assertEquals(ahead + spread, mancubus.angle)
    }

    @Test
    fun `the second time, to the right`() {
        mancubus.act(Action.FAT_ATTACK2)
        val ahead = mancubus.angleTo(prey)

        assertEquals(listOf(ahead, ahead - spread - spread), shots())
        assertEquals(ahead - spread, mancubus.angle)
    }

    @Test
    fun `the third time, one to each side`() {
        mancubus.act(Action.FAT_ATTACK3)
        val ahead = mancubus.angleTo(prey)
        val half = Angle(spread.bits / 2u)

        assertEquals(listOf(ahead - half, ahead + half), shots())
    }

    @Test
    fun `it roars before it shoots, and without an enemy it does not shoot`() {
        val heard = mutableListOf<Sound>()
        world.onSound = { sound, _ -> heard += sound }
        mancubus.act(Action.FAT_RAISE)
        assertEquals(listOf(Sound.MANATK), heard)

        mancubus.target = null
        mancubus.act(Action.FAT_ATTACK1)
        assertTrue(shots().isEmpty())
    }
}
