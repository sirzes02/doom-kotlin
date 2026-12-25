package doom.platform

import doom.video.Palette
import doom.video.Screen
import java.awt.image.BufferedImage
import java.awt.image.DataBuffer
import java.awt.image.IndexColorModel

/** A copy of the screen as an image of the JDK, which also keeps the colors in a palette. */
fun Screen.toImage(palette: Palette): BufferedImage {
    val colors = IndexColorModel(8, palette.colors.size, palette.colors, 0, false, -1, DataBuffer.TYPE_BYTE)
    return BufferedImage(
            Screen.WIDTH,
            Screen.HEIGHT,
            BufferedImage.TYPE_BYTE_INDEXED,
            colors,
        )
        .apply { raster.setDataElements(0, 0, width, height, pixels) }
}
