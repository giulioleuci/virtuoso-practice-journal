# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository. Everything about the project itself is in `AGENTS.md`, shared with other agents:

@AGENTS.md

## Codebase Analysis via codebase-memory-mcp (MANDATORY)

You have access to the `codebase-memory-mcp` tool, which maintains a compiled Knowledge Graph of this entire ecosystem (powered by tree-sitter and SQLite). **You MUST use this MCP to navigate, query, trace, and review the code** rather than reading raw text files or relying on simple text searches. This prevents context-window bloat, hallucinations, and missed dependencies. Name of project: `home-giulio-Desktop-virtuoso-practice-journal-kotlin`. Run `index_repository` again after large changes; if it answers `degraded`, run it once more.

## Skills

- `ponytail` (level ultra) for every change of code, `ponytail-audit` after larger ones; fix what it finds at once.
- From Google's [android/skills](https://github.com/android/skills), installed in `~/.claude/skills`: `jetpack-compose-performance`, `adaptive`, `navigation-3`, `testing-setup`, `r8-analyzer`, `android-intent-security`. Where they ask for layers this project leaves out (ViewModels, Hilt, Room), `AGENTS.md` wins.
