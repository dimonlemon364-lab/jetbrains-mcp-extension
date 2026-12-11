# Ide-mcp

Give AI agents control of your JetBrains IDE through its **built-in Model Context Protocol (MCP)
server**. `ide-mcp` contributes the IDE-automation tools that the bundled MCP server does **not**
ship — changelists, debugging, breakpoints, run control, and tool-window output — so an agent can
*drive the IDE*, not just edit files.

It plugs into the integrated MCP server (bundled in IntelliJ-based IDEs since 2025.2) via the
`com.intellij.mcpServer` extension point, so there is no separate server to run, configure, or expose
— the IDE owns the transport and port.

It also adds a **Settings → Tools → MCP Server Install Helper** page that enables the MCP server in
one click and gives you ready-to-copy connect commands for the current project.

## What it adds (vs. the built-in MCP server)

The IDE's built-in MCP server is strong on file/code work (read/replace/search text, file tree,
refactoring, formatting, terminal, per-file problems, triggering a build). It is missing IDE
*control*. This plugin fills exactly those gaps:

| Capability | Built-in MCP | This plugin |
|---|---|---|
| List / create / switch / delete **changelists** | ✗ (only `get_repositories`) | ✅ |
| Move **specific changed hunks** of a file between changelists | ✗ | ✅ |
| Set / remove / list **breakpoints** | ✗ (no debugger tools) | ✅ |
| **Debug** a configuration | ✗ (run only) | ✅ |
| **Stop** running processes | ✗ | ✅ |
| **Select** the active run configuration | ✗ | ✅ |
| Read the **Debug** session (state, location, console) | ✗ | ✅ |
| Read the project-wide **Problems** view | partial (`get_file_problems`, one file) | ✅ |
| Read existing **Build** output (without rebuilding) | partial (`build_project` triggers a build) | ✅ |
| **Wait** until the project finishes indexing | ✗ | ✅ |

Tools the built-in server already covers (listing run configs, plain run, file/text/search,
refactoring) are intentionally **not** duplicated.

All tools of this plugin carry the prefix `idemcp_`. Newer IDE versions (2026.x) ship built-in tools
with the same plain names (e.g. changelist or breakpoint tools); the prefix keeps both sets available
side by side, so the agent can always call the more capable `idemcp_*` variant.

## Tools

**Changelists & file changes**

| Tool | Description |
|---|---|
| `idemcp_list_changelists` | List all changelists and which is active. |
| `idemcp_create_changelist` | Create a changelist (name + optional comment). |
| `idemcp_switch_changelist` | Make a changelist the active/default one. |
| `idemcp_delete_changelist` | Delete a changelist (not the default). |
| `idemcp_list_file_changes` | List a file's changed hunks (1-based line range, type, current changelist). |
| `idemcp_move_changes_to_changelist` | Move the hunks overlapping given line ranges into a changelist. |

A typical partial-changelist flow: call `idemcp_list_file_changes` to see a file's hunks, then
`idemcp_move_changes_to_changelist` with the line ranges you want (set `createIfMissing` to make the target
on the fly).

**Run & debug control**

| Tool | Description |
|---|---|
| `idemcp_select_run_configuration` | Select the active configuration in the toolbar dropdown. |
| `idemcp_debug_configuration` | Start a debug session for a named or the selected configuration. |
| `idemcp_stop_running` | Stop all running/debugging processes. |

**Breakpoints**

| Tool | Description |
|---|---|
| `idemcp_set_breakpoint` | Set a line breakpoint (`filePath`, 1-based `line`). |
| `idemcp_remove_breakpoint` | Remove a line breakpoint. |
| `idemcp_list_breakpoints` | List all line breakpoints. |

**Tool-window readers**

| Tool | Description |
|---|---|
| `idemcp_read_problems` | Read the Problems tool window. |
| `idemcp_read_build_output` | Read the most recent Build tool window output. |
| `idemcp_read_debug_output` | Read the current debug session: state, location, console. |

**Project lifecycle**

| Tool | Description |
|---|---|
| `idemcp_wait_until_project_loaded` | Block until indexing completes (or `timeoutMs`). |

## Requirements

- An IntelliJ-based IDE **2026.3+** (built against IntelliJ IDEA 2026.3.1) with the bundled
  **MCP Server** plugin (included since 2025.2).

## Install

- **From a release:** download the plugin ZIP and install via
  **Settings → Plugins → ⚙ → Install Plugin from Disk…**, then restart.
- **From source:** `./gradlew buildPlugin` produces `build/distributions/ide-mcp-<version>.zip`,
  then install that ZIP as above.

## Enable & connect

**Easiest:** open **Settings → Tools → MCP Server Install Helper** (added by this plugin) → click
**Enable**, then **Copy** the connect command for the current project and run/paste it into your agent.

Manually:

1. **Settings → Tools → MCP Server** → enable **MCP Server** (accept the consent dialog).
2. Connect your MCP client using that page's **Auto-Configure** / **Copy Config**, or for the
   Claude Code CLI: `claude mcp add --transport sse jetbrains http://localhost:<port>/sse`
   (the port is shown on the settings page; default `64342`).
3. Open the project you want the agent to drive — tools act on the active project.

## Development

```bash
./gradlew runIde         # launch a sandbox IDE with the plugin loaded
./gradlew test           # run tests
./gradlew verifyPlugin   # verify IDE compatibility
./gradlew buildPlugin    # build the distributable ZIP
```

Sources live under `src/main/kotlin/com/jsviewlib/idemcp/`. Each tool group is an
`com.intellij.mcpserver.McpToolset` with `@McpTool`-annotated `suspend` functions, registered in
`src/main/resources/META-INF/plugin.xml`. See `CLAUDE.md` for architecture notes.
