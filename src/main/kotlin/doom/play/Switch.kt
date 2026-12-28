// Ported from linuxdoom-1.10/p_switch.c (P_InitSwitchList, P_ChangeSwitchTexture, P_StartButton) and p_spec.c
// (P_UpdateSpecials)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.play

import doom.sound.Sound
import kotlin.reflect.KMutableProperty0

/** BUTTONTIME: the tics that a switch that can be used again stays pressed. */
private const val BUTTON_TICS = 35

/** The beginning of the names of the two textures of a switch. */
private const val OFF = "SW1"
private const val ON = "SW2"

/** alphSwitchList: how those names end. */
private val SWITCHES =
    setOf(
        // Episode 1
        "BRCOM", "BRN1", "BRN2", "BRNGN", "BROWN", "COMM", "COMP", "DIRT", "EXIT", "GRAY", "GRAY1", "METAL", "PIPE",
        "SLAD", "STARG", "STON1", "STON2", "STONE", "STRTN",
        // Episodes 2 and 3
        "BLUE", "CMT", "GARG", "GSTON", "HOT", "LION", "SATYR", "SKIN", "VINE", "WOOD",
        // DOOM II
        "PANEL", "ROCK", "MET2", "WDMET", "BRIK", "MOD1", "ZIM", "STON6", "TEK", "MARB", "SKULL",
    )

/** The other texture of a switch, or null if this one does not belong to any. */
private fun flipped(texture: String): String? {
    val name = texture.drop(OFF.length)
    return when {
        name !in SWITCHES -> null
        texture.startsWith(OFF) -> ON + name
        texture.startsWith(ON) -> OFF + name
        else -> null
    }
}

/** button_t: gives back to a [texture] of a pressed switch what it was [before]. */
private class Button(
    private val world: World,
    val line: Line,
    private val texture: KMutableProperty0<String?>,
    private val before: String,
) : Thinker() {
    private var tics = BUTTON_TICS

    override fun think() {
        tics--
        if (tics > 0) return

        texture.set(before)
        world.onSound(Sound.SWTCHN, line.right.sector)
        remove()
    }
}

/**
 * P_ChangeSwitchTexture: the switch of the [line] is seen in its other position, and maybe it [comesBack] later.
 *
 * It sounds where it is. In the original, where the last button was, because of a mistake.
 */
internal fun World.flipSwitch(line: Line, comesBack: Boolean) {
    val side = line.right
    for (texture in listOf(side::topTexture, side::middleTexture, side::bottomTexture)) {
        val before = texture.get() ?: continue
        texture.set(flipped(before) ?: continue)
        onSound(Sound.SWTCHN, side.sector)

        val isPressed = thinkers.any { it is Button && it.line == line }
        if (comesBack && !isPressed) thinkers += Button(this, line, texture, before)
        return
    }
}
