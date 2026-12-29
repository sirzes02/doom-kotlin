// Ported from linuxdoom-1.10/g_game.c (G_Ticker, G_DoLoadLevel, G_DoReborn, G_DoCompleted, G_WorldDone, G_DoWorldDone)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.math.Random
import doom.play.Command
import doom.play.Exit
import doom.play.Kit
import doom.play.Life
import doom.play.Player
import doom.play.Rules
import doom.play.SoundSource
import doom.play.World
import doom.play.buildLevel
import doom.play.pack
import doom.play.startWorld
import doom.sound.Sound
import doom.sound.Track
import doom.ui.Finale
import doom.ui.Intermission
import doom.ui.chapterAfter
import doom.wad.MapData
import doom.wad.Wad

/** The first hidden map of DOOM II. The German edition does not have it. */
private const val HIDDEN_MAP = "MAP31"

/** A game from its [first] map: one level after another, with their results and the story between them. */
class Game(
    private val wad: Wad,
    first: MapName,
    private val rules: Rules = Rules(),
    /** Only for a game that was saved: what the player had when the level began, and the last random number. */
    kit: Kit = Kit(),
    randomIndex: Int = 0,
    private val textureHeight: (String?) -> Int,
) {
    internal val edition = Edition.of(wad)

    /** It goes on from one level to the next: only a new game starts it again. */
    private val random = Random(randomIndex)

    /** M_Random: for what does not change the game. */
    private val menuRandom = Random()

    var map = first
        private set

    /** S_StartSound: what is heard, and where it comes from. */
    var onSound: (Sound, SoundSource?) -> Unit = { _, _ -> }

    /** S_Start: when another level begins, before anything is heard in it. */
    var onLevelStart: () -> Unit = {}

    /** What idmus asked for, until the level ends. */
    internal var chosenTrack: Track? = null

    /** What has happened in this level, to be able to save the game. */
    var log = LevelLog(first, rules, kit, randomIndex)
        private set

    /** The level that is being played. */
    var world = load(kit)
        private set

    val player: Player
        get() = checkNotNull(world.player) { "$map has no place for the player" }

    /** GS_INTERMISSION: what is seen between two levels, or null while one is played. */
    var intermission: Intermission? = null
        private set

    /** GS_FINALE: a part of the story, or null if none is being told. */
    var finale: Finale? = null
        private set

    /** GS_LEVEL. */
    val isInLevel: Boolean
        get() = intermission == null && finale == null

    /** The music for this moment, or null if it does not have any of its own. */
    val track: Track?
        get() = finale?.track ?: if (intermission != null) edition.intermissionTrack else chosenTrack ?: map.track

    /** The map that comes after this one, and the way that led to it. */
    private var next: MapName? = null
    private var way = Exit.NORMAL

    /** G_Ticker: what ended in the last tic changes before anything moves. */
    fun tick(command: Command) {
        // Dying means losing all that happened in the level
        if (player.life == Life.REBORN) world = load(Kit())
        val story = finale
        when {
            story != null -> if (story.isOver) goOn()
            intermission?.isOver == true -> tellStory()
            intermission == null -> world.exit?.let { finish(it) }
        }

        player.command = command
        finale?.let { return it.tick(command) }
        intermission?.let { return it.tick() }
        log += Step.Order(command)
        world.tick()
    }

    /** The part of ST_Responder for idclev: a new game in another [map]. Tells if there is such a map. */
    internal fun jumpTo(map: MapName): Boolean {
        if (map.toString() !in wad) return false

        random.reset()
        this.map = map
        intermission = null
        finale = null
        world = load(Kit())
        return true
    }

    /** G_DoCompleted: the level is over. After the last one of an episode, nothing is counted. */
    private fun finish(exit: Exit) {
        val map = map
        way = if (isMissingHidden()) Exit.NORMAL else exit
        val next = map.after(way)
        this.next = next

        if (map is MapName.InEpisode) {
            if (next == null) return tellStory()
            if (map.isHidden) player.knowsHidden = true
        }
        intermission = Intermission(world.resultsOf(map, next), player, menuRandom, ::play)
    }

    /** G_WorldDone: some maps have a part of the story after them. In the others, the next one begins. */
    private fun tellStory() {
        val chapter = map.chapterAfter(way) ?: return goOn()
        intermission = null
        finale = Finale(chapter, map, edition, ::play)
    }

    /** What is heard out of a level comes from nowhere. */
    private fun play(sound: Sound) = onSound(sound, null)

    /** G_DoWorldDone: goes to the next map. The last one has a story that does not end, so there is always one. */
    private fun goOn() {
        val next = checkNotNull(next) { "nothing comes after $map" }
        intermission = null
        finale = null

        // Who leaves dead starts the next level from nothing
        val kit = if (player.life == Life.ALIVE) player.pack() else Kit()
        map = next
        world = load(kit)
    }

    /** The part of G_SecretExitLevel for a DOOM II without its hidden maps. */
    private fun isMissingHidden(): Boolean = map is MapName.Numbered && wad.find(HIDDEN_MAP) == null

    /** G_DoLoadLevel. */
    private fun load(kit: Kit): World {
        onLevelStart()
        chosenTrack = null
        log = LevelLog(map, rules, kit, random.index)

        val level = buildLevel(MapData.read(wad, map.toString()))
        return startWorld(level, textureHeight, random, kit, rules).also { world ->
            world.onSound = { sound, source -> onSound(sound, source) }
        }
    }
}
