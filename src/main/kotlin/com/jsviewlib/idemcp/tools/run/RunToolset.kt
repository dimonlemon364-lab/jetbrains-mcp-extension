package com.jsviewlib.idemcp.tools.run

import com.intellij.execution.ExecutionManager
import com.intellij.execution.ProgramRunnerUtil
import com.intellij.execution.RunManager
import com.intellij.execution.RunnerAndConfigurationSettings
import com.intellij.execution.executors.DefaultDebugExecutor
import com.intellij.execution.impl.ExecutionManagerImpl
import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import com.intellij.mcpserver.mcpFail
import com.intellij.mcpserver.project
import com.intellij.openapi.project.Project
import com.jsviewlib.idemcp.util.onEdt
import kotlin.coroutines.coroutineContext

/**
 * MCP tools for run/debug lifecycle that the IDE's built-in ExecutionToolset does not provide
 * (it already offers get_run_configurations and execute_run_configuration). We add: selecting the
 * active configuration, debugging, and stopping.
 */
class RunToolset : McpToolset {

    @McpTool(name = "idemcp_select_run_configuration")
    @McpDescription("Select the named run/debug configuration as the active one in the toolbar dropdown.")
    suspend fun select_run_configuration(
        @McpDescription("Name of the run configuration to select") name: String,
    ): String {
        val rm = RunManager.getInstance(coroutineContext.project)
        return onEdt {
            val settings = rm.findConfigurationByName(name) ?: mcpFail("run configuration '$name' not found")
            rm.selectedConfiguration = settings
            "selected run configuration '$name'"
        }
    }

    @McpTool(name = "idemcp_debug_configuration")
    @McpDescription("Debug a run configuration. Pass configName to debug a specific one, or omit to debug the selected one.")
    suspend fun debug_configuration(
        @McpDescription("Name of the run configuration; omit to use the selected one") configName: String? = null,
    ): String {
        val project = coroutineContext.project
        val settings = resolveSettings(project, configName) ?: mcpFail(noConfigError(configName))
        onEdt { ProgramRunnerUtil.executeConfiguration(settings, DefaultDebugExecutor.getDebugExecutorInstance()) }
        return "started debugging run configuration '${settings.name}'"
    }

    @McpTool(name = "idemcp_stop_running")
    @McpDescription("Stop all currently running or debugging processes started from run configurations.")
    suspend fun stop_running(): String {
        val project = coroutineContext.project
        val em = ExecutionManager.getInstance(project) as ExecutionManagerImpl
        val descriptors = em.getRunningDescriptors { true }
        if (descriptors.isEmpty()) return "no running processes"
        onEdt { descriptors.forEach { ExecutionManagerImpl.stopProcess(it) } }
        return "stopped ${descriptors.size} running process(es)"
    }

    private fun resolveSettings(project: Project, configName: String?): RunnerAndConfigurationSettings? {
        val rm = RunManager.getInstance(project)
        return if (configName != null) rm.findConfigurationByName(configName) else rm.selectedConfiguration
    }

    private fun noConfigError(configName: String?): String =
        if (configName != null) "run configuration '$configName' not found"
        else "no run configuration is currently selected"
}
