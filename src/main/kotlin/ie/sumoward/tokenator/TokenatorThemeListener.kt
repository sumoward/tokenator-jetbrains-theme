package ie.sumoward.tokenator

import com.intellij.ide.ui.LafManager
import com.intellij.ide.ui.LafManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import javax.swing.UIManager

/**
 * Installs the Tokenator progress-bar delegate only while a Tokenator
 * theme is active; restores the previous platform default when
 * switching away.
 *
 * Startup gap (Claude re-check, finding A): if Tokenator is already
 * selected when the IDE starts, lookAndFeelChanged may never fire, so
 * [syncWithCurrentTheme] is also called from a post-startup activity
 * and from listener construction.
 */
class TokenatorThemeListener : LafManagerListener {

    init {
        // Best effort: LaF may not be ready yet; startup activity covers it.
        runCatching { syncWithCurrentTheme() }
    }

    override fun lookAndFeelChanged(source: LafManager) {
        sync(source.currentUIThemeLookAndFeel?.name)
    }

    companion object {
        private val themeNames = setOf("Tokenator", "Tokenator Air")

        /** ProgressBarUI class name that was active before Tokenator. */
        private var previousProgressBarUI: Any? = null
        private var installed = false

        @Synchronized
        fun syncWithCurrentTheme() {
            sync(LafManager.getInstance().currentUIThemeLookAndFeel?.name)
        }

        @Synchronized
        fun sync(themeName: String?) {
            if (themeName in themeNames) {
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
}

/** Covers the already-selected-at-startup case (finding A). */
class TokenatorStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        TokenatorThemeListener.syncWithCurrentTheme()
    }
}
