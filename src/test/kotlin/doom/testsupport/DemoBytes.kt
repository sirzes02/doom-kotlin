package doom.testsupport

/** The bytes of a demo for one player. Each tic has four: forward, side, turn and buttons. */
fun demoBytes(
    vararg tics: List<Int>,
    version: Int = 109,
    skill: Int = 2,
    episode: Int = 1,
    map: Int = 1,
    rules: List<Int> = List(5) { 0 },
    players: List<Int> = listOf(1, 0, 0, 0),
): ByteArray {
    val header = listOf(version, skill, episode, map) + rules + players
    return (header + tics.toList().flatten() + 0x80).map { it.toByte() }.toByteArray()
}
