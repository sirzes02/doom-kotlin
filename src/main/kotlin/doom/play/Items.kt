// Ported from linuxdoom-1.10/p_inter.c (P_TouchSpecialThing, P_GiveBody, P_GiveCard, P_GivePower) and d_englsh.h
// (GOT...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.toFixed
import doom.sound.Sound

/** BONUSADD: how much each item lights up the screen. */
private const val BONUS = 6

/** MAXHEALTH: up to here the medicines cure. */
private const val FULL_HEALTH = 100

/** Up to here go the bonuses and the spheres. */
private const val MAX_HEALTH = 200

/** An item that is lower than this under the feet is out of reach. */
private val LOWEST_REACH = (-8).toFixed()

/** card_t: what opens the locked doors. */
enum class DoorKey {
    BLUE_CARD,
    YELLOW_CARD,
    RED_CARD,
    BLUE_SKULL,
    YELLOW_SKULL,
    RED_SKULL,
}

/** What the player is told when it takes something. The original has another text for the medikits, never seen. */
private val TEXTS =
    mapOf(
        ThingType.HEALTH_BONUS to "Picked up a health bonus.",
        ThingType.STIMPACK to "Picked up a stimpack.",
        ThingType.MEDIKIT to "Picked up a medikit.",
        ThingType.SOUL_SPHERE to "Supercharge!",
        ThingType.MEGA_SPHERE to "MegaSphere!",
        ThingType.ARMOR_BONUS to "Picked up an armor bonus.",
        ThingType.GREEN_ARMOR to "Picked up the armor.",
        ThingType.BLUE_ARMOR to "Picked up the MegaArmor!",
        ThingType.BLUE_CARD to "Picked up a blue keycard.",
        ThingType.YELLOW_CARD to "Picked up a yellow keycard.",
        ThingType.RED_CARD to "Picked up a red keycard.",
        ThingType.BLUE_SKULL to "Picked up a blue skull key.",
        ThingType.YELLOW_SKULL to "Picked up a yellow skull key.",
        ThingType.RED_SKULL to "Picked up a red skull key.",
        ThingType.INVULNERABILITY to "Invulnerability!",
        ThingType.BERSERK to "Berserk!",
        ThingType.INVISIBILITY to "Partial Invisibility",
        ThingType.RADIATION_SUIT to "Radiation Shielding Suit",
        ThingType.COMPUTER_MAP to "Computer Area Map",
        ThingType.LIGHT_GOGGLES to "Light Amplification Visor",
        ThingType.CLIP to "Picked up a clip.",
        ThingType.AMMO_BOX to "Picked up a box of bullets.",
        ThingType.SHELLS to "Picked up 4 shotgun shells.",
        ThingType.SHELL_BOX to "Picked up a box of shotgun shells.",
        ThingType.ROCKET_AMMO to "Picked up a rocket.",
        ThingType.ROCKET_BOX to "Picked up a box of rockets.",
        ThingType.CELL to "Picked up an energy cell.",
        ThingType.CELL_PACK to "Picked up an energy cell pack.",
        ThingType.BACKPACK to "Picked up a backpack full of ammo!",
        ThingType.SHOTGUN to "You got the shotgun!",
        ThingType.SUPER_SHOTGUN to "You got the super shotgun!",
        ThingType.CHAINGUN to "You got the chaingun!",
        ThingType.ROCKET_LAUNCHER to "You got the rocket launcher!",
        ThingType.PLASMA_GUN to "You got the plasma gun!",
        ThingType.BFG_WEAPON to "You got the BFG9000!  Oh, yes.",
        ThingType.CHAINSAW to "A chainsaw!  Find some meat!",
    )

private val KEYS =
    mapOf(
        ThingType.BLUE_CARD to DoorKey.BLUE_CARD,
        ThingType.YELLOW_CARD to DoorKey.YELLOW_CARD,
        ThingType.RED_CARD to DoorKey.RED_CARD,
        ThingType.BLUE_SKULL to DoorKey.BLUE_SKULL,
        ThingType.YELLOW_SKULL to DoorKey.YELLOW_SKULL,
        ThingType.RED_SKULL to DoorKey.RED_SKULL,
    )

/** What does not sound as the other items. */
private val WEAPONS =
    setOf(
        ThingType.SHOTGUN,
        ThingType.SUPER_SHOTGUN,
        ThingType.CHAINGUN,
        ThingType.ROCKET_LAUNCHER,
        ThingType.PLASMA_GUN,
        ThingType.BFG_WEAPON,
        ThingType.CHAINSAW,
    )
private val WONDERS =
    setOf(
        ThingType.SOUL_SPHERE,
        ThingType.MEGA_SPHERE,
        ThingType.INVULNERABILITY,
        ThingType.BERSERK,
        ThingType.INVISIBILITY,
        ThingType.RADIATION_SUIT,
        ThingType.COMPUTER_MAP,
        ThingType.LIGHT_GOGGLES,
    )

/** P_TouchSpecialThing: the player is over an [item], and takes it if it is of any use. */
internal fun Player.touch(item: Thing) {
    // A dead player can slide over it too
    if (item.z - thing.z !in LOWEST_REACH..thing.height || thing.health <= 0) return
    val knownKeys = keys.size
    if (!take(item)) return

    // A key that it already had says nothing
    if (item.type !in KEYS || keys.size > knownKeys) TEXTS[item.type]?.let { tell(it) }

    if (ThingFlag.COUNT_ITEM in item.flags) items++
    item.remove()
    bonus += BONUS

    val sound =
        when (item.type) {
            in WEAPONS -> Sound.WPNUP
            in WONDERS -> Sound.GETPOW
            else -> Sound.ITEMUP
        }
    thing.world.onSound(sound, null)
}

/** What each item does. It returns if it was of any use: if not, the item stays where it is. */
private fun Player.take(item: Thing): Boolean {
    val isDropped = ThingFlag.DROPPED in item.flags

    return when (item.type) {
        ThingType.HEALTH_BONUS -> strengthen(1)
        ThingType.STIMPACK -> heal(10)
        ThingType.MEDIKIT -> heal(25)
        ThingType.SOUL_SPHERE -> strengthen(100)
        ThingType.MEGA_SPHERE -> {
            armor.wear(Armor.Kind.BLUE)
            strengthen(MAX_HEALTH)
        }

        ThingType.ARMOR_BONUS -> {
            armor.repair()
            true
        }

        ThingType.GREEN_ARMOR -> armor.wear(Armor.Kind.GREEN)
        ThingType.BLUE_ARMOR -> armor.wear(Armor.Kind.BLUE)

        ThingType.INVULNERABILITY -> gain(Power.INVULNERABILITY)
        ThingType.BERSERK -> {
            arsenal.raiseFists()
            gain(Power.STRENGTH)
        }

        ThingType.INVISIBILITY -> gain(Power.INVISIBILITY)
        ThingType.RADIATION_SUIT -> gain(Power.RADIATION_SUIT)
        ThingType.COMPUTER_MAP -> gain(Power.COMPUTER_MAP)
        ThingType.LIGHT_GOGGLES -> gain(Power.INFRARED)

        ThingType.CLIP -> arsenal.load(Ammo.CLIP, if (isDropped) Ammo.CLIP.clip / 2 else Ammo.CLIP.clip)
        ThingType.AMMO_BOX -> arsenal.load(Ammo.CLIP, Ammo.CLIP.box)
        ThingType.SHELLS -> arsenal.load(Ammo.SHELL)
        ThingType.SHELL_BOX -> arsenal.load(Ammo.SHELL, Ammo.SHELL.box)
        ThingType.ROCKET_AMMO -> arsenal.load(Ammo.MISSILE)
        ThingType.ROCKET_BOX -> arsenal.load(Ammo.MISSILE, Ammo.MISSILE.box)
        ThingType.CELL -> arsenal.load(Ammo.CELL)
        ThingType.CELL_PACK -> arsenal.load(Ammo.CELL, Ammo.CELL.box)
        ThingType.BACKPACK -> {
            arsenal.addBackpack()
            true
        }

        ThingType.SHOTGUN -> arsenal.take(Weapon.SHOTGUN, isDropped)
        ThingType.SUPER_SHOTGUN -> arsenal.take(Weapon.SUPER_SHOTGUN, isDropped)
        ThingType.CHAINGUN -> arsenal.take(Weapon.CHAINGUN, isDropped)
        ThingType.ROCKET_LAUNCHER -> arsenal.take(Weapon.ROCKET_LAUNCHER)
        ThingType.PLASMA_GUN -> arsenal.take(Weapon.PLASMA_RIFLE)
        ThingType.BFG_WEAPON -> arsenal.take(Weapon.BFG)
        ThingType.CHAINSAW -> arsenal.take(Weapon.CHAINSAW)

        in KEYS -> keep(KEYS.getValue(item.type))
        else -> error("${item.type} cannot be picked up")
    }
}

/** P_GiveBody: the medicines are left for later if they are not needed. */
private fun Player.heal(points: Int): Boolean {
    if (thing.health >= FULL_HEALTH) return false

    thing.health = minOf(thing.health + points, FULL_HEALTH)
    return true
}

/** The bonuses and the spheres go past the full health, and they are never left. */
private fun Player.strengthen(points: Int): Boolean {
    thing.health = minOf(thing.health + points, MAX_HEALTH)
    return true
}

/** P_GiveCard: a new key lights up the screen more. */
private fun Player.keep(key: DoorKey): Boolean {
    if (keys.add(key)) bonus = BONUS
    return true
}

/** P_GivePower. */
internal fun Player.gain(power: Power): Boolean {
    if (power == Power.COMPUTER_MAP && power in powers) return false

    powers.start(power)
    if (power == Power.INVISIBILITY) thing.flags += ThingFlag.SHADOW
    if (power == Power.STRENGTH) heal(FULL_HEALTH)
    return true
}
