// Instead of linuxdoom-1.10/p_saveg.c, with g_game.c (G_DoSaveGame, G_DoLoadGame)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.play.Ammo
import doom.play.Armor
import doom.play.Cheat
import doom.play.Command
import doom.play.Kit
import doom.play.Rules
import doom.play.Skill
import doom.play.Weapon
import doom.wad.Wad
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** How each file begins. The number changes if what comes after it does. */
private const val MARK = "DOOM in Kotlin, saved game 1"

/** The bits of the first byte of each step. */
private const val SHOOT = 1
private const val USE = 2
private const val CHANGE = 4
private const val CHEAT = 8

/** What is looked at to know if a game that is played again has gone where it had to. */
internal data class Checkpoint(val time: Int, val x: Int, val y: Int, val health: Int, val randomIndex: Int) {
    companion object {
        fun of(game: Game): Checkpoint {
            val thing = game.player.thing
            return Checkpoint(game.world.time, thing.x.bits, thing.y.bits, thing.health, game.world.random.index)
        }
    }
}

/**
 * A game to go on with another day.
 *
 * The original writes in the file how everything is: each thing, each sector, each door that moves. But it leaves some
 * things out, such as whom each monster was after. Here what is written is what the player did since the level began,
 * and to load it is to do it again without drawing it, that takes a moment: see docs/adr/0002.
 */
class SavedGame internal constructor(
    val description: String,
    private val log: LevelLog,
    private val checkpoint: Checkpoint,
) {
    constructor(description: String, game: Game) : this(description, game.log, Checkpoint.of(game))

    /** Plays it until where it was, or returns null if with this [wad] it does not get there. */
    fun resume(wad: Wad, textureHeight: (String?) -> Int): Game? {
        if (log.map.toString() !in wad) return null

        val game = Game(wad, log.map, log.rules, log.kit, log.randomIndex, textureHeight)
        val cheats = doomCheats()
        for (step in log.steps) {
            when (step) {
                is Step.Order -> game.tick(step.command)
                is Step.Cheat -> cheats.run(step.typed, game)
            }
        }
        return game.takeIf { Checkpoint.of(it) == checkpoint }
    }

    /** What is not the description is compressed: most of the steps are the same as the last one. */
    fun write(output: OutputStream) {
        DataOutputStream(output).run {
            writeUTF(MARK)
            writeUTF(description)
            flush()
        }
        val zip = GZIPOutputStream(output)
        DataOutputStream(zip).run {
            writeLog(log)
            with(checkpoint) { for (number in listOf(time, x, y, health, randomIndex)) writeInt(number) }
            flush()
        }
        zip.finish()
    }

    companion object {
        /** Reads only the beginning, for the menus. It has to be a file of this program. */
        fun readDescription(input: InputStream): String {
            val data = DataInputStream(input)
            if (data.readUTF() != MARK) throw IOException("not a saved game of this version")
            return data.readUTF()
        }

        /** Throws an [IOException] if there is anything wrong in the file. */
        fun read(input: InputStream): SavedGame {
            val description = readDescription(input)
            return DataInputStream(GZIPInputStream(input).buffered()).run {
                SavedGame(description, readLog(), Checkpoint(readInt(), readInt(), readInt(), readInt(), readInt()))
            }
        }
    }
}

private fun DataOutputStream.writeLog(log: LevelLog) {
    writeUTF(log.map.toString())
    writeInt(log.randomIndex)
    writeRules(log.rules)
    writeKit(log.kit)
    writeInt(log.steps.size)
    for (step in log.steps) writeStep(step)
}

private fun DataInputStream.readLog(): LevelLog {
    val map = MapName.parse(readUTF()) ?: throw IOException("not the name of a map")
    // The arguments are read in this order
    return LevelLog(
        map,
        randomIndex = readInt().also { if (it !in 0..255) throw IOException("not a random number: $it") },
        rules = readRules(),
        kit = readKit(),
        steps = List(readInt().coerceAtLeast(0)) { readStep() },
    )
}

private fun DataOutputStream.writeRules(rules: Rules) {
    writeByte(rules.skill.ordinal)
    writeBoolean(rules.hasMonsters)
    // In a nightmare these two are always true, and it does not matter who wanted it
    writeBoolean(rules.isFast)
    writeBoolean(rules.hasReturns)
}

private fun DataInputStream.readRules() =
    Rules(readEntry<Skill>(), hasMonsters = readBoolean(), wantsSpeed = readBoolean(), wantsReturns = readBoolean())

private fun DataOutputStream.writeKit(kit: Kit) {
    writeInt(kit.health)
    writeInt(kit.armor)
    writeByte(kit.armorKind.ordinal)
    writeEntries(kit.weapons)
    writeByte(kit.weapon.ordinal)
    for (ammo in Ammo.entries) writeInt(kit.ammo[ammo] ?: 0)
    writeBoolean(kit.hasBackpack)
    writeEntries(kit.cheats)
    writeBoolean(kit.knowsHidden)
    writeBoolean(kit.wasShooting)
    writeBoolean(kit.wasUsing)
}

private fun DataInputStream.readKit() =
    Kit(
        health = readInt(),
        armor = readInt(),
        armorKind = readEntry<Armor.Kind>(),
        weapons = readEntries<Weapon>(),
        weapon = readEntry<Weapon>(),
        ammo = Ammo.entries.associateWith { readInt() },
        hasBackpack = readBoolean(),
        cheats = readEntries<Cheat>(),
        knowsHidden = readBoolean(),
        wasShooting = readBoolean(),
        wasUsing = readBoolean(),
    )

private fun DataOutputStream.writeStep(step: Step) {
    when (step) {
        is Step.Cheat -> {
            writeByte(CHEAT)
            writeUTF(step.typed)
        }

        is Step.Order -> {
            val command = step.command
            val weapon = command.weapon
            val shoot = if (command.isShooting) SHOOT else 0
            val use = if (command.isUsing) USE else 0
            writeByte(shoot or use or if (weapon != null) CHANGE else 0)
            writeByte(command.forward)
            writeByte(command.side)
            writeShort(command.turn)
            weapon?.let { writeByte(it.ordinal) }
        }
    }
}

private fun DataInputStream.readStep(): Step {
    val bits = readUnsignedByte()
    if (bits == CHEAT) return Step.Cheat(readUTF())

    return Step.Order(
        Command(
            forward = readByte().toInt(),
            side = readByte().toInt(),
            turn = readShort().toInt(),
            isShooting = bits and SHOOT != 0,
            isUsing = bits and USE != 0,
            weapon = if (bits and CHANGE != 0) readEntry<Weapon>() else null,
        )
    )
}

/** A set of an enum is a bit for each one. */
private fun DataOutputStream.writeEntries(entries: Set<Enum<*>>) = writeInt(entries.sumOf { 1 shl it.ordinal })

private inline fun <reified T : Enum<T>> DataInputStream.readEntries(): Set<T> {
    val bits = readInt()
    return enumValues<T>().filter { bits and (1 shl it.ordinal) != 0 }.toSet()
}

private inline fun <reified T : Enum<T>> DataInputStream.readEntry(): T {
    val number = readUnsignedByte()
    return enumValues<T>().getOrNull(number) ?: throw IOException("there is no ${T::class.simpleName} number $number")
}
