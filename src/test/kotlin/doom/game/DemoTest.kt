package doom.game

import doom.play.Command
import doom.play.Rules
import doom.play.Skill
import doom.play.Weapon
import doom.testsupport.demoBytes
import doom.wad.Lump
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("game")
class DemoTest {
    private fun read(bytes: ByteArray, edition: Edition = Edition.SHAREWARE): Demo? =
        Demo.read(Lump("DEMO1", ByteBuffer.wrap(bytes)), edition)

    /** The command of a demo with a single tic. */
    private fun commandOf(vararg bytes: Int): Command = assertNotNull(read(demoBytes(bytes.toList()))).commands.single()

    @Test
    fun `the moves have a sign`() {
        assertEquals(Command(forward = 50, side = -40, turn = -256), commandOf(50, 0xd8, 0xff, 0))
        assertEquals(Command(forward = -25, side = 24, turn = 512), commandOf(0xe7, 24, 2, 0))
    }

    @Test
    fun `each button is a bit`() {
        assertEquals(Command(isShooting = true), commandOf(0, 0, 0, 1))
        assertEquals(Command(isUsing = true), commandOf(0, 0, 0, 2))
        assertEquals(Command(isShooting = true, isUsing = true), commandOf(0, 0, 0, 3))
    }

    @Test
    fun `the weapon is in three bits, and only counts if it changes`() {
        assertEquals(Command(weapon = Weapon.FIST), commandOf(0, 0, 0, 4))
        assertEquals(Command(weapon = Weapon.CHAINSAW), commandOf(0, 0, 0, 4 or (7 shl 3)))
        assertEquals(Command(), commandOf(0, 0, 0, 7 shl 3))
    }

    @Test
    fun `the special buttons are not those of the player`() {
        assertEquals(Command(forward = 25), commandOf(25, 0, 0, 0x81))
    }

    @Test
    fun `there is a command for each tic, until the mark`() {
        val demo = assertNotNull(read(demoBytes(listOf(1, 0, 0, 0), listOf(2, 0, 0, 0)) + 9))

        assertEquals(listOf(1, 2), demo.commands.map { it.forward })
        assertEquals(emptyList(), assertNotNull(read(demoBytes())).commands)
    }

    @Test
    fun `the map depends on the edition`() {
        val bytes = demoBytes(episode = 1, map = 7)

        assertEquals(MapName.InEpisode(episode = 1, number = 7), read(bytes)?.map)
        assertEquals(MapName.Numbered(7), read(bytes, Edition.COMMERCIAL)?.map)
    }

    @Test
    fun `the rules are in the header`() {
        assertEquals(Rules(), read(demoBytes())?.rules)
        assertEquals(Rules(Skill.NIGHTMARE), read(demoBytes(skill = 4))?.rules)

        assertEquals(Rules(wantsReturns = true), read(demoBytes(rules = listOf(0, 1, 0, 0, 0)))?.rules)
        assertEquals(Rules(wantsSpeed = true), read(demoBytes(rules = listOf(0, 0, 1, 0, 0)))?.rules)
        assertEquals(Rules(hasMonsters = false), read(demoBytes(rules = listOf(0, 0, 0, 1, 0)))?.rules)
    }

    @Test
    fun `it does not play what it would not play well`() {
        assertNotNull(read(demoBytes(version = 110)))

        assertNull(read(demoBytes(version = 106)))
        assertNull(read(demoBytes(version = 111)))
        assertNull(read(demoBytes(skill = 5)))
        assertNull(read(demoBytes(players = listOf(1, 1, 0, 0))))
        assertNull(read(demoBytes(rules = listOf(1, 0, 0, 0, 0))))
    }

    @Test
    fun `what is recorded can be played again`() {
        val commands =
            listOf(
                Command(forward = -50, side = 40, turn = -1280, isShooting = true),
                Command(isUsing = true, weapon = Weapon.CHAINSAW),
                Command(),
            )
        val rules = Rules(Skill.HARD, hasMonsters = false, wantsSpeed = true, wantsReturns = true)
        for ([map, edition] in
        listOf(
            MapName.InEpisode(episode = 3, number = 4) to Edition.REGISTERED,
            MapName.Numbered(31) to Edition.COMMERCIAL,
        )) {
            val demo = assertNotNull(read(Demo(map, rules, commands).toBytes(), edition))
            assertEquals(map, demo.map)
            assertEquals(rules, demo.rules)
            assertEquals(commands, demo.commands)
        }
    }

    @Test
    fun `the turns are recorded with less detail`() {
        val turns = listOf(320, 640, -320, 127, 128, -128, -129, 32_767)
        assertEquals(
            listOf(256, 768, -256, 0, 256, 0, -256, -32_768),
            turns.map { Command(turn = it).asRecorded().turn })
    }
}
