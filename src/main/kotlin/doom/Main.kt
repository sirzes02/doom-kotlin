package doom

import doom.app.versionText

/** Starts the port. It grows lesson by lesson, as d_main.c and i_main.c are ported (docs/ROADMAP.md). */
fun main() {
    println("DOOM v${versionText()} (Kotlin port)")
}
