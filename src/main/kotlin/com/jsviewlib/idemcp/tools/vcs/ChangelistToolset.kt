package com.jsviewlib.idemcp.tools.vcs

import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import com.intellij.mcpserver.mcpFail
import com.intellij.mcpserver.project
import com.intellij.openapi.vcs.changes.ChangeListManager
import com.jsviewlib.idemcp.util.onEdt
import kotlinx.serialization.Serializable
import kotlin.coroutines.coroutineContext

@Serializable
data class ChangelistInfo(val name: String, val comment: String, val isDefault: Boolean, val changeCount: Int)

@Serializable
data class ChangelistList(val changelists: List<ChangelistInfo>)

/** MCP tools for working with VCS changelists. */
class ChangelistToolset : McpToolset {

    @McpTool
    @McpDescription("List all VCS changelists, including which one is the active (default) changelist.")
    suspend fun list_changelists(): ChangelistList {
        val project = coroutineContext.project
        val clm = ChangeListManager.getInstance(project)
        val lists = onEdt {
            clm.changeLists.map {
                ChangelistInfo(it.name, it.comment ?: "", it.isDefault, it.changes.size)
            }
        }
        return ChangelistList(lists)
    }

    @McpTool
    @McpDescription("Create a new VCS changelist with the given name and optional comment.")
    suspend fun create_changelist(
        @McpDescription("Name of the new changelist") name: String,
        @McpDescription("Optional comment/description") comment: String = "",
    ): String {
        if (name.isBlank()) mcpFail("changelist name must not be blank")
        val project = coroutineContext.project
        val clm = ChangeListManager.getInstance(project)
        return onEdt {
            if (clm.findChangeList(name) != null) mcpFail("changelist '$name' already exists")
            clm.addChangeList(name, comment)
            "created changelist '$name'"
        }
    }

    @McpTool
    @McpDescription("Make the named changelist the active (default) changelist that new changes go to.")
    suspend fun switch_changelist(
        @McpDescription("Name of the changelist to activate") name: String,
    ): String {
        val project = coroutineContext.project
        val clm = ChangeListManager.getInstance(project)
        return onEdt {
            val list = clm.findChangeList(name) ?: mcpFail("changelist '$name' not found")
            clm.defaultChangeList = list
            "switched active changelist to '$name'"
        }
    }

    @McpTool
    @McpDescription("Delete the named changelist. The default changelist cannot be deleted.")
    suspend fun delete_changelist(
        @McpDescription("Name of the changelist to delete") name: String,
    ): String {
        val project = coroutineContext.project
        val clm = ChangeListManager.getInstance(project)
        return onEdt {
            val list = clm.findChangeList(name) ?: mcpFail("changelist '$name' not found")
            if (list.isDefault) mcpFail("cannot delete the default changelist '$name'")
            clm.removeChangeList(list)
            "deleted changelist '$name'"
        }
    }
}
