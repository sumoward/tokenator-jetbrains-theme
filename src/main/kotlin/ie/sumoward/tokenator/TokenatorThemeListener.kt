package ie.sumoward.tokenator

import com.intellij.ide.ui.LafManager
import com.intellij.ide.ui.LafManagerListener
import javax.swing.UIManager

/**
 * Installs the Tokenator progress-bar delegate only while the
 * Tokenator theme is active; restores platform defaults otherwise.
 */
class TokenatorThemeListener : LafManagerListener {
    override fun lookAndFeelChanged(source: LafManager) {
        val themeName = source.currentUIThemeLookAndFeel?.name ?: return
        if (themeName == "Tokenator") {
            UIManager.put("ProgressBarUI", TokenatorProgressBarUI::class.java.name)
            UIManager.getDefaults()[TokenatorProgressBarUI::class.java.name] =
                TokenatorProgressBarUI::class.java
        }
    }
}
