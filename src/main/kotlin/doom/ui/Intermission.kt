// Ported from linuxdoom-1.10/wi_stuff.c (WI_Ticker, WI_updateStats, WI_updateShowNextLoc, WI_updateNoState...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.TicClock.Companion.TICS_PER_SECOND
import doom.game.MapName
import doom.game.Results
import doom.math.Random
import doom.play.Player
import doom.sound.Sound

/** What the numbers go up in each tic: 2 of each 100, or 3 seconds. */
private const val PERCENT_STEP = 2
private const val SECONDS_STEP = 3

/** While a number goes up, there is a shot every few tics. */
private const val SHOT_TICS = 4

/** cnt_pause: before each number. */
private const val PAUSE_TICS = TICS_PER_SECOND

/** SHOWNEXTLOCDELAY: how long the place of the next level is seen. */
private const val NEXT_TICS = 4 * TICS_PER_SECOND

/** The pointer of that place blinks: of each 32 tics, it is seen for 20. */
private const val BLINK_TICS = 32
private const val POINTER_TICS = 20

/** The tics of NoState: a moment more before the level begins. */
private const val LAST_TICS = 10

/** cnt_kills, cnt_time...: a number that goes up until its [end]. */
class Tally(private val end: Int, private val step: Int) {
    /** What is seen of it, or null if its turn has not come. */
    var value: Int? = null
        private set

    val isDone: Boolean
        get() = value == end

    internal fun advance() {
        value = minOf((value ?: -1) + step, end)
    }

    internal fun finish() {
        value = end
    }
}

/** What is seen between two levels: the [results] of the last one, and where the next one is. */
class Intermission(
    val results: Results,
    private val player: Player,
    private val random: Random = Random(),
    private val onSound: (Sound) -> Unit = {},
) {
    val kills = Tally(results.kills, PERCENT_STEP)
    val items = Tally(results.items, PERCENT_STEP)
    val secrets = Tally(results.secrets, PERCENT_STEP)
    val seconds = Tally(results.seconds, SECONDS_STEP)
    val par = Tally(results.par ?: 0, SECONDS_STEP)

    /** In the order in which they are counted. The last two go at the same time. */
    private val turns = listOf(listOf(kills), listOf(items), listOf(secrets), listOf(seconds, par))

    /** If the results have already given way to the next level. */
    var isShowingNext = false
        private set

    /** snl_pointeron. */
    var isPointerOn = false
        private set

    /** If it is time for the next level. */
    var isOver = false
        private set

    /** bcnt. */
    private var time = 0

    /** If a key was pressed in this tic, to go faster. */
    private var isInHurry = false

    private var animations = startAnimations()

    /** WI_drawAnimatedBack: what moves over the map, as it is now. */
    val decorations: List<Decoration>
        get() = animations.mapNotNull { it.at(time) }

    /** All that happens, from the beginning to the end. It stops in each [yield], until the next tic. */
    private val script = iterator {
        for (tic in counting()) {
            if (isInHurry) {
                turns.flatten().forEach(Tally::finish)
                onSound(Sound.BAREXP)
                yield(Unit)
                break
            }
            yield(Unit)
        }
        while (!isInHurry) yield(Unit)

        onSound(Sound.SGCOCK)
        isShowingNext = true
        // Those of DOOM II have no map
        if (results.map is MapName.InEpisode) blinkPointer()
        repeat(LAST_TICS) { yield(Unit) }
    }

    /** WI_updateStats: one number after another, with a pause before each one and another at the end. */
    private fun counting(): Sequence<Unit> = sequence {
        for (tallies in turns) {
            repeat(PAUSE_TICS) { yield(Unit) }
            do {
                if (time % SHOT_TICS == 0) onSound(Sound.PISTOL)
                tallies.forEach(Tally::advance)
                val isDone = tallies.all(Tally::isDone)
                if (isDone) onSound(Sound.BAREXP)
                yield(Unit)
            } while (!isDone)
        }
        repeat(PAUSE_TICS) { yield(Unit) }
    }

    /** WI_initShowNextLoc and WI_updateShowNextLoc. */
    private suspend fun SequenceScope<Unit>.blinkPointer() {
        animations = startAnimations()
        for (left in NEXT_TICS downTo 1) {
            isPointerOn = left % BLINK_TICS < POINTER_TICS
            yield(Unit)
            if (isInHurry) break
        }
        isPointerOn = true
    }

    /** WI_Ticker: goes on with the script until it stops again. */
    fun tick() {
        time++
        isInHurry = player.pressesAgain()
        // To know if there is more, the script has to go on: next only takes what it left
        if (script.hasNext()) script.next() else isOver = true
    }

    /** WI_initAnimatedBack: they do not begin all at once. */
    private fun startAnimations(): List<Running> {
        val all = (results.map as? MapName.InEpisode)?.worldMap?.animations.orEmpty()
        val next = (results.next as? MapName.InEpisode)?.number

        return all
            .filter { it.next == null || (it.next == next && (isShowingNext || !it.isLate)) }
            .map { Running(it, start = time + 1 + if (it.next == null) random.next() % it.tics else 0) }
    }

    /** An animation that is not seen until its [start]. */
    private class Running(private val animation: Animation, private val start: Int) {
        /** WI_updateAnimatedBack, without having to do it in each tic. */
        fun at(time: Int): Decoration? {
            if (time < start) return null

            val turn = (time - start) / animation.tics
            val pictures = animation.pictures
            val index = if (animation.next == null) turn % pictures.size else minOf(turn, pictures.lastIndex)
            return Decoration(pictures[index], animation.x, animation.y)
        }
    }
}
