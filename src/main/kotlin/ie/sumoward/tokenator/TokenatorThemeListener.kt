package ie.sumoward.tokenator

import com.intellij.ide.AppLifecycleListener
import com.intellij.ide.plugins.DynamicPluginListener
import com.intellij.ide.plugins.IdeaPluginDescriptor
import com.intellij.ide.ui.LafManager
import com.intellij.ide.ui.LafManagerListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity
import java.awt.Component
import java.awt.Container
import java.awt.Window
import javax.swing.JProgressBar
import javax.swing.SwingUtilities
import javax.swing.UIManager

/**
 * Installs Tokenator progress-bar delegate only while a Tokenator theme
 * is active; restores previous platform default when switching away.
 * All UIManager mutation happens on Swing EDT (Antigravity review:
 * ProjectActivity runs on background dispatcher), and already-mounted
 * bars are refreshed so status-bar progress picks up the delegate.
 */
class TokenatorThemeListener : LafManagerListener {
    init { runCatching { syncWithCurrentTheme() } }
    override fun lookAndFeelChanged(source: LafManager) {
        sync(source.currentUIThemeLookAndFeel?.name)
    }
    companion object {
        private val themeNames = setOf("Tokenator", "Tokenator Air")
        private var previousProgressBarUI: Any? = null
        private var installed = false

        fun syncWithCurrentTheme() {
            // LafManager read is safe off-EDT; mutation dispatched in sync().
            sync(runCatching { LafManager.getInstance().currentUIThemeLookAndFeel?.name }.getOrNull())
        }

        fun sync(themeName: String?) {
            if (SwingUtilities.isEventDispatchThread()) syncOnEdt(themeName)
            else SwingUtilities.invokeLater { syncOnEdt(themeName) }
        }

        /** Restores the previous bar, whatever theme is active. */
        fun restore() = sync(null)

        @Synchronized
        private fun syncOnEdt(themeName: String?) {
            check(SwingUtilities.isEventDispatchThread())
            if (themeName in themeNames) {
                if (!installed) previousProgressBarUI = UIManager.get("ProgressBarUI")
                UIManager.put("ProgressBarUI", TokenatorProgressBarUI::class.java.name)
                UIManager.getDefaults()[TokenatorProgressBarUI::class.java.name] =
                    TokenatorProgressBarUI::class.java
                installed = true
                refreshExistingBars()
            } else if (installed) {
                UIManager.put("ProgressBarUI", previousProgressBarUI)
                UIManager.getDefaults().remove(TokenatorProgressBarUI::class.java.name)
                installed = false
                refreshExistingBars()
            }
        }

        private fun refreshExistingBars() {
            Window.getWindows().forEach { refresh(it) }
        }
        private fun refresh(c: Component) {
            if (c is JProgressBar) { c.updateUI(); c.repaint() }
            if (c is Container) c.components.forEach { refresh(it) }
        }
    }
}

class TokenatorStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
        TokenatorThemeListener.syncWithCurrentTheme()
    }
}


/** No project opens on the Welcome screen, so install the bar there too. */
class TokenatorWelcomeListener : AppLifecycleListener {
    override fun welcomeScreenDisplayed() = TokenatorThemeListener.syncWithCurrentTheme()
}

/** Puts the previous bar back before this plugin is disabled, updated or removed. */
class TokenatorUnloadListener : DynamicPluginListener {
    override fun beforePluginUnload(pluginDescriptor: IdeaPluginDescriptor, isUpdate: Boolean) {
        if (pluginDescriptor.pluginId.idString == "ie.sumoward.tokenator-theme") {
            TokenatorThemeListener.restore()
        }
    }
}
