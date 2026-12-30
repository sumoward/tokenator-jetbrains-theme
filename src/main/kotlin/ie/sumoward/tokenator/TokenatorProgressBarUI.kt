package ie.sumoward.tokenator

import java.awt.AlphaComposite
import java.awt.Color
import java.awt.Font
import java.awt.GradientPaint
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
        /** Poster artwork (shotgun/TD-free crop); the bar shows its face crop. */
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
                // Fade both side edges so the panel melts into the track.
                val fade = max(1, dw / 8)
                val solid = Color(0, 0, 0, 255)
                val clear = Color(0, 0, 0, 0)
                sg.composite = AlphaComposite.DstIn
                sg.paint = GradientPaint(0f, 0f, clear, fade.toFloat(), 0f, solid)
                sg.fillRect(0, 0, fade, dh)
                sg.paint = GradientPaint((dw - fade).toFloat(), 0f, solid, dw.toFloat(), 0f, clear)
                sg.fillRect(dw - fade, 0, fade, dh)
            } finally {
                sg.dispose()
            }
            posterCache[key] = scaled
            while (posterCache.size > 8) posterCache.remove(posterCache.keys.first())
            return scaled
        }
    }

    private fun mix(a: Color, b: Color, t: Float) = Color(
        (a.red + (b.red - a.red) * t).toInt(),
        (a.green + (b.green - a.green) * t).toInt(),
        (a.blue + (b.blue - a.blue) * t).toInt()
    )

    private fun dim(c: Color) =
        Color((c.red * 0.45f).toInt(), (c.green * 0.45f).toInt(), (c.blue * 0.45f).toInt())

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

            // Everything is clipped to the bar: words contained.
            g2.clip = RoundRectangle2D.Double(0.0, 0.0, w.toDouble(), h.toDouble(), radius.toDouble(), radius.toDouble())

            // Track.
            g2.color = track
            g2.fillRoundRect(0, 0, w, h, radius, radius)

            // Track gradient fills the WHOLE bar first: no right-hand
            // gap (Claude review finding 2). Revealed part is brighter.
            val trackEnd = mix(track, blue, 0.35f)
            g2.paint = GradientPaint(0f, 0f, track, w.toFloat(), 0f, trackEnd)
            g2.fillRect(0, 0, revealW, h)
            g2.paint = GradientPaint(0f, 0f, dim(track), w.toFloat(), 0f, dim(trackEnd))
            g2.fillRect(revealW, 0, w - revealW, h)
            // Red-to-blue energy line along the bottom of the reveal.
            g2.paint = GradientPaint(0f, 0f, red, w.toFloat(), 0f, blue)
            g2.fillRect(0, max(0, h - 2), revealW, min(2, h))

            // Measure the words first so the face can keep clear of them.
            val words = h >= 14
            val fontSize = (h * 0.52).roundToInt().coerceIn(9, 22)
            g2.font = (UIManager.getFont("ProgressBar.font") ?: bar.font)
                .deriveFont(Font.BOLD, fontSize.toFloat())
            val fm = g2.fontMetrics
            val percent = "${(fraction * 100).roundToInt()}%"
            val pad = max(6, h / 3)
            // Reserve room for "100%" so nothing moves as the bar fills.
            val rightLimit = if (words && showPercent) w - fm.stringWidth("100%") - 2 * pad else w - pad
            val sloganEnd = pad + fm.stringWidth(SLOGAN) + pad

            val img = poster ?: sprite
            var showSlogan = words && sloganEnd < rightLimit
            if (img != null && h >= 12) {
                // Face panel, not full-width cover: crop the face (glasses
                // and red eye) and place it between slogan and percentage.
                val cropH = min(img.height, (img.height * 0.48).roundToInt())
                val face = img.getSubimage(0, 0, img.width, cropH)
                val dh = (h * 2.3).roundToInt()
                val dw = (dh.toDouble() * face.width / face.height).roundToInt()
                // Not enough room for both: the face wins, the slogan goes.
                if (sloganEnd + dw > rightLimit) showSlogan = false
                val left = if (showSlogan) sloganEnd else 0
                val dx = (w * 0.40 - dw / 2.0).roundToInt().coerceIn(left, max(left, rightLimit - dw))
                val dy = (h / 2.0 - dh * 0.30).roundToInt()
                val scaled = scaledPoster(face, dw, dh)
                val barClip = g2.clip
                g2.clipRect(0, 0, revealW, h)
                g2.drawImage(scaled, dx, dy, null)
                // Unrevealed part: same face, faint.
                g2.clip = barClip
                g2.clipRect(revealW, 0, w - revealW, h)
                g2.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.33f)
                g2.drawImage(scaled, dx, dy, null)
                g2.composite = AlphaComposite.SrcOver
                g2.clip = barClip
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
            if (!words) return
            val baseline = (h + fm.ascent - fm.descent) / 2

            fun drawContained(text: String, x: Int) {
                g2.color = Color(0, 0, 0, 190)
                g2.drawString(text, x + 1, baseline + 1)
                g2.color = chrome
                g2.drawString(text, x, baseline)
            }

            if (showSlogan) drawContained(SLOGAN, pad)
            if (showPercent) drawContained(percent, w - pad - fm.stringWidth(percent))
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
