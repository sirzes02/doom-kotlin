// Ported from linuxdoom-1.10/info.c (mobjinfo and states)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** How the things of the shareware maps look, by their type. Only until info.c is ported, which has all of them. */
internal val LOOKS: Map<Int, Look> =
    mapOf(
        // Monsters
        9 to Look("SPOSA"),
        58 to Look("SARGA"),
        3001 to Look("TROOA"),
        3002 to Look("SARGA"),
        3003 to Look("BOSSA"),
        3004 to Look("POSSA"),
        // Weapons and ammunition
        2001 to Look("SHOTA"),
        2002 to Look("MGUNA"),
        2003 to Look("LAUNA"),
        2005 to Look("CSAWA"),
        2007 to Look("CLIPA"),
        2008 to Look("SHELA"),
        2010 to Look("ROCKA"),
        2046 to Look("BROKA"),
        2048 to Look("AMMOA"),
        2049 to Look("SBOXA"),
        // Keys and items
        5 to Look("BKEYA"),
        6 to Look("YKEYA"),
        13 to Look("RKEYA"),
        8 to Look("BPAKA"),
        2011 to Look("STIMA"),
        2012 to Look("MEDIA"),
        2013 to Look("SOULA", isBright = true),
        2014 to Look("BON1A"),
        2015 to Look("BON2A"),
        2018 to Look("ARM1A"),
        2019 to Look("ARM2A"),
        2024 to Look("PINSA", isBright = true),
        2025 to Look("SUITA", isBright = true),
        2026 to Look("PMAPA", isBright = true),
        2045 to Look("PVISA", isBright = true),
        // Decoration
        10 to Look("PLAYW"),
        12 to Look("PLAYW"),
        15 to Look("PLAYN"),
        24 to Look("POL5A"),
        34 to Look("CANDA", isBright = true),
        35 to Look("CBRAA", isBright = true),
        46 to Look("TREDA", isBright = true),
        48 to Look("ELECA"),
        2028 to Look("COLUA", isBright = true),
        2035 to Look("BAR1A"),
    )
