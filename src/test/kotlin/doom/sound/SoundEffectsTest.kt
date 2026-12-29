package doom.sound

import doom.math.Angle
import doom.math.toFixed
import doom.play.Thing
import doom.play.ThingType
import doom.play.World
import doom.play.buildLevel
import doom.play.spawn
import doom.testsupport.RecordedOutput
import doom.testsupport.soundBytes
import doom.testsupport.twoRooms
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** All the sounds last for ever, and are as loud as they can be. The one who listens looks to the east. */
@Tag("sound")
class SoundEffectsTest {
    private val output = RecordedOutput()

    /** The others of the game sound as the pistol, that is the one that is there. */
    private val wad = Wad(listOf("DSPISTOL", "DSOOF").map { Lump(it, ByteBuffer.wrap(soundBytes(List(5000) { 255 }))) })
    private val effects = SoundEffects(wad, output)
    private val world = World(buildLevel(twoRooms(name = "E1M1")))
    private val bossWorld = World(buildLevel(twoRooms(name = "E1M8")))

    private fun World.spawnAt(x: Int, y: Int, type: ThingType = ThingType.TROOP) =
        spawn(type, x.toFixed(), y.toFixed())

    private val listener = listenerAt(0, 0)

    private fun listenerAt(x: Int, y: Int, angle: Angle = Angle.ZERO) =
        world.spawnAt(x, y).also { it.angle = angle }

    /** What each ear hears now of a voice. */
    private fun Voice.ears(): Pair<Int, Int> {
        val mix = IntArray(2).also(::addTo)
        return mix[0] / 256 to mix[1] / 256
    }

    private fun earsAt(x: Int, y: Int, listener: Thing = this.listener): Pair<Int, Int>? {
        effects.stopAll()
        output.voices.clear()
        effects.play(Sound.ITEMUP, listener.world.spawnAt(x, y), listener)
        return output.voices.singleOrNull()?.ears()
    }

    @Test
    fun `what comes from nowhere is in the middle`() {
        effects.volume = 15
        effects.play(Sound.OOF)
        effects.play(Sound.ITEMUP, listener, listener)
        for (voice in output.voices) {
            val [left, right] = voice.ears()
            assertTrue(left in 85..95 && right in 85..95, "$left and $right")
        }
    }

    @Test
    fun `it fades with the distance until it is not heard`() {
        val loudness = listOf(100, 159, 400, 800, 1190).map { earsAt(it, 0)?.first ?: 0 }
        assertEquals(loudness[0], loudness[1])
        assertEquals(loudness.sortedDescending(), loudness)
        assertEquals(4, loudness.distinct().size)
        assertEquals(null, earsAt(1201, 0))
    }

    @Test
    fun `it comes from its side`() {
        val [left, right] = checkNotNull(earsAt(0, 200))
        assertTrue(left > right * 2, "$left and $right")
        val [farther, nearer] = checkNotNull(earsAt(0, -200))
        assertTrue(nearer > farther * 2, "$farther and $nearer")
    }

    @Test
    fun `the bosses are heard from anywhere`() {
        val listener = bossWorld.spawnAt(0, 0)
        assertTrue(checkNotNull(earsAt(5000, 0, listener)).first > 0)
    }

    @Test
    fun `without volume nothing is heard`() {
        effects.volume = 0
        effects.play(Sound.OOF)
        assertEquals(null, earsAt(10, 0))
        assertEquals(null, earsAt(10, 0, bossWorld.spawnAt(0, 0)))
        assertTrue(output.voices.isEmpty())
    }

    @Test
    fun `each thing makes only one sound at a time`() {
        val monster = world.spawnAt(10, 0)
        repeat(2) { effects.play(Sound.OOF, monster, listener) }
        assertEquals(listOf(true, false), output.voices.map { it.isOver })
    }

    @Test
    fun `without room, what matters less gives way`() {
        val monsters = List(5) { world.spawnAt(10 + it, 0) }
        effects.play(Sound.TELEPT, monsters[0], listener)
        effects.play(Sound.STNMOV, monsters[1], listener)
        effects.play(Sound.OOF, monsters[2], listener)
        assertTrue(output.voices.none { it.isOver })

        effects.play(Sound.RXPLOD, monsters[3], listener)
        assertEquals(listOf(false, true, false, false), output.voices.map { it.isOver })

        // This one matters less than all of them
        effects.play(Sound.STNMOV, monsters[4], listener)
        assertEquals(4, output.voices.size)
    }

    @Test
    fun `some sounds are never heard twice at once`() {
        for (x in 10..11) effects.play(Sound.PISTOL, world.spawnAt(x, 0), listener)
        assertEquals(listOf(true, false), output.voices.map { it.isOver })
    }

    @Test
    fun `a sound changes when somebody moves, and stops when it is too far`() {
        val monster = world.spawnAt(0, 200)
        effects.play(Sound.OOF, monster, listener)
        val voice = output.voices.single()

        // Now it is at the right
        effects.update(listenerAt(0, 400))
        val [left, right] = voice.ears()
        assertTrue(right > left)

        effects.update(listenerAt(0, 2000))
        assertTrue(voice.isOver)
    }

    @Test
    fun `a sector sounds in its middle`() {
        // The second room is to the east of the first one
        val room = world.level.sectors[1]
        effects.play(Sound.ITEMUP, room, listenerAt(96, -168, Angle.DEG_90))
        val [left, right] = output.voices.single().ears()
        assertTrue(left - right in -2..2, "$left and $right")
    }

    @Test
    fun `a new level begins in silence`() {
        effects.play(Sound.OOF)
        effects.stopAll()
        assertTrue(output.voices.single().isOver)
    }

    @Test
    fun `without the sounds nothing happens`() {
        val silent = SoundEffects(Wad(emptyList()), output)
        silent.play(Sound.OOF)
        assertFalse(output.voices.isNotEmpty())
    }
}
