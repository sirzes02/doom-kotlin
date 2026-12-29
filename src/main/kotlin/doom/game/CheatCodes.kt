// Ported from linuxdoom-1.10/m_cheat.h and m_cheat.c
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.Key

/** What a cheat does to the game, with what was typed after its word. It returns what to tell the player, if any. */
internal typealias CheatAction = Game.(typed: String) -> String?

/** cheatseq_t: a [word], then as many keys as [parameters], that can be any. The original hides the words a bit. */
internal class CheatCode(private val word: String, private val parameters: Int, val action: CheatAction) {
    private var typed = ""

    /**
     * cht_CheckCheat and cht_GetParam: returns what was typed after the word, or null if something is still missing.
     *
     * A wrong key begins the word again, but that key does not count as the first one: "iiddqd" does nothing.
     */
    fun type(key: Key): String? {
        val isExpected = typed.length >= word.length || key == Key(word[typed.length])
        typed = if (isExpected) typed + key.code.toChar() else ""
        if (typed.length < word.length + parameters) return null

        return typed.drop(word.length).also { typed = "" }
    }
}

/** All the cheats, that listen to the keys at the same time. */
internal class CheatCodes {
    private val codes = mutableListOf<CheatCode>()

    /** Lets a word be followed by its braces, as if it were a function. */
    operator fun String.invoke(parameters: Int = 0, action: CheatAction) {
        codes += CheatCode(word = this, parameters, action)
    }

    /** The part of ST_Responder for each key. */
    fun type(key: Key, game: Game) {
        for (code in codes) {
            val typed = code.type(key) ?: continue
            // It can change the player, and the new one is the one who has to know
            val message = code.action(game, typed)
            if (message != null) game.player.tell(message)
        }
    }
}

internal fun cheatCodes(describe: CheatCodes.() -> Unit): CheatCodes = CheatCodes().apply(describe)
