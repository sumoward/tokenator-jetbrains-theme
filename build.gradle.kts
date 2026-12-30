plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.2.1"
}
group = "ie.sumoward"
version = "1.0.2"
repositories {
    mavenCentral()
    intellijPlatform { defaultRepositories() }
}
dependencies {
    intellijPlatform {
        pycharmCommunity("2024.3")
    }
    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2") // needed by the IntelliJ test runner
}
kotlin { jvmToolchain(21) }
intellijPlatform {
    pluginConfiguration {
        name = "Tokenator Theme"
        version = project.version.toString()
        ideaVersion { sinceBuild = "243" }
        changeNotes = """
            <h3>1.0.2</h3>
            <ul>
              <li>Loading bar: the face no longer sits under the slogan, and its edges fade into the bar.</li>
              <li>Loading bar also installs on the Welcome screen, and the IDE's own bar returns when the plugin is disabled or removed.</li>
            </ul>
            <h3>1.0.1</h3>
            <ul>
              <li>Fix: poster loading bar now actually installs (static createUI), face crop anchored, no right-hand gap.</li><li>Editor comment/string/decorator colour keys corrected.</li>
              <li>Gunmetal/leather/chrome/robot-eye red/electric blue.</li>
              <li>Python syntax: red keywords, blue strings, chrome types.</li>
              <li>Poster-strip loading bar: Tokenator artwork wipe-revealed left to right.</li>
              <li>Tokenator Air variant for JetBrains Air surfaces.</li>
            </ul>
        """.trimIndent()
    }
    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }
    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }
    pluginVerification {
        ides { recommended() }
    }
}
tasks.test { useJUnitPlatform() }

// Screenshots/mockups live in docs/ for the README only; never ship in jar.
tasks.jar {
    exclude("docs/**")
}
