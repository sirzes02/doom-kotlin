// Ported from linuxdoom-1.10/g_game.c (G_PlayerReborn, G_PlayerFinishLevel)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** The bullets of a new player. */
private const val FIRST_BULLETS = 50

/**
 * What a player has when it comes to a level. By default, G_PlayerReborn: that of a new one.
 *
 * In the original the player goes on being the same one, and what does not go with it is erased. Here each level has a
 * new player, that receives a copy of what the last one had.
 */
data class Kit(
    val health: Int = ThingType.PLAYER.health,
    val armor: Int = 0,
    val armorKind: Armor.Kind = Armor.Kind.GREEN,
    val weapons: Set<Weapon> = setOf(Weapon.FIST, Weapon.PISTOL),
    val weapon: Weapon = Weapon.PISTOL,
    val ammo: Map<Ammo, Int> = mapOf(Ammo.CLIP to FIRST_BULLETS),
    val hasBackpack: Boolean = false,
    val cheats: Set<Cheat> = emptySet(),
    /** didsecret: if it has been in the hidden map of the episode. */
    val knowsHidden: Boolean = false,
    /** attackdown and usedown: the keys that it was already pressing. */
    val wasShooting: Boolean = true,
    val wasUsing: Boolean = true,
)

/** G_PlayerFinishLevel: what it takes to the next level. The keys and the powers stay in this one. */
fun Player.pack(): Kit =
    Kit(
        health = thing.health,
        armor = armor.points,
        armorKind = armor.kind,
        weapons = arsenal.owned.toSet(),
        weapon = arsenal.current,
        ammo = Ammo.entries.associateWith { arsenal[it] },
        hasBackpack = arsenal.hasBackpack,
        cheats = cheats.toSet(),
        knowsHidden = knowsHidden,
        wasShooting = arsenal.isTriggerHeld,
        wasUsing = wasUsing,
    )
