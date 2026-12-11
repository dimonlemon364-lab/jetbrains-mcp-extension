package com.jsviewlib.idemcp.tools.toolwindow

import com.intellij.execution.impl.ConsoleViewImpl
import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import com.intellij.mcpserver.project
import com.intellij.openapi.wm.ToolWindowId
import com.intellij.xdebugger.XDebuggerManager
import com.jsviewlib.idemcp.util.onEdt
import kotlin.coroutines.coroutineContext

/** MCP tools that read the contents of the Problems, Build, and Debug tool windows. */
class ToolWindowToolset : McpToolset {

    @McpTool(name = "idemcp_read_problems")
    @McpDescription("Read the contents of the Problems tool window (errors, warnings, detected problems).")
    suspend fun read_problems(): String {
        val project = coroutineContext.project
        return onEdt { readToolWindowText(project, ToolWindowId.PROBLEMS_VIEW) }
            ?: "Problems tool window is empty or not available."
    }

    @McpTool(name = "idemcp_read_build_output")
    @McpDescription("Read the output of the most recent build from the Build tool window.")
    suspend fun read_build_output(): String {
        val project = coroutineContext.project
        return onEdt { readToolWindowText(project, BUILD_TOOL_WINDOW_ID) }
            ?: "Build tool window is empty or not available."
    }

    @McpTool(name = "idemcp_read_debug_output")
    @McpDescription("Read the current debug session: state, suspended location, and console output. Reports if no session is active.")
    suspend fun read_debug_output(): String {
        val project = coroutineContext.project
        return onEdt {
            val session = XDebuggerManager.getInstance(project).currentSession
                ?: return@onEdt "No active debug session."

            val sb = StringBuilder()
            sb.appendLine("session: ${session.sessionName}")
            val state = when {
                session.isStopped -> "stopped"
                session.isPaused -> "paused"
                else -> "running"
            }
            sb.appendLine("state: $state")
            session.currentPosition?.let { sb.appendLine("position: ${it.file.path}:${it.line + 1}") }

            val consoleText = (session.consoleView as? ConsoleViewImpl)?.editor?.document?.text
            if (!consoleText.isNullOrBlank()) {
                sb.appendLine("--- console ---").append(consoleText)
            } else {
                readToolWindowText(project, ToolWindowId.DEBUG)?.let {
                    sb.appendLine("--- debug tool window ---").append(it)
                }
            }
            sb.toString().trim()
        }
    }
}

/** The Build tool window id; there is no ToolWindowId constant for it. */
private const val BUILD_TOOL_WINDOW_ID = "Build"
