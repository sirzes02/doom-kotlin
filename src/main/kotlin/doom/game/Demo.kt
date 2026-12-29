// Ported from linuxdoom-1.10/g_game.c (G_DoPlayDemo, G_ReadDemoTiccmd, G_BeginRecording, G_WriteDemoTiccmd) and
// d_event.h (buttoncode_t)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.VERSION
import doom.play.Command
import doom.play.Rules
import doom.play.Skill
import doom.play.Weapon
import doom.wad.Lump
import java.nio.ByteBuffer

/** The demos of the WAD were recorded with a version before the last one, that plays the same. */
private val VERSIONS = VERSION - 1..VERSION

/** The players that a demo can have. */
private const val MAX_PLAYERS = 4

/** DEMOMARKER: there are no more tics. */
private const val END: Byte = -128

/** The bits of the buttons. */
private const val SHOOT = 1
private const val USE = 2
private const val CHANGE = 4
private const val WEAPON_SHIFT = 3
private const val WEAPON_MASK = 7
private const val SPECIAL = 128

/** A recorded game: not what was seen, but what the player ordered in each tic. */
class Demo(val map: MapName, val rules: Rules, val commands: List<Command>) {
    /** G_BeginRecording, and G_WriteDemoTiccmd for each command: the demo as [read] expects it. */
    fun toBytes(): ByteArray {
        val [episode, number] =
            when (map) {
                is MapName.InEpisode -> map.episode to map.number
                is MapName.Numbered -> 1 to map.number
            }
        // No deathmatch, and only the first player, who is the one who looks
        val header =
            listOf(VERSION, rules.skill.ordinal, episode, number, 0) +
                listOf(rules.hasReturns, rules.isFast, !rules.hasMonsters).map { if (it) 1 else 0 } +
                listOf(0, 1, 0, 0, 0)
        val body = commands.flatMap { listOf(it.forward, it.side, it.turn shr 8, buttonsOf(it)) }

        return (header + body).map { it.toByte() }.toByteArray() + END
    }

    companion object {
        /** Reads a demo, or returns null if this port cannot play it as it was. */
        fun read(lump: Lump, edition: Edition): Demo? {
            val data = lump.data()
            if (data.unsignedByte() !in VERSIONS) return null

            val skill = Skill.entries.getOrNull(data.unsignedByte()) ?: return null
            val episode = data.unsignedByte()
            val number = data.unsignedByte()
            val isDeathmatch = data.boolean()
            // The arguments are read in this order, that is not that of the class
            val rules =
                Rules(
                    skill,
                    wantsReturns = data.boolean(),
                    wantsSpeed = data.boolean(),
                    hasMonsters = !data.boolean(),
                )
            // The number of the player who looks
            data.get()
            val players = List(MAX_PLAYERS) { data.boolean() }.count { it }
            if (isDeathmatch || players != 1) return null

            val map =
                if (edition == Edition.COMMERCIAL) MapName.Numbered(number) else MapName.InEpisode(episode, number)
            return Demo(map, rules, data.readCommands())
        }
    }
}

/**
 * A command as a demo keeps it: with less detail in the turns. Who records a demo has to play with these, so that later
 * it goes to the same places.
 */
internal fun Command.asRecorded(): Command = copy(turn = ((turn + 128) shr 8).toByte() * 256)

private fun buttonsOf(command: Command): Int {
    val shoot = if (command.isShooting) SHOOT else 0
    val use = if (command.isUsing) USE else 0
    return shoot or use or (command.weapon?.let { CHANGE or (it.ordinal shl WEAPON_SHIFT) } ?: 0)
}

private fun ByteBuffer.unsignedByte(): Int = get().toUByte().toInt()

private fun ByteBuffer.boolean(): Boolean = unsignedByte() != 0

private fun ByteBuffer.readCommands(): List<Command> =
    generateSequence { if (get(position()) == END) null else readCommand() }.toList()

/** G_ReadDemoTiccmd: four bytes for each tic. The first three have a sign. */
private fun ByteBuffer.readCommand(): Command {
    val forward = get().toInt()
    val side = get().toInt()
    val turn = get().toInt() shl 8
    // The special ones, to pause and to save, have no other buttons
    val buttons = unsignedByte().takeIf { it and SPECIAL == 0 } ?: 0

    return Command(
        forward,
        side,
        turn,
        isShooting = buttons and SHOOT != 0,
        isUsing = buttons and USE != 0,
        weapon = if (buttons and CHANGE != 0) Weapon.entries[buttons shr WEAPON_SHIFT and WEAPON_MASK] else null,
    )
}
