// Ported from linuxdoom-1.10/m_menu.c (menuitem_t, menu_t)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.Key
import doom.sound.Sound

/** What an item does when it is chosen, with the panel at hand to open another menu or to ask something. */
typealias MenuAction = MenuPanel.() -> Unit

/** What is seen of a value in a menu. It is asked each time that the menu is drawn. */
sealed interface Readout {
    /** One of several pictures, [x] pixels after the beginning of its item. */
    data class Word(val picture: String, val x: Int) : Readout

    /** M_DrawThermo: a bar under the item, with a mark in one of its [width] places. */
    data class Gauge(val width: Int, val mark: Int) : Readout

    /** M_DrawSaveLoadBorder: a text in a box. */
    data class Box(val text: String) : Readout
}

/**
 * menuitem_t. Without a [picture] it is not seen, and without an [action] nothing happens.
 *
 * One that has a [change] is a value that goes up and down with the arrows, a step of 1 or of -1.
 */
class MenuItem(
    val picture: String?,
    val key: Key?,
    val action: MenuAction?,
    val change: ((step: Int) -> Unit)? = null,
    val readout: (() -> Readout)? = null,
    /** If the skull never stops here. */
    val isGap: Boolean = false,
)

/** A picture that is always in the same place, such as the title of a menu. */
class Decoration(val picture: String, val x: Int, val y: Int)

/** menu_t: the [items] go down from ([x], [y]). */
class Menu(val x: Int, val y: Int, val decorations: List<Decoration>, val items: List<MenuItem>, firstItem: Int) {
    /** itemOn and lastOn: where the skull is. Each menu remembers its own. */
    var cursor = firstItem
        private set

    val chosen: MenuItem
        get() = items[cursor]

    /** After the last item comes the first one, and the other way around. */
    internal fun move(step: Int) {
        do cursor = (cursor + step).mod(items.size) while (chosen.isGap)
    }

    /** Goes to the next item with that [key], if there is one. */
    internal fun jumpTo(key: Key): Boolean {
        cursor = (1..items.size).map { (cursor + it) % items.size }.find { items[it].key == key } ?: return false
        return true
    }
}

/** What a key does while there is no menu, and how it sounds. */
class Shortcut(val sound: Sound?, val isFree: () -> Boolean, val action: MenuAction)

/** What describes the menus. Inside one of these, those that are around cannot be used by mistake. */
@DslMarker
annotation class MenuDsl

/** What can be written between the braces of a [menu]. */
@MenuDsl
class MenuBuilder {
    private val decorations = mutableListOf<Decoration>()
    private val items = mutableListOf<MenuItem>()

    fun decoration(picture: String, x: Int, y: Int) {
        decorations += Decoration(picture, x, y)
    }

    fun item(picture: String? = null, key: Char? = null, action: MenuAction? = null) {
        items += MenuItem(picture, key?.let { Key(it) }, action)
    }

    /** An item with one of two words after it, [x] pixels from its beginning. */
    fun choice(picture: String, key: Char, x: Int, word: () -> String, action: MenuAction? = null) {
        items += MenuItem(picture, Key(key), action, readout = { Readout.Word(word(), x) })
    }

    /** A value from 0 to [width] - 1, that is seen under its item. */
    fun gauge(picture: String, key: Char, width: Int, value: () -> Int, change: (step: Int) -> Unit) {
        items += MenuItem(picture, Key(key), action = null, change, readout = { Readout.Gauge(width, value()) })
        items += MenuItem(picture = null, key = null, action = null, isGap = true)
    }

    /** A text in a box. */
    fun box(key: Char, text: () -> String, action: MenuAction) {
        items += MenuItem(picture = null, Key(key), action, readout = { Readout.Box(text()) })
    }

    /** An item that leads to another menu, that is described right there. */
    fun submenu(picture: String?, key: Char?, x: Int, y: Int, firstItem: Int = 0, describe: MenuBuilder.() -> Unit) {
        val next = menu(x, y, firstItem, describe)
        item(picture, key) { open(next) }
    }

    internal fun build(x: Int, y: Int, firstItem: Int) = Menu(x, y, decorations, items, firstItem)
}

fun menu(x: Int, y: Int, firstItem: Int = 0, describe: MenuBuilder.() -> Unit): Menu =
    MenuBuilder().apply(describe).build(x, y, firstItem)

/** What can be written between the braces of a [menuPanel]. */
@MenuDsl
class MenuPanelBuilder {
    private val shortcuts = mutableMapOf<Key, Shortcut>()

    /** The key does it from anywhere, if no menu is open and it [isFree]: if not, it is for the game. */
    fun shortcut(
        key: Key,
        sound: Sound? = Sound.SWTCHN,
        isFree: () -> Boolean = { true },
        action: MenuAction,
    ) {
        shortcuts[key] = Shortcut(sound, isFree, action)
    }

    internal fun build(main: Menu) = MenuPanel(main, shortcuts)
}

/** All the menus, that begin in the [main] one. */
fun menuPanel(main: Menu, describe: MenuPanelBuilder.() -> Unit = {}): MenuPanel =
    MenuPanelBuilder().apply(describe).build(main)
