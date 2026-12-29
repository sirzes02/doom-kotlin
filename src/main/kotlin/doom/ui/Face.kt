// Ported from linuxdoom-1.10/st_stuff.c (ST_calcPainOffset, ST_updateFaceWidget)
// Copyright (C) 1993-1996 by id Software, Inc. Licensed under the GNU GPL v2 (see LICENSE).
package doom.ui

import doom.app.TicClock.Companion.TICS_PER_SECOND
import doom.math.Angle
import doom.play.Player
import doom.play.Thing

/** For how long each expression is seen. */
private const val CALM_TICS = TICS_PER_SECOND / 2
private const val PAIN_TICS = TICS_PER_SECOND
private const val GRIN_TICS = 2 * TICS_PER_SECOND

/** ST_RAMPAGEDELAY: after shooting for this long, it gets angry. */
private const val RAMPAGE_DELAY = 2 * TICS_PER_SECOND

/** ST_MUCHPAIN. */
private const val MUCH_PAIN = 20

/** ST_NUMPAINFACES: the more wounds, the more blood. */
private const val WOUND_LEVELS = 5

/** The face of the [player] in the status bar. */
class Face(internal val player: Player) {
    /** priority: a face only gives way to those that come after it, until its time is over. */
    private enum class Mood {
        CALM,
        INVULNERABLE,
        SHOOTING,
        HURT,
        ATTACKED,
        HAPPY,
        DEAD,
    }

    private var mood = Mood.CALM
    private var tics = 0

    /** st_faceindex, but with the name of the picture. */
    var picture = "STFST00"
        private set

    private var lastHealth = -1
    private var knownWeapons = player.arsenal.owned.toSet()
    private var shootingTics = 0

    /** From 0 to 4. */
    private val wounds: Int
        get() = (100 - minOf(player.health, 100)) * WOUND_LEVELS / 101

    /** The [random] number says where it looks when nothing happens. */
    fun tick(random: Int) {
        val enemy = player.attacker?.takeIf { it !== player.thing }
        val isInPain = player.pain > 0

        // Some of these conditions count or remember something: they must be asked in this order, and only if needed
        when {
            player.health == 0 -> show(Mood.DEAD, "STFDEAD0", tics = 1)
            mood < Mood.DEAD && player.bonus > 0 && hasNewWeapon() -> show(Mood.HAPPY, "STFEVL$wounds", GRIN_TICS)
            mood < Mood.HAPPY && isInPain && enemy != null ->
                show(Mood.ATTACKED, if (isAghast()) "STFOUCH$wounds" else lookingAt(enemy), PAIN_TICS)

            mood < Mood.ATTACKED && isInPain ->
                if (isAghast()) {
                    show(Mood.ATTACKED, "STFOUCH$wounds", PAIN_TICS)
                } else {
                    show(Mood.HURT, "STFKILL$wounds", PAIN_TICS)
                }

            mood < Mood.HURT && isOnRampage() -> show(Mood.SHOOTING, "STFKILL$wounds", tics = 1)
            mood < Mood.SHOOTING && player.isInvulnerable -> show(Mood.INVULNERABLE, "STFGOD0", tics = 1)
        }
        if (tics == 0) show(Mood.CALM, "STFST$wounds${random % 3}", CALM_TICS)

        tics--
        lastHealth = player.health
    }

    private fun show(mood: Mood, picture: String, tics: Int) {
        this.mood = mood
        this.picture = picture
        this.tics = tics
    }

    private fun hasNewWeapon(): Boolean {
        if (player.arsenal.owned == knownWeapons) return false

        knownWeapons = player.arsenal.owned.toSet()
        return true
    }

    /** By a mistake of the original, it is not for losing a lot of health, but for gaining it in spite of the pain. */
    private fun isAghast(): Boolean = player.health - lastHealth > MUCH_PAIN

    private fun isOnRampage(): Boolean {
        shootingTics = if (player.arsenal.isTriggerHeld) shootingTics + 1 else 0
        return shootingTics > RAMPAGE_DELAY
    }

    /**
     * The picture that looks at the [enemy], or that of anger if it is ahead.
     *
     * As in the original, it does not see that it is ahead if the east is between both directions.
     */
    private fun lookingAt(enemy: Thing): String {
        val direction = Angle.towards(enemy.x - player.thing.x, enemy.y - player.thing.y)
        val isAfter = direction > player.angle
        val turn = if (isAfter) direction - player.angle else player.angle - direction
        val isToTheRight = if (isAfter) turn > Angle.DEG_180 else turn <= Angle.DEG_180

        return when {
            turn < Angle.DEG_45 -> "STFKILL$wounds"
            isToTheRight -> "STFTR${wounds}0"
            else -> "STFTL${wounds}0"
        }
    }
}
