package doom.game

import doom.play.Command
import doom.play.Kit
import doom.play.Rules

/** Something that changed a level from outside. */
sealed interface Step {
    /** What the player ordered in one tic. */
    data class Order(val command: Command) : Step

    /** A cheat, as it was typed. */
    data class Cheat(val typed: String) : Step
}

/**
 * All that is needed to play a level again: how it began, and each of the [steps] since then.
 *
 * Nothing in the game happens by chance: the random numbers are always the same ones. So with the same steps, the same
 * comes out. The demos of the original work in this way, and here the saved games do too (docs/adr/0002).
 */
class LevelLog(
    val map: MapName,
    val rules: Rules,
    val kit: Kit,
    val randomIndex: Int,
    steps: List<Step> = emptyList()
) {
    val steps: List<Step>
        field = steps.toMutableList()

    internal operator fun plusAssign(step: Step) {
        steps += step
    }
}
