package doom.render

import doom.math.Angle
import doom.math.toFixed
import doom.play.buildLevel
import doom.testsupport.twoRooms
import doom.testsupport.wadBytes
import doom.video.Screen
import doom.wad.Wad
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.assertEquals
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The colors of the pictures of the test. */
private const val WALL = 1
private const val FLOOR = 2
private const val CEILING = 3

@Tag("render")
class RendererTest {
    private fun bytes(size: Int, fill: ByteBuffer.() -> Unit): ByteArray =
        ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).apply(fill).array()

    private fun flat(color: Int) = ByteArray(64 * 64) { color.toByte() }

    /** Pictures of one color, and light that changes nothing. */
    private val wad =
        Wad.parse(
            wadBytes(
                // One column, 128 pixels high
                "PATCH" to
                    bytes(145) {
                        putShort(1).putShort(128).putInt(0).putInt(12)
                        put(0).put(128.toByte()).put(0)
                        repeat(128) { put(WALL.toByte()) }
                        put(0).put(-1)
                    },
                "PNAMES" to bytes(12) { putInt(1).put("PATCH".toByteArray()) },
                "TEXTURE1" to
                    bytes(40) {
                        putInt(1).putInt(8)
                        put("BRICK".toByteArray().copyOf(12))
                        putShort(1).putShort(128).putInt(0).putShort(1)
                    },
                "FLOOR" to flat(FLOOR),
                "CEILING" to flat(CEILING),
                "COLORMAP" to ByteArray(34 * 256) { it.toByte() },
            )
        )

    private val screen = Screen()

    /** The colors of a column from top to bottom, without repeating them. */
    private fun colorsAt(x: Int): List<Int> =
        (0..<Screen.HEIGHT).map { screen[x, it] }.fold(emptyList()) { seen, color ->
            if (seen.lastOrNull() == color) seen else seen + color
        }

    /** From the middle of the height of the rooms, so that the floor and the ceiling fit in the picture. */
    private fun draw(x: Int, angle: Angle) {
        val view = View(x.toFixed(), 32.toFixed(), 64.toFixed(), angle)
        Renderer(wad, Viewport(Screen.WIDTH, Screen.HEIGHT)).draw(buildLevel(twoRooms()), view, screen)
    }

    @Test
    fun `a wall goes from the floor to the ceiling`() {
        draw(x = 112, Angle.DEG_180)

        assertEquals(listOf(CEILING, WALL, FLOOR), colorsAt(160))
    }

    @Test
    fun `where a step has no texture the floor behind it is seen`() {
        draw(x = 16, Angle.ZERO)

        assertEquals(listOf(CEILING, WALL, FLOOR), colorsAt(160))
    }
}
