package com.jsviewlib.idemcp.settings

import com.intellij.mcpserver.impl.McpServerService
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.ui.dsl.builder.Align
import com.intellij.ui.dsl.builder.panel
import java.awt.Font
import java.awt.datatransfer.StringSelection
import javax.swing.JComponent

/**
 * "Settings → Tools → MCP Server Install Helper".
 *
 * One-click enables the IDE's built-in MCP server (and the options agents need) and shows the exact
 * command/config to connect an agent to the current project.
 *
 * Implementation note: the server lifecycle is driven through the bundled MCP server's own
 * [McpServerService] (whose public `start()`/`stop()` also persist the enabled flag). The optional
 * "brave mode" flag lives in an `internal` settings class, so it is toggled best-effort via
 * reflection. Both are internal API of `com.intellij.mcpServer` — convenient here, but re-verify
 * after IDE upgrades.
 */
class McpInstallHelperConfigurable(private val project: Project) : Configurable {

    private val enableServerCheckBox = JBCheckBox("Enable MCP Server", true)
    private val braveModeCheckBox = JBCheckBox(
        "Brave mode — let agents run shell commands and run/debug configurations without per-action confirmation",
        false,
    )
    private val statusLabel = JBLabel()
    private val commandsArea = JBTextArea(11, 64).apply {
        isEditable = false
        lineWrap = false
        font = Font(Font.MONOSPACED, Font.PLAIN, font.size)
    }

    override fun getDisplayName(): String = "MCP Server Install Helper"

    override fun createComponent(): JComponent {
        val component = panel {
            row { cell(statusLabel) }
            row {
                text("Enable the IDE's built-in MCP server so AI agents can use this plugin's tools.")
            }
            row { cell(enableServerCheckBox) }
            row { cell(braveModeCheckBox) }
            row { button("Enable") { enableNow() } }

            group("Connect an agent to this project") {
                row { text("Run the command (or add the config) below in <b>${projectLabel()}</b>:") }
                row { cell(JBScrollPane(commandsArea)).align(Align.FILL) }
                row { button("Copy") { copyCommands() } }
            }
        }
        refresh()
        return component
    }

    // The Enable button performs all side effects directly, so the standard Apply/Reset are no-ops.
    override fun isModified(): Boolean = false
    override fun apply() = Unit

    private fun enableNow() {
        val enable = enableServerCheckBox.isSelected
        if (enable) {
            val brave = braveModeCheckBox.isSelected
            val confirmed = Messages.showYesNoDialog(
                project,
                "Enabling the MCP server allows connected AI clients to read and act on all projects open " +
                    "in this IDE" +
                    (if (brave) ", including running shell commands and run/debug configurations without confirmation" else "") +
                    ".\n\nContinue?",
                "Enable MCP Server?",
                "Enable", "Cancel",
                Messages.getQuestionIcon(),
            )
            if (confirmed != Messages.YES) return
        }

        val service = McpServerService.getInstance()
        if (enable) {
            setBraveMode(braveModeCheckBox.isSelected)
            if (!service.isRunning) service.start()
        } else if (service.isRunning) {
            service.stop()
        }
        refresh()
    }

    private fun refresh() {
        val service = McpServerService.getInstance()
        enableServerCheckBox.isSelected = service.isRunning
        braveModeCheckBox.isSelected = readBraveMode()
        statusLabel.text = if (service.isRunning) {
            "<html>MCP server: <b>running</b> on port ${service.port}</html>"
        } else {
            "<html>MCP server: <b>not running</b> — click Enable</html>"
        }
        commandsArea.text = buildCommands()
        commandsArea.caretPosition = 0
    }

    private fun sseUrl(): String {
        val service = McpServerService.getInstance()
        if (service.isRunning) return service.serverSseUrl
        return "http://127.0.0.1:$DEFAULT_MCP_PORT/sse"
    }

    private fun projectLabel(): String = project.basePath ?: project.name

    private fun buildCommands(): String {
        val url = sseUrl()
        val dir = project.basePath
        return buildString {
            appendLine("# Claude Code (run in the project directory)")
            if (dir != null) appendLine("cd $dir")
            appendLine("claude mcp add --transport sse --scope project jetbrains $url")
            appendLine()
            appendLine("# Cursor / VS Code / other MCP clients — project config file")
            appendLine("# (.cursor/mcp.json, .vscode/mcp.json, or .mcp.json)")
            appendLine("{")
            appendLine("  \"mcpServers\": {")
            appendLine("    \"jetbrains\": { \"url\": \"$url\" }")
            appendLine("  }")
            appendLine("}")
        }
    }

    private fun copyCommands() {
        CopyPasteManager.getInstance().setContents(StringSelection(commandsArea.text))
    }

    // --- brave mode lives in an internal settings class: best-effort reflection ---

    private fun braveModeState(): Any? = try {
        val settings = Class.forName("com.intellij.mcpserver.settings.McpServerSettings")
            .getMethod("getInstance").invoke(null)
        settings.javaClass.getMethod("getState").invoke(settings)
    } catch (_: Throwable) {
        null
    }

    private fun readBraveMode(): Boolean = try {
        val state = braveModeState() ?: return false
        state.javaClass.getMethod("getEnableBraveMode").invoke(state) as Boolean
    } catch (_: Throwable) {
        false
    }

    private fun setBraveMode(value: Boolean) {
        try {
            val state = braveModeState() ?: return
            state.javaClass.getMethod("setEnableBraveMode", java.lang.Boolean.TYPE).invoke(state, value)
        } catch (_: Throwable) {
            // best-effort; enabling the server still succeeds without it
        }
    }

    private companion object {
        // com.intellij.mcpserver.settings.McpServerSettings.DEFAULT_MCP_PORT
        private const val DEFAULT_MCP_PORT = 64342
    }
}
