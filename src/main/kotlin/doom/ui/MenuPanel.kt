// Ported from linuxdoom-1.10/m_menu.c (M_Responder, M_StartControlPanel, M_SetupNextMenu, M_StartMessage...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.Event
import doom.app.Key
import doom.sound.Sound

/** What answers a question. The original also takes the space for a no. */
private val YES = Key('y')
private val ANSWERS = setOf(YES, Key('n'), Key(' '), Key.ESCAPE)

/** SAVESTRINGSIZE: what fits in the name of a saved game. The original also measures it, letter by letter. */
private const val LONGEST_TEXT = 23

/** What can be written: all that has a picture. */
private val WRITABLE = ' '..'_'

/** The menus while they are used: which one is open, and what it asks. */
@MenuDsl
class MenuPanel(private val main: Menu, private val shortcuts: Map<Key, Shortcut>) {
    /** A text that waits for a key. If it is a question, [onYes] is what comes after a yes. */
    class Message(val text: String, internal val onYes: (() -> Unit)?)

    /** saveStringEnter: a [text] that is being written in the chosen item. What comes [then] is only for the enter. */
    class Writing(text: String, internal val then: (String) -> Unit) {
        var text = text
            internal set
    }

    /** S_StartSound. */
    var onSound: (Sound) -> Unit = {}

    /** From the main menu to the one that is open. In the original each menu knows which one is before it. */
    private val path = ArrayDeque<Menu>()

    /** currentMenu, or null if they are closed. */
    val current: Menu?
        get() = path.lastOrNull()

    var message: Message? = null
        private set

    var writing: Writing? = null
        private set

    /** menuactive. */
    val isOpen: Boolean
        get() = current != null || message != null

    /** M_StartControlPanel. */
    fun open() {
        if (!isOpen) path += main
    }

    /** M_SetupNextMenu. */
    fun open(menu: Menu) {
        if (path.isEmpty()) path += main
        path += menu
    }

    /** Back to the main menu, from wherever it is. */
    fun goHome() {
        path.clear()
        path += main
    }

    /** M_ClearMenus. */
    fun close() {
        path.clear()
        writing = null
    }

    /** M_SaveSelect: lets the player change a [text], and then does something with it, if there is any left. */
    fun write(text: String, then: (String) -> Unit) {
        writing = Writing(text, then)
    }

    /** M_StartMessage: shows a [text] until a key is pressed. */
    fun tell(text: String) {
        message = Message(text, onYes = null)
    }

    /** M_StartMessage: does something, but only if the answer is yes. */
    fun ask(text: String, onYes: () -> Unit) {
        message = Message(text, onYes)
    }

    /** M_Responder: tells if the event was for the menus. If not, it is for the game. */
    fun handle(event: Event): Boolean {
        val key = (event as? Event.KeyDown)?.key ?: return false
        val question = message
        val menu = current

        val writing = writing

        return when {
            writing != null -> type(writing, key)
            question != null -> answer(question, key)
            menu != null -> choose(menu, key)
            else -> callUp(key)
        }
    }

    /** The part of M_Responder for the name of a saved game: all the keys are for it. */
    private fun type(writing: Writing, key: Key): Boolean {
        when (key) {
            Key.BACKSPACE -> writing.text = writing.text.dropLast(1)
            Key.ESCAPE -> this.writing = null
            Key.ENTER -> {
                this.writing = null
                if (writing.text.isNotEmpty()) writing.then(writing.text)
            }

            else -> {
                val letter = key.code.toChar().uppercaseChar()
                if (letter in WRITABLE && writing.text.length < LONGEST_TEXT) writing.text += letter
            }
        }
        return true
    }

    /** Whatever the answer is, all the menus are closed. */
    private fun answer(question: Message, key: Key): Boolean {
        if (question.onYes != null && key !in ANSWERS) return false

        message = null
        if (key == YES) question.onYes?.invoke()
        close()
        onSound(Sound.SWTCHX)
        return true
    }

    /** The keys while a [menu] is open. */
    private fun choose(menu: Menu, key: Key): Boolean {
        when (key) {
            Key.UP -> move(menu, step = -1)
            Key.DOWN -> move(menu, step = 1)
            Key.LEFT -> change(menu, step = -1)
            Key.RIGHT -> change(menu, step = 1)

            Key.ENTER -> {
                change(menu, step = 1)
                menu.chosen.action?.let { act ->
                    act()
                    onSound(Sound.PISTOL)
                }
            }

            Key.ESCAPE -> {
                close()
                onSound(Sound.SWTCHX)
            }

            Key.BACKSPACE ->
                if (path.size > 1) {
                    path.removeLast()
                    onSound(Sound.SWTCHN)
                }

            else -> {
                if (!menu.jumpTo(key)) return false
                onSound(Sound.PSTOP)
            }
        }
        return true
    }

    private fun move(menu: Menu, step: Int) {
        menu.move(step)
        onSound(Sound.PSTOP)
    }

    /** Only some items have a value. */
    private fun change(menu: Menu, step: Int) {
        val change = menu.chosen.change ?: return
        change(step)
        onSound(Sound.STNMOV)
    }

    /** The keys while they are closed. */
    private fun callUp(key: Key): Boolean {
        if (key == Key.ESCAPE) {
            open()
            onSound(Sound.SWTCHN)
            return true
        }

        val shortcut = shortcuts[key]?.takeIf { it.isFree() } ?: return false
        shortcut.sound?.let(onSound)
        shortcut.action(this)
        return true
    }
}
