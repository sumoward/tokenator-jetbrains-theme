package ie.sumoward.tokenator

import com.intellij.ide.ui.LafManager
import com.intellij.ide.ui.LafManagerListener
import javax.swing.UIManager

/**
 * Installs the Tokenator progress-bar delegate only while the
 * Tokenator theme is active; restores the previous platform default
 * when switching away.
 */
class TokenatorThemeListener : LafManagerListener {

    companion object {
        /** ProgressBarUI class name that was active before Tokenator. */
        private var previousProgressBarUI: Any? = null
        private var installed = false
    }

    override fun lookAndFeelChanged(source: LafManager) {
        val themeName = source.currentUIThemeLookAndFeel?.name ?: return
        if (themeName == "Tokenator") {
            if (!installed) {
                previousProgressBarUI = UIManager.get("ProgressBarUI")
            }
            UIManager.put("ProgressBarUI", TokenatorProgressBarUI::class.java.name)
            UIManager.getDefaults()[TokenatorProgressBarUI::class.java.name] =
                TokenatorProgressBarUI::class.java
            installed = true
        } else if (installed) {
            UIManager.put("ProgressBarUI", previousProgressBarUI)
            installed = false
        }
    }
}
