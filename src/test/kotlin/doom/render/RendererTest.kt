package doom.render

import doom.math.Angle
import doom.math.toFixed
import doom.play.LineFlag
import doom.play.ThingType
import doom.play.World
import doom.play.buildLevel
import doom.play.spawn
import doom.play.startWorld
import doom.play.tryMove
import doom.testsupport.twoRooms
import doom.testsupport.wadBytes
import doom.video.Screen
import doom.wad.MapData
import doom.wad.MapThing
import doom.wad.Wad
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

/** The colors of the pictures of the test. */
private const val WALL = 1
private const val FLOOR = 2
private const val CEILING = 3
private const val MONSTER = 4
private const val GRATING = 5
private const val WEAPON = 6

@Tag("render")
class RendererTest {
    private fun bytes(size: Int, fill: ByteBuffer.() -> Unit): ByteArray =
        ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).apply(fill).array()

    private fun flat(color: Int) = ByteArray(64 * 64) { color.toByte() }

    /** A patch with one column of 128 pixels, whole or with a hole in the middle. */
    private fun patch(color: Int, hasHole: Boolean = false) =
        bytes(150) {
            putShort(1).putShort(128).putInt(0).putInt(12)
            for ([top, size] in if (hasHole) listOf(0 to 32, 87 to 41) else listOf(0 to 128)) {
                put(top.toByte()).put(size.toByte()).put(0)
                repeat(size) { put(color.toByte()) }
                put(0)
            }
            put(-1)
        }

    /** A sprite of 16 x 64 pixels with its origin in the middle of its feet. */
    private fun sprite(color: Int = MONSTER) =
        bytes(141) {
            for (value in listOf(16, 64, 8, 64)) putShort(value.toShort())
            repeat(16) { putInt(72) }
            put(0).put(64).put(0)
            repeat(64) { put(color.toByte()) }
            put(0).put(-1)
        }

    /** A texture with a single patch, as it is in TEXTURE1. */
    private fun ByteBuffer.putTexture(name: String, patch: Int) {
        put(name.toByteArray().copyOf(12))
        putShort(1).putShort(128).putInt(0).putShort(1)
        putInt(0).putShort(patch.toShort()).putInt(0)
    }

    /** Pictures of one color, and light that changes nothing. */
    private val wad =
        Wad.parse(
            wadBytes(
                "PATCH1" to patch(WALL),
                "PATCH2" to patch(GRATING, hasHole = true),
                "PNAMES" to bytes(20) { putInt(2).put("PATCH1".toByteArray().copyOf(8)).put("PATCH2".toByteArray()) },
                "TEXTURE1" to
                    bytes(76) {
                        putInt(2).putInt(12).putInt(44)
                        putTexture("BRICK", patch = 0)
                        putTexture("GRATE", patch = 1)
                    },
                "S_START" to ByteArray(0),
                "TROOA0" to sprite(),
                "SARGA0" to sprite(),
                "PISGA0" to sprite(WEAPON),
                "S_END" to ByteArray(0),
                "FLOOR" to flat(FLOOR),
                "CEILING" to flat(CEILING),
                "COLORMAP" to ByteArray(34 * 256) { it.toByte() },
            )
        )

    /** The same with tables that change all the colors for their number and 100. */
    private val powerWad = wad + Wad.parse(wadBytes("COLORMAP" to ByteArray(34 * 256) { (it / 256 + 100).toByte() }))

    private val screen = Screen()

    /** The colors of a column from top to bottom, without repeating them. */
    private fun colorsAt(x: Int): List<Int> =
        (0..<Screen.HEIGHT).map { screen[x, it] }.fold(emptyList()) { seen, color ->
            if (seen.lastOrNull() == color) seen else seen + color
        }

    /** Without another height, from the middle of the rooms: so the floor and the ceiling fit in the picture. */
    private fun draw(map: MapData, x: Int, angle: Angle, z: Int = 64) {
        val level = startWorld(buildLevel(map)).level
        val view = View(x.toFixed(), 32.toFixed(), z.toFixed(), angle)
        Renderer(wad, Viewport(Screen.WIDTH, Screen.HEIGHT)).draw(level, view, screen)
    }

    private fun monsterAt(x: Int, type: Int = 3001) = listOf(MapThing(x, y = 32, angle = 0, type, options = 7))

    @Test
    fun `the weapon comes up from below`() {
        val world = World(buildLevel(twoRooms()))
        val player = world.spawnPlayer(16.toFixed(), 32.toFixed(), Angle.ZERO)
        val renderer = Renderer(wad, Viewport(Screen.WIDTH, Screen.HEIGHT))

        fun weaponRows(): IntRange {
            renderer.draw(player, screen)
            val rows = (0..<Screen.HEIGHT).filter { screen[1, it] == WEAPON }
            return rows.first()..rows.last()
        }

        assertEquals(58..121, weaponRows())
        repeat(20) { world.tick() }
        assertEquals(0..31, weaponRows())
    }

    @Test
    fun `a wall goes from the floor to the ceiling`() {
        draw(twoRooms(), x = 112, Angle.DEG_180)

        assertEquals(listOf(CEILING, WALL, FLOOR), colorsAt(160))
    }

    @Test
    fun `what is seen is marked for the automap`() {
        val level = startWorld(buildLevel(twoRooms())).level
        val view = View(112.toFixed(), 32.toFixed(), 64.toFixed(), Angle.ZERO)
        Renderer(wad, Viewport(Screen.WIDTH, Screen.HEIGHT)).draw(level, view, screen)

        // From the second room, looking to the east: its wall there, and not those of the other room
        assertTrue(level.lines[5].has(LineFlag.MAPPED))
        assertFalse(level.lines[0].has(LineFlag.MAPPED))
    }

    @Test
    fun `where a step has no texture the floor behind it is seen`() {
        draw(twoRooms(), x = 16, Angle.ZERO)

        assertEquals(listOf(CEILING, WALL, FLOOR), colorsAt(160))
    }

    @Test
    fun `a thing is drawn over the wall behind it`() {
        draw(twoRooms(monsterAt(x = 4)), x = 112, Angle.DEG_180)

        assertEquals(listOf(CEILING, WALL, MONSTER, FLOOR), colorsAt(160))
    }

    @Test
    fun `a spectre only stirs what is behind it`() {
        draw(twoRooms(), x = 112, Angle.DEG_180)
        val empty = screen.pixels.toList()
        draw(twoRooms(monsterAt(x = 4, type = 58)), x = 112, Angle.DEG_180)

        assertTrue(MONSTER.toByte() !in screen.pixels)
        // The edge between the wall and the floor is not straight any more
        assertNotEquals(empty, screen.pixels.toList())
    }

    @Test
    fun `a step hides the feet of a thing`() {
        draw(twoRooms(monsterAt(x = 48)), x = 112, Angle.DEG_180, z = 24)

        // Without the step they would be seen at the row 159
        assertEquals(153, (0..<Screen.HEIGHT).last { screen[160, it] == MONSTER })
    }

    @Test
    fun `a grating covers what is behind it and not what is in front`() {
        draw(twoRooms(monsterAt(x = 80), grating = "GRATE"), x = 16, Angle.ZERO)
        val behind = colorsAt(160)
        draw(twoRooms(monsterAt(x = 56), grating = "GRATE"), x = 16, Angle.ZERO)
        val inFront = colorsAt(160)

        assertEquals(listOf(CEILING, WALL, MONSTER, GRATING), behind)
        assertEquals(listOf(CEILING, WALL, MONSTER), inFront)
    }

    @Test
    fun `an invisible player sees only the shadow of its weapon`() {
        val world = World(buildLevel(twoRooms()))
        val player = world.spawnPlayer(16.toFixed(), 32.toFixed(), Angle.ZERO)
        val renderer = Renderer(wad, Viewport(Screen.WIDTH, Screen.HEIGHT))

        fun isWeaponSeen(): Boolean {
            renderer.draw(player, screen)
            return WEAPON.toByte() in screen.pixels
        }

        assertTrue(isWeaponSeen())
        world.spawn(ThingType.INVISIBILITY, player.thing.x, player.thing.y)
        player.thing.tryMove(player.thing.x, player.thing.y)
        assertFalse(isWeaponSeen())

        // It blinks before it ends
        repeat(60 * 35 - 128) { world.tick() }
        assertTrue(isWeaponSeen())
    }

    @Test
    fun `the powers change the colors of all that is seen`() {
        val world = World(buildLevel(twoRooms()))
        val player = world.spawnPlayer(16.toFixed(), 32.toFixed(), Angle.ZERO)
        val renderer = Renderer(powerWad, Viewport(Screen.WIDTH, Screen.HEIGHT))

        fun colorsAfter(type: ThingType): Set<Int> {
            world.spawn(type, player.thing.x, player.thing.y)
            player.thing.tryMove(player.thing.x, player.thing.y)
            renderer.draw(player, screen)
            return screen.pixels.map { it.toInt() }.toSet()
        }

        assertEquals(setOf(101), colorsAfter(ThingType.LIGHT_GOGGLES))
        assertEquals(setOf(32 + 100), colorsAfter(ThingType.INVULNERABILITY).map { it and 0xff }.toSet())
    }
}
