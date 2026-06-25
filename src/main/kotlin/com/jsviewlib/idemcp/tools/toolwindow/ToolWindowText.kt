package com.jsviewlib.idemcp.tools.toolwindow

import com.intellij.openapi.editor.impl.EditorComponentImpl
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.ToolWindowManager
import java.awt.Component
import java.awt.Container
import javax.swing.JTree
import javax.swing.text.JTextComponent

/**
 * Best-effort text extraction from a tool window. The Build/Problems/Debug tool windows have no clean
 * "get all text" API, so we walk their Swing component tree and collect text from editors (consoles),
 * text components, and trees. Must be called on the EDT.
 */
internal fun readToolWindowText(project: Project, toolWindowId: String): String? {
    val tw = ToolWindowManager.getInstance(project).getToolWindow(toolWindowId) ?: return null
    val sb = StringBuilder()
    for (content in tw.contentManager.contents) {
        content.displayName?.let { sb.append("=== ").append(it).appendLine(" ===") }
        collectText(content.component, sb)
    }
    return sb.toString().trim().ifEmpty { null }
}

private fun collectText(root: Component, sb: StringBuilder) {
    when (root) {
        is EditorComponentImpl -> root.editor.document.text.let { if (it.isNotBlank()) sb.appendLine(it) }
        is JTree -> sb.append(treeText(root))
        is JTextComponent -> root.text?.let { if (it.isNotBlank()) sb.appendLine(it) }
    }
    if (root is Container) {
        for (child in root.components) collectText(child, sb)
    }
}

private fun treeText(tree: JTree): String {
    val model = tree.model ?: return ""
    val sb = StringBuilder()
    fun walk(node: Any?, depth: Int) {
        if (node == null) return
        val label = node.toString()
        if (label.isNotBlank()) sb.append("  ".repeat(depth)).appendLine(label)
        for (i in 0 until model.getChildCount(node)) walk(model.getChild(node, i), depth + 1)
    }
    walk(model.root, 0)
    return sb.toString()
}
