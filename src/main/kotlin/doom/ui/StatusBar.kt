// Ported from linuxdoom-1.10/st_stuff.c (the widgets, ST_Ticker, ST_Drawer) and st_lib.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.math.Random
import doom.play.Ammo
import doom.play.DoorKey
import doom.play.Player
import doom.play.Weapon
import doom.video.Patch
import doom.video.Pictures
import doom.video.Screen
import doom.wad.Wad

/** The row of the small numbers of each ammunition. */
private val AMMO_ROWS = mapOf(Ammo.CLIP to 173, Ammo.SHELL to 179, Ammo.MISSILE to 185, Ammo.CELL to 191)

/** The weapons that have a number, from 2 to 7, and how they are placed: in rows of three. */
private val NUMBERED_WEAPONS = Weapon.entries.filter { it in Weapon.PISTOL..Weapon.BFG }
private const val WEAPONS_PER_ROW = 3

/** The keys of each color: the card, and the skull that is seen over it. */
private const val KEY_COLORS = 3

/**
 * st_number_t: a number that is always in the same place, and ends in the column [right].
 *
 * The original keeps a pointer to what it counts. Here it is a function, that gives null if there is nothing to count.
 */
private class Counter(val right: Int, val y: Int, val digits: List<Patch>, val valueOf: (Player) -> Int?)

/** What is under the view: the original only draws what changes, and here all of it is drawn each time. */
class StatusBar(wad: Wad) {
    private val pictures = Pictures(wad)
    private val random = Random()

    private val tallDigits = digits("STTNUM")
    private val yellowDigits = digits("STYSNUM")
    private val grayDigits = digits("STGNUM")

    private val counters = buildList {
        add(Counter(44, 171, tallDigits) { player -> player.arsenal.current.ammo?.let { player.arsenal[it] } })
        add(Counter(90, 171, tallDigits, Player::health))
        add(Counter(221, 171, tallDigits) { it.armor.points })
        for ([ammo, y] in AMMO_ROWS) {
            add(Counter(288, y, yellowDigits) { it.arsenal[ammo] })
            add(Counter(314, y, yellowDigits) { it.arsenal.limitOf(ammo) })
        }
    }

    /** There is a new one with each player, that is, in each level. */
    private var face: Face? = null

    private fun digits(prefix: String): List<Patch> = List(10) { pictures["$prefix$it"] }

    /** ST_Ticker: it goes on while the menus stop the game. */
    fun tick(player: Player) {
        val current = face?.takeIf { it.player === player } ?: Face(player).also { face = it }
        current.tick(random.next())
    }

    /** ST_Drawer. */
    fun draw(player: Player, screen: Screen) {
        context(screen) {
            draw("STBAR", 0, TOP)
            draw("STARMS", 104, TOP)
            draw("STTPRCNT", 90, 171)
            draw("STTPRCNT", 221, 171)
            for (counter in counters) counter.draw(player)
            drawWeapons(player.arsenal.owned)
            drawKeys(player.keys)
            face?.let { draw(it.picture, 143, TOP) }
        }
    }

    context(screen: Screen)
    private fun draw(name: String, x: Int, y: Int) = screen.draw(pictures[name], x, y)

    /** STlib_drawNum: from the last digit to the first one. */
    context(screen: Screen)
    private fun Counter.draw(player: Player) {
        val value = valueOf(player) ?: return
        var x = right
        for (digit in value.toString().reversed()) {
            // The 1 is narrower, but it takes up the same
            x -= digits[0].width
            screen.draw(digits[digit.digitToInt()], x, y)
        }
    }

    /** The number of each weapon, yellow if the player has it. */
    context(screen: Screen)
    private fun drawWeapons(owned: Set<Weapon>) {
        for ([place, weapon] in NUMBERED_WEAPONS.withIndex()) {
            val digits = if (weapon in owned) yellowDigits else grayDigits
            val x = 111 + place % WEAPONS_PER_ROW * 12
            val y = 172 + place / WEAPONS_PER_ROW * 10
            screen.draw(digits[place + 2], x, y)
        }
    }

    context(_: Screen)
    private fun drawKeys(keys: Set<DoorKey>) {
        for (color in 0..<KEY_COLORS) {
            val key = keys.lastOrNull { it.ordinal % KEY_COLORS == color } ?: continue
            draw("STKEYS${key.ordinal}", 239, 171 + color * 10)
        }
    }

    companion object {
        /** ST_Y: the row where it begins, and the height of the view that is left. */
        const val TOP = 168
    }
}
