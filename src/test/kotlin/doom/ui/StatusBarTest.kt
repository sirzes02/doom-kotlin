package doom.ui

import doom.math.Angle
import doom.math.toFixed
import doom.play.Ammo
import doom.play.DoorKey
import doom.play.Weapon
import doom.play.World
import doom.play.buildLevel
import doom.testsupport.solidBytes
import doom.testsupport.twoRooms
import doom.video.Screen
import doom.wad.Lump
import doom.wad.Wad
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The color of each digit is 10, 20 or 30, for the tall, the yellow and the gray ones, plus the digit. */
@Tag("ui")
class StatusBarTest {
    private val pictures =
        listOf("STTNUM" to 10, "STYSNUM" to 20, "STGNUM" to 30).flatMap { [name, color] ->
            val [width, height] = if (color == 10) listOf(14, 16) else listOf(4, 6)
            List(10) { "$name$it" to solidBytes(width, height, color + it) }
        } + List(6) { "STKEYS$it" to solidBytes(7, 5, 40 + it) } +
            listOf(
                "STBAR" to solidBytes(320, 32, 1),
                "STARMS" to solidBytes(40, 32, 2),
                "STTPRCNT" to solidBytes(14, 16, 3),
                "STFST00" to solidBytes(24, 29, 50),
                "STFST01" to solidBytes(24, 29, 50),
                "STFST02" to solidBytes(24, 29, 50),
            )
    private val bar = StatusBar(Wad(pictures.map { [name, bytes] -> Lump(name, ByteBuffer.wrap(bytes)) }))
    private val world = World(buildLevel(twoRooms()))
    private val player = world.spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO)

    private fun draw(): Screen = Screen().also { bar.draw(player, it) }

    /** The three digits that end in the column [right], or the color behind them where there is none. */
    private fun Screen.digitsAt(right: Int, y: Int, width: Int): List<Int> =
        (3 downTo 1).map { this[right - it * width, y] }

    @Test
    fun `it is under the view`() {
        val screen = draw()
        assertEquals(listOf(0, 1), listOf(167, 168).map { screen[0, it] })
        assertEquals(1, screen[319, 199])
    }

    @Test
    fun `the numbers end in their place`() {
        player.thing.health = 107
        val screen = draw()

        assertEquals(listOf(1, 15, 10), screen.digitsAt(44, 171, width = 14))
        assertEquals(listOf(11, 10, 17), screen.digitsAt(90, 171, width = 14))
        assertEquals(listOf(1, 1, 10), screen.digitsAt(221, 171, width = 14))
        assertEquals(listOf(3, 3), listOf(90, 221).map { screen[it, 171] })
    }

    @Test
    fun `the dead have no health, not less than none`() {
        player.thing.health = -30
        assertEquals(listOf(1, 1, 10), draw().digitsAt(90, 171, width = 14))
    }

    @Test
    fun `a weapon that shoots nothing has no number`() {
        player.arsenal.owned += Weapon.CHAINSAW
        player.arsenal.choose(Weapon.CHAINSAW)
        repeat(80) { world.tick() }

        assertEquals(Weapon.CHAINSAW, player.arsenal.current)
        assertEquals(listOf(1, 1, 1), draw().digitsAt(44, 171, width = 14))
    }

    @Test
    fun `all the ammunition is there, and how much fits`() {
        player.arsenal[Ammo.CELL] = 123
        player.arsenal.addBackpack()
        val screen = draw()

        assertEquals(listOf(21, 24, 23), screen.digitsAt(288, 191, width = 4))
        assertEquals(listOf(26, 20, 20), screen.digitsAt(314, 191, width = 4))
        assertEquals(listOf(24, 20, 20), screen.digitsAt(314, 173, width = 4))
    }

    @Test
    fun `the weapons that it has are yellow`() {
        player.arsenal.owned += Weapon.PLASMA_RIFLE
        val screen = draw()

        assertEquals(listOf(22, 33, 34), listOf(111, 123, 135).map { screen[it, 172] })
        assertEquals(listOf(35, 26, 37), listOf(111, 123, 135).map { screen[it, 182] })
    }

    @Test
    fun `the skull of a color is seen over its card`() {
        player.keys += setOf(DoorKey.BLUE_CARD, DoorKey.RED_CARD, DoorKey.RED_SKULL)
        val screen = draw()

        assertEquals(listOf(40, 1, 45), listOf(171, 181, 191).map { screen[239, it] })
    }

    @Test
    fun `there is a face from the first tic`() {
        assertEquals(2, draw()[143, 180])
        bar.tick(player)
        assertEquals(50, draw()[143, 180])
    }
}
