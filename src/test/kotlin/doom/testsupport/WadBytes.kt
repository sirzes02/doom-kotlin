package doom.testsupport

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Builds a small WAD file in memory: header, data of the lumps and directory. */
fun wadBytes(vararg lumps: Pair<String, ByteArray>, identification: String = "PWAD"): ByteArray {
    val directory = 12 + lumps.sumOf { [_, data] -> data.size }
    val buffer = ByteBuffer.allocate(directory + 16 * lumps.size).order(ByteOrder.LITTLE_ENDIAN)

    buffer.put(identification.toByteArray()).putInt(lumps.size).putInt(directory)
    for ([_, data] in lumps) buffer.put(data)

    var position = 12
    for ([name, data] in lumps) {
        buffer.putInt(position).putInt(data.size).put(name.toByteArray().copyOf(8))
        position += data.size
    }
    return buffer.array()
}
