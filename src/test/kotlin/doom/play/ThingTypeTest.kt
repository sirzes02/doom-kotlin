package doom.play

import doom.math.toFixed
import doom.sound.Sound
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class ThingTypeTest {
    @Test
    fun `finds a type by its number in the maps`() {
        assertEquals(ThingType.TROOP, ThingType.find(3001))
        assertEquals(ThingType.BARREL, ThingType.find(2035))
    }

    @Test
    fun `the place where a player starts has no type`() {
        assertNull(ThingType.find(1))
    }

    @Test
    fun `no number is repeated`() {
        val numbers = ThingType.entries.mapNotNull { it.mapNumber }

        assertEquals(numbers.distinct(), numbers)
    }

    @Test
    fun `the sizes are in map units`() {
        assertEquals(20.toFixed(), ThingType.TROOP.radius)
        assertEquals(56.toFixed(), ThingType.TROOP.height)
    }

    @Test
    fun `what a type does not say has the common value`() {
        val lamp = ThingType.FLOOR_LAMP

        assertEquals(1000, lamp.health)
        assertEquals(100, lamp.mass)
        assertNull(lamp.deathState)
        assertEquals(Sound.BGDTH1, ThingType.TROOP.deathSound)
    }
}
