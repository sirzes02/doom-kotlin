// Ported from linuxdoom-1.10/d_think.h and p_tick.c (P_AddThinker, P_RemoveThinker, P_RunThinkers)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

/** thinker_t: something that does its part in each tic, such as a monster, a door or a light. */
abstract class Thinker {
    var isRemoved = false
        private set

    abstract fun think()

    /** P_RemoveThinker: it leaves the list later, when nobody is going through it. */
    open fun remove() {
        isRemoved = true
    }
}

/** All that thinks in a level, in the order in which it came. */
class Thinkers : Iterable<Thinker> {
    private val all = mutableListOf<Thinker>()

    operator fun plusAssign(thinker: Thinker) {
        all += thinker
    }

    /** Goes through those that are not removed. The ones that come meanwhile are also visited, as in the original. */
    override fun iterator(): Iterator<Thinker> =
        object : Iterator<Thinker> {
            private var index = 0

            override fun hasNext(): Boolean {
                while (index < all.size && all[index].isRemoved) index++
                return index < all.size
            }

            override fun next(): Thinker {
                if (!hasNext()) throw NoSuchElementException()
                return all[index++]
            }
        }

    /** P_RunThinkers. */
    fun run() {
        for (thinker in this) thinker.think()
        all.removeAll { it.isRemoved }
    }
}
