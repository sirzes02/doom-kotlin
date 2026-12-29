// Ported from linuxdoom-1.10/i_video.c, with the JDK's Swing instead of X11
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.platform

import doom.app.Event
import doom.app.Key
import doom.video.Palette
import doom.video.Screen
import java.awt.Dimension
import java.awt.Graphics
import java.awt.event.KeyAdapter
import java.awt.event.KeyEvent
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import java.awt.image.BufferedImage
import java.util.concurrent.ConcurrentLinkedQueue
import javax.swing.JComponent
import javax.swing.JFrame
import javax.swing.SwingUtilities

/**
 * The window of the game. Swing has a thread of its own, which paints and receives the keys: the events wait in a queue
 * until the game asks for them, and each picture is handed over whole.
 */
class Window(title: String) : AutoCloseable {
    private val waiting = ConcurrentLinkedQueue<Event>()
    private val view = View()
    private val frame = JFrame(title)

    init {
        SwingUtilities.invokeAndWait {
            frame.defaultCloseOperation = JFrame.DO_NOTHING_ON_CLOSE
            frame.addWindowListener(
                object : WindowAdapter() {
                    override fun windowClosing(event: WindowEvent) {
                        waiting.add(Event.Quit)
                    }
                }
            )
            frame.addKeyListener(
                object : KeyAdapter() {
                    override fun keyPressed(event: KeyEvent) {
                        keyOf(event.keyCode)?.let { waiting.add(Event.KeyDown(it)) }
                    }

                    override fun keyReleased(event: KeyEvent) {
                        keyOf(event.keyCode)?.let { waiting.add(Event.KeyUp(it)) }
                    }
                }
            )
            // Without this, Swing keeps the tab key to itself
            frame.focusTraversalKeysEnabled = false
            frame.add(view)
            frame.pack()
            frame.setLocationRelativeTo(null)
            frame.isVisible = true
        }
    }

    /** What happened since the last call, in order. */
    fun events(): List<Event> = buildList { while (true) add(waiting.poll() ?: break) }

    /** I_FinishUpdate: shows a copy of the screen, so the game can go on drawing. */
    fun show(screen: Screen, palette: Palette) {
        val image = screen.toImage(palette)
        SwingUtilities.invokeLater {
            view.image = image
            view.repaint()
        }
    }

    override fun close() = SwingUtilities.invokeLater { frame.dispose() }
}

/** The inside of the window. The pixels of the original were taller than wide: 320x200 filled a 4:3 monitor. */
private class View : JComponent() {
    var image: BufferedImage? = null

    init {
        preferredSize = Dimension(960, 720)
    }

    override fun paintComponent(graphics: Graphics) {
        val current = image ?: return
        graphics.drawImage(current, 0, 0, width, height, null)
    }
}

/** xlatekey: the key of the game for one of the JDK, or null if the game does not use it. */
private fun keyOf(code: Int): Key? =
    when (code) {
        KeyEvent.VK_LEFT -> Key.LEFT
        KeyEvent.VK_RIGHT -> Key.RIGHT
        KeyEvent.VK_UP -> Key.UP
        KeyEvent.VK_DOWN -> Key.DOWN
        KeyEvent.VK_ESCAPE -> Key.ESCAPE
        KeyEvent.VK_ENTER -> Key.ENTER
        KeyEvent.VK_TAB -> Key.TAB
        KeyEvent.VK_PAUSE -> Key.PAUSE
        KeyEvent.VK_SHIFT -> Key.SHIFT
        KeyEvent.VK_CONTROL -> Key.CONTROL
        KeyEvent.VK_BACK_SPACE,
        KeyEvent.VK_DELETE -> Key.BACKSPACE

        KeyEvent.VK_ALT,
        KeyEvent.VK_META -> Key.ALT

        // In some keyboards the plus is not over the equals, but in its own key
        KeyEvent.VK_PLUS,
        KeyEvent.VK_ADD -> Key('=')

        KeyEvent.VK_SUBTRACT -> Key('-')
        in KeyEvent.VK_F1..KeyEvent.VK_F12 -> Key.function(code - KeyEvent.VK_F1 + 1)
        // From the comma to the closing bracket, with digits and letters between them, the JDK uses ASCII too
        KeyEvent.VK_SPACE,
        in KeyEvent.VK_COMMA..KeyEvent.VK_CLOSE_BRACKET -> Key(code.toChar())

        else -> null
    }
