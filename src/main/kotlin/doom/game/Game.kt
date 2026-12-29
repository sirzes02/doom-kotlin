// Ported from linuxdoom-1.10/g_game.c (G_Ticker, G_DoLoadLevel, G_DoReborn, G_DoCompleted, G_DoWorldDone)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.math.Random
import doom.play.Command
import doom.play.Exit
import doom.play.Kit
import doom.play.Life
import doom.play.Player
import doom.play.Rules
import doom.play.World
import doom.play.buildLevel
import doom.play.pack
import doom.play.startWorld
import doom.wad.MapData
import doom.wad.Wad

/** The first hidden map of DOOM II. The German edition does not have it. */
private const val HIDDEN_MAP = "MAP31"

/** A game from its [first] map: one level after another, until the last one or until nobody plays any more. */
class Game(
    private val wad: Wad,
    first: MapName,
    private val rules: Rules = Rules(),
    private val textureHeight: (String?) -> Int,
) {
    internal val edition = Edition.of(wad)

    /** It goes on from one level to the next: only a new game starts it again. */
    private val random = Random()

    var map = first
        private set

    /** The level that is being played. */
    var world = load(Kit())
        private set

    /** ga_victory: the last map is over. */
    var isWon = false
        private set

    val player: Player
        get() = checkNotNull(world.player) { "$map has no place for the player" }

    /** G_Ticker: what ended in the last tic changes before anything moves. */
    fun tick(command: Command) {
        // Dying means losing all that happened in the level
        if (player.life == Life.REBORN) world = load(Kit())
        world.exit?.let { leaveBy(it) }
        if (isWon) return

        player.command = command
        world.tick()
    }

    /** The part of ST_Responder for idclev: a new game in another [map]. Tells if there is such a map. */
    internal fun jumpTo(map: MapName): Boolean {
        if (map.toString() !in wad) return false

        random.reset()
        this.map = map
        world = load(Kit())
        return true
    }

    /** G_DoCompleted and G_DoWorldDone: goes to the next map. What is counted between both is not here yet. */
    private fun leaveBy(exit: Exit) {
        // Who leaves dead starts the next level from nothing
        val kit = if (player.life == Life.ALIVE) player.pack() else Kit()
        val next = map.after(if (isMissingHidden()) Exit.NORMAL else exit)

        if (next == null) {
            isWon = true
            return
        }
        map = next
        world = load(kit)
    }

    /** The part of G_SecretExitLevel for a DOOM II without its hidden maps. */
    private fun isMissingHidden(): Boolean = map is MapName.Numbered && wad.find(HIDDEN_MAP) == null

    /** G_DoLoadLevel. */
    private fun load(kit: Kit): World =
        startWorld(buildLevel(MapData.read(wad, map.toString())), textureHeight, random, kit, rules)
}
