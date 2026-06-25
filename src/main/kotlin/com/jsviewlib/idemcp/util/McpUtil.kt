package com.jsviewlib.idemcp.util

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile

/**
 * Runs [compute] on the EDT and returns its result. Used for model mutations and Swing/tool-window
 * reads, both of which must happen on the EDT. MCP toolset methods are invoked off the EDT, but this
 * guards against re-entrancy by running inline if already on the EDT.
 */
fun <T> onEdt(compute: () -> T): T {
    val app = ApplicationManager.getApplication()
    if (app.isDispatchThread) return compute()
    var result: Result<T>? = null
    app.invokeAndWait { result = runCatching(compute) }
    return result!!.getOrThrow()
}

/**
 * Resolves a file path to a [VirtualFile]. Accepts an absolute path or a path relative to the
 * project base directory. Returns null if the file cannot be found.
 */
fun resolveFile(project: Project, path: String): VirtualFile? {
    val lfs = LocalFileSystem.getInstance()
    lfs.findFileByPath(path)?.let { return it }
    val base = project.basePath ?: return null
    return lfs.findFileByPath("$base/${path.removePrefix("/")}")
}
