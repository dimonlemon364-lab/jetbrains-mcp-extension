import org.jetbrains.changelog.Changelog
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.changelog")
    id("org.jetbrains.intellij.platform")
}

// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {
    // The platform bundles kotlinx-serialization at runtime; we only need the API to compile
    // @Serializable arg classes. Declaring it compileOnly avoids shipping a conflicting copy.
    compileOnly(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)

    // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        intellijIdea("2026.3.1")
        testFramework(TestFrameworkType.Platform)

        // Integrated MCP server (bundled since 2025.2). We contribute tools to its
        // `com.intellij.mcpServer` extension point.
        bundledPlugin("com.intellij.mcpServer")

        // Since 2026.x the VCS support is its own bundled plugin. Changelist and partial
        // line-status-tracker APIs (ChangeListManager, LineStatusTrackerManager,
        // PartialLocalLineStatusTracker) live in its modules and in the shared platform modules.
        bundledPlugin("com.intellij.platform.vcs")
        bundledModule("intellij.platform.vcs.impl")
        bundledModule("intellij.platform.vcs.shared")
        bundledModule("intellij.platform.vcs.impl.shared")
        bundledModule("intellij.platform.vcs.core")

        // XDebugger API (breakpoints, debug sessions, DefaultDebugExecutor) is a separate
        // platform module since 2026.x.
        bundledModule("intellij.platform.debugger")
    }
}

intellijPlatform {
    // Optional settings-search index; building it launches a headless IDE. Disabled to keep the
    // build self-contained (this plugin has a single, simple settings page).
    buildSearchableOptions = false

    pluginConfiguration {
        ideaVersion {
            // Targets 2026.3; the plugin uses APIs from that branch.
            sinceBuild = "263"
        }
        // Pull <change-notes> from CHANGELOG.md (current version, or the Unreleased section).
        changeNotes = provider {
            with(changelog) {
                renderItem(
                    (getOrNull(project.version.toString()) ?: getUnreleased())
                        .withHeader(false)
                        .withEmptySections(false),
                    Changelog.OutputType.HTML,
                )
            }
        }
    }

    // `publishPlugin` uploads to the JetBrains Marketplace. The token is read from the PUBLISH_TOKEN
    // environment variable (set by the "Run Deploy" run configuration) — never hard-code it here.
    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
    }
}
