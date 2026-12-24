package doom

import doom.app.Arguments
import doom.app.versionText

private const val DEFAULT_SKILL = 3

/** Starts the port. It grows lesson by lesson, as d_main.c and i_main.c are ported (docs/ROADMAP.md). */
fun main(args: Array<String>) {
    val arguments = Arguments(args.toList())

    println("DOOM v${versionText()} (Kotlin port)")
    println("Skill: ${arguments.number("-skill") ?: DEFAULT_SKILL}")
    if ("-nomonsters" in arguments) println("No monsters")
    for (file in arguments.list("-file")) println("Adding $file")
}
