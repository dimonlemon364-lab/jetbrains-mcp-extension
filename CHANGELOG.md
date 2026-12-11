<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# Ide-mcp Changelog

## Unreleased

### Changed

- All tools are now named with the prefix `idemcp_` (e.g. `idemcp_list_changelists`,
  `idemcp_move_changes_to_changelist`) so they no longer clash with the same-named tools that the
  built-in MCP server ships in IntelliJ 2026.x.
- Built against IntelliJ IDEA 2026.3.1; requires 2026.3 or newer.
- Declares dependencies on the VCS plugin (`com.intellij.platform.vcs`) and the XDebugger module
  (`com.intellij.modules.xdebugger`), which were split out of the core platform in 2026.x.
- Kotlin 2.4.21 (needed for the JDK 25 target of IntelliJ 2026.3) and IntelliJ Platform Gradle
  Plugin 2.20.1.

## 1.0.1 - 2026-06-25

### Added

- Move specific changed hunks of a file between changelists:
  - `list_file_changes` — list a file's changed hunks (1-based line range, type, current changelist).
  - `move_changes_to_changelist` — move the hunks overlapping given line ranges into a changelist.

## 1.0.0 - 2026-06-25

### Added

- Initial release. MCP tools that complement the IDE's built-in MCP server, contributed via the
  `com.intellij.mcpServer` extension point:
  - Changelists: `list_changelists`, `create_changelist`, `switch_changelist`, `delete_changelist`.
  - Breakpoints: `set_breakpoint`, `remove_breakpoint`, `list_breakpoints`.
  - Run control: `select_run_configuration`, `debug_configuration`, `stop_running`.
  - Tool-window readers: `read_problems`, `read_build_output`, `read_debug_output`.
  - Project lifecycle: `wait_until_project_loaded`.
- **Settings → Tools → MCP Server Install Helper** — one-click enable of the IDE's MCP server (with
  optional "brave mode") and ready-to-copy connect commands for the current project.
