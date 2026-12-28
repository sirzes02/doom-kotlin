package doom.render

import doom.math.Fixed
import doom.math.toFixed
import doom.wad.Lump
import java.nio.ByteBuffer
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("render")
class ColorMapsTest {
    /** 34 tables, each one filled with its number. */
    private val lump = Lump("COLORMAP", ByteBuffer.wrap(ByteArray(34 * 256) { (it / 256).toByte() }))
    private val colorMaps = ColorMaps.read(lump)

    private fun mapFor(light: Int, scale: Fixed): Int = colorMaps.forWall(light, scale, viewWidth = 320)[0].toInt()

    @Test
    fun `less light is darker`() {
        assertEquals(listOf(0, 20, 31), listOf(255, 160, 0).map { mapFor(it, Fixed.ZERO) })
    }

    @Test
    fun `nearer is lighter`() {
        assertEquals(12, mapFor(light = 160, Fixed.ONE))
        assertEquals(0, mapFor(light = 160, Fixed.MAX))
    }

    @Test
    fun `a shot lights up everything`() {
        val brighter = colorMaps.withExtraLight(2)
        val wall = brighter.forWall(light = 160, Fixed.ZERO, viewWidth = 320)

        assertEquals(mapFor(light = 160 + 32, Fixed.ZERO), wall[0].toInt())
        assertEquals(8, colorMaps.forPlane(160, 4000.toFixed())[0] - brighter.forPlane(160, 4000.toFixed())[0])
    }

    @Test
    fun `the contrast of the walls does not go out of the tables`() {
        assertEquals(0, mapFor(light = 255 + 16, Fixed.ZERO))
        assertEquals(31, mapFor(light = 0 - 16, Fixed.ZERO))
    }

    @Test
    fun `a floor is darker from far away`() {
        val distances = listOf(16, 160, 2000).map { it.toFixed() } + Fixed.MIN

        assertEquals(listOf(0, 13, 20, 20), distances.map { colorMaps.forPlane(light = 160, it)[0].toInt() })
        assertEquals(0, colorMaps.brightest[0])
        assertEquals(6, colorMaps.shadow[0])
    }

    @Test
    fun `a power changes all the tables but that of the sky`() {
        val inverse = colorMaps.only(ColorMaps.INVERSE)
        val tables =
            listOf(
                inverse.brightest,
                inverse.forWall(light = 0, Fixed.ZERO, viewWidth = 320),
                inverse.forPlane(light = 160, 160.toFixed()),
            )

        assertEquals(listOf(32, 32, 32), tables.map { it[0].toInt() })
        assertEquals(0, inverse.sky[0])
    }
}
