// Ported from linuxdoom-1.10/info.h and info.c (mobjinfo_t, mobjinfo)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.math.Fixed
import doom.math.toFixed
import doom.sound.Sound

/**
 * The monsters, items, missiles and decorations, and what is the same for all those of a type.
 *
 * What a type does not say has the most common value. A state or a sound that is null does not exist: a lamp does not
 * die. The original has no names for many of them: MT_MISC0 to MT_MISC86.
 */
enum class ThingType(
    val spawnState: State,
    /** The number that it has in the maps. What only appears during the game has none. */
    val mapNumber: Int? = null,
    val health: Int = 1000,
    radius: Int = 20,
    height: Int = 16,
    val mass: Int = 100,
    /** What it moves, in map units: a missile in each tic, and a monster in each step. */
    val speed: Int = 0,
    val damage: Int = 0,
    /** The tics that it waits before it attacks. */
    val reactionTime: Int = 8,
    /** How easily it stops when it is hit, out of 256. */
    val painChance: Int = 0,
    val seeState: State? = null,
    val painState: State? = null,
    val meleeState: State? = null,
    val missileState: State? = null,
    val deathState: State? = null,
    val extremeDeathState: State? = null,
    val raiseState: State? = null,
    val seeSound: Sound? = null,
    val attackSound: Sound? = null,
    val painSound: Sound? = null,
    val deathSound: Sound? = null,
    val activeSound: Sound? = null,
    val flags: Set<ThingFlag> = emptySet(),
) {
    PLAYER(
        State.PLAY,
        health = 100,
        radius = 16,
        height = 56,
        reactionTime = 0,
        painChance = 255,
        seeState = State.PLAY_RUN1,
        painState = State.PLAY_PAIN,
        missileState = State.PLAY_ATK1,
        deathState = State.PLAY_DIE1,
        extremeDeathState = State.PLAY_XDIE1,
        painSound = Sound.PLPAIN,
        deathSound = Sound.PLDETH,
        flags =
            setOf(
                ThingFlag.SOLID,
                ThingFlag.SHOOTABLE,
                ThingFlag.DROP_OFF,
                ThingFlag.PICKUP,
                ThingFlag.NOT_DEATHMATCH,
            ),
    ),
    POSSESSED(
        State.POSS_STND,
        mapNumber = 3004,
        health = 20,
        height = 56,
        speed = 8,
        painChance = 200,
        seeState = State.POSS_RUN1,
        painState = State.POSS_PAIN,
        missileState = State.POSS_ATK1,
        deathState = State.POSS_DIE1,
        extremeDeathState = State.POSS_XDIE1,
        raiseState = State.POSS_RAISE1,
        seeSound = Sound.POSIT1,
        attackSound = Sound.PISTOL,
        painSound = Sound.POPAIN,
        deathSound = Sound.PODTH1,
        activeSound = Sound.POSACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    SHOTGUN_GUY(
        State.SPOS_STND,
        mapNumber = 9,
        health = 30,
        height = 56,
        speed = 8,
        painChance = 170,
        seeState = State.SPOS_RUN1,
        painState = State.SPOS_PAIN,
        missileState = State.SPOS_ATK1,
        deathState = State.SPOS_DIE1,
        extremeDeathState = State.SPOS_XDIE1,
        raiseState = State.SPOS_RAISE1,
        seeSound = Sound.POSIT2,
        painSound = Sound.POPAIN,
        deathSound = Sound.PODTH2,
        activeSound = Sound.POSACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    VILE(
        State.VILE_STND,
        mapNumber = 64,
        health = 700,
        height = 56,
        mass = 500,
        speed = 15,
        painChance = 10,
        seeState = State.VILE_RUN1,
        painState = State.VILE_PAIN,
        missileState = State.VILE_ATK1,
        deathState = State.VILE_DIE1,
        seeSound = Sound.VILSIT,
        painSound = Sound.VIPAIN,
        deathSound = Sound.VILDTH,
        activeSound = Sound.VILACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    FIRE(State.FIRE1, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_GRAVITY)),
    UNDEAD(
        State.SKEL_STND,
        mapNumber = 66,
        health = 300,
        height = 56,
        mass = 500,
        speed = 10,
        painChance = 100,
        seeState = State.SKEL_RUN1,
        painState = State.SKEL_PAIN,
        meleeState = State.SKEL_FIST1,
        missileState = State.SKEL_MISS1,
        deathState = State.SKEL_DIE1,
        raiseState = State.SKEL_RAISE1,
        seeSound = Sound.SKESIT,
        painSound = Sound.POPAIN,
        deathSound = Sound.SKEDTH,
        activeSound = Sound.SKEACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    TRACER(
        State.TRACER,
        radius = 11,
        height = 8,
        speed = 10,
        damage = 10,
        deathState = State.TRACEEXP1,
        seeSound = Sound.SKEATK,
        deathSound = Sound.BAREXP,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    SMOKE(State.SMOKE1, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_GRAVITY)),
    FATSO(
        State.FATT_STND,
        mapNumber = 67,
        health = 600,
        radius = 48,
        height = 64,
        mass = 1000,
        speed = 8,
        painChance = 80,
        seeState = State.FATT_RUN1,
        painState = State.FATT_PAIN,
        missileState = State.FATT_ATK1,
        deathState = State.FATT_DIE1,
        raiseState = State.FATT_RAISE1,
        seeSound = Sound.MANSIT,
        painSound = Sound.MNPAIN,
        deathSound = Sound.MANDTH,
        activeSound = Sound.POSACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    FAT_SHOT(
        State.FATSHOT1,
        radius = 6,
        height = 8,
        speed = 20,
        damage = 8,
        deathState = State.FATSHOTX1,
        seeSound = Sound.FIRSHT,
        deathSound = Sound.FIRXPL,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    CHAINGUN_GUY(
        State.CPOS_STND,
        mapNumber = 65,
        health = 70,
        height = 56,
        speed = 8,
        painChance = 170,
        seeState = State.CPOS_RUN1,
        painState = State.CPOS_PAIN,
        missileState = State.CPOS_ATK1,
        deathState = State.CPOS_DIE1,
        extremeDeathState = State.CPOS_XDIE1,
        raiseState = State.CPOS_RAISE1,
        seeSound = Sound.POSIT2,
        painSound = Sound.POPAIN,
        deathSound = Sound.PODTH2,
        activeSound = Sound.POSACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    TROOP(
        State.TROO_STND,
        mapNumber = 3001,
        health = 60,
        height = 56,
        speed = 8,
        painChance = 200,
        seeState = State.TROO_RUN1,
        painState = State.TROO_PAIN,
        meleeState = State.TROO_ATK1,
        missileState = State.TROO_ATK1,
        deathState = State.TROO_DIE1,
        extremeDeathState = State.TROO_XDIE1,
        raiseState = State.TROO_RAISE1,
        seeSound = Sound.BGSIT1,
        painSound = Sound.POPAIN,
        deathSound = Sound.BGDTH1,
        activeSound = Sound.BGACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    SERGEANT(
        State.SARG_STND,
        mapNumber = 3002,
        health = 150,
        radius = 30,
        height = 56,
        mass = 400,
        speed = 10,
        painChance = 180,
        seeState = State.SARG_RUN1,
        painState = State.SARG_PAIN,
        meleeState = State.SARG_ATK1,
        deathState = State.SARG_DIE1,
        raiseState = State.SARG_RAISE1,
        seeSound = Sound.SGTSIT,
        attackSound = Sound.SGTATK,
        painSound = Sound.DMPAIN,
        deathSound = Sound.SGTDTH,
        activeSound = Sound.DMACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    SHADOWS(
        State.SARG_STND,
        mapNumber = 58,
        health = 150,
        radius = 30,
        height = 56,
        mass = 400,
        speed = 10,
        painChance = 180,
        seeState = State.SARG_RUN1,
        painState = State.SARG_PAIN,
        meleeState = State.SARG_ATK1,
        deathState = State.SARG_DIE1,
        raiseState = State.SARG_RAISE1,
        seeSound = Sound.SGTSIT,
        attackSound = Sound.SGTATK,
        painSound = Sound.DMPAIN,
        deathSound = Sound.SGTDTH,
        activeSound = Sound.DMACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.SHADOW, ThingFlag.COUNT_KILL),
    ),
    HEAD(
        State.HEAD_STND,
        mapNumber = 3005,
        health = 400,
        radius = 31,
        height = 56,
        mass = 400,
        speed = 8,
        painChance = 128,
        seeState = State.HEAD_RUN1,
        painState = State.HEAD_PAIN,
        missileState = State.HEAD_ATK1,
        deathState = State.HEAD_DIE1,
        raiseState = State.HEAD_RAISE1,
        seeSound = Sound.CACSIT,
        painSound = Sound.DMPAIN,
        deathSound = Sound.CACDTH,
        activeSound = Sound.DMACT,
        flags =
            setOf(
                ThingFlag.SOLID,
                ThingFlag.SHOOTABLE,
                ThingFlag.FLOAT,
                ThingFlag.NO_GRAVITY,
                ThingFlag.COUNT_KILL,
            ),
    ),
    BRUISER(
        State.BOSS_STND,
        mapNumber = 3003,
        radius = 24,
        height = 64,
        mass = 1000,
        speed = 8,
        painChance = 50,
        seeState = State.BOSS_RUN1,
        painState = State.BOSS_PAIN,
        meleeState = State.BOSS_ATK1,
        missileState = State.BOSS_ATK1,
        deathState = State.BOSS_DIE1,
        raiseState = State.BOSS_RAISE1,
        seeSound = Sound.BRSSIT,
        painSound = Sound.DMPAIN,
        deathSound = Sound.BRSDTH,
        activeSound = Sound.DMACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    BRUISER_SHOT(
        State.BRBALL1,
        radius = 6,
        height = 8,
        speed = 15,
        damage = 8,
        deathState = State.BRBALLX1,
        seeSound = Sound.FIRSHT,
        deathSound = Sound.FIRXPL,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    KNIGHT(
        State.BOS2_STND,
        mapNumber = 69,
        health = 500,
        radius = 24,
        height = 64,
        mass = 1000,
        speed = 8,
        painChance = 50,
        seeState = State.BOS2_RUN1,
        painState = State.BOS2_PAIN,
        meleeState = State.BOS2_ATK1,
        missileState = State.BOS2_ATK1,
        deathState = State.BOS2_DIE1,
        raiseState = State.BOS2_RAISE1,
        seeSound = Sound.KNTSIT,
        painSound = Sound.DMPAIN,
        deathSound = Sound.KNTDTH,
        activeSound = Sound.DMACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    SKULL(
        State.SKULL_STND,
        mapNumber = 3006,
        health = 100,
        radius = 16,
        height = 56,
        mass = 50,
        speed = 8,
        damage = 3,
        painChance = 256,
        seeState = State.SKULL_RUN1,
        painState = State.SKULL_PAIN,
        missileState = State.SKULL_ATK1,
        deathState = State.SKULL_DIE1,
        attackSound = Sound.SKLATK,
        painSound = Sound.DMPAIN,
        deathSound = Sound.FIRXPL,
        activeSound = Sound.DMACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.FLOAT, ThingFlag.NO_GRAVITY),
    ),
    SPIDER(
        State.SPID_STND,
        mapNumber = 7,
        health = 3000,
        radius = 128,
        height = 100,
        mass = 1000,
        speed = 12,
        painChance = 40,
        seeState = State.SPID_RUN1,
        painState = State.SPID_PAIN,
        missileState = State.SPID_ATK1,
        deathState = State.SPID_DIE1,
        seeSound = Sound.SPISIT,
        attackSound = Sound.SHOTGN,
        painSound = Sound.DMPAIN,
        deathSound = Sound.SPIDTH,
        activeSound = Sound.DMACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    BABY(
        State.BSPI_STND,
        mapNumber = 68,
        health = 500,
        radius = 64,
        height = 64,
        mass = 600,
        speed = 12,
        painChance = 128,
        seeState = State.BSPI_SIGHT,
        painState = State.BSPI_PAIN,
        missileState = State.BSPI_ATK1,
        deathState = State.BSPI_DIE1,
        raiseState = State.BSPI_RAISE1,
        seeSound = Sound.BSPSIT,
        painSound = Sound.DMPAIN,
        deathSound = Sound.BSPDTH,
        activeSound = Sound.BSPACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    CYBORG(
        State.CYBER_STND,
        mapNumber = 16,
        health = 4000,
        radius = 40,
        height = 110,
        mass = 1000,
        speed = 16,
        painChance = 20,
        seeState = State.CYBER_RUN1,
        painState = State.CYBER_PAIN,
        missileState = State.CYBER_ATK1,
        deathState = State.CYBER_DIE1,
        seeSound = Sound.CYBSIT,
        painSound = Sound.DMPAIN,
        deathSound = Sound.CYBDTH,
        activeSound = Sound.DMACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    PAIN(
        State.PAIN_STND,
        mapNumber = 71,
        health = 400,
        radius = 31,
        height = 56,
        mass = 400,
        speed = 8,
        painChance = 128,
        seeState = State.PAIN_RUN1,
        painState = State.PAIN_PAIN,
        missileState = State.PAIN_ATK1,
        deathState = State.PAIN_DIE1,
        raiseState = State.PAIN_RAISE1,
        seeSound = Sound.PESIT,
        painSound = Sound.PEPAIN,
        deathSound = Sound.PEDTH,
        activeSound = Sound.DMACT,
        flags =
            setOf(
                ThingFlag.SOLID,
                ThingFlag.SHOOTABLE,
                ThingFlag.FLOAT,
                ThingFlag.NO_GRAVITY,
                ThingFlag.COUNT_KILL,
            ),
    ),
    WOLF_SS(
        State.SSWV_STND,
        mapNumber = 84,
        health = 50,
        height = 56,
        speed = 8,
        painChance = 170,
        seeState = State.SSWV_RUN1,
        painState = State.SSWV_PAIN,
        missileState = State.SSWV_ATK1,
        deathState = State.SSWV_DIE1,
        extremeDeathState = State.SSWV_XDIE1,
        raiseState = State.SSWV_RAISE1,
        seeSound = Sound.SSSIT,
        painSound = Sound.POPAIN,
        deathSound = Sound.SSDTH,
        activeSound = Sound.POSACT,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.COUNT_KILL),
    ),
    KEEN(
        State.KEENSTND,
        mapNumber = 72,
        health = 100,
        radius = 16,
        height = 72,
        mass = 10_000_000,
        painChance = 256,
        painState = State.KEENPAIN,
        deathState = State.COMMKEEN,
        painSound = Sound.KEENPN,
        deathSound = Sound.KEENDT,
        flags =
            setOf(
                ThingFlag.SOLID,
                ThingFlag.SPAWN_CEILING,
                ThingFlag.NO_GRAVITY,
                ThingFlag.SHOOTABLE,
                ThingFlag.COUNT_KILL,
            ),
    ),
    BOSS_BRAIN(
        State.BRAIN,
        mapNumber = 88,
        health = 250,
        radius = 16,
        mass = 10_000_000,
        painChance = 255,
        painState = State.BRAIN_PAIN,
        deathState = State.BRAIN_DIE1,
        painSound = Sound.BOSPN,
        deathSound = Sound.BOSDTH,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE),
    ),
    BOSS_SPIT(
        State.BRAINEYE,
        mapNumber = 89,
        height = 32,
        seeState = State.BRAINEYESEE,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_SECTOR),
    ),
    BOSS_TARGET(State.NONE, mapNumber = 87, height = 32, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_SECTOR)),
    SPAWN_SHOT(
        State.SPAWN1,
        radius = 6,
        height = 32,
        speed = 10,
        damage = 3,
        seeSound = Sound.BOSPIT,
        deathSound = Sound.FIRXPL,
        flags =
            setOf(
                ThingFlag.NO_BLOCK_MAP,
                ThingFlag.MISSILE,
                ThingFlag.DROP_OFF,
                ThingFlag.NO_GRAVITY,
                ThingFlag.NO_CLIP,
            ),
    ),
    SPAWN_FIRE(State.SPAWNFIRE1, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_GRAVITY)),
    BARREL(
        State.BAR1,
        mapNumber = 2035,
        health = 20,
        radius = 10,
        height = 42,
        deathState = State.BEXP,
        deathSound = Sound.BAREXP,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SHOOTABLE, ThingFlag.NO_BLOOD),
    ),
    TROOP_SHOT(
        State.TBALL1,
        radius = 6,
        height = 8,
        speed = 10,
        damage = 3,
        deathState = State.TBALLX1,
        seeSound = Sound.FIRSHT,
        deathSound = Sound.FIRXPL,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    HEAD_SHOT(
        State.RBALL1,
        radius = 6,
        height = 8,
        speed = 10,
        damage = 5,
        deathState = State.RBALLX1,
        seeSound = Sound.FIRSHT,
        deathSound = Sound.FIRXPL,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    ROCKET(
        State.ROCKET,
        radius = 11,
        height = 8,
        speed = 20,
        damage = 20,
        deathState = State.EXPLODE1,
        seeSound = Sound.RLAUNC,
        deathSound = Sound.BAREXP,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    PLASMA(
        State.PLASBALL,
        radius = 13,
        height = 8,
        speed = 25,
        damage = 5,
        deathState = State.PLASEXP,
        seeSound = Sound.PLASMA,
        deathSound = Sound.FIRXPL,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    BFG(
        State.BFGSHOT,
        radius = 13,
        height = 8,
        speed = 25,
        damage = 100,
        deathState = State.BFGLAND,
        deathSound = Sound.RXPLOD,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    BABY_SHOT(
        State.ARACH_PLAZ,
        radius = 13,
        height = 8,
        speed = 25,
        damage = 5,
        deathState = State.ARACH_PLEX,
        seeSound = Sound.PLASMA,
        deathSound = Sound.FIRXPL,
        flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.MISSILE, ThingFlag.DROP_OFF, ThingFlag.NO_GRAVITY),
    ),
    PUFF(State.PUFF1, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_GRAVITY)),
    BLOOD(State.BLOOD1, flags = setOf(ThingFlag.NO_BLOCK_MAP)),
    TELEPORT_FOG(State.TFOG, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_GRAVITY)),
    ITEM_FOG(State.IFOG, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_GRAVITY)),
    TELEPORT_SPOT(State.NONE, mapNumber = 14, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_SECTOR)),
    EXTRA_BFG(State.BFGEXP, flags = setOf(ThingFlag.NO_BLOCK_MAP, ThingFlag.NO_GRAVITY)),
    GREEN_ARMOR(State.ARM1, mapNumber = 2018, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC0
    BLUE_ARMOR(State.ARM2, mapNumber = 2019, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC1
    HEALTH_BONUS(State.BON1, mapNumber = 2014, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)), // MT_MISC2
    ARMOR_BONUS(State.BON2, mapNumber = 2015, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)), // MT_MISC3
    BLUE_CARD(State.BKEY, mapNumber = 5, flags = setOf(ThingFlag.SPECIAL, ThingFlag.NOT_DEATHMATCH)), // MT_MISC4
    RED_CARD(State.RKEY, mapNumber = 13, flags = setOf(ThingFlag.SPECIAL, ThingFlag.NOT_DEATHMATCH)), // MT_MISC5
    YELLOW_CARD(State.YKEY, mapNumber = 6, flags = setOf(ThingFlag.SPECIAL, ThingFlag.NOT_DEATHMATCH)), // MT_MISC6
    YELLOW_SKULL(State.YSKULL, mapNumber = 39, flags = setOf(ThingFlag.SPECIAL, ThingFlag.NOT_DEATHMATCH)), // MT_MISC7
    RED_SKULL(State.RSKULL, mapNumber = 38, flags = setOf(ThingFlag.SPECIAL, ThingFlag.NOT_DEATHMATCH)), // MT_MISC8
    BLUE_SKULL(State.BSKULL, mapNumber = 40, flags = setOf(ThingFlag.SPECIAL, ThingFlag.NOT_DEATHMATCH)), // MT_MISC9
    STIMPACK(State.STIM, mapNumber = 2011, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC10
    MEDIKIT(State.MEDI, mapNumber = 2012, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC11
    SOUL_SPHERE(State.SOUL, mapNumber = 2013, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)), // MT_MISC12
    INVULNERABILITY(State.PINV, mapNumber = 2022, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)),
    BERSERK(State.PSTR, mapNumber = 2023, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)), // MT_MISC13
    INVISIBILITY(State.PINS, mapNumber = 2024, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)),
    RADIATION_SUIT(State.SUIT, mapNumber = 2025, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC14
    COMPUTER_MAP(State.PMAP, mapNumber = 2026, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)), // MT_MISC15
    LIGHT_GOGGLES(State.PVIS, mapNumber = 2045, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)), // MT_MISC16
    MEGA_SPHERE(State.MEGA, mapNumber = 83, flags = setOf(ThingFlag.SPECIAL, ThingFlag.COUNT_ITEM)),
    CLIP(State.CLIP, mapNumber = 2007, flags = setOf(ThingFlag.SPECIAL)),
    AMMO_BOX(State.AMMO, mapNumber = 2048, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC17
    ROCKET_AMMO(State.ROCK, mapNumber = 2010, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC18
    ROCKET_BOX(State.BROK, mapNumber = 2046, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC19
    CELL(State.CELL, mapNumber = 2047, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC20
    CELL_PACK(State.CELP, mapNumber = 17, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC21
    SHELLS(State.SHEL, mapNumber = 2008, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC22
    SHELL_BOX(State.SBOX, mapNumber = 2049, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC23
    BACKPACK(State.BPAK, mapNumber = 8, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC24
    BFG_WEAPON(State.BFUG, mapNumber = 2006, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC25
    CHAINGUN(State.MGUN, mapNumber = 2002, flags = setOf(ThingFlag.SPECIAL)),
    CHAINSAW(State.CSAW, mapNumber = 2005, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC26
    ROCKET_LAUNCHER(State.LAUN, mapNumber = 2003, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC27
    PLASMA_GUN(State.PLAS, mapNumber = 2004, flags = setOf(ThingFlag.SPECIAL)), // MT_MISC28
    SHOTGUN(State.SHOT, mapNumber = 2001, flags = setOf(ThingFlag.SPECIAL)),
    SUPER_SHOTGUN(State.SHOT2, mapNumber = 82, flags = setOf(ThingFlag.SPECIAL)),
    TALL_TECH_LAMP(State.TECHLAMP, mapNumber = 85, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC29
    TECH_LAMP(State.TECH2LAMP, mapNumber = 86, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC30
    FLOOR_LAMP(State.COLU, mapNumber = 2028, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC31
    TALL_GREEN_COLUMN(State.TALLGRNCOL, mapNumber = 30, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC32
    SHORT_GREEN_COLUMN(State.SHRTGRNCOL, mapNumber = 31, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC33
    TALL_RED_COLUMN(State.TALLREDCOL, mapNumber = 32, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC34
    SHORT_RED_COLUMN(State.SHRTREDCOL, mapNumber = 33, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC35
    SKULL_COLUMN(State.SKULLCOL, mapNumber = 37, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC36
    HEART_COLUMN(State.HEARTCOL, mapNumber = 36, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC37
    EVIL_EYE(State.EVILEYE, mapNumber = 41, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC38
    FLOATING_SKULL(State.FLOATSKULL, mapNumber = 42, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC39
    BURNT_TREE(State.TORCHTREE, mapNumber = 43, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC40
    TALL_BLUE_TORCH(State.BLUETORCH, mapNumber = 44, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC41
    TALL_GREEN_TORCH(State.GREENTORCH, mapNumber = 45, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC42
    TALL_RED_TORCH(State.REDTORCH, mapNumber = 46, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC43
    SHORT_BLUE_TORCH(State.BTORCHSHRT, mapNumber = 55, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC44
    SHORT_GREEN_TORCH(State.GTORCHSHRT, mapNumber = 56, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC45
    SHORT_RED_TORCH(State.RTORCHSHRT, mapNumber = 57, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC46
    STALAGMITE(State.STALAGTITE, mapNumber = 47, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC47
    TECH_PILLAR(State.TECHPILLAR, mapNumber = 48, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC48
    CANDLE(State.CANDLESTIK, mapNumber = 34), // MT_MISC49
    CANDELABRA(State.CANDELABRA, mapNumber = 35, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC50
    HANGING_VICTIM_TWITCHING(
        State.BLOODYTWITCH,
        mapNumber = 49,
        radius = 16,
        height = 68,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC51
    HANGING_VICTIM_ARMS_OUT(
        State.MEAT2,
        mapNumber = 50,
        radius = 16,
        height = 84,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC52
    HANGING_VICTIM_ONE_LEG(
        State.MEAT3,
        mapNumber = 51,
        radius = 16,
        height = 84,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC53
    HANGING_PAIR_OF_LEGS(
        State.MEAT4,
        mapNumber = 52,
        radius = 16,
        height = 68,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC54
    HANGING_LEG(
        State.MEAT5,
        mapNumber = 53,
        radius = 16,
        height = 52,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC55
    HANGING_VICTIM_ARMS_OUT_PASSABLE(
        State.MEAT2,
        mapNumber = 59,
        height = 84,
        flags = setOf(ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC56
    HANGING_PAIR_OF_LEGS_PASSABLE(
        State.MEAT4,
        mapNumber = 60,
        height = 68,
        flags = setOf(ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC57
    HANGING_VICTIM_ONE_LEG_PASSABLE(
        State.MEAT3,
        mapNumber = 61,
        height = 52,
        flags = setOf(ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC58
    HANGING_LEG_PASSABLE(
        State.MEAT5,
        mapNumber = 62,
        height = 52,
        flags = setOf(ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC59
    HANGING_VICTIM_TWITCHING_PASSABLE(
        State.BLOODYTWITCH,
        mapNumber = 63,
        height = 68,
        flags = setOf(ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC60
    DEAD_HEAD(State.HEAD_DIE6, mapNumber = 22), // MT_MISC61
    DEAD_PLAYER(State.PLAY_DIE7, mapNumber = 15), // MT_MISC62
    DEAD_POSSESSED(State.POSS_DIE5, mapNumber = 18), // MT_MISC63
    DEAD_SERGEANT(State.SARG_DIE6, mapNumber = 21), // MT_MISC64
    DEAD_SKULL(State.SKULL_DIE6, mapNumber = 23), // MT_MISC65
    DEAD_TROOP(State.TROO_DIE5, mapNumber = 20), // MT_MISC66
    DEAD_SHOTGUN_GUY(State.SPOS_DIE5, mapNumber = 19), // MT_MISC67
    BLOODY_MESS(State.PLAY_XDIE9, mapNumber = 10), // MT_MISC68
    BLOODY_MESS_2(State.PLAY_XDIE9, mapNumber = 12), // MT_MISC69
    SKULLS_ON_POLE(State.HEADSONSTICK, mapNumber = 28, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC70
    POOL_OF_BLOOD(State.GIBS, mapNumber = 24), // MT_MISC71
    SKULL_ON_POLE(State.HEADONASTICK, mapNumber = 27, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC72
    SKULLS_AND_CANDLES(State.HEADCANDLES, mapNumber = 29, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC73
    IMPALED_BODY(State.DEADSTICK, mapNumber = 25, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC74
    TWITCHING_IMPALED_BODY(State.LIVESTICK, mapNumber = 26, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC75
    BIG_TREE(State.BIGTREE, mapNumber = 54, radius = 32, flags = setOf(ThingFlag.SOLID)), // MT_MISC76
    BURNING_BARREL(State.BBAR1, mapNumber = 70, radius = 16, flags = setOf(ThingFlag.SOLID)), // MT_MISC77
    HANGING_NO_GUTS(
        State.HANGNOGUTS,
        mapNumber = 73,
        radius = 16,
        height = 88,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC78
    HANGING_NO_BRAIN(
        State.HANGBNOBRAIN,
        mapNumber = 74,
        radius = 16,
        height = 88,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC79
    HANGING_LOOKING_DOWN(
        State.HANGTLOOKDN,
        mapNumber = 75,
        radius = 16,
        height = 64,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC80
    HANGING_OPEN_SKULL(
        State.HANGTSKULL,
        mapNumber = 76,
        radius = 16,
        height = 64,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC81
    HANGING_LOOKING_UP(
        State.HANGTLOOKUP,
        mapNumber = 77,
        radius = 16,
        height = 64,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC82
    HANGING_OPEN_BRAIN(
        State.HANGTNOBRAIN,
        mapNumber = 78,
        radius = 16,
        height = 64,
        flags = setOf(ThingFlag.SOLID, ThingFlag.SPAWN_CEILING, ThingFlag.NO_GRAVITY),
    ), // MT_MISC83
    COLON_GIBS(State.COLONGIBS, mapNumber = 79, flags = setOf(ThingFlag.NO_BLOCK_MAP)), // MT_MISC84
    SMALL_POOL(State.SMALLPOOL, mapNumber = 80, flags = setOf(ThingFlag.NO_BLOCK_MAP)), // MT_MISC85
    BRAIN_STEM(State.BRAINSTEM, mapNumber = 81, flags = setOf(ThingFlag.NO_BLOCK_MAP)); // MT_MISC86

    /** From its center to its sides. */
    val radius: Fixed = radius.toFixed()
    val height: Fixed = height.toFixed()

    companion object {
        private val byMapNumber = entries.associateBy(ThingType::mapNumber)

        /** The type with a number of the maps. The places where the players start are not things, and have none. */
        fun find(mapNumber: Int): ThingType? = byMapNumber[mapNumber]
    }
}
