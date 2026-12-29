// Ported from linuxdoom-1.10/info.c (the functions that the states call) and p_enemy.c (A_Explode, A_Fall)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.sound.Sound

/**
 * What a thing or a weapon does when it enters a state.
 *
 * The original has here pointers to the functions. These are only their names: what each one does is in [act].
 */
enum class Action {
    LIGHT0,
    WEAPON_READY,
    LOWER,
    RAISE,
    PUNCH,
    REFIRE,
    FIRE_PISTOL,
    LIGHT1,
    FIRE_SHOTGUN,
    LIGHT2,
    FIRE_SHOTGUN2,
    CHECK_RELOAD,
    OPEN_SHOTGUN2,
    LOAD_SHOTGUN2,
    CLOSE_SHOTGUN2,
    FIRE_CHAINGUN,
    GUN_FLASH,
    FIRE_MISSILE,
    SAW,
    FIRE_PLASMA,
    BFG_SOUND,
    FIRE_BFG,
    BFG_SPRAY,
    EXPLODE,
    PAIN,
    PLAYER_SCREAM,
    FALL,
    X_SCREAM,
    LOOK,
    CHASE,
    FACE_TARGET,
    POS_ATTACK,
    SCREAM,
    SPOS_ATTACK,
    VILE_CHASE,
    VILE_START,
    VILE_TARGET,
    VILE_ATTACK,
    START_FIRE,
    FIRE,
    FIRE_CRACKLE,
    TRACER,
    SKEL_WHOOSH,
    SKEL_FIST,
    SKEL_MISSILE,
    FAT_RAISE,
    FAT_ATTACK1,
    FAT_ATTACK2,
    FAT_ATTACK3,
    BOSS_DEATH,
    CPOS_ATTACK,
    CPOS_REFIRE,
    TROOP_ATTACK,
    SARG_ATTACK,
    HEAD_ATTACK,
    BRUIS_ATTACK,
    SKULL_ATTACK,
    METAL,
    SPID_REFIRE,
    BABY_METAL,
    BSPI_ATTACK,
    HOOF,
    CYBER_ATTACK,
    PAIN_ATTACK,
    PAIN_DIE,
    KEEN_DIE,
    BRAIN_PAIN,
    BRAIN_SCREAM,
    BRAIN_DIE,
    BRAIN_AWAKE,
    BRAIN_SPIT,
    SPAWN_SOUND,
    SPAWN_FLY,
    BRAIN_EXPLODE,
}

/** The damage of a barrel or a rocket in the center of the explosion. */
private const val BLAST_POWER = 128

/** Does the [action] of a state. Those of the weapons are not here: they are in [Arsenal]. */
internal fun Thing.act(action: Action) {
    when (action) {
        // A_Explode: to blame is the one that hit the barrel before, if it did not break with the first hit
        Action.EXPLODE -> explode(BLAST_POWER, source = target)
        // A_Fall: from now on, the others can walk over it
        Action.FALL -> flags -= ThingFlag.SOLID
        Action.BFG_SPRAY -> spray()

        Action.LOOK -> look()
        Action.CHASE -> chase()
        Action.HOOF -> walkWith(Sound.HOOF)
        Action.METAL -> walkWith(Sound.METAL)
        Action.PAIN -> type.painSound?.let { cry(it) }
        Action.SCREAM -> shout(type.deathSound)
        Action.X_SCREAM -> cry(Sound.SLOP)
        Action.PLAYER_SCREAM -> cry(playerScream)

        Action.FACE_TARGET -> faceTarget()
        Action.POS_ATTACK -> fireBullets(1, Sound.PISTOL)
        Action.SPOS_ATTACK -> fireBullets(3, Sound.SHOTGN)
        Action.CPOS_ATTACK -> fireBullets(1, Sound.SHOTGN)
        Action.CPOS_REFIRE -> refire(chance = 40)
        Action.SPID_REFIRE -> refire(chance = 10)
        Action.SKULL_ATTACK -> throwItself()
        Action.SARG_ATTACK -> {
            faceTarget()
            claw(sides = 10, points = 4)
        }

        Action.TROOP_ATTACK -> {
            faceTarget()
            if (!claw(sides = 8, points = 3, Sound.CLAW)) throwAtTarget(ThingType.TROOP_SHOT)
        }

        Action.HEAD_ATTACK -> {
            faceTarget()
            if (!claw(sides = 6, points = 10)) throwAtTarget(ThingType.HEAD_SHOT)
        }

        // The barons do not look at their enemy
        Action.BRUIS_ATTACK ->
            if (!claw(sides = 8, points = 10, Sound.CLAW)) throwAtTarget(ThingType.BRUISER_SHOT)

        Action.CYBER_ATTACK -> {
            faceTarget()
            throwAtTarget(ThingType.ROCKET)
        }

        // Those that are only in DOOM II
        Action.BABY_METAL -> walkWith(Sound.BSPWLK)
        Action.BSPI_ATTACK -> {
            faceTarget()
            throwAtTarget(ThingType.BABY_SHOT)
        }

        Action.SKEL_WHOOSH -> raiseFist()
        Action.SKEL_FIST -> {
            faceTarget()
            claw(sides = 10, points = 6, Sound.SKEPCH)
        }

        Action.SKEL_MISSILE -> throwTracer()
        Action.TRACER -> followEnemy()

        Action.FAT_RAISE -> {
            faceTarget()
            cry(Sound.MANATK)
        }

        Action.FAT_ATTACK1 -> throwFan(turn = 2, 0, 2)
        Action.FAT_ATTACK2 -> throwFan(turn = -2, 0, -4)
        Action.FAT_ATTACK3 -> throwFan(turn = 0, -1, 1)

        Action.PAIN_ATTACK -> spitSkull()
        Action.PAIN_DIE -> burstIntoSkulls()

        Action.VILE_CHASE -> chaseOrRaise()
        Action.VILE_START -> cry(Sound.VILATK)
        Action.VILE_TARGET -> lightFire()
        Action.VILE_ATTACK -> blowUpFire()
        Action.START_FIRE -> crackle(Sound.FLAMST)
        Action.FIRE_CRACKLE -> crackle(Sound.FLAME)
        Action.FIRE -> burnBeforeEnemy()

        // The bosses
        Action.BOSS_DEATH -> dieAsBoss()
        Action.KEEN_DIE -> dieAsKeen()
        Action.BRAIN_AWAKE -> world.findCubeTargets()
        Action.BRAIN_SPIT -> throwCube()
        Action.SPAWN_SOUND -> {
            cry(Sound.BOSCUB)
            hatch()
        }

        Action.SPAWN_FLY -> hatch()
        Action.BRAIN_PAIN -> world.onSound(Sound.BOSPN, null)
        Action.BRAIN_SCREAM -> blowUpWall()
        Action.BRAIN_EXPLODE -> blowUpAgain()
        Action.BRAIN_DIE -> world.complete()

        else -> {}
    }
}

/** A_PlayerScream: DOOM II has another one for the worst deaths. */
private val Thing.playerScream: Sound
    get() = if (health < -50 && world.level.name.startsWith("MAP")) Sound.PDIEHI else Sound.PLDETH

/** A_Hoof and A_Metal: the steps of the big ones are heard. */
private fun Thing.walkWith(sound: Sound) {
    cry(sound)
    chase()
}
