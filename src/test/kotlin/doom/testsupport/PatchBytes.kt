package doom.testsupport

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A picture of [width] transparent columns and no height. */
fun patchBytes(width: Int): ByteArray {
    val end = 8 + 4 * width
    val buffer = ByteBuffer.allocate(end + 1).order(ByteOrder.LITTLE_ENDIAN)
    for (number in listOf(width, 0, 0, 0)) buffer.putShort(number.toShort())
    repeat(width) { buffer.putInt(end) }
    return buffer.put(0xff.toByte()).array()
}
