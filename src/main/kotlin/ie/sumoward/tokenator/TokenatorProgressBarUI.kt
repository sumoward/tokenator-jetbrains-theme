package ie.sumoward.tokenator

import java.awt.AlphaComposite
import java.awt.Color
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import javax.swing.JComponent
import javax.swing.JProgressBar
import javax.swing.plaf.ComponentUI
import javax.swing.plaf.basic.BasicProgressBarUI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Tokenator loading bar, concept 5: "Poster strip".
 *
 * A wide bar holding a shotgun/TD-free crop of the Tokenator poster,
 * revealed left to right as it fills (wipe). The unrevealed remainder
 * stays darkened under the track; a robot-eye red edge marks the wipe
 * front. The percentage is overlaid inside the bar, right-aligned, and
 * the slogan sits inside the bar on the left — words contained, nothing
 * spills outside the bar bounds.
 *
 * Honest limit: this delegate only applies where the platform uses the
 * Swing ProgressBar UI. Some IDE progress surfaces are painted by the
 * platform itself and will only pick up the theme ProgressBar colours.
 */
class TokenatorProgressBarUI : BasicProgressBarUI() {

    companion object {
        @JvmStatic
        fun createUI(c: JComponent?): ComponentUI = TokenatorProgressBarUI()

        /** Poster artwork (shotgun/TD-free crop), cover-fitted into the bar. */
        private val poster: BufferedImage? by lazy {
            runCatching {
                ImageIO.read(
                    TokenatorProgressBarUI::class.java
                        .getResourceAsStream("/themes/tokenator-background.png")
                )
            }.getOrNull()
        }

        /** Fallback if the poster resource is missing. */
        private val sprite: BufferedImage? by lazy {
            runCatching {
                ImageIO.read(
                    TokenatorProgressBarUI::class.java
                        .getResourceAsStream("/themes/tokenator-sprite.png")
                )
            }.getOrNull()
        }

        private val track = Color(0x1C, 0x21, 0x29)
        private val red = Color(0xFF, 0x1E, 0x2D)
        private val blue = Color(0x2E, 0xA6, 0xFF)
        private val chrome = Color(0xC7, 0xCD, 0xD6)
        private const val SLOGAN = "ALL TOKENS. ALL THE TIME."
    }

    override fun paintDeterminate(g: Graphics, c: JComponent) {
        val bar = c as JProgressBar
        val fraction = if (bar.maximum > bar.minimum) {
            ((bar.value - bar.minimum).toDouble() / (bar.maximum - bar.minimum))
                .coerceIn(0.0, 1.0)
        } else 0.0
        paintBar(g, bar, fraction, showPercent = true)
    }

    private fun paintBar(g: Graphics, bar: JProgressBar, fraction: Double, showPercent: Boolean) {
        val g2 = g.create() as Graphics2D
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            val w = bar.width
            val h = bar.height
            if (w <= 0 || h <= 0) return
            val revealW = (w * fraction).roundToInt()
            val radius = min(h, 12)

            // Everything is clipped to the bar: words contained.
            g2.clipRect(0, 0, w, h)

            // Track.
            g2.color = track
            g2.fillRoundRect(0, 0, w, h, radius, radius)

            val img = poster ?: sprite
            if (img != null) {
                // Cover-fit the poster crop into the bar, anchored on the
                // face (upper-centre of the artwork), then wipe-reveal it.
                val scale = max(w.toDouble() / img.width, h.toDouble() / img.height)
                val dw = (img.width * scale).roundToInt()
                val dh = (img.height * scale).roundToInt()
                // Face sits left-of-centre, eye line at bar centre.
                val dx = (w * 0.35 - dw * 0.45).roundToInt()
                val dy = (h / 2.0 - dh * 0.27).roundToInt()

                // Unrevealed remainder: same poster, darkened.
                g2.drawImage(img, dx, dy, dw, dh, null)
                g2.color = Color(0x0B, 0x0E, 0x13, 205)
                g2.fillRect(revealW, 0, w - revealW, h)

                // Revealed portion: full-colour wipe from the left.
                if (revealW > 0) {
                    val saved = g2.clip
                    g2.clipRect(0, 0, revealW, h)
                    g2.drawImage(img, dx, dy, dw, dh, null)
                    g2.clip = saved
                }
            } else {
                // No artwork: red-to-blue fill fallback.
                for (x in 0 until revealW) {
                    val t = x.toFloat() / w
                    g2.color = Color(
                        (red.red + (blue.red - red.red) * t).toInt(),
                        (red.green + (blue.green - red.green) * t).toInt(),
                        (red.blue + (blue.blue - red.blue) * t).toInt()
                    )
                    g2.fillRect(x, 0, 1, h)
                }
            }

            // Robot-eye red wipe edge.
            if (revealW in 1 until w) {
                g2.color = red
                g2.fillRect(revealW - 1, 0, 2, h)
                g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f)
                g2.fillRect(max(0, revealW - 5), 0, 4, h)
                g2.composite = AlphaComposite.SrcOver
            }

            // Border.
            g2.color = Color(chrome.red, chrome.green, chrome.blue, 90)
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius)

            // Words contained: slogan left, percentage right, both inside
            // the bar with a dark shadow for legibility over the poster.
            if (h < 14) return
            val fontSize = (h * 0.52).roundToInt().coerceIn(9, 22)
            g2.font = Font(Font.SANS_SERIF, Font.BOLD, fontSize)
            val fm = g2.fontMetrics
            val baseline = (h + fm.ascent - fm.descent) / 2
            val percent = "${(fraction * 100).roundToInt()}%"
            val percentW = fm.stringWidth(percent)
            val pad = max(6, h / 3)

            fun drawContained(text: String, x: Int) {
                g2.color = Color(0, 0, 0, 190)
                g2.drawString(text, x + 1, baseline + 1)
                g2.color = chrome
                g2.drawString(text, x, baseline)
            }

            // Slogan only when it fits without touching the percentage.
            val rightLimit = if (showPercent) w - percentW - pad else w - pad
            if (pad + fm.stringWidth(SLOGAN) + pad < rightLimit) {
                drawContained(SLOGAN, pad)
            }
            if (showPercent) {
                drawContained(percent, w - pad - percentW)
            }
        } finally {
            g2.dispose()
        }
    }

    override fun paintIndeterminate(g: Graphics, c: JComponent) {
        // Indeterminate: wipe sweeps on a loop. Never mutate bar.value
        // inside paint() — that fires ChangeEvents and risks a repaint storm.
        val bar = c as JProgressBar
        val pos = (System.currentTimeMillis() % 1800) / 1800.0
        paintBar(g, bar, pos, showPercent = false)
    }
}
