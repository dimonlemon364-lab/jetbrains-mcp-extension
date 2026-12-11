package com.jsviewlib.idemcp.tools.vcs

import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import com.intellij.mcpserver.mcpFail
import com.intellij.mcpserver.project
import com.intellij.openapi.project.Project
import com.intellij.openapi.vcs.changes.ChangeListManager
import com.intellij.openapi.vcs.changes.LocalChangeList
import com.intellij.openapi.vcs.ex.PartialLocalLineStatusTracker
import com.intellij.openapi.vcs.ex.Range
import com.intellij.openapi.vcs.impl.LineStatusTrackerManager
import com.intellij.openapi.vfs.VirtualFile
import com.jsviewlib.idemcp.util.onEdt
import com.jsviewlib.idemcp.util.resolveFile
import kotlinx.serialization.Serializable
import java.util.BitSet
import kotlin.coroutines.coroutineContext

@Serializable
data class ChangelistInfo(val name: String, val comment: String, val isDefault: Boolean, val changeCount: Int)

@Serializable
data class ChangelistList(val changelists: List<ChangelistInfo>)

/** A 1-based, inclusive line range identifying changes within a file. */
@Serializable
data class LineRange(val start: Int, val end: Int)

@Serializable
data class FileChange(val startLine: Int, val endLine: Int, val type: String, val changelist: String)

@Serializable
data class FileChangesResult(val changes: List<FileChange>, val note: String = "")

@Serializable
data class MoveChangesResult(val targetChangelist: String, val movedHunks: Int, val movedRanges: List<LineRange>)

/** MCP tools for working with VCS changelists. */
class ChangelistToolset : McpToolset {

    @McpTool(name = "idemcp_list_changelists")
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

    @McpTool(name = "idemcp_create_changelist")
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

    @McpTool(name = "idemcp_switch_changelist")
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

    @McpTool(name = "idemcp_delete_changelist")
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

    @McpTool(name = "idemcp_list_file_changes")
    @McpDescription(
        "List the changed regions (hunks) in a file: each hunk's 1-based line range, change type " +
            "(inserted/modified/deleted), and the changelist it currently belongs to.",
    )
    suspend fun list_file_changes(
        @McpDescription("Absolute or project-relative file path") filePath: String,
    ): FileChangesResult {
        val project = coroutineContext.project
        val file = resolveFile(project, filePath) ?: mcpFail("file not found: $filePath")
        return onEdt {
            val tracker = partialTracker(project, file)
                ?: return@onEdt FileChangesResult(
                    emptyList(),
                    "No partial change tracking for this file. Open it in the editor and ensure it has uncommitted changes.",
                )
            val idToName = ChangeListManager.getInstance(project).changeLists.associate { it.id to it.name }
            val changes = tracker.getRanges().orEmpty().map { range ->
                FileChange(
                    startLine = range.line1 + 1,
                    endLine = range.line2,
                    type = rangeTypeName(range.type),
                    changelist = idToName[range.changelistId] ?: range.changelistId,
                )
            }
            FileChangesResult(changes)
        }
    }

    @McpTool(name = "idemcp_move_changes_to_changelist")
    @McpDescription(
        "Move the changed hunks overlapping the given 1-based line ranges into the named changelist. " +
            "Use idemcp_list_file_changes first to discover hunk line ranges.",
    )
    suspend fun move_changes_to_changelist(
        @McpDescription("Absolute or project-relative file path") filePath: String,
        @McpDescription("Target changelist name") changelistName: String,
        @McpDescription("1-based inclusive line ranges of the changes to move") ranges: List<LineRange>,
        @McpDescription("Create the changelist if it does not exist") createIfMissing: Boolean = false,
    ): MoveChangesResult {
        val project = coroutineContext.project
        if (ranges.isEmpty()) mcpFail("no line ranges provided")
        val file = resolveFile(project, filePath) ?: mcpFail("file not found: $filePath")
        return onEdt {
            val clm = ChangeListManager.getInstance(project)
            val target: LocalChangeList = clm.findChangeList(changelistName)
                ?: if (createIfMissing) clm.addChangeList(changelistName, "") else mcpFail("changelist '$changelistName' not found")
            val tracker = partialTracker(project, file)
                ?: mcpFail("no movable changes for $filePath; open it in the editor and ensure it has uncommitted changes")

            val bits = BitSet()
            for (r in ranges) {
                val from = (r.start - 1).coerceAtLeast(0)
                val to = r.end - 1
                if (to >= from) bits.set(from, to + 1)
            }
            val matched = tracker.getRangesForLines(bits).orEmpty()
            tracker.moveToChangelist(bits, target)
            MoveChangesResult(
                targetChangelist = changelistName,
                movedHunks = matched.size,
                movedRanges = matched.map { LineRange(it.line1 + 1, it.line2) },
            )
        }
    }

    private fun partialTracker(project: Project, file: VirtualFile): PartialLocalLineStatusTracker? =
        LineStatusTrackerManager.getInstance(project).getLineStatusTracker(file) as? PartialLocalLineStatusTracker

    private fun rangeTypeName(type: Byte): String = when (type) {
        Range.INSERTED -> "inserted"
        Range.DELETED -> "deleted"
        Range.MODIFIED -> "modified"
        else -> "unknown"
    }
}
