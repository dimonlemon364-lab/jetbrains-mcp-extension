package com.jsviewlib.idemcp.tools

import com.intellij.mcpserver.annotations.McpTool
import com.jsviewlib.idemcp.tools.debug.BreakpointToolset
import com.jsviewlib.idemcp.tools.project.ProjectToolset
import com.jsviewlib.idemcp.tools.run.RunToolset
import com.jsviewlib.idemcp.tools.toolwindow.ToolWindowToolset
import com.jsviewlib.idemcp.tools.vcs.ChangelistToolset
import org.junit.Assert.assertEquals
import org.junit.Test

class McpTool_name_Test {

    @Test
    fun carries_the_idemcp_prefix_so_it_does_not_clash_with_built_in_tools() {
        // given
        val toolsets = listOf(
            ChangelistToolset(),
            RunToolset(),
            BreakpointToolset(),
            ToolWindowToolset(),
            ProjectToolset(),
        )

        // when
        val namesWithoutPrefix = toolsets
            .flatMap { it.javaClass.declaredMethods.toList() }
            .mapNotNull { it.getAnnotation(McpTool::class.java)?.name }
            .filterNot { it.startsWith("idemcp_") }

        // then
        assertEquals(emptyList<String>(), namesWithoutPrefix)
    }
}
