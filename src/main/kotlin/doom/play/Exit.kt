// Ported from linuxdoom-1.10/g_game.c (secretexit)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** The two ways to leave a level. */
enum class Exit {
    NORMAL,

    /** The one that leads to a hidden level. */
    SECRET,
}
