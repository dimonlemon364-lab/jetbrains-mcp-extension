<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# Ide-mcp Changelog

## [Unreleased]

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
