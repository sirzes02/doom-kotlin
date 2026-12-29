// Ported from linuxdoom-1.10/doomdef.h (skill_t) and g_game.c (respawnmonsters, fastparm, nomonsters in G_InitNew)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** skill_t: from the easiest to the hardest. */
enum class Skill(
    /** The bit of the things of a map that appear with it. */
    val bit: Int,
    /** How much ammunition there is in each item, compared to the others. */
    val ammoFactor: Int = 1,
) {
    /** I'm too young to die. */
    BABY(1, ammoFactor = 2),

    /** Hey, not too rough. */
    EASY(1),

    /** Hurt me plenty. */
    MEDIUM(2),

    /** Ultra-violence. */
    HARD(4),

    /** Nightmare! */
    NIGHTMARE(4, ammoFactor = 2),
}

/** How a game is played. What comes after the [skill] is only for those who ask for it. */
data class Rules(
    val skill: Skill = Skill.MEDIUM,
    /** nomonsters. */
    val hasMonsters: Boolean = true,
    /** fastparm and respawnparm: they are always so in a nightmare. */
    private val wantsSpeed: Boolean = false,
    private val wantsReturns: Boolean = false,
) {
    /** If some monsters and missiles are faster, and all of them attack without a rest. */
    val isFast: Boolean
        get() = wantsSpeed || skill == Skill.NIGHTMARE

    /** respawnmonsters: if the dead come back. */
    val hasReturns: Boolean
        get() = wantsReturns || skill == Skill.NIGHTMARE
}
