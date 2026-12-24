# CLAUDE.md

> **Deprecated branch.** Replaced by `react-native`, itself replaced by the Kotlin app on `main`. No new features here, and no `v*` tags: releases are shared, and a tag would offer this app to everyone.

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```bash
# Development
npm run dev          # Start dev server on port 8080

# Build
npm run build        # Production build
npm run build:dev    # Development build

# Testing
npm run test         # Run all tests once
npm run test:watch   # Run tests in watch mode

# Linting
npm run lint         # Run ESLint

To run a single test file: `npx vitest run src/lib/services/tasks.test.ts`
```

## Codebase Analysis via codebase-memory-mcp (MANDATORY)

You have access to the `codebase-memory-mcp` tool, which maintains a compiled Knowledge Graph of this entire ecosystem (powered by tree-sitter and SQLite). **You MUST use this MCP to navigate, query, trace, and review the code** rather than reading raw text files or relying on simple text searches. This prevents context-window bloat, hallucinations, and missed dependencies. Name of project: `home-giulio-Desktop-virtuoso-practice-journal`.

## Architecture

**Virtuoso** is a local-first SPA for musicians to track practice sessions, repertoire, lessons, and tasks. All data lives in the browser via IndexedDB (Dexie).

### Stack

- **React 19 (with React Compiler) + TypeScript 7 + Vite** — SPA with React Router v7. `tsc` is TS 7 (`@typescript/native`); `typescript` is aliased to the TS 6 API because typescript-eslint/knip need it. Compiler runs via `@rolldown/plugin-babel` in `vite.config.ts` and `vitest.config.ts`; avoid `x!.y` on nullable state inside closures (it hoists the read into render). The `react-hooks` 7 Compiler lint rules are on: use `useLatest` (ref kept current after commit) and `useOnChange` (reset state when deps change) from `src/hooks/` instead of render-time `ref.current =` writes and set-state effects; effects that write drafts from stale renders should use `update((latest) => ...)`.
- **Dexie (IndexedDB)** — all persistence; no backend
- **shadcn/ui + Tailwind CSS 4** (legacy `tailwind.config.ts` loaded via `@config`) — UI components in `src/components/ui/`; custom theme colors (terracotta, sage, gold, blue, plum) with Cormorant Garamond / Inter / Manrope fonts
- **React Hook Form + Zod** — forms and validation; schemas in `src/lib/schemas.ts`

### Data Layer (`src/infrastructure/dexie/db.ts`)

All tables are defined in `src/infrastructure/dexie/db.ts`; v13 reshaped tasks/sessions/assignments and clears pre-release data. v14 back-fills session subject/content references and wipes nothing. v19 prunes untouched future routine/recurrence tasks beyond the 14-day window (also on every backup import). v20 only adds the `recurrence.kind` index, which finds series roots without scanning tasks. Key tables:

| Table | Purpose |
|---|---|
| `profile` | Single row (id: "me") — user settings, language, instrument |
| `subjects` | Study subjects (instrument, theory, composition) |
| `techniques` | Practice techniques linked to subjects |
| `library` | Repertoire/exercises/manuals/theory items |
| `segments` | Sub-sections of library items (e.g., movements) |
| `tasks` | Daily practice tasks (free-form, library item, or collection-based); `plan: SegmentEntry[]` holds per-section tempo/layers/techniques |
| `sessions` | Practice session logs: `marks: SegmentMark[]` (per-section tempo, confidence 1-5, layers, techniques) plus snapshot |
| `recurrences` | Recurring lesson schedule rules |
| `lessons` | Lesson logs with snapshot context |
| `assignments` | Teacher homework attached to a lesson from the moment it is written; `taskIds[]` links it to planned tasks |
| `collections` | Named groupings of library items |
| `collectionItems` | Many-to-many join between collections and library items |

**Patterns to know:**
- `deletedAt` timestamp used for soft deletes across most tables
- `SessionSnapshot` / `LessonSnapshot` are immutable context copies stored inside session/lesson records for historical fidelity
- Study methods: `SegmentEntry.methods` (names from `Subject.practiceModifiers`, shown as "Study methods") in plans and marks; `SegmentMark.assisted` true = result reached with them. Readiness, `latestMarks`/`lastMarkFor` and tempo progression read only clean results (`isClean` in `domain/logic/tempo.ts`); routine pool entries carry `methods`, series carry them via `seriesRepetitions`; methods added on the fly are offered as default next time (`tasks.methodHints`, `MethodsHint`: routine → pool via `addMethods`, series → `update(..., repeatInSeries)`)
- Tasks support three scope types: free-form, linked to a library item (with optional segment), or linked to a collection

### Service Layer (`src/lib/services/`)

`index.ts` re-exports the Dexie repositories (`src/infrastructure/repositories/dexie/`) under service names. Use cases live in `src/application/useCases/`. These are the place to add DB operations — not inside page components.

### Live Queries (`src/presentation/hooks/useEntities.ts`)

All data-fetching hooks live here, built on `usePresentationQuery` (Dexie `liveQuery`: re-reads only when a range it read changes). Components import these hooks, never Dexie.

`tasks` and `sessions` grow for years: read them by date range, id or item (`presentationReads.ts`), never whole. Small results shown on launch survive a restart in localStorage (`PERSISTED`); `backupRepository` clears them on wipe and import. Use `useLastLoaded` when a page or period changes, so the screen never blanks.

Pages are imported directly in `Index.tsx`: a `lazy` page shows its skeleton for 300ms even when already loaded. Only the pages with `recharts` stay split, through `preloaded`.

### Internationalization (`src/lib/i18n.tsx`)

Four languages supported: English, Italian, Spanish, German. Translation strings and context provider are in this single file. Access via the `useI18n()` hook.

### Page Structure

Pages are in `src/pages/`. Feature-scoped components (forms, cards, dialogs) live in `src/components/<feature>/`. Shared primitives (EmptyState, ErrorBoundary, StarRating) are in `src/components/shared/`.

### Testing

Vitest with jsdom; `fake-indexeddb` mocks IndexedDB so Dexie tests run in Node. Setup file is `src/test/setup.ts` (mocks `window.matchMedia`). Tests live co-located with service files in `src/lib/`.

## README screenshots

`docs/readme-screenshots/*.png` are embedded in all four READMEs (`README.md`, `.it`, `.es`, `.de`, always the same English images). Retake the affected images in the same change whenever a UI edit alters that page:

| Image | Page | Regenerate when you change |
|---|---|---|
| `today.png` | Diary "Today" (`/`), incl. skip badges and routine cards | `Diary.tsx`, task cards, `SkipBadge`, week strip, app shell/nav, theme tokens |
| `library.png` | Library (`/library`) | `Library.tsx`, library item cards, tabs, app shell/nav, theme tokens |
| `routine.png` | Routine editor (`/tasks/routines/edit/<Adaptive workshop id>`) | `RoutineBuilder` and `src/components/schedule/*` editors |
| `practice.png` | Practice mode opened from "Ballade — first theme (slow, voicing)" | `PracticeMode.tsx`, metronome controls, passage/repetition rows |
| `metronome.png` | Standalone metronome (`/metronome`) | `Metronome.tsx`, shared metronome controls |
| `methods-hint.png` | Today card offering last time's methods | `MethodsHint.tsx`, task cards in `Diary.tsx` |
| `methods-practice.png` | Practice mode, a method ticked, Outcome tab with "with methods" | `MethodsField.tsx`, outcome tab of `PracticeMode.tsx` |
| `recent-sessions.png` | Practice mode, tempo-history chip opened | `RecentRunsSheet.tsx`, `MarkResult.tsx` |
| `merge-hint.png` / `merge-done.png` | Practice mode on "Ballade — Intro + First theme" before / after "Together from here on" | `MergeHint` in `WholePieceHint.tsx` |
| `library-editor.png` | Library "Edit item" sheet on "Ballade", first section opened | `NewLibraryItemSheet.tsx`, `SegmentsEditor.tsx`, `LibraryItemKindFields.tsx` |
| `teacher-questions.png` | "Ask the Teacher" sheet from the Library (a question being written, one open) | `ItemHelpSheet.tsx` |
| `teacher-answers.png` | "Teacher's answers" sheet opened from the Hanon card on Today | `TeacherAnswersSheet.tsx` |
| `repertoire.png` / `events.png` | Repertoire (`/library/repertoire`) and Performances (`?tab=performances`) tabs | `pages/Repertoire.tsx`, `PerformanceEventSheet.tsx` |

Global UI changes (fonts, colors, buttons, nav, density) affect all of them: retake all. Every image is 412x915 (the READMEs show each at `width="160"`): keep new ones the same size.

**Always generate them from the same fixture:** `docs/readme-screenshots/fixture.json`, a fictitious backup (English piano data: skipped runs at three levels, routines, a series whose last run added a method, sections ready to merge). `load.mjs` imports it through the real backup import and moves every date and weekday rule so the fixture's day becomes the real today (lessons are off that day, so Today opens on the tasks). Never hand-edit data in the browser for a screenshot.

Procedure: `npm run dev`, then run `docs/readme-screenshots/shots.js` with the Playwright MCP `browser_run_code_unsafe` (`filename`) on a fresh origin (`http://127.0.0.1:8080`, not `localhost`). It loads the fixture, sets 412x915, hides scrollbars, blurs focus, keeps text at 100% and writes every image. To add a scenario or after a schema change: load the fixture (`await (await import("/docs/readme-screenshots/load.mjs")).default()`), edit it in the app, export with `copy(await (await import("/docs/readme-screenshots/load.mjs")).exportFixture())`, save over `fixture.json` and keep `src/application/useCases/readmeFixture.test.ts` green (it checks the fixture still imports and that dates shift correctly).

## Releases and APK updates

- **Version:** `package.json` is the single source (SemVer). `vite.config.ts` injects `__APP_VERSION__` and `__APP_BUILD__` (commit count, also the Android `versionCode`); CI passes `VERSION_CODE`/`VERSION_NAME` to `android/app/build.gradle`.
- **Release:** `npm version minor` (or `patch`/`major`), then `git push --follow-tags`. The tag `v*` triggers `.github/workflows/release.yml` (tag must equal `package.json` version): web build, `cap sync`, `./gradlew assembleRelease`, GitHub Release with `virtuoso.apk` attached and generated notes.
- **In-app check:** `src/lib/updates.ts` + `UpdateNotice` (mounted in `Index.tsx`) read `releases/latest` on each Android launch; when newer, a toast offers `releases/latest/download/virtuoso.apk`, which opens in the browser. Installing is manual; there is no native installer.
- **Build tools:** JDK 25 with Gradle wrapper 9.8.2 and AGP 9.4.1 (Capacitor 9). The Capacitor CLI needs Node 24 (`npx -p node@24 cap sync`, `release.yml` uses Node 24).

### Releasing a new version

Releases are fully automated from a tag; never edit the version by hand or build/upload the APK manually.
1. Work committed and pushed on `react`; `npm run ci` green.
2. `npm version patch|minor|major` (bumps `package.json`, commits `chore(release): vX.Y.Z`, tags `vX.Y.Z`; needs a clean tracked tree).
3. `git push --follow-tags`.
4. Release APK workflow builds and publishes `virtuoso.apk` (check with `gh run watch` / `gh release view vX.Y.Z`). Installed Android apps show the update notice on next launch; the user taps it and installs the APK over the existing app.

### Signing limitation (important)

- Release APKs are signed with the **debug key** (`~/.android/debug.keystore`, password `android`), on purpose, so they install over the debug build already on the phone. Android refuses an update signed with a different key, and uninstalling erases the local IndexedDB data.
- CI needs that same file as repo secret `DEBUG_KEYSTORE_B64` (`base64 -w0 ~/.android/debug.keystore | gh secret set DEBUG_KEYSTORE_B64`); the workflow fails without it. Never commit the keystore.
- That key is public-known-password and shared by every debug build on the machine: acceptable only for personal distribution. Before any wider distribution or Play Store, switch to a dedicated keystore (strong passwords in secrets, offline backup) and have users reinstall once after exporting a backup.
- Release `versionCode` is the commit count; local builds use `1`, so a local build cannot be installed over a release.
