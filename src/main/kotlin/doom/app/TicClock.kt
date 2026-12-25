// Ported from linuxdoom-1.10/i_system.c (I_GetTime)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.app

/** Counts the tics of the game, 35 per second, since the clock was made. */
class TicClock(private val nanoTime: () -> Long = System::nanoTime) {
    private val start = nanoTime()

    fun tics(): Int = ((nanoTime() - start) * TICS_PER_SECOND / 1_000_000_000).toInt()

    companion object {
        const val TICS_PER_SECOND = 35
    }
}
