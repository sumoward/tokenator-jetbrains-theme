package ie.sumoward.tokenator

import java.awt.AlphaComposite
import java.awt.Color
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.event.HierarchyEvent
import java.awt.geom.RoundRectangle2D
import java.beans.PropertyChangeListener
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import javax.swing.JComponent
import javax.swing.JProgressBar
import javax.swing.Timer
import javax.swing.UIManager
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
        // No createUI: companion @JvmStatic clashes with inherited
        // BasicProgressBarUI.createUI (accidental override, found by
        // stub compile). UIManager instantiates the registered class.
        /** Poster artwork (shotgun/TD-free crop), cover-fitted into the bar. */
        private val poster: BufferedImage? by lazy {
            runCatching {
                TokenatorProgressBarUI::class.java
                    .getResourceAsStream("/themes/tokenator-background.png")
                    ?.use { ImageIO.read(it) }
            }.getOrNull()
        }

        /** Fallback if the poster resource is missing. */
        private val sprite: BufferedImage? by lazy {
            runCatching {
                TokenatorProgressBarUI::class.java
                    .getResourceAsStream("/themes/tokenator-sprite.png")
                    ?.use { ImageIO.read(it) }
            }.getOrNull()
        }

        // Fallbacks only: live colours come from ProgressBar.* UI defaults
        // so theme variants (Tokenator / Tokenator Air) drive the delegate.
        private val fallbackTrack = Color(0x1C, 0x21, 0x29)
        private val fallbackRed = Color(0xFF, 0x1E, 0x2D)
        private val fallbackBlue = Color(0x2E, 0xA6, 0xFF)
        private val fallbackChrome = Color(0xC7, 0xCD, 0xD6)
        private const val SLOGAN = "ALL TOKENS. ALL THE TIME."

        private fun uiColor(key: String, fallback: Color): Color =
            UIManager.getColor(key) ?: fallback

        // Cover-scaled poster cache (finding: no rescale every paint).
        private var cachedPoster: BufferedImage? = null
        private var cachedKey: Long = Long.MIN_VALUE

        @Synchronized
        private fun scaledPoster(img: BufferedImage, dw: Int, dh: Int): BufferedImage {
            val key = (dw.toLong() shl 32) or (dh.toLong() and 0xFFFFFFFFL)
            cachedPoster?.let { if (key == cachedKey) return it }
            val scaled = BufferedImage(max(dw, 1), max(dh, 1), BufferedImage.TYPE_INT_ARGB)
            val sg = scaled.createGraphics()
            try {
                sg.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR
                )
                sg.drawImage(img, 0, 0, dw, dh, null)
            } finally {
                sg.dispose()
            }
            cachedPoster = scaled
            cachedKey = key
            return scaled
        }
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
            val track = uiColor("ProgressBar.trackColor", fallbackTrack)
            val red = uiColor("ProgressBar.progressColor", fallbackRed)
            val blue = uiColor("ProgressBar.indeterminateEndColor", fallbackBlue)
            val chrome = uiColor("Label.foreground", fallbackChrome)
            val darkOverlay = uiColor("ProgressBar.background", Color(0x0B, 0x0E, 0x13))

            // Everything is clipped to the bar: words contained.
            g2.clip = RoundRectangle2D.Double(0.0, 0.0, w.toDouble(), h.toDouble(), radius.toDouble(), radius.toDouble())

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

                val scaled = scaledPoster(img, dw, dh)
                // Unrevealed remainder: same poster, darkened.
                g2.drawImage(scaled, dx, dy, null)
                g2.color = Color(darkOverlay.red, darkOverlay.green, darkOverlay.blue, 205)
                g2.fillRect(revealW, 0, w - revealW, h)

                // Revealed portion stays full-colour; only remainder darkened above.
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
            g2.font = (UIManager.getFont("ProgressBar.font") ?: bar.font)
                .deriveFont(Font.BOLD, fontSize.toFloat())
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

    private var animationTimer: Timer? = null
    private val stateListener = PropertyChangeListener { updateTimer() }

    private fun updateTimer() {
        val active = progressBar?.isIndeterminate == true && progressBar?.isShowing == true
        if (active) animationTimer?.start() else animationTimer?.stop()
    }

    override fun installUI(c: JComponent) {
        super.installUI(c)
        // Timer runs ONLY while indeterminate + showing (Antigravity review).
        animationTimer = Timer(50) { progressBar?.repaint() }
        c.addPropertyChangeListener("indeterminate", stateListener)
        c.addHierarchyListener { e ->
            if (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong() != 0L) updateTimer()
        }
        updateTimer()
    }

    override fun uninstallUI(c: JComponent) {
        c.removePropertyChangeListener("indeterminate", stateListener)
        animationTimer?.stop()
        animationTimer = null
        super.uninstallUI(c)
    }

    override fun paintIndeterminate(g: Graphics, c: JComponent) {
        // Indeterminate: wipe sweeps on a loop. Never mutate bar.value
        // inside paint() — that fires ChangeEvents and risks a repaint storm.
        val bar = c as JProgressBar
        val pos = (System.currentTimeMillis() % 1800) / 1800.0
        paintBar(g, bar, pos, showPercent = false)
    }
}
