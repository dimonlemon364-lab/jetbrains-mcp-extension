package com.jsviewlib.idemcp.tools.debug

import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import com.intellij.mcpserver.mcpFail
import com.intellij.mcpserver.project
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.xdebugger.XDebuggerManager
import com.intellij.xdebugger.XDebuggerUtil
import com.intellij.xdebugger.breakpoints.XBreakpointManager
import com.intellij.xdebugger.breakpoints.XBreakpointProperties
import com.intellij.xdebugger.breakpoints.XLineBreakpoint
import com.intellij.xdebugger.breakpoints.XLineBreakpointType
import com.jsviewlib.idemcp.util.onEdt
import com.jsviewlib.idemcp.util.resolveFile
import kotlinx.serialization.Serializable
import kotlin.coroutines.coroutineContext

@Serializable
data class BreakpointInfo(val fileUrl: String, val line: Int, val enabled: Boolean)

@Serializable
data class BreakpointList(val breakpoints: List<BreakpointInfo>)

/** MCP tools for managing line breakpoints. */
class BreakpointToolset : McpToolset {

    @McpTool(name = "idemcp_set_breakpoint")
    @McpDescription("Set a line breakpoint. filePath is absolute or project-relative; line is 1-based (as in the editor gutter).")
    suspend fun set_breakpoint(
        @McpDescription("Absolute or project-relative path to the file") filePath: String,
        @McpDescription("1-based line number") line: Int,
    ): String {
        val project = coroutineContext.project
        val file = resolveFile(project, filePath) ?: mcpFail("file not found: $filePath")
        val line0 = line - 1
        if (line0 < 0) mcpFail("line must be >= 1")

        return onEdt {
            val mgr = breakpointManager(project)
            if (findLineBreakpoint(mgr, file.url, line0) != null) {
                return@onEdt "breakpoint already set at $filePath:$line"
            }
            @Suppress("UNCHECKED_CAST")
            val type = (XDebuggerUtil.getInstance().lineBreakpointTypes
                .firstOrNull { it.canPutAt(file, line0, project) }
                ?: mcpFail("cannot set a breakpoint at $filePath:$line")) as XLineBreakpointType<XBreakpointProperties<*>>
            val props = type.createBreakpointProperties(file, line0)
            ApplicationManager.getApplication().runWriteAction {
                mgr.addLineBreakpoint(type, file.url, line0, props)
            }
            "set breakpoint at $filePath:$line"
        }
    }

    @McpTool(name = "idemcp_remove_breakpoint")
    @McpDescription("Remove the line breakpoint at the given file and 1-based line, if one exists.")
    suspend fun remove_breakpoint(
        @McpDescription("Absolute or project-relative path to the file") filePath: String,
        @McpDescription("1-based line number") line: Int,
    ): String {
        val project = coroutineContext.project
        val file = resolveFile(project, filePath) ?: mcpFail("file not found: $filePath")
        val line0 = line - 1
        return onEdt {
            val mgr = breakpointManager(project)
            val bp = findLineBreakpoint(mgr, file.url, line0) ?: mcpFail("no breakpoint at $filePath:$line")
            ApplicationManager.getApplication().runWriteAction { mgr.removeBreakpoint(bp) }
            "removed breakpoint at $filePath:$line"
        }
    }

    @McpTool(name = "idemcp_list_breakpoints")
    @McpDescription("List all line breakpoints with their file, 1-based line, and enabled state.")
    suspend fun list_breakpoints(): BreakpointList {
        val project = coroutineContext.project
        val bps = onEdt {
            breakpointManager(project).allBreakpoints
                .filterIsInstance<XLineBreakpoint<*>>()
                .map { BreakpointInfo(it.fileUrl, it.line + 1, it.isEnabled) }
        }
        return BreakpointList(bps)
    }

    private fun breakpointManager(project: Project): XBreakpointManager =
        XDebuggerManager.getInstance(project).breakpointManager

    private fun findLineBreakpoint(mgr: XBreakpointManager, fileUrl: String, line0: Int): XLineBreakpoint<*>? =
        mgr.allBreakpoints
            .filterIsInstance<XLineBreakpoint<*>>()
            .firstOrNull { it.fileUrl == fileUrl && it.line == line0 }
}
