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

/** A picture all of the same [color]. */
fun solidBytes(width: Int, height: Int, color: Int): ByteArray {
    val columns = 8 + 4 * width
    val buffer = ByteBuffer.allocate(columns + height + 5).order(ByteOrder.LITTLE_ENDIAN)
    for (number in listOf(width, height, 0, 0)) buffer.putShort(number.toShort())
    repeat(width) { buffer.putInt(columns) }
    // The top, how many pixels, one that is not drawn, the pixels, and another one that is not drawn
    buffer.put(0).put(height.toByte()).put(0)
    repeat(height) { buffer.put(color.toByte()) }
    return buffer.put(0).put(0xff.toByte()).array()
}
