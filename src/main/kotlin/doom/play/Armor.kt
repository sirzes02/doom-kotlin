// Ported from linuxdoom-1.10/p_inter.c (P_GiveArmor, and the armor in P_DamageMobj)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** The most that the armor can have, with the bonuses. */
private const val MAX_POINTS = 200

/** The armor of a player, that takes a part of the damage and wears out with it. */
class Armor(points: Int = 0, kind: Kind = Kind.GREEN) {
    /** armortype. */
    enum class Kind(
        val points: Int,
        /** It takes one out of this many points of damage. */
        val share: Int,
    ) {
        GREEN(100, share = 3),
        BLUE(200, share = 2),
    }

    /** armorpoints. */
    var points = points
        private set

    /** Without points it does nothing. In the original there is a third type for that, the 0. */
    var kind = kind
        private set

    /** P_GiveArmor: puts on a new one, if it is better than what is left of this one. */
    internal fun wear(kind: Kind): Boolean {
        if (points >= kind.points) return false

        this.kind = kind
        points = kind.points
        return true
    }

    /** The bonus: a point more, of any armor. */
    internal fun repair() {
        points = minOf(points + 1, MAX_POINTS)
    }

    /** The part of the cheats for the armor: the best one, with all that it can have. */
    internal fun fill() {
        kind = Kind.BLUE
        points = MAX_POINTS
    }

    /** The part of the [damage] that the player does not feel. */
    internal fun absorb(damage: Int): Int {
        val absorbed = minOf(damage / kind.share, points)
        points -= absorbed
        if (points == 0) kind = Kind.GREEN
        return absorbed
    }
}
