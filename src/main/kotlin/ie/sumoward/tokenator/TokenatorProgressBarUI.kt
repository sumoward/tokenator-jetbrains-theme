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
        // Swing creates delegates ONLY via this static method (Claude
        // review 30 Dec 2026): without it the inherited
        // BasicProgressBarUI.createUI runs and the poster bar never
        // appears. ACCIDENTAL_OVERRIDE is expected and suppressed.
        @Suppress("ACCIDENTAL_OVERRIDE")
        @JvmStatic
        fun createUI(c: JComponent): javax.swing.plaf.ComponentUI = TokenatorProgressBarUI()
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

        // Scaled face-crop cache, small map so two bar sizes do not
        // rescale on every paint (Claude review finding 9).
        private val posterCache = LinkedHashMap<Long, BufferedImage>(8, 0.75f, true)

        @Synchronized
        private fun scaledPoster(img: BufferedImage, dw: Int, dh: Int): BufferedImage {
            val key = (dw.toLong() shl 32) or (dh.toLong() and 0xFFFFFFFFL)
            posterCache[key]?.let { return it }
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
            posterCache[key] = scaled
            while (posterCache.size > 8) posterCache.remove(posterCache.keys.first())
            return scaled
        }
    }

    override fun getPreferredSize(c: JComponent): java.awt.Dimension {
        val bar = c as JProgressBar
        val base = super.getPreferredSize(c)
        // Poster strip needs height to read (mockup is a tall strip);
        // 18px is the compromise. Platform surfaces that force 4px
        // still paint cleanly as a gradient with red edge, no words.
        return if (bar.orientation == JProgressBar.VERTICAL) {
            java.awt.Dimension(max(base.width, 18), base.height)
        } else {
            java.awt.Dimension(base.width, max(base.height, 18))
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
            // Guard against a light default LAF track (no theme keys):
            // this delegate is a dark poster strip by design.
            val rawTrack = uiColor("ProgressBar.trackColor", fallbackTrack)
            val track = if ((rawTrack.red + rawTrack.green + rawTrack.blue) / 3 > 110) fallbackTrack else rawTrack
            val red = uiColor("ProgressBar.progressColor", fallbackRed)
            val blue = uiColor("ProgressBar.indeterminateEndColor", fallbackBlue)
            val rawChrome = uiColor("Label.foreground", fallbackChrome)
            val chrome = if ((rawChrome.red + rawChrome.green + rawChrome.blue) / 3 < 110) fallbackChrome else rawChrome
            val rawOverlay = uiColor("ProgressBar.background", Color(0x0B, 0x0E, 0x13))
            val darkOverlay = if ((rawOverlay.red + rawOverlay.green + rawOverlay.blue) / 3 > 110) Color(0x0B, 0x0E, 0x13) else rawOverlay

            // Everything is clipped to the bar: words contained.
            g2.clip = RoundRectangle2D.Double(0.0, 0.0, w.toDouble(), h.toDouble(), radius.toDouble(), radius.toDouble())

            // Track.
            g2.color = track
            g2.fillRoundRect(0, 0, w, h, radius, radius)

            // Track gradient fills the WHOLE bar first: no right-hand
            // gap (Claude review finding 2). Revealed part is brighter.
            for (x in 0 until w) {
                val t = x.toFloat() / max(w - 1, 1)
                val base = Color(
                    (track.red + (blue.red - track.red) * t * 0.35f).toInt(),
                    (track.green + (blue.green - track.green) * t * 0.35f).toInt(),
                    (track.blue + (blue.blue - track.blue) * t * 0.35f).toInt()
                )
                g2.color = if (x < revealW) base else Color(
                    (base.red * 0.45f).toInt(), (base.green * 0.45f).toInt(), (base.blue * 0.45f).toInt()
                )
                g2.fillRect(x, 0, 1, h)
            }
            // Red-to-blue energy line along the bottom of the reveal.
            if (revealW > 0) {
                for (x in 0 until revealW) {
                    val t = x.toFloat() / max(w - 1, 1)
                    g2.color = Color(
                        (red.red + (blue.red - red.red) * t).toInt(),
                        (red.green + (blue.green - red.green) * t).toInt(),
                        (red.blue + (blue.blue - red.blue) * t).toInt()
                    )
                    g2.fillRect(x, max(0, h - 2), 1, min(2, h))
                }
            }

            val img = poster ?: sprite
            if (img != null && h >= 12) {
                // Face panel, not full-width cover: the poster is tall
                // (640x1284), so cover-fitting it to a wide thin bar
                // showed only beard/mouth. Crop the face (glasses/red
                // eye) and anchor it left-of-centre at bar height;
                // slogan left, percentage right, as in the mockup.
                val cropH = min(img.height, (img.height * 0.48).roundToInt())
                val face = img.getSubimage(0, 0, img.width, cropH)
                val dh = (h * 2.3).roundToInt()
                val dw = (dh.toDouble() * face.width / face.height).roundToInt()
                val dx = (w * 0.40 - dw / 2.0).roundToInt().coerceIn(0, max(0, w - dw))
                val dy = (h / 2.0 - dh * 0.30).roundToInt()
                val scaled = scaledPoster(face, dw, dh)
                // Feathered panel: draw, then darken the unrevealed part.
                g2.drawImage(scaled, dx, dy, null)
                if (revealW < w) {
                    g2.color = Color(darkOverlay.red, darkOverlay.green, darkOverlay.blue, 170)
                    g2.fillRect(max(revealW, dx), 0, w - max(revealW, dx), h)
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
    private val hierarchyListener = java.awt.event.HierarchyListener { e ->
        if (e.changeFlags and HierarchyEvent.SHOWING_CHANGED.toLong() != 0L) updateTimer()
    }

    private fun updateTimer() {
        val active = progressBar?.isIndeterminate == true && progressBar?.isShowing == true
        if (active) animationTimer?.start() else animationTimer?.stop()
    }

    override fun installUI(c: JComponent) {
        super.installUI(c)
        // Timer runs ONLY while indeterminate + showing (Antigravity review).
        animationTimer = Timer(50) { progressBar?.repaint() }
        c.addPropertyChangeListener("indeterminate", stateListener)
        c.addHierarchyListener(hierarchyListener)
        updateTimer()
    }

    override fun uninstallUI(c: JComponent) {
        c.removePropertyChangeListener("indeterminate", stateListener)
        c.removeHierarchyListener(hierarchyListener)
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
