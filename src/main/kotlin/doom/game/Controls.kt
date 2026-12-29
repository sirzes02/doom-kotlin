// Ported from linuxdoom-1.10/g_game.c (G_BuildTiccmd, G_Responder)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.game

import doom.app.Event
import doom.app.Key
import doom.app.MouseButton
import doom.play.Command
import doom.play.Weapon

/** The keys of each move: those of the original, and others for the left hand. */
private val FORWARD = setOf(Key.UP, Key('w'))
private val BACKWARD = setOf(Key.DOWN, Key('s'))
private val TURN_LEFT = setOf(Key.LEFT, Key('a'))
private val TURN_RIGHT = setOf(Key.RIGHT, Key('d'))
private val STEP_LEFT = setOf(Key(','), Key('q'))
private val STEP_RIGHT = setOf(Key('.'), Key('e'))
private val SHOOT = setOf(Key.CONTROL, Key('f'))
private val USE = setOf(Key(' '))

/** From 1 to 8. The super shotgun shares the key of the other one. */
private val WEAPONS = (Weapon.entries - Weapon.SUPER_SHOTGUN).associateBy { Key('1' + it.ordinal) }

/** The speeds, walking and running. */
private const val WALK_FORWARD = 25
private const val RUN_FORWARD = 50
private const val WALK_ASIDE = 24
private const val RUN_ASIDE = 40

/** MAXPLMOVE: there is no way to go faster, not even aside with two keys. */
private const val MAX_MOVE = RUN_FORWARD

/** What it turns in a tic. The first ones are slow, to be able to aim. */
private const val SLOW_TURN = 320
private const val TURN = 640
private const val FAST_TURN = 1280

/** SLOWTURNTICS. */
private const val SLOW_TURN_TICS = 6

/** What the mouse has to move for a unit of the game: more, the lower the sensitivity is. */
private const val MOUSE_UNITS = 10
private const val LEAST_SENSITIVITY = 5

/** What the player turns for each unit of the mouse. */
private const val MOUSE_TURN = 8

/** The speed of -turbo: with more than this, the numbers would not fit in a demo. */
private val TURBO_PERCENT = 10..250

/**
 * The keys and the buttons that are held, and what they order. The joystick is not here.
 *
 * The [mouseSensitivity] is asked each time, because it can change in the menus.
 */
class Controls(turbo: Int = 100, private val mouseSensitivity: () -> Int = { 5 }) {
    private val held = mutableSetOf<Key>()
    private val buttons = mutableSetOf<MouseButton>()

    /** turbo: the speed, compared with the usual one. */
    private val percent = turbo.coerceIn(TURBO_PERCENT)

    /** mousex and mousey: what the mouse has moved since the last tic. */
    private var mouseRight = 0
    private var mouseForward = 0

    /** turnheld: for how many tics it has been turning. */
    private var turnTics = 0

    fun handle(event: Event) {
        when (event) {
            is Event.KeyDown -> held += event.key
            is Event.KeyUp -> held -= event.key
            is Event.MouseDown -> buttons += event.button
            is Event.MouseUp -> buttons -= event.button
            is Event.MouseMoved -> {
                val sensitivity = mouseSensitivity() + LEAST_SENSITIVITY
                mouseRight += event.right * sensitivity / MOUSE_UNITS
                mouseForward += event.forward * sensitivity / MOUSE_UNITS
            }

            Event.Quit -> {}
        }
    }

    operator fun contains(key: Key): Boolean = key in held

    private fun isHeld(keys: Set<Key>): Boolean = keys.any { it in held }

    /** 1, -1, or 0 if both are held or none is. */
    private fun balance(more: Set<Key>, less: Set<Key>): Int =
        (if (isHeld(more)) 1 else 0) - (if (isHeld(less)) 1 else 0)

    /** G_BuildTiccmd: what the player has to do in this tic. It has to be called once in each one. */
    fun command(): Command {
        val isRunning = Key.SHIFT in held
        // With Alt, the keys that turn take steps aside
        val isStrafing = Key.ALT in held || MouseButton.MIDDLE in buttons
        val rightTurn = balance(TURN_RIGHT, TURN_LEFT)
        val rightSteps = balance(STEP_RIGHT, STEP_LEFT) + if (isStrafing) rightTurn else 0

        turnTics = if (isHeld(TURN_LEFT) || isHeld(TURN_RIGHT)) turnTics + 1 else 0
        val turnSpeed =
            when {
                turnTics < SLOW_TURN_TICS -> SLOW_TURN
                isRunning -> FAST_TURN
                else -> TURN
            }

        // The third button walks, so that it can be done with the mouse alone
        val steps = balance(FORWARD, BACKWARD) + if (MouseButton.RIGHT in buttons) 1 else 0
        val forward = steps * atSpeed(if (isRunning) RUN_FORWARD else WALK_FORWARD) + mouseForward
        val side =
            rightSteps * atSpeed(if (isRunning) RUN_ASIDE else WALK_ASIDE) + if (isStrafing) mouseRight * 2 else 0
        val mouseTurn = mouseRight * MOUSE_TURN
        mouseRight = 0
        mouseForward = 0

        val fastest = atSpeed(MAX_MOVE)
        return Command(
            forward = forward.coerceIn(-fastest, fastest),
            side = side.coerceIn(-fastest, fastest),
            // Sixteen bits, as all the turns
            turn = if (isStrafing) 0 else (-rightTurn * turnSpeed - mouseTurn).toShort().toInt(),
            isShooting = isHeld(SHOOT) || MouseButton.LEFT in buttons,
            isUsing = isHeld(USE),
            weapon = WEAPONS.entries.firstOrNull { it.key in held }?.value,
        )
    }

    private fun atSpeed(speed: Int): Int = speed * percent / 100
}
