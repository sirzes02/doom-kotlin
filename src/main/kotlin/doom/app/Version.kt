// Ported from linuxdoom-1.10/doomdef.h (VERSION) and d_main.c (the startup banner)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.app

/** The version of the game the port is based on. linuxdoom-1.10/doomdef.h: `enum { VERSION = 110 };` */
const val VERSION = 110

/** "1.10", as D_DoomMain prints it in the startup banner. */
fun versionText(): String = "${VERSION / 100}.${VERSION % 100}"
