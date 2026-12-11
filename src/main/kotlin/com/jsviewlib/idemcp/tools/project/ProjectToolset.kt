package com.jsviewlib.idemcp.tools.project

import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import com.intellij.mcpserver.project
import com.intellij.openapi.project.DumbService
import kotlinx.coroutines.delay
import kotlin.coroutines.coroutineContext

/** MCP tools for project lifecycle. */
class ProjectToolset : McpToolset {

    @McpTool(name = "idemcp_wait_until_project_loaded")
    @McpDescription("Wait until the project has finished loading/indexing (DumbService is smart). Returns once ready or when the timeout elapses.")
    suspend fun wait_until_project_loaded(
        @McpDescription("Maximum time to wait, in milliseconds (default 120000)") timeoutMs: Long = 120_000,
    ): String {
        val project = coroutineContext.project
        val dumbService = DumbService.getInstance(project)
        val deadline = System.currentTimeMillis() + timeoutMs
        while (dumbService.isDumb && System.currentTimeMillis() < deadline) {
            delay(100)
        }
        return if (dumbService.isDumb) {
            "timed out after ${timeoutMs}ms; project is still indexing"
        } else {
            "project loaded (indexing complete)"
        }
    }
}
