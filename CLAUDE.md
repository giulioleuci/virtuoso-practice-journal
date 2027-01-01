# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository. Everything about the project itself is in `AGENTS.md`, shared with other agents:

@AGENTS.md

## Rules
Mandatory: use `ponytail ultra` and `codebase-memory-mcp`.

## Branches

Work only on `main`, the Kotlin app. `react` and `react-native` are deprecated and exist only for history: no commits, tags or ports there.

## Store builds

Whatever is built for Play or F-Droid takes `-PStore` (`BuildConfig.STORE`): a store forbids or duplicates an app that offers its own update. A new way out of the app to an APK or an update goes behind the same flag. Details in `AGENTS.md`, under "Releases and APK updates".

## User manual

`docs/user/en` and `docs/user/it` hold the manual for users, which refers to version **0.10.3**. Update both languages whenever a change alters what a user sees or does, and the version at every release. Use the `humanizer` skill for its text. Beside it, `docs/user/<language>/quick` is the quick-start guide to the first day with the app, linked from the manual and the landing page: keep it true in the same way. Details in `AGENTS.md`, under "User manual".

## Codebase Analysis via codebase-memory-mcp (MANDATORY)

You have access to the `codebase-memory-mcp` tool, which maintains a compiled Knowledge Graph of this entire ecosystem (powered by tree-sitter and SQLite). **You MUST use this MCP to navigate, query, trace, and review the code** rather than reading raw text files or relying on simple text searches. This prevents context-window bloat, hallucinations, and missed dependencies. Name of project: `home-giulio-Desktop-virtuoso-practice-journal-kotlin`. Run `index_repository` again after large changes; if it answers `degraded`, run it once more.

## Kotlin language server

`.claude/settings.json` enables the `kotlin-lsp` plugin, which needs JetBrains' [kotlin-lsp](https://github.com/Kotlin/kotlin-lsp/releases) on the PATH: unpack the standalone archive and link its `bin/intellij-server` as `~/.local/bin/kotlin-lsp`. It imports the Gradle project by itself.

- **It starts with the first question and answers while it is still importing, with whatever it has:** a reference list may then hold the declaration alone. Ask once, wait a minute, ask again, and only then trust it.
- The graph finds and explains code; the `LSP` tool answers exactly about one symbol: `findReferences` before renaming or deleting it, `hover` for an inferred type, `incomingCalls` for its callers.
- Its diagnostics appear after an edit. Fix them, except for the ones this code goes against on purpose:
  - `EnumEntryName`: lowercase entries are the values written in the journal and in backups; renaming one breaks both.
  - `ConstPropertyName`: the names of `Icons`.
  - `DestructuringDeclaration`, `CustomComponentDestructuringMigration`, `DestructingShortFormNameMismatch`, `CollectionConcatenationToBuildCollection`, `ConvertLongToDuration`: style only.
  - `ReplaceJavaStaticMethodWithKotlinAnalog`: `Math.round` gives 0 for NaN, where `roundToLong` throws.
  - `SimplifiableCallChain`: right only when the lambda calls no composable, as `joinToString` is not inline.
- It is an alpha: Gradle, lint and the tests have the last word.

## Skills

- `ponytail` (level ultra) for every change of code, `ponytail-audit` after larger ones; fix what it finds at once.
- From Google's [android/skills](https://github.com/android/skills), installed in `.claude/skills` (not in git): `jetpack-compose-performance`, `adaptive`, `edge-to-edge`, `navigation-3`, `testing-setup`, `r8-analyzer`, `android-intent-security`. Where they ask for layers this project leaves out (ViewModels, Hilt, Room), `AGENTS.md` wins.
