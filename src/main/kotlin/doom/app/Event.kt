// Ported from linuxdoom-1.10/d_event.h and doomdef.h (KEY_...)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.app

/** Something the player did. */
sealed interface Event {
    data class KeyDown(val key: Key) : Event

    data class KeyUp(val key: Key) : Event

    /** What the mouse moved, in its own units. */
    data class MouseMoved(val right: Int, val forward: Int) : Event

    data class MouseDown(val button: MouseButton) : Event

    data class MouseUp(val button: MouseButton) : Event

    /** The window was closed. The original has no such event: there, X just ends the program. */
    data object Quit : Event
}

enum class MouseButton {
    LEFT,
    MIDDLE,
    RIGHT,
}

/** A key, with the number the original gives it: letters, digits and signs have their ASCII code. */
@JvmInline
value class Key(val code: Int) {
    constructor(char: Char) : this(char.lowercaseChar().code)

    companion object {
        val TAB = Key(9)
        val ENTER = Key(13)
        val ESCAPE = Key(27)
        val BACKSPACE = Key(127)
        val LEFT = Key(0xac)
        val UP = Key(0xad)
        val RIGHT = Key(0xae)
        val DOWN = Key(0xaf)
        val CONTROL = Key(0x9d)
        val SHIFT = Key(0xb6)
        val ALT = Key(0xb8)
        val PAUSE = Key(0xff)

        /** F1 to F12. The last two have their own place in the original, as in the keyboard of the PC. */
        fun function(number: Int): Key {
            require(number in 1..12) { "there is no key F$number" }
            return Key(if (number <= 10) 0xba + number else 0xcc + number)
        }
    }
}
