package ie.sumoward.tokenator

import java.awt.image.BufferedImage
import javax.swing.JProgressBar
import javax.swing.SwingUtilities
import javax.swing.UIManager
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertIsNot
import kotlin.test.assertNotEquals

class TokenatorProgressBarUITest {
    private fun onEdt(block: () -> Unit) = SwingUtilities.invokeAndWait(block)

    /** 1.0.0 shipped with a bar that Swing silently replaced with its plain one. */
    @Test
    fun `theme installs the bar and switching away restores the old one`() = onEdt {
        val before = UIManager.get("ProgressBarUI")
        TokenatorThemeListener.sync("Tokenator")
        assertIs<TokenatorProgressBarUI>(JProgressBar().ui)
        TokenatorThemeListener.sync("Darcula")
        assertEquals(before, UIManager.get("ProgressBarUI"))
        assertIsNot<TokenatorProgressBarUI>(JProgressBar().ui)
    }

    @Test
    fun `restore removes the bar even while the theme is active`() = onEdt {
        TokenatorThemeListener.sync("Tokenator Air")
        TokenatorThemeListener.restore()
        assertIsNot<TokenatorProgressBarUI>(JProgressBar().ui)
    }

    @Test
    fun `reinstalling the bar leaves no extra listeners`() = onEdt {
        val bar = JProgressBar()
        bar.setUI(TokenatorProgressBarUI())
        val listeners = bar.hierarchyListeners.size
        repeat(5) { bar.setUI(TokenatorProgressBarUI()) }
        assertEquals(listeners, bar.hierarchyListeners.size)
    }

    @Test
    fun `bar paints at every size and reaches its right-hand end`() = onEdt {
        for ((w, h) in listOf(1 to 1, 146 to 4, 146 to 18, 400 to 20, 1200 to 210)) {
            val bar = JProgressBar().apply { setUI(TokenatorProgressBarUI()); setSize(w, h); value = 100 }
            val image = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
            val g = image.createGraphics()
            bar.paint(g)
            g.dispose()
            assertNotEquals(0, image.getRGB(w - 1, h / 2) ushr 24, "nothing painted at the end of ${w}x$h")
        }
    }
}
