package doom.play

import doom.math.Angle
import doom.math.toFixed
import doom.testsupport.twoRooms
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test

@Tag("play")
class KitTest {
    private fun playerWith(kit: Kit): Player =
        World(buildLevel(twoRooms())).spawnPlayer(20.toFixed(), 32.toFixed(), Angle.ZERO, kit)

    private val fullKit =
        Kit(
            health = 150,
            armor = 120,
            armorKind = Armor.Kind.BLUE,
            weapons = setOf(Weapon.FIST, Weapon.PISTOL, Weapon.CHAINSAW, Weapon.PLASMA_RIFLE),
            weapon = Weapon.PLASMA_RIFLE,
            ammo = mapOf(Ammo.CLIP to 300, Ammo.SHELL to 0, Ammo.CELL to 45, Ammo.MISSILE to 2),
            hasBackpack = true,
            knowsHidden = true,
            wasShooting = false,
            wasUsing = false,
        )

    @Test
    fun `a new player has a pistol and fifty bullets`() {
        val player = playerWith(Kit())

        assertEquals(100, player.thing.health)
        assertEquals(0, player.armor.points)
        assertEquals(setOf(Weapon.FIST, Weapon.PISTOL), player.arsenal.owned)
        assertEquals(Weapon.PISTOL, player.arsenal.current)
        assertEquals(listOf(50, 0, 0, 0), Ammo.entries.map { player.arsenal[it] })
        assertEquals(200, player.arsenal.limitOf(Ammo.CLIP))
    }

    @Test
    fun `what one player packs, another one has`() {
        val player = playerWith(fullKit)

        assertEquals(fullKit, player.pack())
        assertEquals(400, player.arsenal.limitOf(Ammo.CLIP))
        assertEquals(State.PLASMAUP, player.arsenal.overlays.first().state)
    }

    @Test
    fun `the armor goes on being of its kind`() {
        val player = playerWith(fullKit)
        player.thing.hurt(20, inflictor = null)

        // The blue one takes half of the damage
        assertEquals(140, player.thing.health)
        assertEquals(110, player.armor.points)
    }

    @Test
    fun `a packed kit does not change with the player`() {
        val player = playerWith(Kit())
        val kit = player.pack()
        player.arsenal.owned += Weapon.BFG
        player.arsenal[Ammo.CLIP] = 1

        assertFalse(Weapon.BFG in kit.weapons)
        assertEquals(50, kit.ammo[Ammo.CLIP])
        assertNotEquals(kit, player.pack())
    }

    @Test
    fun `a player does not share its weapons with the kit it comes from`() {
        val [first, second] = List(2) { playerWith(fullKit) }
        first.arsenal.owned += Weapon.BFG

        assertTrue(Weapon.BFG in first.arsenal.owned)
        assertFalse(Weapon.BFG in second.arsenal.owned)
    }
}
