package doom.play

import doom.math.Angle
import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The first room goes from (0, 0) to (64, 64), and the second one, 8 units higher, from there to (128, 64). */
@Tag("play")
class ArchVileTest {
    private val world = World(buildLevel(twoRooms()))
    private val prey = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO).thing
    private val vile = world.spawn(ThingType.VILE, 100.toFixed(), 32.toFixed()).also { it.target = prey }
    private val heard = mutableListOf<Pair<Sound, SoundSource?>>()

    init {
        world.onSound = { sound, thing -> heard += sound to thing }
    }

    private fun things(type: ThingType) = world.thinkers.filterIsInstance<Thing>().filter { it.type == type }

    /** An imp that died in the first room a while ago. */
    private fun spawnCorpse(x: Int): Thing {
        val corpse = world.spawn(ThingType.TROOP, x.toFixed(), 32.toFixed())
        corpse.flags += ThingFlag.AMBUSH
        corpse.hurt(60, inflictor = null)
        corpse.flags -= ThingFlag.SOLID
        corpse.tics = FOREVER
        corpse.target = prey
        heard.clear()
        return corpse
    }

    @Test
    fun `it raises the corpse that it finds in its way`() {
        val corpse = spawnCorpse(x = 60)
        vile.direction = Direction.WEST
        vile.act(Action.VILE_CHASE)

        assertEquals(State.VILE_HEAL1, vile.state)
        assertSame(prey, vile.target)
        assertEquals(vile.angleTo(corpse), vile.angle)
        assertEquals(listOf<Pair<Sound, SoundSource?>>(Sound.SLOP to corpse), heard)

        assertEquals(State.TROO_RAISE1, corpse.state)
        assertEquals(60, corpse.health)
        assertEquals(56.toFixed(), corpse.height)
        assertEquals(ThingType.TROOP.flags, corpse.flags)
        assertNull(corpse.target)
    }

    @Test
    fun `it leaves alone those that cannot rise`() {
        vile.direction = Direction.WEST
        val falling = spawnCorpse(x = 60).also { it.tics = 5 }
        val far = spawnCorpse(x = 20)
        // There is no place for it between the floor and the ceiling, that is a dead monster too
        val crowded = spawnCorpse(x = 45)
        prey.moveTo(45.toFixed(), 32.toFixed(), Fixed.ZERO, 128.toFixed())
        vile.act(Action.VILE_CHASE)

        assertTrue(listOf(falling, far, crowded).all { it.health <= 0 })
        assertFalse(vile.state == State.VILE_HEAL1)
        assertEquals(crowded.type.height shr 2, crowded.height)
    }

    @Test
    fun `a corpse without height rises without it, as in the original`() {
        val corpse = spawnCorpse(x = 60).also { it.height = Fixed.ZERO }
        vile.direction = Direction.WEST
        vile.act(Action.VILE_CHASE)

        assertEquals(60, corpse.health)
        assertEquals(Fixed.ZERO, corpse.height)
    }

    @Test
    fun `without a direction it does not look for corpses`() {
        spawnCorpse(x = 60)
        vile.direction = null
        vile.act(Action.VILE_CHASE)
        assertFalse(vile.state == State.VILE_HEAL1)
    }

    @Test
    fun `its fire stays before the eyes of its enemy`() {
        vile.act(Action.VILE_TARGET)
        val fire = things(ThingType.FIRE).single()
        assertSame(fire, vile.tracer)
        assertSame(prey, fire.tracer)
        assertEquals(44.0, fire.x.bits / 65536.0, absoluteTolerance = 0.01)

        prey.angle = Angle.DEG_90
        fire.act(Action.FIRE)
        assertEquals(56.0, fire.y.bits / 65536.0, absoluteTolerance = 0.01)
        assertEquals(listOf(fire), fire.sector.things.filter { it.type == ThingType.FIRE })

        // It does not move if the arch-vile does not see its enemy
        vile.sector.ceilingHeight = vile.sector.floorHeight
        prey.angle = Angle.ZERO
        fire.act(Action.START_FIRE)
        fire.act(Action.FIRE_CRACKLE)
        assertEquals(56.0, fire.y.bits / 65536.0, absoluteTolerance = 0.01)
        assertEquals(listOf(Sound.FLAMST, Sound.FLAME), heard.map { it.first })
    }

    @Test
    fun `it burns its enemy and throws it up`() {
        vile.act(Action.VILE_START)
        vile.act(Action.VILE_TARGET)
        vile.act(Action.VILE_ATTACK)

        // 20 of the attack and 63 of the fire, that is almost 24 units away: 16 of them are the player
        assertEquals(100 - 20 - 63, prey.health)
        assertEquals(10.toFixed(), prey.momentumZ)
        assertEquals(listOf(Sound.VILATK, Sound.BAREXP), heard.map { it.first }.filter { it != Sound.PLPAIN })
    }

    @Test
    fun `who hides is safe`() {
        vile.act(Action.VILE_TARGET)
        vile.sector.ceilingHeight = vile.sector.floorHeight
        vile.act(Action.VILE_ATTACK)
        assertEquals(100, prey.health)
    }

    @Test
    fun `without an enemy or a fire nothing burns`() {
        vile.act(Action.VILE_ATTACK)
        assertEquals(80, prey.health)

        vile.target = null
        vile.act(Action.VILE_TARGET)
        vile.act(Action.VILE_ATTACK)
        vile.act(Action.FIRE)
        assertTrue(things(ThingType.FIRE).isEmpty())
        assertEquals(80, prey.health)
    }
}
