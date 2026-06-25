package com.jsviewlib.idemcp

import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import com.jsviewlib.idemcp.tools.debug.BreakpointToolset
import com.jsviewlib.idemcp.tools.project.ProjectToolset
import com.jsviewlib.idemcp.tools.run.RunToolset
import com.jsviewlib.idemcp.tools.toolwindow.ToolWindowToolset
import com.jsviewlib.idemcp.tools.vcs.ChangelistToolset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class McpToolsTest {

    private val toolsets: List<McpToolset> = listOf(
        ChangelistToolset(),
        RunToolset(),
        BreakpointToolset(),
        ToolWindowToolset(),
        ProjectToolset(),
    )

    private fun toolMethods() = toolsets.flatMap { toolset ->
        toolset.javaClass.declaredMethods.filter { it.isAnnotationPresent(McpTool::class.java) }
    }

    @Test
    fun toolNamesAreUniqueAndNonBlank() {
        val names = toolMethods().map {
            it.getAnnotation(McpTool::class.java).name.ifBlank { it.name }
        }
        assertTrue("expected to discover MCP tools", names.isNotEmpty())
        names.forEach { assertTrue("tool name must not be blank", it.isNotBlank()) }
        assertEquals("tool names must be unique", names.size, names.toSet().size)
    }

    @Test
    fun everyToolHasADescription() {
        toolMethods().forEach { method ->
            assertTrue(
                "tool ${method.name} must have an @McpDescription",
                method.isAnnotationPresent(McpDescription::class.java),
            )
        }
    }
}
