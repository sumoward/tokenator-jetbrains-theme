package ie.sumoward.tokenator

import java.awt.Color
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import javax.imageio.ImageIO
import javax.swing.JComponent
import javax.swing.JProgressBar
import javax.swing.plaf.ComponentUI
import javax.swing.plaf.basic.BasicProgressBarUI

/**
 * Tokenator loading bar: red-to-blue track, token shells behind,
 * the Tokenator image travels along the bar as it fills.
 * "All tokens. All the time."
 *
 * Honest limit: this delegate only applies where the platform uses the
 * Swing ProgressBar UI. Some IDE progress surfaces are painted by the
 * platform itself and will only pick up the theme ProgressBar colours.
 */
class TokenatorProgressBarUI : BasicProgressBarUI() {

    companion object {
        @JvmStatic
        fun createUI(c: JComponent?): ComponentUI = TokenatorProgressBarUI()

        private val sprite by lazy {
            runCatching {
                ImageIO.read(TokenatorProgressBarUI::class.java.getResourceAsStream("/themes/tokenator-sprite.png"))
            }.getOrNull()
        }
        private val track = Color(0x1C, 0x21, 0x29)
        private val red = Color(0xFF, 0x1E, 0x2D)
        private val blue = Color(0x2E, 0xA6, 0xFF)
        private val chrome = Color(0xC7, 0xCD, 0xD6)
    }

    override fun paintDeterminate(g: Graphics, c: JComponent) {
        val bar = c as JProgressBar
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            val w = bar.width
            val h = bar.height
            val fraction = if (bar.maximum > bar.minimum) {
                (bar.value - bar.minimum).toDouble() / (bar.maximum - bar.minimum)
            } else 0.0
            val fillW = (w * fraction.coerceIn(0.0, 1.0)).toInt()

            g2.color = track
            g2.fillRoundRect(0, 0, w, h, h, h)

            // red -> blue fill
            for (x in 0 until fillW) {
                val t = if (w == 0) 0f else x.toFloat() / w
                g2.color = Color(
                    (red.red + (blue.red - red.red) * t).toInt(),
                    (red.green + (blue.green - red.green) * t).toInt(),
                    (red.blue + (blue.blue - red.blue) * t).toInt()
                )
                g2.fillRect(x, 0, 1, h)
            }

            // token shells behind him
            g2.color = chrome
            var sx = 6
            while (sx < fillW - 18) {
                g2.fillRoundRect(sx, h / 2 - 2, 10, 4, 2, 2)
                sx += 18
            }

            // Tokenator travels along the bar
            sprite?.let { img ->
                val size = (h * 2).coerceAtLeast(16)
                val x = (fillW - size / 2).coerceIn(0, (w - size).coerceAtLeast(0))
                g2.drawImage(img, x, (h - size) / 2, size, size, null)
            }
        } finally {
            g2.dispose()
        }
    }

    override fun paintIndeterminate(g: Graphics, c: JComponent) {
        // Indeterminate: sweep the fill, sprite rides the leading edge.
        val bar = c as JProgressBar
        val pos = (System.currentTimeMillis() % 1600) / 1600.0
        val old = bar.value
        bar.value = bar.minimum + ((bar.maximum - bar.minimum) * pos).toInt()
        try {
            paintDeterminate(g, c)
        } finally {
            bar.value = old
        }
    }
}
