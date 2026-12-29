// Ported from linuxdoom-1.10/m_menu.c (M_Responder, M_StartControlPanel, M_SetupNextMenu, M_StartMessage...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.Event
import doom.app.Key
import doom.sound.Sound

/** What answers a question. The original also takes the space for a no. */
private val YES = Key('y')
private val ANSWERS = setOf(YES, Key('n'), Key(' '), Key.ESCAPE)

/** The menus while they are used: which one is open, and what it asks. */
@MenuDsl
class MenuPanel(private val main: Menu, private val shortcuts: Map<Key, MenuAction>) {
    /** A text that waits for a key. If it is a question, [onYes] is what comes after a yes. */
    class Message(val text: String, internal val onYes: (() -> Unit)?)

    /** S_StartSound. */
    var onSound: (Sound) -> Unit = {}

    /** From the main menu to the one that is open. In the original each menu knows which one is before it. */
    private val path = ArrayDeque<Menu>()

    /** currentMenu, or null if they are closed. */
    val current: Menu?
        get() = path.lastOrNull()

    var message: Message? = null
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
    fun close() = path.clear()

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

        return when {
            question != null -> answer(question, key)
            menu != null -> choose(menu, key)
            else -> callUp(key)
        }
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
            // They are for the items that have a value
            Key.LEFT, Key.RIGHT -> {}

            Key.ENTER ->
                menu.chosen.action?.let { act ->
                    act()
                    onSound(Sound.PISTOL)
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

    /** The keys while they are closed. */
    private fun callUp(key: Key): Boolean {
        val act: MenuAction = shortcuts[key] ?: if (key == Key.ESCAPE) ({ open() }) else return false
        onSound(Sound.SWTCHN)
        act()
        return true
    }
}
