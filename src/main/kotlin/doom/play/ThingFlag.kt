// Ported from linuxdoom-1.10/p_mobj.h (mobjflag_t)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import kotlin.reflect.KProperty

/** What makes a thing different from the others. The original has here the color of a player too. */
enum class ThingFlag {
    /** It is picked up when it is touched. */
    SPECIAL,

    /** Nothing goes through it. */
    SOLID,

    /** It can be hit. */
    SHOOTABLE,

    /** It is not in the list of its sector, so it is not seen. */
    NO_SECTOR,

    /** It is not in the block map, so nothing touches it. */
    NO_BLOCK_MAP,

    /** It does not move when it hears something, only when it sees an enemy. */
    AMBUSH,

    /** It has just been hit, and will try to attack back. */
    JUST_HIT,

    /** It has just attacked, and will take a step before the next time. */
    JUST_ATTACKED,

    /** It begins hanging from the ceiling, and not on the floor. */
    SPAWN_CEILING,

    /** It does not fall. */
    NO_GRAVITY,

    /** It can walk over a high edge. */
    DROP_OFF,

    /** It picks up items. */
    PICKUP,

    /** It goes through everything. */
    NO_CLIP,

    /** It slides along the walls. */
    SLIDE,

    /** It can move up and down, as those who fly. */
    FLOAT,

    /** It crosses lines without looking at their heights. */
    TELEPORT,

    /** It explodes when it hits something. */
    MISSILE,

    /** A monster left it, so it has less ammunition. */
    DROPPED,

    /** It is seen as a shadow, and is harder to aim at. */
    SHADOW,

    /** It does not bleed when it is hit. */
    NO_BLOOD,

    /** It is dead, and slides on after the edges of the steps. */
    CORPSE,

    /** It is moving to the height of its enemy. */
    IN_FLOAT,

    /** It counts for the kills of the level. */
    COUNT_KILL,

    /** It counts for the items of the level. */
    COUNT_ITEM,

    /** A skull that is flying to its enemy. */
    SKULL_FLY,

    /** It does not appear in the deathmatch: the keys. */
    NOT_DEATHMATCH,
}

/** With these two, a flag can be the delegate of a property: `var Thing.isGhost by ThingFlag.NO_CLIP`. */
operator fun ThingFlag.getValue(thing: Thing, property: KProperty<*>): Boolean = this in thing.flags

operator fun ThingFlag.setValue(thing: Thing, property: KProperty<*>, value: Boolean) {
    if (value) thing.flags += this else thing.flags -= this
}

/** It goes through the walls: the cheat of the original, until there are cheats. */
var Thing.isGhost: Boolean by ThingFlag.NO_CLIP
