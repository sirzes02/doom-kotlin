// Ported from linuxdoom-1.10/m_menu.c (menuitem_t, menu_t)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.Key

/** What an item does when it is chosen, with the panel at hand to open another menu or to ask something. */
typealias MenuAction = MenuPanel.() -> Unit

/** menuitem_t. Without a [picture] it is not seen, and without an [action] nothing happens. */
class MenuItem(val picture: String?, val key: Key?, val action: MenuAction?)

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
        cursor = (cursor + step).mod(items.size)
    }

    /** Goes to the next item with that [key], if there is one. */
    internal fun jumpTo(key: Key): Boolean {
        cursor = (1..items.size).map { (cursor + it) % items.size }.find { items[it].key == key } ?: return false
        return true
    }
}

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
    private val shortcuts = mutableMapOf<Key, MenuAction>()

    /** The key does it from anywhere, if no menu is open. */
    fun shortcut(key: Key, action: MenuAction) {
        shortcuts[key] = action
    }

    internal fun build(main: Menu) = MenuPanel(main, shortcuts)
}

/** All the menus, that begin in the [main] one. */
fun menuPanel(main: Menu, describe: MenuPanelBuilder.() -> Unit = {}): MenuPanel =
    MenuPanelBuilder().apply(describe).build(main)
