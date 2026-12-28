// Ported from linuxdoom-1.10/doomdef.h (weapontype_t, ammotype_t), d_items.h, d_items.c and p_inter.c (maxammo,
// clipammo)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** ammotype_t, with maxammo and clipammo. */
enum class Ammo(
    /** The most that a player can carry without a backpack. */
    val limit: Int,
    /** What is in the smallest item of its type. */
    val clip: Int,
) {
    CLIP(200, 10),
    SHELL(50, 4),
    CELL(300, 20),
    MISSILE(50, 1);

    /** What is in a box. */
    val box: Int
        get() = clip * 5
}

/** weaponinfo_t: what each weapon shoots, and the states that show it. They are in the order of their keys. */
enum class Weapon(
    /** What it uses, or null if it needs nothing. */
    val ammo: Ammo?,
    val upState: State,
    val downState: State,
    val readyState: State,
    val attackState: State,
    val flashState: State? = null,
    /** The ammunition of each shot. */
    val shotCost: Int = 1,
) {
    FIST(null, State.PUNCHUP, State.PUNCHDOWN, State.PUNCH, State.PUNCH1),
    PISTOL(Ammo.CLIP, State.PISTOLUP, State.PISTOLDOWN, State.PISTOL, State.PISTOL1, State.PISTOLFLASH),
    SHOTGUN(Ammo.SHELL, State.SGUNUP, State.SGUNDOWN, State.SGUN, State.SGUN1, State.SGUNFLASH1),
    CHAINGUN(Ammo.CLIP, State.CHAINUP, State.CHAINDOWN, State.CHAIN, State.CHAIN1, State.CHAINFLASH1),
    ROCKET_LAUNCHER(
        Ammo.MISSILE,
        State.MISSILEUP,
        State.MISSILEDOWN,
        State.MISSILE,
        State.MISSILE1,
        State.MISSILEFLASH1,
    ),
    PLASMA_RIFLE(Ammo.CELL, State.PLASMAUP, State.PLASMADOWN, State.PLASMA, State.PLASMA1, State.PLASMAFLASH1),
    BFG(Ammo.CELL, State.BFGUP, State.BFGDOWN, State.BFG, State.BFG1, State.BFGFLASH1, shotCost = 40),
    CHAINSAW(null, State.SAWUP, State.SAWDOWN, State.SAW, State.SAW1),
    SUPER_SHOTGUN(
        Ammo.SHELL,
        State.DSGUNUP,
        State.DSGUNDOWN,
        State.DSGUN,
        State.DSGUN1,
        State.DSGUNFLASH1,
        shotCost = 2,
    ),
}
