// Ported from linuxdoom-1.10/hu_stuff.h and hu_stuff.c (HU_Ticker, HU_Drawer), only the messages
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.TicClock.Companion.TICS_PER_SECOND
import doom.play.Player
import doom.video.Screen

/** HU_MSGTIMEOUT: how long a message is seen. In the original, also while the menus stop the game. */
private const val MESSAGE_TICS = 4 * TICS_PER_SECOND

/** What is written over the view. */
class Hud(private val font: Font) {
    /** The part of HU_Drawer for the name of the map, under the automap. */
    fun drawTitle(title: String, screen: Screen) =
        font.write(screen, title, x = 0, y = StatusBar.TOP - 1 - font.height)

    /** showMessages: who does not want them still sees the one that says so. */
    fun draw(player: Player, screen: Screen, showsMessages: Boolean = true) {
        val message = player.message?.takeIf { showsMessages || it.isAlwaysSeen } ?: return
        val age = player.thing.world.time - message.time
        if (age < MESSAGE_TICS) font.write(screen, message.text, x = 0, y = 0)
    }
}
