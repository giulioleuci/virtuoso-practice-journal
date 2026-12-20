# Virtuoso code quality and maintainability report

20 December 2026 · Working tree based on `c398c62`

## Results

The configured production scan went from **14 duplicate blocks to zero** at the same detection thresholds. The application no longer imports concrete storage or browser implementations directly from its use cases. All 15 prohibited production dependencies were removed. The compiler and Knip have no outstanding unused-code findings in the configured project.

The largest measured reduction is in the decision logic. The highest production cognitive complexity fell from **113 to 62**. The sum of points above the per-function limit of 15 fell from **581 to 253** (56% lower). This counts only the excess for flagged functions. Performance was not benchmarked.

| Check | Before | After |
|---|---:|---:|
| jscpd production blocks / duplicate lines | 14 / 122 | 0 / 0 |
| jscpd production line share | 0.507% | 0.000% |
| jscpd wider blocks / duplicate lines | 45 / 366 | 0 / 0 |
| Knip configured unused exports / types / dependencies | 12 / 8 / 1 | 0 / 0 / 0 |
| Knip wider unused exports / types / dependencies | 13 / 9 / 1 | 0 / 0 / 0 |
| TypeScript unused local or parameter diagnostics | 8 | 0 |
| Production layer errors / apparent orphans | 15 / 7 | 0 / 0 |
| Type-aware circular dependency findings, wider graph | 12 | 0 |
| Comparable production ESLint and SonarJS findings | 176 | 157 |
| Wider ESLint and SonarJS findings | 265 | 245 |

The configured clone scan covered 246 eligible sources before and 255 after. The wider scan covered 425 and 433 respectively. Raw configured audit lint initially printed 188 messages, including 12 unused-disable notices caused by the separate audit config leaving a React Hooks rule off. Only named rule findings enter the comparison. Regular lint runs independently.

## Scope and method

- **Codebase Memory MCP** indexed the project in full, then supplied architecture, symbol searches, snippets, textual searches and call paths. The index went from 9,691 nodes and 18,675 edges to 9,746 nodes and 18,960 edges. The final index reported zero skipped files within its configured scope. Git's tracked and non-ignored untracked file list supplied the independent inventory below.
- **jscpd 5.4.4** used the existing minimum of six lines and 60 tokens. The normal scan covers TypeScript and TSX in `src` with the project's exclusions for tests, UI primitives and translation data. A second scan included tests, UI, translations, Java, JS, CSS, scripts, screenshot tooling and root configuration with a 100,000-line upper limit. The scanner applies language and minimum-size filters.
- **Knip 6.57.0** checked entries, modules, dependencies, exports and types. The broader pass included scripts, UI, styles and tool configuration. Candidate deletion required checking aliases, injected methods, tests, string references and non-JS consumers. The dependency exception is documented below.
- **SonarJS 4.2.3** ran as an ESLint 9.39.5 plugin. Inspected cognitive complexity, identical functions, duplicated branches and repeated strings alongside ESLint size, branching, nesting, argument count and hook rules. The default audit set grew from 258 to 267 files. This includes shared test helpers under `src/test` because the lint and duplication configs exclude test filenames, while dependency-cruiser excludes the entire test directory. Repeated the rules without test and UI exclusions over 444 JS/TS files in the final tree.
- **dependency-cruiser 18.9.1** checked the application graph and a second graph including tests and build tooling. The configured dependency graph grew from 314 modules and 1,899 edges to 321 modules and 2,059 edges with type imports included. The wider final pass included package export conditions for types, import, require, node and default. It traversed 510 modules and 2,883 edges, including external endpoints. No unresolved import edges remained. External packages were endpoints, not recursively audited source.
- **TypeScript 5.9.3** supplied a separate AST pass over 444 JS and TS files including configuration and tooling. Inspected 125,068 identifier occurrences, including declarations. 124,414 had compiler symbols and 92,227 resolved to a declaration outside `node_modules`. Counted 22,173 string literals and checked textual consumers for deletion candidates. The object-member check covered 185 candidate methods and properties before and 182 afterward.
- **Coverage limits.** 654 occurrences lack a single compiler symbol. Of these, 543 access `any`, 109 are other property accesses and 2 are tuple labels. Checked their source positions and grouped them by receiver and file. Examples include backup dictionaries, router parameters, translation variables, DOM focus and test doubles. These sites are identified in the inventory. Static checks do not prove all computed keys, runtime imports, hardware paths or external consumers.
- **Baseline.** `package.json`, `package-lock.json` and the four local audit configs were already present as working-tree changes. Reused the installed tools, edited scripts and relevant configs, and left the lockfile and jscpd thresholds alone. Excluded the unrelated untracked `android/screen.jpg`, this generated report, ignored build output, installed dependencies, local backups and caches. No personal data was used for tests.

## What changed

### Dependency direction and data ownership

1. **Session logging.** `LogSessionUseCase` takes the snapshot and transaction operations it needs through `SessionWriter`. The composition root supplies the existing Dexie repository. Session creation, task state, recordings and teacher questions stay in one journal transaction.
2. **Tempo progression.** `TempoProgressionUseCase` takes a `TempoRepository`. The aggregate `TempoOwnerData` belongs to the use case. The adapter implements the required shape. Presentation reads reuse the configured instance.
3. **Backups.** Import now receives persistence, file and audio operations. Export receives persistence and file operations and retains an injectable clock. File handling and Dexie choices live in `infrastructure/compositionRoot.ts`. Updated the fixture loader, fixture tests, snapshots, repository tests, recording tests and use-case tests at the same time.
4. **CSV delivery.** `practiceCsv` builds text independently of the database and download mechanism. The root fetches sessions and saves the two existing CSVs in order. Android still opens two share sheets.
5. **Routine files.** Kept the format contract and validation in `application/useCases/routineFile.ts`. Moved persistence, ID mapping by name and file operations to `infrastructure/gateways/routineFiles.ts`. The format type now serves the adapter. Moved metronome preset file handling into the same gateway directory. Existing commands remain the entry point.
6. **Type cycles.** Moved `Recording` to the audio entities, updated the recorder and persistence imports, and placed the small `TempoProgressionRef` beside the common segment types. This removes paths back from common entities into feature-specific aggregates. Kept skip preferences in `SkipSettings` and `SkipLevels`, reused across profile, task and routine definitions. Kept the public skip logic type import usable. Reused `StudyAdaptivity` for routine drafts and the advanced editor.
7. **Verification.** Enabled type edges in dependency-cruiser. Seven entity modules had appeared unused because their consumers imported only types. Retained all seven. The wider graph originally produced 12 overlapping cycle findings. They represented paths through shared types, not 12 independent runtime loops.

### Validation, scheduling and history

8. **Backup row validation.** Moved the table schemas, row checks and ID constraints into `backupRows.ts`. Construct schemas once. Kept support for versions 4–6 and normalization of older inputs. Separated graph validation by relationship, including library membership, sessions, recordings, performances, routines, tempo state and questions.
9. **Restore safety.** Replaced repeated scans with indexed lookups and avoided building temporary combined arrays. Kept payload checks and checks for dangling references before replacement. Preserved transaction and audio failure handling. The journal and browser audio remain separate stores.
10. **Routine generation.** Split group selection, day scheduling, material draws, task emission and combined plans into named steps. Index groups once. Retain the weekly counts, caps, ordering, seeded random draws and combination rules.
11. **Weekly progress.** Separated eligible marks, target selection and tempo aggregation. A partial saved target cannot silently take missing information from today's edited plan. Added a regression test for that case.
12. **Readiness and tempo.** Separated section evidence from record handling and isolated tempo representation. Broke progression evaluation into step, click and exclusion decisions. Index studied marks by context and build the match set once. Preserve priority when several exclusion reasons apply.
13. **Recurrence and skips.** Weekday and interval recurrences now share a local-calendar loop, cap, horizon and end-date check. An empty weekday selection still returns immediately. Isolated recurring counts and missed-day logic and reused the domain skip decision.
14. **Dexie reads.** Shared open-task, earlier-occurrence and session selection in `presentationReads.ts`. Filter before loading related rows, skip empty lookups and reuse the profile and recurrence data. This removes repeated reads without a new cache.
15. **Sample piano data.** Reuse recurrence records already created when building history and snapshots. Shared the repeated history setup. Kept the existing local-calendar anchor and independent supplemental scenarios.

### Shared controls and lifecycle

16. **Practice and session marks.** `markRows.ts` defines the common editor inputs and the rules for seeding, toggling and patching a section. `MarksEditor` and `SubtaskCards` keep their own presentation. `ApplyRatings` shares copying the four ratings, the warning and undo handling.
17. **Ratings.** Compact and full scales share button generation. Kept size variants, accessible labels and selection state.
18. **Click controls.** Moved dropout encoding and decoding into the domain. Both click menus use the same conversion. Added round-trip coverage.
19. **Metronome lifetime.** Separated scheduling, beats, polyrhythm and clock synchronization. Reuse initial timing and serialized dropout settings. Remove completed timeout handles from the pending set so stopping a long practice session only visits live timers. Added a fake-clock test for fired and pending timers.
20. **Session log.** Shared discard, exit, summary preference and navigation behavior in `useLogActions`. The task and free-session screens still own their distinct data.
21. **Tasks.** Shared the subject field, validation references, errors, cancel and submit controls between create and edit. Each page retains its reset and save rules. Editing computes the touched-section condition and series patch once.
22. **Subjects and lessons.** Shared the subject lookup across History, Library and three lesson views. Shared schedule loading and empty states between upcoming lessons and teachers. Reused the removal confirmation while preserving the choice of delete operation, translation and success message.

### Production imports removed

| Original use case | Direct dependencies removed | Replacement |
|---|---|---|
| `logSession` | `sessionRepository` | Inject the session writer |
| `tempoProgression` | `tempoProgressionRepository` | Inject the tempo repository |
| `importBackup` | `backupRepository`, `backupFiles`, `browserAudio` | Supply these from the composition root |
| `exportBackup` | `backupRepository`, `backupFiles` | Supply these from the composition root |
| `exportCsv` | `sessionRepository`, `backupFiles` | Keep serialization pure and wire delivery in the root |
| `routineFile` | `db`, `backupFiles`, `collectionRepository`, `libraryRepository`, `studyRoutineRepository` | Isolate file and persistence operations in a gateway |
| `metronomePresets` | `backupFiles` | Move file handling to a gateway |

### Dead code decisions

| Evidence | Decision |
|---|---|
| No callers after member-level and text checks | Removed `lessonRepository.listRecurrences`, `performanceRepository.listEvents` and `performanceRepository.listLinks`. Knip works at module/export level and did not report these object members. |
| No value or type consumers | Removed the unused `AlertDialogTrigger` alias and `StudyGroupInput` type. |
| Local component use only | Made `MenuTrigger`, `WholePieceHint`, `MergeHint` and `ButtonProps` private to their files. |
| Local option lists only | Kept `SCALE_TYPES`, `ARPEGGIO_TYPES`, `CADENCE_TYPES` and `DROPOUT_PRESETS` local. |
| Local schema composition | Made `clickSchema`, `dropoutSchema`, `metronomeConfigSchema` and `techniqueSpecSchema` private. Validation stays active. |
| Internal contracts | Made `LessonSnapshot`, readiness `Tempo` and `SectionEvidence`, `ReminderContext` and `UndoToast` local. Reused `SessionSnapshot` and `RoutineFileEntry` across their new boundaries. |
| Compiler findings | Removed `toast` from Collections, `Lang` from Tasks, `entryKey`, `formatDate`, `Checkbox`, `StateNotice` and the unused `lang` binding from EditTaskPage, and `originalIds` from the study-routine test. |
| Real consumers outside ordinary static imports | Kept `presentationCache` and typed the lazy test import explicitly. Test cleanup must run after each test without loading Dexie before mocks. Kept `@capacitor/assets` for `build-apk.sh`, with a targeted Knip exception. Kept `browserAudio.available` and `sessionRepository.buildSnapshot` after checking their indirect consumers. |

### Build, native code and testing

23. **Checks.** Added app and Node type checks to CI and enabled unused locals and parameters in the app compiler config. Chained quality scripts with `&&` so later success cannot hide an earlier failure. Kept the advisory audit separate from CI. Extended Knip to UI primitives, CSS, scripts, screenshot helpers and tooling. Corrected the audit lint invocation in its instructions and enabled the Hooks rule that existing suppressions refer to.
24. **Android.** Removed the generated arithmetic example and the app's local unit-test dependency used only by that example. Replaced the instrumentation test for Capacitor's sample package with `AppIdentityTest` under the actual package. It checks `com.virtuoso.practicejournal`. Removed four unreferenced template resources. Capacitor's bridge inflates `capacitor_bridge_layout_main`, leaving `activity_main.xml` unused. Both adaptive launcher icons use mipmap layers, so the two old drawable vectors and old background color are unused. Checked the icon generator, Print bridge registration and `ic_stat_icon` notification reference.
25. **Icons.** Pointed the missing Apple touch icon at the available 192 px PWA icon. Used Node's built-in `zlib.crc32` in the PNG generator. Regenerated the three icons in a temporary directory and compared bytes with the originals. All three matched.
26. **Test reliability.** The first full run exposed an assertion racing the React effect that highlights the current tempo. Wait for the class as well as the suggestion. Gave the multi-step session edit during acceptance 15 seconds instead of 5. Reused suggestion buttons found by accessible label and asserted the button roles in the two-section practice test to avoid repeated full-page role queries. Kept the concurrent-edit assertions, default worker count and suite-wide timeouts intact.

27. **Test database fixtures.** Moved the fake IndexedDB bootstrap, reset operation, resize observer and piano subject creation into `src/test/journalFixture.ts`. Service tests can reset storage alone. Page tests opt into the observer or the seeded subject. Kept each test's date, language, item data and cleanup local.
28. **Practice timing tests.** Replaced four simulated audio contexts with one controllable clock that records oscillator starts. Reused the bare practice render and page reset. Kept the interval-only fake timers and the explicit tests for count-in, beat timing and skipped beats.
29. **Session and routine tests.** Shared the tempo initialization data and the steps to apply it. Both session tests still exercise the UI, one with an existing draft and one with a delayed acceptance. Added a single-item routine fixture based on the suite's existing config defaults. Calendar, cap, deletion and regeneration assertions remain in their scenarios.
30. **Repository and task service tests.** Shared the pair of tasks with and without session history. Reused sorted child dates for both recurrence kinds. Exact date-array equality also checks the length. Parameterized the two bulk completion directions, including the initial completed state for the undo direction.
31. **Subscription tests.** Moved the identical live-read double to `src/test/stubReads.ts`. Its listener now belongs to each call, avoiding mutable module-level state. The calling suites still restore their spies after each test.

## Verification and limits

| Check | Outcome |
|---|---|
| `npm run ci` on Node 22.22.3 | App and Node type checks passed, regular ESLint passed, Italian, Spanish and German key checks passed. Vitest passed 1,055 tests in 146 files. Production Vite build and PWA service worker generation succeeded. |
| `npm run audit` | All four commands exited successfully. Audit lint reported 157 warnings and zero errors. The rule and file tables retain the warnings. |
| Wider scans | 444 JS/TS files checked by the expanded lint pass. No unresolved import edges. 0 duplicate blocks. The wider graph includes the test and tooling exceptions listed below. |
| Android | Offline Java 21 Gradle `:app:compileDebugAndroidTestJavaWithJavac` passed after removing the unused XML. Includes resource processing and compilation of the instrumentation test. The existing Gradle flat-directory repository warning remains. |
| Assets and documentation | All 97 checked local link occurrences resolved across the four READMEs, CSS, HTML and manifest. The 15 README images remain 412 × 915. PNG signatures, manifest dimensions, 12 WOFF2 headers, wrapper JAR integrity, JSON and Android XML checks passed. The fixture import and date-shift test passed. |
| Shell and patch | `bash -n` passed for both shell scripts. `git diff --check` passed. No deployment, data migration or signing step was run. |

The UI work aimed to preserve layouts, text, ARIA labels and control states. No README screenshots were regenerated. The existing images passed structural checks. There was no pixel comparison, device instrumentation run, live microphone, speaker, Android share or physical timing test. Browser storage and audio mocks cannot establish hardware behavior.

## Remaining findings

| Rule and threshold | Production before | Production after | Wide before | Wide after |
| --- | --- | --- | --- | --- |
| Cognitive complexity > 15 | 34 | 23 | 35 | 24 |
| Branch complexity > 12 | 91 | 87 | 92 | 88 |
| Function > 120 lines | 32 | 30 | 38 | 36 |
| File > 400 lines | 7 | 7 | 10 | 9 |
| Nesting > 4 | 1 | 0 | 1 | 0 |
| Parameters > 5 | 4 | 3 | 4 | 3 |
| String used ≥ 5 times | 7 | 7 | 85 | 85 |
| Identical functions | 0 | 0 | 0 | 0 |
| Duplicated branches | 0 | 0 | 0 | 0 |
| Hook dependencies | 0 | 0 | 0 | 0 |


**Priority by remaining cognitive complexity.** Scores are the highest flagged function in each file. A dash means no function exceeded 15 in that file. A file can contain multiple separate findings. The inventory gives their individual locations.

| Production path under src | Before | After |
| --- | --- | --- |
| `lib/sampleData.ts` | 69 | 62 |
| `pages/PrintSummary.tsx` | 39 | 39 |
| `pages/Tasks.tsx` | 35 | 35 |
| `infrastructure/repositories/dexie/libraryRepository.ts` | 34 | 34 |
| `infrastructure/repositories/dexie/taskRepository.ts` | 33 | 33 |
| `components/diary/Tuner.tsx` | 30 | 30 |
| `pages/Repertoire.tsx` | 29 | 29 |
| `pages/EditTaskPage.tsx` | 33 | 28 |
| `components/diary/routine/RoutineMaterialsEditor.tsx` | 27 | 27 |
| `infrastructure/repositories/dexie/studyRoutineRepository.ts` | 27 | 27 |
| `pages/NewTaskPage.tsx` | 23 | 23 |
| `components/diary/RecurrenceFields.tsx` | 20 | 20 |
| `pages/Diary.tsx` | 20 | 20 |
| `pages/History.tsx` | 20 | 20 |
| `components/diary/SkipBadge.tsx` | 19 | 19 |
| `components/library/NewLibraryItemSheet.tsx` | 18 | 18 |
| `lib/domain/lessonSchedule.ts` | 18 | 18 |
| `components/diary/BpmSuggestion.tsx` | 17 | 17 |
| `components/diary/RoutineBuilder.tsx` | 16 | 16 |
| `domain/logic/skipAlert.ts` | 16 | 16 |
| `application/useCases/importBackup.ts` | 113 | – |
| `lib/domain/studyRoutineGenerator.ts` | 83 | – |
| `domain/logic/progress.ts` | 50 | – |
| `hooks/useMetronome.ts` | 50 | – |
| `domain/logic/tempoProgression.ts` | 34 | – |
| `infrastructure/dexie/presentationReads.ts` | 31 | – |
| `lib/domain/taskAlerts.ts` | 30 | – |
| `lib/recurrence.ts` | 22 | – |
| `domain/logic/readiness.ts` | 20 | – |
| `domain/logic/tempo.ts` | 17 | – |

**Next priorities.** The piano seed still combines a long ordered sequence of related examples. A future split should keep date offsets, foreign keys and fixture scenarios deterministic. For PrintSummary and Tasks, separate filtering and grouping from rendering with characterization tests before changing layout. For library and task persistence, preserve transaction boundaries when simplifying cascades. Avoid moving branches into wrappers purely to lower a score.

**Seven repeated production strings.** The matches are the translation keys `methods.title` and `errors.couldNotSave`, Tailwind class `text-success`, three author credits in the quote data and the Hanon exercise title in the fixture. The translation keys and utility class already refer to shared definitions. The data values remain readable in their records. These are separate from token-block duplication.

### Original production matches

Paths are relative to the original `src` directory. Each row points to the specific consolidation above.

| Original block | Matching block | Lines | Change |
| --- | --- | --- | --- |
| `components/diary/ClickOptions.tsx#L13–18` | `components/diary/Metronome.tsx#L118–122` | 6 | 18 |
| `components/diary/MarksEditor.tsx#L18–29` | `components/diary/log/SubtaskCards.tsx#L20–31` | 12 | 16 |
| `components/diary/MarksEditor.tsx#L31–42` | `components/diary/log/SubtaskCards.tsx#L31–42` | 12 | 16 |
| `components/lessons/RecordedLessons.tsx#L100–107` | `components/lessons/TeachersList.tsx#L68–75` | 8 | 22 |
| `components/lessons/TeachersList.tsx#L24–31` | `components/lessons/UpcomingLessons.tsx#L22–30` | 8 | 22 |
| `components/shared/RatingScale.tsx#L32–37` | `components/shared/RatingScale.tsx#L53–58` | 6 | 17 |
| `infrastructure/dexie/presentationReads.ts#L53–60` | `infrastructure/dexie/presentationReads.ts#L84–90` | 8 | 14 |
| `lib/sampleData.ts#L379–386` | `lib/sampleData.ts#L465–470` | 8 | 15 |
| `lib/sampleData.ts#L617–630` | `lib/sampleData.ts#L680–688` | 14 | 15 |
| `pages/EditTaskPage.tsx#L19–29` | `pages/NewTaskPage.tsx#L13–23` | 11 | 21 |
| `pages/EditTaskPage.tsx#L182–190` | `pages/NewTaskPage.tsx#L199–207` | 9 | 21 |
| `pages/EditTaskPage.tsx#L226–231` | `pages/NewTaskPage.tsx#L254–259` | 6 | 21 |
| `pages/SessionLogPage.tsx#L159–164` | `pages/SessionLogPage.tsx#L261–266` | 6 | 20 |
| `pages/SessionLogPage.tsx#L205–212` | `pages/SessionLogPage.tsx#L319–326` | 8 | 20 |

### Additional test matches removed

The wider scan also reported the following original test matches. The final wider scan reported zero matches at the original six-line, 60-token threshold. Smaller repetitions and semantically equivalent code can still exist.

| Original block | Matching block | Lines | Change |
| --- | --- | --- | --- |
| `src/components/diary/MetronomePresets.test.tsx#L15–21` | `src/pages/ItemPage.test.tsx#L12–18` | 7 | 27 |
| `src/components/diary/PracticeMode.test.tsx#L84–89` | `src/components/diary/PracticeMode.test.tsx#L243–247` | 6 | 28 |
| `src/components/diary/PracticeMode.test.tsx#L84–89` | `src/components/diary/PracticeMode.test.tsx#L273–277` | 6 | 28 |
| `src/components/diary/PracticeMode.test.tsx#L97–107` | `src/components/diary/PracticeMode.test.tsx#L165–175` | 11 | 28 |
| `src/components/diary/PracticeMode.test.tsx#L99–107` | `src/components/diary/PracticeMode.test.tsx#L136–144` | 9 | 28 |
| `src/components/diary/PracticeMode.test.tsx#L100–107` | `src/components/diary/PracticeMode.test.tsx#L218–225` | 8 | 28 |
| `src/components/diary/PracticeMode.test.tsx#L111–116` | `src/components/diary/PracticeMode.test.tsx#L180–184` | 6 | 28 |
| `src/components/diary/PracticeMode.test.tsx#L243–248` | `src/components/diary/PracticeMode.test.tsx#L273–278` | 6 | 28 |
| `src/components/diary/log/ContextChips.test.tsx#L12–17` | `src/pages/History.test.tsx#L10–16` | 6 | 27 |
| `src/infrastructure/repositories/dexie/repositories.test.ts#L33–38` | `src/infrastructure/repositories/dexie/repositories.test.ts#L44–49` | 6 | 30 |
| `src/lib/services/library.test.ts#L143–162` | `src/lib/services/tasks.test.ts#L4–23` | 20 | 27 |
| `src/lib/services/studyRoutines.test.ts#L152–159` | `src/lib/services/studyRoutines.test.ts#L494–500` | 8 | 29 |
| `src/lib/services/studyRoutines.test.ts#L152–159` | `src/lib/services/studyRoutines.test.ts#L605–609` | 8 | 29 |
| `src/lib/services/studyRoutines.test.ts#L169–176` | `src/lib/services/studyRoutines.test.ts#L209–215` | 8 | 29 |
| `src/lib/services/studyRoutines.test.ts#L169–176` | `src/lib/services/studyRoutines.test.ts#L230–236` | 8 | 29 |
| `src/lib/services/studyRoutines.test.ts#L169–180` | `src/lib/services/studyRoutines.test.ts#L343–353` | 12 | 29 |
| `src/lib/services/studyRoutines.test.ts#L169–176` | `src/lib/services/studyRoutines.test.ts#L459–465` | 8 | 29 |
| `src/lib/services/studyRoutines.test.ts#L210–220` | `src/lib/services/studyRoutines.test.ts#L460–470` | 11 | 29 |
| `src/lib/services/studyRoutines.test.ts#L494–500` | `src/lib/services/studyRoutines.test.ts#L605–609` | 7 | 29 |
| `src/lib/services/tasks.test.ts#L82–87` | `src/lib/services/tasks.test.ts#L191–196` | 6 | 30 |
| `src/lib/services/tasks.test.ts#L467–472` | `src/lib/services/tasks.test.ts#L478–482` | 6 | 30 |
| `src/pages/Diary.test.tsx#L14–19` | `src/pages/NewTaskPage.test.tsx#L12–17` | 6 | 27 |
| `src/pages/Diary.test.tsx#L14–19` | `src/pages/SessionPage.test.tsx#L13–18` | 6 | 27 |
| `src/pages/History.test.tsx#L8–13` | `src/pages/Repertoire.test.tsx#L11–16` | 6 | 27 |
| `src/pages/History.test.tsx#L8–13` | `src/pages/Tasks.test.tsx#L8–13` | 6 | 27 |
| `src/pages/ItemPage.test.tsx#L12–18` | `src/pages/Repertoire.test.tsx#L13–19` | 7 | 27 |
| `src/pages/NewTaskPage.test.tsx#L12–18` | `src/pages/SessionPage.test.tsx#L13–19` | 7 | 27 |
| `src/pages/Repertoire.test.tsx#L11–18` | `src/pages/Tasks.test.tsx#L8–16` | 8 | 27 |
| `src/pages/SessionLogPage.test.tsx#L173–178` | `src/pages/SessionLogPage.test.tsx#L196–201` | 6 | 29 |
| `src/pages/SessionLogPage.test.tsx#L178–184` | `src/pages/SessionLogPage.test.tsx#L203–208` | 7 | 29 |
| `src/presentation/hooks/useEntities.test.tsx#L13–24` | `src/presentation/hooks/usePresentationQuery.test.tsx#L4–15` | 12 | 31 |

### Wider graph exceptions

Applying production rules to all tests flagged 9 imports from application tests and 34 from UI tests into infrastructure. These tests directly exercise storage for fixture setup, transaction checks and cleanup. Two standalone configuration files are loaded by tools outside the application import graph. The production graph has no such violations. The rows below cover every exception in the wider graph.

| Source | Direct infrastructure targets or tool entry |
| --- | --- |
| `.dependency-cruiser.cjs` | Standalone config |
| `postcss.config.js` | Standalone config |
| `application/useCases/backup.test.ts` | `audio/browserAudio.ts`, `gateways/backupFiles.ts`, `repositories/dexie/backupRepository.ts` |
| `application/useCases/logSession.test.ts` | `dexie/db.ts`, `repositories/dexie/sessionRepository.ts` |
| `application/useCases/readmeFixture.test.ts` | `dexie/db.ts` |
| `application/useCases/routineFile.test.ts` | `dexie/db.ts`, `gateways/routineFiles.ts`, `repositories/dexie/studyRoutineRepository.ts` |
| `components/diary/BpmSuggestion.flows.test.tsx` | `dexie/db.ts`, `repositories/dexie/sessionRepository.ts`, `repositories/dexie/tempoProgressionRepository.ts` |
| `components/diary/BpmSuggestion.test.tsx` | `dexie/db.ts` |
| `components/diary/MetronomePresets.test.tsx` | `dexie/db.ts`, `gateways/backupFiles.ts` |
| `components/diary/PracticeMode.blocks.test.tsx` | `dexie/db.ts` |
| `components/diary/PracticeMode.recall.test.tsx` | `dexie/db.ts`, `repositories/dexie/tempoProgressionRepository.ts` |
| `components/diary/PracticeMode.skips.test.tsx` | `dexie/db.ts` |
| `components/diary/PracticeMode.test.tsx` | `dexie/db.ts` |
| `components/diary/RecentRunsSheet.test.tsx` | `dexie/db.ts` |
| `components/diary/SegmentHistory.test.tsx` | `dexie/db.ts` |
| `components/diary/log/ContextChips.test.tsx` | `dexie/db.ts` |
| `components/lessons/LessonSheets.test.tsx` | `dexie/db.ts` |
| `components/library/NewLibraryItemSheet.test.tsx` | `dexie/db.ts` |
| `pages/Assignments.test.tsx` | `dexie/db.ts` |
| `pages/CollectionPage.test.tsx` | `dexie/db.ts` |
| `pages/Diary.test.tsx` | `dexie/db.ts` |
| `pages/EditTaskPage.test.tsx` | `dexie/db.ts` |
| `pages/History.test.tsx` | `dexie/db.ts` |
| `pages/ItemPage.test.tsx` | `dexie/db.ts` |
| `pages/LessonLive.test.tsx` | `dexie/db.ts` |
| `pages/Lessons.test.tsx` | `dexie/db.ts` |
| `pages/NewTaskPage.test.tsx` | `dexie/db.ts` |
| `pages/PrintSummary.test.tsx` | `dexie/db.ts` |
| `pages/Profile.test.tsx` | `dexie/db.ts` |
| `pages/Repertoire.test.tsx` | `dexie/db.ts` |
| `pages/SegmentPage.test.tsx` | `dexie/db.ts` |
| `pages/SessionLogPage.test.tsx` | `dexie/audioDb.ts`, `dexie/db.ts` |
| `pages/SessionPage.test.tsx` | `dexie/db.ts` |
| `pages/StudySetup.test.tsx` | `dexie/db.ts` |
| `pages/Tasks.test.tsx` | `dexie/db.ts` |

### Identifier checks without a single symbol

The compiler pass recorded the following property names and tuple labels. Counts include repeated use. This makes the residual dynamic surface explicit, including sites outside strict TypeScript checking. The per-file totals below locate the affected modules.

| Receiver or syntax | Occurrences | Names and counts |
| --- | --- | --- |
| `any` | 543 | `id` × 85, `marks` × 26, `title` × 23, `date` × 20, `label` × 20, `getByRole` × 15, `click` × 14, `itemId` × 14, `evaluate` × 13, `goto` × 12, `map` × 10, `targetBpm` × 10, `segmentId` × 8, `localeCompare` × 8, `composer` × 8, `createdAt` × 8, `position` × 8, `first` × 7, `bpm` × 7, `barStart` × 7, `waitForTimeout` × 6, `length` × 6, `answer` × 6, `answeredAt` × 6, `notes` × 6, `data` × 5, `filter` × 5, `locator` × 5, `some` × 5, `barEnd` × 5, `kind` × 5, `inRepertoire` × 5, `has` × 4, `noteVal` × 4, `resolved` × 4, `listeners` × 4, `subjectId` × 4, `plan` × 4, `isFavorite` × 4, `reminderDays` × 3, `tasks` × 3, `name` × 3, `version` × 3, `beatsPerBar` × 3, `targetNoteVal` × 3, `techniqueIds` × 3, `items` × 3, `deletedAt` × 3, `dayOfWeek` × 2, `studyRoutines` × 2, `matrix` × 2, `parentElement` × 2, `push` × 2, `test` × 2, `accents` × 2, `snapshot` × 2, `segments` × 2, `find` × 2, `key` × 2, `count` × 2, `question` × 2, `layers` × 2, `collectionId` × 2, `preventDefault` × 2, `reference` × 2, `pageStart` × 2, `pageEnd` × 2, `progression` × 2, `minConfidence` × 2, `recurrences`, `schedules`, `profile`, `exportedAt`, `addStyleTag`, `mouse`, `move`, `screenshot`, `setViewportSize`, `default`, `recurrence`, `scrollIntoView`, `db`, `scrollHeight`, `clientHeight`, `scrollTop`, `getBoundingClientRect`, `top`, `getByPlaceholder`, `fill`, `series`, `check`, `keyboard`, `press`, `merge`, `waitFor`, `replace`, `matchAll`, `endsWith`, `slice`, `repetitions`, `durationMs`, `meter`, `dropout`, `polyBeats`, `subdivisionPulse`, `subdivisionClicks`, `minutes`, `methods`, `confidence`, `fromStudySetup`, `done`, `skipped`, `forEach`, `studyStatus`, `text`, `onchange`, `addItems`, `reduce`, `list`, `message`, `subjects`, `library`, `includes`, `catalog`, `tags`, `action`, `onClick` |
| `BackupData` | 79 | `sessions` × 21, `library` × 17, `tempoProgressions` × 11, `tasks` × 8, `segments` × 5, `studyRoutines` × 4, `collectionItems` × 3, `subjects` × 2, `performanceItems` × 2, `profile`, `techniques`, `collections`, `performances`, `recordings`, `helpRequests` |
| `Element` | 8 | `blur` × 8 |
| `Record<string, unknown>` | 6 | `Notification` × 3, `schedules` × 2, `date` |
| `Readonly<Params<string>>` | 5 | `id` × 3, `itemId`, `segmentId` |
| `Record<string, Record<string, unknown>[]>` | 4 | `tasks` × 2, `recurrences` × 2 |
| `Tuple labels` | 2 | `to`, `label` |
| `Record<string, ((e: Event) => void)[]>` | 2 | `resize` × 2 |
| `TranslationVars` | 2 | `count` × 2 |
| `{ [x: string]: unknown; id: number; createdAt: number; deletedAt?: number; inRepertoire?: boolean; }` | 1 | `studyStatus` |
| `{}` | 1 | `en` |
| `ProcessEnv` | 1 | `BASE_PATH` |

## Repeatable checks

Run `npm run ci` for types, normal lint, translation validation, Vitest and the production build. Run `npm run audit` for jscpd, Knip, the SonarJS audit and dependency-cruiser. Each audit can also be run separately with `npm run audit:dup`, `npm run audit:dead`, `npm run audit:lint` and `npm run audit:deps`. Warnings are advisory. A successful command does not enforce a zero-warning or zero-clone budget.

For the additional coverage in this report, use the same jscpd limits without path exclusions over source, scripts, Android app sources, screenshot helpers and root JS/TS config. Include JS, Java and CSS. Extend the audit lint file pattern to JS, MJS, CJS, TS and TSX with no production ignores. Remove the dependency-cruiser test exclusion and use package exports resolution as described above. Include tests when checking symbols. These wider measurements and the compiler inventory were one-time checks. The shipping scripts retain their separate scopes.

## File and reference inventory

592 current files, 444 JS/TS units. The other entries include Java, native resources, scripts, build definitions, text, license files and binary assets. **100 edited, 11 added and 7 removed** relative to the starting workspace, excluding this report. The moved preset gateway counts as a removal and an addition.

Removed paths `android/app/src/androidTest/java/com/getcapacitor/myapp/ExampleInstrumentedTest.java`, `android/app/src/main/res/drawable-v24/ic_launcher_foreground.xml`, `android/app/src/main/res/drawable/ic_launcher_background.xml`, `android/app/src/main/res/layout/activity_main.xml`, `android/app/src/main/res/values/ic_launcher_background.xml`, `android/app/src/test/java/com/getcapacitor/myapp/ExampleUnitTest.java`, `src/application/useCases/metronomePresets.ts`.

- **Change** uses M for edited, A for added and a dash for unchanged.
- **In / out** gives the count of dependent modules and outgoing dependency records in the wider graph. Framework entry points may have no importers.
- **IDs / open** gives identifier occurrences and those without a unique symbol. Zero open does not prove runtime reachability.
- **Findings** gives rule and line number from the wider audit. C is cognitive complexity with score in parentheses, B branch complexity, F function size, L file size, S repeated string, P parameter count, D nesting and H hook dependencies. These include the production findings. A dash in a metrics column means no corresponding graph, identifier data or findings.
- **Non-code checks** included reading the inventory, parsing XML and JSON, checking PNG signatures, font headers, the Gradle wrapper archive, screenshot dimensions, HTML and CSS resources, manifest sizes and local README references. Binary entries represent structure and reference checks only.

### Project root

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `.dependency-cruiser.cjs` | M | 0 / 0 | 42 / 0 | – |
| `.gitignore` | – | – | – | – |
| `.jscpd.json` | – | – | – | – |
| `AGENTS.md` | – | – | – | – |
| `CLAUDE.md` | – | – | – | – |
| `DESIGN.md` | – | – | – | – |
| `LICENSE` | – | – | – | – |
| `PRODUCT.md` | – | – | – | – |
| `README.de.md` | – | – | – | – |
| `README.es.md` | – | – | – | – |
| `README.it.md` | – | – | – | – |
| `README.md` | – | – | – | – |
| `build-apk.sh` | – | – | – | – |
| `capacitor.config.ts` | – | 0 / 1 | 12 / 0 | – |
| `components.json` | – | – | – | – |
| `eslint.audit.config.js` | M | 0 / 3 | 23 / 0 | – |
| `eslint.config.js` | – | 0 / 5 | 52 / 0 | – |
| `index.html` | M | – | – | – |
| `knip.json` | M | – | – | – |
| `package-lock.json` | – | – | – | – |
| `package.json` | M | – | – | – |
| `postcss.config.js` | – | 0 / 0 | 3 / 0 | – |
| `push-local.sh` | – | – | – | – |
| `roadmap.md` | – | – | – | – |
| `tailwind.config.ts` | – | 0 / 3 | 127 / 0 | – |
| `tsconfig.app.json` | M | – | – | – |
| `tsconfig.json` | – | – | – | – |
| `tsconfig.node.json` | – | – | – | – |
| `vite.config.ts` | – | 0 / 4 | 57 / 1 | – |
| `vitest.config.ts` | – | 0 / 3 | 18 / 0 | – |

### `.github/workflows`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `pages.yml` | – | – | – | – |

### `.lovable/north-star`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `north-star.md` | – | – | – | – |

### `android`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `.gitignore` | – | – | – | – |
| `build.gradle` | – | – | – | – |
| `capacitor.settings.gradle` | – | – | – | – |
| `gradle.properties` | – | – | – | – |
| `gradlew` | – | – | – | – |
| `gradlew.bat` | – | – | – | – |
| `settings.gradle` | – | – | – | – |
| `variables.gradle` | – | – | – | – |

### `android/app`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `.gitignore` | – | – | – | – |
| `build.gradle` | M | – | – | – |
| `capacitor.build.gradle` | – | – | – | – |
| `proguard-rules.pro` | – | – | – | – |

### `android/app/src/androidTest/java/com/virtuoso/practicejournal`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `AppIdentityTest.java` | A | – | – | – |

### `android/app/src/main`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `AndroidManifest.xml` | – | – | – | – |

### `android/app/src/main/java/com/virtuoso/practicejournal`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `MainActivity.java` | – | – | – | – |
| `PrintPlugin.java` | – | – | – | – |

### `android/app/src/main/res/drawable`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ic_stat_icon.xml` | – | – | – | – |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-hdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-ldpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-mdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-night-hdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-night-ldpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-night-mdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-night-xhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-night-xxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-night-xxxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-xhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-xxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-land-xxxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-night`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-hdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-ldpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-mdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-night-hdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-night-ldpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-night-mdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-night-xhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-night-xxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-night-xxxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-xhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-xxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/drawable-port-xxxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `splash.png` | – | – | – | – |

### `android/app/src/main/res/mipmap-anydpi-v26`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ic_launcher.xml` | – | – | – | – |
| `ic_launcher_round.xml` | – | – | – | – |

### `android/app/src/main/res/mipmap-hdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ic_launcher.png` | – | – | – | – |
| `ic_launcher_background.png` | – | – | – | – |
| `ic_launcher_foreground.png` | – | – | – | – |
| `ic_launcher_round.png` | – | – | – | – |

### `android/app/src/main/res/mipmap-ldpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ic_launcher.png` | – | – | – | – |
| `ic_launcher_background.png` | – | – | – | – |
| `ic_launcher_foreground.png` | – | – | – | – |
| `ic_launcher_round.png` | – | – | – | – |

### `android/app/src/main/res/mipmap-mdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ic_launcher.png` | – | – | – | – |
| `ic_launcher_background.png` | – | – | – | – |
| `ic_launcher_foreground.png` | – | – | – | – |
| `ic_launcher_round.png` | – | – | – | – |

### `android/app/src/main/res/mipmap-xhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ic_launcher.png` | – | – | – | – |
| `ic_launcher_background.png` | – | – | – | – |
| `ic_launcher_foreground.png` | – | – | – | – |
| `ic_launcher_round.png` | – | – | – | – |

### `android/app/src/main/res/mipmap-xxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ic_launcher.png` | – | – | – | – |
| `ic_launcher_background.png` | – | – | – | – |
| `ic_launcher_foreground.png` | – | – | – | – |
| `ic_launcher_round.png` | – | – | – | – |

### `android/app/src/main/res/mipmap-xxxhdpi`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ic_launcher.png` | – | – | – | – |
| `ic_launcher_background.png` | – | – | – | – |
| `ic_launcher_foreground.png` | – | – | – | – |
| `ic_launcher_round.png` | – | – | – | – |

### `android/app/src/main/res/values`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `strings.xml` | – | – | – | – |
| `styles.xml` | – | – | – | – |

### `android/app/src/main/res/xml`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `file_paths.xml` | – | – | – | – |

### `android/gradle/wrapper`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `gradle-wrapper.jar` | – | – | – | – |
| `gradle-wrapper.properties` | – | – | – | – |

### `assets`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `icon-only.png` | – | – | – | – |
| `icon.png` | – | – | – | – |

### `docs`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `filter-controls.md` | – | – | – | – |

### `docs/readme-screenshots`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `events.png` | – | – | – | – |
| `fixture.json` | – | 1 / 0 | – | – |
| `library-editor.png` | – | – | – | – |
| `library.png` | – | – | – | – |
| `load.mjs` | M | 1 / 2 | 146 / 14 | – |
| `merge-done.png` | – | – | – | – |
| `merge-hint.png` | – | – | – | – |
| `methods-hint.png` | – | – | – | – |
| `methods-practice.png` | – | – | – | – |
| `metronome.png` | – | – | – | – |
| `practice.png` | – | – | – | – |
| `recent-sessions.png` | – | – | – | – |
| `repertoire.png` | – | – | – | – |
| `routine.png` | – | – | – | – |
| `shots.js` | – | 0 / 1 | 311 / 116 | – |
| `teacher-answers.png` | – | – | – | – |
| `teacher-questions.png` | – | – | – | – |
| `today.png` | – | – | – | – |

### `docs/superpowers/plans`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `2026-12-14-session-log-redesign.md` | – | – | – | – |

### `docs/superpowers/specs`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `2026-12-14-session-log-redesign-design.md` | – | – | – | – |

### `public`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `favicon.ico` | – | – | – | – |
| `manifest.json` | – | – | – | – |
| `robots.txt` | – | – | – | – |

### `public/fonts`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `AtkinsonHyperlegibleNext-400.woff2` | – | – | – | – |
| `AtkinsonHyperlegibleNext-500.woff2` | – | – | – | – |
| `AtkinsonHyperlegibleNext-600.woff2` | – | – | – | – |
| `AtkinsonHyperlegibleNext-700.woff2` | – | – | – | – |
| `CormorantGaramond-Italic.woff2` | – | – | – | – |
| `CormorantGaramond-Medium.woff2` | – | – | – | – |
| `CormorantGaramond-Regular.woff2` | – | – | – | – |
| `CormorantGaramond-SemiBold.woff2` | – | – | – | – |
| `LICENSE-AtkinsonHyperlegibleNext.txt` | – | – | – | – |
| `LICENSE-CormorantGaramond.txt` | – | – | – | – |
| `LICENSE-Manrope.txt` | – | – | – | – |
| `LICENSE-MusicalRhythms.txt` | – | – | – | – |
| `LICENSE-NotoMusic.txt` | – | – | – | – |
| `Manrope-Regular.woff2` | – | – | – | – |
| `Manrope-SemiBold.woff2` | – | – | – | – |
| `MusicalRhythms.woff2` | – | – | – | – |
| `NotoMusic-Subset.woff2` | – | – | – | – |

### `public/icons`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `icon-192.png` | – | – | – | – |
| `icon-512-maskable.png` | – | – | – | – |
| `icon-512.png` | – | – | – | – |
| `icon_app.png` | – | – | – | – |

### `scripts`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `generate-icons.mjs` | M | 0 / 4 | 137 / 1 | – |
| `validate-i18n.mjs` | – | 0 / 4 | 456 / 12 | B71, C71 (21) |

### `src`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `App.tsx` | – | 1 / 4 | 24 / 0 | – |
| `index.css` | – | 1 / 0 | – | – |
| `main.tsx` | – | 0 / 4 | 13 / 0 | – |
| `vite-env.d.ts` | – | 0 / 1 | 0 / 0 | – |

### `src/application/useCases`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `backup.test.ts` | M | 0 / 7 | 759 / 66 | – |
| `backupRows.ts` | A | 1 / 7 | 667 / 16 | B168 |
| `exportBackup.ts` | M | 2 / 2 | 41 / 0 | – |
| `exportCsv.test.ts` | – | 0 / 3 | 147 / 0 | – |
| `exportCsv.ts` | M | 3 / 2 | 233 / 0 | – |
| `importBackup.ts` | M | 3 / 8 | 903 / 0 | B96, B145, B165 |
| `logSession.test.ts` | M | 0 / 5 | 251 / 0 | S7 |
| `logSession.ts` | M | 6 / 6 | 200 / 0 | B34 |
| `readmeFixture.test.ts` | M | 0 / 6 | 131 / 11 | – |
| `routineFile.test.ts` | M | 0 / 8 | 288 / 0 | S20 |
| `routineFile.ts` | M | 4 / 3 | 144 / 0 | – |
| `tempoProgression.ts` | M | 5 / 9 | 665 / 0 | B63 |

### `src/components`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `AppShell.tsx` | – | 2 / 16 | 529 / 0 | F21, B21 |

### `src/components/collections`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `NewCollectionSheet.tsx` | – | 4 / 17 | 478 / 0 | F32, B32, B64 |

### `src/components/diary`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ApplyRatings.tsx` | A | 2 / 6 | 81 / 0 | – |
| `BpmSuggestion.flows.test.tsx` | – | 0 / 11 | 725 / 0 | – |
| `BpmSuggestion.test.tsx` | M | 0 / 13 | 484 / 2 | S38 |
| `BpmSuggestion.tsx` | M | 4 / 18 | 734 / 0 | B49, C49 (17) |
| `CarryoverBatchActions.test.tsx` | – | 0 / 5 | 157 / 0 | – |
| `CarryoverBatchActions.tsx` | – | 2 / 8 | 146 / 0 | – |
| `ClickOptions.tsx` | M | 1 / 11 | 383 / 0 | – |
| `CompletionBar.tsx` | – | 1 / 9 | 221 / 0 | – |
| `Dashboards.test.tsx` | – | 0 / 8 | 290 / 0 | S26 |
| `DurationField.tsx` | – | 1 / 3 | 53 / 0 | – |
| `ImportanceSelect.tsx` | – | 2 / 3 | 51 / 0 | – |
| `LastSessionStrip.tsx` | – | 1 / 10 | 238 / 0 | B27 |
| `LinkTargetFields.tsx` | – | 3 / 13 | 475 / 2 | B38 |
| `MarkResult.tsx` | – | 2 / 6 | 168 / 0 | B9 |
| `MarksEditor.test.tsx` | – | 0 / 6 | 76 / 0 | – |
| `MarksEditor.tsx` | M | 2 / 12 | 274 / 0 | B22 |
| `MethodsField.tsx` | – | 5 / 10 | 363 / 0 | S34 |
| `MethodsHint.tsx` | – | 2 / 11 | 186 / 0 | – |
| `Metronome.test.tsx` | – | 0 / 4 | 130 / 0 | – |
| `Metronome.tsx` | M | 3 / 9 | 688 / 0 | B46 |
| `MetronomePresets.test.tsx` | M | 0 / 10 | 175 / 0 | – |
| `MetronomePresets.tsx` | – | 2 / 14 | 360 / 1 | – |
| `NotesHistory.tsx` | – | 1 / 7 | 106 / 0 | – |
| `PlanEditor.tsx` | – | 2 / 16 | 398 / 0 | – |
| `PracticeMode.blocks.test.tsx` | – | 0 / 8 | 160 / 0 | – |
| `PracticeMode.recall.test.tsx` | – | 0 / 11 | 760 / 2 | F31, S46 |
| `PracticeMode.skips.test.tsx` | – | 0 / 8 | 156 / 0 | – |
| `PracticeMode.test.tsx` | M | 0 / 11 | 1765 / 19 | S47, S110, S186, S202 |
| `PracticeMode.tsx` | – | 6 / 49 | 2173 / 20 | F61, B61, B144, L453, B455 |
| `ProgressDashboard.tsx` | – | 2 / 10 | 675 / 0 | B17 |
| `RecentRunsSheet.test.tsx` | – | 0 / 7 | 130 / 0 | – |
| `RecentRunsSheet.tsx` | – | 2 / 9 | 139 / 5 | – |
| `Recorder.test.tsx` | – | 0 / 8 | 167 / 0 | – |
| `Recorder.tsx` | M | 5 / 12 | 578 / 0 | – |
| `RecurrenceFields.tsx` | – | 1 / 13 | 340 / 0 | B29, C35 (20) |
| `RepetitionsEditor.tsx` | – | 5 / 10 | 483 / 0 | – |
| `RoutineBuilder.tsx` | – | 2 / 19 | 347 / 0 | B22, C31 (16) |
| `SegmentHistory.test.tsx` | – | 0 / 8 | 93 / 0 | – |
| `SegmentHistory.tsx` | – | 2 / 11 | 162 / 21 | – |
| `SessionFAB.test.tsx` | – | 0 / 5 | 24 / 0 | – |
| `SessionFAB.tsx` | – | 3 / 4 | 19 / 0 | – |
| `SessionSummarySheet.tsx` | – | 1 / 8 | 177 / 0 | – |
| `SkipBadge.test.tsx` | – | 0 / 5 | 76 / 0 | – |
| `SkipBadge.tsx` | – | 3 / 4 | 198 / 0 | B14, C14 (19) |
| `SkipLevelsFields.tsx` | – | 4 / 4 | 191 / 0 | – |
| `StatsDashboard.tsx` | – | 2 / 9 | 660 / 4 | B17, B24 |
| `SubtaskOrderFields.tsx` | – | 3 / 6 | 99 / 0 | – |
| `TaskCalendarView.tsx` | – | 1 / 11 | 451 / 2 | F22 |
| `TaskDetailsFields.tsx` | M | 2 / 10 | 135 / 0 | – |
| `TempoProgressionFields.test.tsx` | – | 0 / 6 | 228 / 0 | – |
| `TempoProgressionFields.tsx` | – | 4 / 9 | 501 / 0 | B12, P23 |
| `Tuner.test.tsx` | – | 0 / 3 | 41 / 0 | – |
| `Tuner.tsx` | – | 2 / 10 | 319 / 0 | B14, C14 (30), S36 |
| `UpdateNextTaskPanel.tsx` | – | 1 / 15 | 385 / 0 | B18 |
| `WeekStrip.tsx` | – | 2 / 6 | 147 / 1 | – |
| `WhenFields.tsx` | – | 15 / 4 | 107 / 0 | – |
| `WholePieceHint.tsx` | M | 3 / 14 | 412 / 2 | B54 |
| `markRows.ts` | A | 3 / 2 | 73 / 0 | – |
| `recurrence-state.ts` | – | 2 / 2 | 62 / 0 | – |
| `useTaskPlan.test.ts` | – | 0 / 4 | 81 / 0 | – |
| `useTaskPlan.ts` | – | 3 / 6 | 160 / 2 | – |

### `src/components/diary/log`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ContextChips.test.tsx` | M | 0 / 8 | 118 / 0 | – |
| `ContextChips.tsx` | M | 2 / 14 | 162 / 0 | – |
| `DraftNotice.tsx` | – | 1 / 1 | 18 / 0 | – |
| `LogMenu.tsx` | – | 1 / 6 | 75 / 0 | – |
| `SessionBlock.test.tsx` | – | 0 / 7 | 134 / 0 | – |
| `SessionBlock.tsx` | – | 2 / 8 | 205 / 0 | – |
| `SubtaskCards.test.tsx` | – | 0 / 6 | 436 / 0 | – |
| `SubtaskCards.tsx` | M | 2 / 13 | 361 / 0 | B26 |

### `src/components/diary/routine`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `RoutineAdvancedEditor.tsx` | M | 1 / 9 | 212 / 0 | – |
| `RoutineGroupsEditor.tsx` | – | 1 / 6 | 193 / 0 | – |
| `RoutineMaterialsEditor.tsx` | – | 1 / 19 | 1565 / 14 | F25, B25, C25 (27), B241 |
| `RoutineWhenEditor.tsx` | – | 1 / 9 | 368 / 0 | – |
| `useRoutineDraft.ts` | M | 5 / 16 | 861 / 0 | F25, B25 |

### `src/components/lessons`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `HomeworkInput.test.tsx` | – | 0 / 6 | 98 / 0 | – |
| `HomeworkInput.tsx` | – | 2 / 8 | 89 / 0 | – |
| `LessonEntryList.tsx` | – | 1 / 9 | 469 / 0 | – |
| `LessonExtraActions.tsx` | – | 3 / 7 | 114 / 0 | – |
| `LessonSheets.test.tsx` | – | 0 / 8 | 300 / 0 | – |
| `NextLessonPanel.tsx` | – | 1 / 16 | 423 / 0 | – |
| `RecordedLessons.tsx` | M | 1 / 17 | 324 / 1 | – |
| `RecurrenceSheet.tsx` | – | 2 / 16 | 567 / 0 | F35 |
| `TeacherRecapSheet.tsx` | – | 3 / 18 | 656 / 0 | F29, B56, F149 |
| `TeachersList.tsx` | M | 1 / 13 | 167 / 0 | – |
| `UpcomingLessons.tsx` | M | 1 / 16 | 234 / 0 | – |
| `iconBtn.ts` | – | 2 / 0 | 1 / 0 | – |
| `useLessonRemoval.tsx` | A | 2 / 5 | 49 / 0 | – |
| `useTeacherSchedule.tsx` | A | 2 / 6 | 45 / 0 | – |

### `src/components/library`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `BpmCoupler.tsx` | – | 6 / 5 | 115 / 0 | – |
| `BpmSparkline.tsx` | – | 1 / 7 | 183 / 2 | B23 |
| `BpmTimelineChart.test.tsx` | – | 0 / 4 | 240 / 0 | S12 |
| `BpmTimelineChart.tsx` | – | 5 / 11 | 430 / 0 | B25 |
| `CircleOfFifths.test.tsx` | – | 0 / 4 | 80 / 0 | – |
| `CircleOfFifths.tsx` | – | 2 / 3 | 105 / 0 | – |
| `EvidenceCoverage.tsx` | – | 3 / 3 | 30 / 0 | – |
| `ItemAnalysis.tsx` | – | 1 / 12 | 410 / 10 | B80 |
| `ItemHelpSheet.tsx` | – | 6 / 16 | 461 / 30 | F44, B106 |
| `LibraryItemKindFields.tsx` | – | 1 / 9 | 207 / 0 | – |
| `NewLibraryItemSheet.test.tsx` | – | 0 / 6 | 490 / 0 | S53 |
| `NewLibraryItemSheet.tsx` | – | 3 / 23 | 801 / 11 | F50, B50, B113, C197 (18), B210 |
| `PerformanceEventSheet.tsx` | – | 3 / 13 | 484 / 0 | F25, B43 |
| `SegmentsEditor.test.tsx` | – | 0 / 7 | 309 / 0 | – |
| `SegmentsEditor.tsx` | – | 2 / 16 | 493 / 0 | F27, B76 |
| `TeacherAnswersSheet.tsx` | – | 3 / 12 | 246 / 14 | – |
| `TechniqueSpecFields.tsx` | – | 1 / 10 | 229 / 0 | – |

### `src/components/onboarding`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `Onboarding.test.tsx` | – | 0 / 4 | 228 / 0 | – |
| `Onboarding.tsx` | – | 2 / 9 | 579 / 0 | F17 |

### `src/components/profile`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `SubjectsEditor.tsx` | – | 1 / 18 | 1073 / 1 | F318, B318, L414 |

### `src/components/schedule`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ApplyScopeSection.tsx` | – | 2 / 7 | 183 / 0 | – |
| `EditSection.tsx` | – | 12 / 6 | 191 / 0 | – |
| `MonthPreview.tsx` | – | 3 / 7 | 162 / 0 | – |
| `NumberStepper.tsx` | – | 3 / 3 | 63 / 0 | – |
| `WeekdayPicker.tsx` | – | 3 / 4 | 56 / 0 | – |
| `recurrenceSummary.ts` | – | 2 / 3 | 40 / 0 | – |
| `schedule.test.tsx` | – | 0 / 7 | 130 / 0 | – |
| `weekday.ts` | – | 4 / 0 | 12 / 0 | – |

### `src/components/shared`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `ChartData.tsx` | – | 3 / 3 | 84 / 0 | – |
| `ChoiceGroup.tsx` | – | 4 / 2 | 77 / 0 | – |
| `ConfirmDialog.test.tsx` | – | 0 / 6 | 92 / 0 | – |
| `ConfirmDialog.tsx` | – | 14 / 5 | 86 / 0 | – |
| `EmptyState.test.tsx` | – | 0 / 4 | 40 / 0 | – |
| `EmptyState.tsx` | – | 28 / 3 | 90 / 0 | – |
| `ErrorBoundary.test.tsx` | – | 0 / 5 | 33 / 0 | – |
| `ErrorBoundary.tsx` | – | 4 / 3 | 104 / 0 | – |
| `FilterPanel.test.tsx` | – | 0 / 5 | 325 / 0 | – |
| `FilterPanel.tsx` | – | 14 / 7 | 427 / 0 | B22 |
| `FloatingActions.test.tsx` | – | 0 / 4 | 93 / 0 | – |
| `FloatingActions.tsx` | – | 8 / 3 | 33 / 0 | – |
| `Loading.tsx` | – | 6 / 1 | 36 / 0 | – |
| `MultiChipPicker.test.tsx` | – | 0 / 5 | 149 / 0 | – |
| `MultiChipPicker.tsx` | – | 10 / 8 | 297 / 0 | B25 |
| `PageHeader.tsx` | – | 26 / 1 | 28 / 0 | – |
| `Pager.test.tsx` | – | 0 / 4 | 61 / 1 | – |
| `Pager.tsx` | – | 16 / 4 | 59 / 0 | – |
| `ProgressTabs.tsx` | – | 3 / 3 | 40 / 2 | – |
| `RatingFields.test.tsx` | – | 0 / 6 | 126 / 0 | – |
| `RatingFields.tsx` | – | 4 / 6 | 197 / 0 | B10 |
| `RatingScale.test.tsx` | – | 0 / 4 | 139 / 0 | – |
| `RatingScale.tsx` | M | 2 / 2 | 169 / 0 | B8 |
| `ScrollList.test.tsx` | – | 0 / 3 | 69 / 0 | – |
| `ScrollList.tsx` | – | 4 / 3 | 108 / 0 | – |
| `SectionHeader.tsx` | – | 10 / 2 | 26 / 0 | – |
| `StarMeter.tsx` | – | 1 / 1 | 61 / 0 | – |
| `StateNotice.tsx` | – | 6 / 3 | 82 / 0 | – |
| `SubjectDot.tsx` | – | 7 / 3 | 29 / 0 | – |
| `SubjectSelect.tsx` | – | 8 / 3 | 76 / 0 | – |
| `WeekdayDots.tsx` | – | 1 / 1 | 55 / 0 | – |

### `src/components/ui`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `accordion.tsx` | – | 3 / 4 | 107 / 0 | – |
| `alert-dialog.tsx` | M | 2 / 4 | 212 / 0 | – |
| `button-variants.ts` | – | 3 / 1 | 19 / 0 | – |
| `button.tsx` | M | 71 / 5 | 39 / 0 | – |
| `checkbox.tsx` | – | 8 / 4 | 42 / 0 | – |
| `dialog.tsx` | – | 6 / 4 | 172 / 0 | – |
| `drawer.tsx` | – | 1 / 3 | 167 / 0 | – |
| `dropdown-menu.tsx` | – | 8 / 5 | 231 / 0 | – |
| `input.tsx` | – | 34 / 2 | 24 / 0 | – |
| `label.tsx` | – | 18 / 2 | 22 / 0 | – |
| `popover.tsx` | – | 4 / 3 | 49 / 0 | – |
| `responsive-sheet.tsx` | – | 12 / 6 | 122 / 0 | – |
| `select.test.tsx` | – | 0 / 4 | 68 / 0 | – |
| `select.tsx` | – | 18 / 4 | 221 / 0 | – |
| `sheet.tsx` | – | 6 / 5 | 186 / 0 | – |
| `slider.tsx` | – | 3 / 3 | 50 / 0 | – |
| `sonner.tsx` | – | 1 / 1 | 26 / 0 | – |
| `switch.tsx` | – | 11 / 3 | 37 / 0 | – |
| `tabs.tsx` | – | 11 / 3 | 93 / 0 | – |
| `textarea.tsx` | – | 12 / 2 | 24 / 0 | – |

### `src/domain`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `domain-boundaries.test.ts` | – | 0 / 3 | 72 / 0 | – |

### `src/domain/constants`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `clickLevels.ts` | – | 15 / 0 | 35 / 0 | – |
| `keys.test.ts` | – | 0 / 2 | 65 / 0 | – |
| `keys.ts` | M | 7 / 0 | 90 / 0 | – |
| `noteValues.ts` | – | 25 / 0 | 19 / 0 | – |
| `rhythmGlyphs.test.ts` | – | 0 / 2 | 26 / 0 | – |
| `rhythmGlyphs.ts` | – | 2 / 0 | 3 / 0 | L402 |
| `theoryLayers.ts` | – | 7 / 0 | 2 / 0 | – |

### `src/domain/entities`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `audio.ts` | M | 10 / 0 | 19 / 0 | – |
| `backup.ts` | – | 5 / 0 | 2 / 0 | – |
| `collection.ts` | – | 7 / 1 | 26 / 0 | – |
| `common.ts` | M | 97 / 2 | 108 / 0 | – |
| `helpRequest.ts` | – | 3 / 0 | 11 / 0 | – |
| `lesson.ts` | M | 22 / 1 | 65 / 0 | – |
| `library.ts` | – | 25 / 2 | 46 / 0 | – |
| `performance.ts` | – | 4 / 0 | 17 / 0 | – |
| `profile.ts` | M | 15 / 3 | 66 / 0 | – |
| `session.ts` | M | 36 / 4 | 81 / 0 | – |
| `studyRoutine.ts` | M | 14 / 5 | 58 / 0 | – |
| `task.ts` | M | 62 / 2 | 59 / 0 | – |
| `tempoProgression.ts` | M | 21 / 2 | 78 / 0 | – |

### `src/domain/logic`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `assignments.test.ts` | – | 0 / 2 | 31 / 0 | – |
| `assignments.ts` | – | 2 / 2 | 29 / 2 | – |
| `blocks.test.ts` | – | 0 / 2 | 48 / 0 | – |
| `blocks.ts` | – | 2 / 0 | 51 / 0 | – |
| `click.test.ts` | – | 0 / 2 | 168 / 0 | – |
| `click.ts` | – | 7 / 1 | 149 / 0 | – |
| `dropout.test.ts` | M | 0 / 2 | 42 / 0 | – |
| `dropout.ts` | M | 4 / 1 | 106 / 0 | – |
| `methods.test.ts` | – | 0 / 9 | 470 / 0 | S61 |
| `plan.test.ts` | – | 0 / 6 | 852 / 0 | – |
| `plan.ts` | – | 46 / 5 | 1256 / 10 | – |
| `practiceStats.test.ts` | – | 0 / 3 | 114 / 0 | S7 |
| `practiceStats.ts` | – | 2 / 1 | 232 / 0 | – |
| `progress.test.ts` | M | 0 / 2 | 171 / 0 | S15 |
| `progress.ts` | M | 2 / 5 | 349 / 0 | – |
| `readiness.test.ts` | – | 0 / 3 | 134 / 0 | S12, S13 |
| `readiness.ts` | M | 4 / 5 | 247 / 0 | B61 |
| `repertoireReview.ts` | – | 7 / 1 | 6 / 0 | – |
| `sessionContext.ts` | – | 4 / 2 | 66 / 0 | – |
| `sessionMetrics.test.ts` | – | 0 / 3 | 107 / 0 | – |
| `sessionMetrics.ts` | – | 16 / 2 | 147 / 0 | – |
| `sessionSummary.test.ts` | – | 0 / 4 | 109 / 0 | – |
| `sessionSummary.ts` | – | 3 / 4 | 120 / 0 | – |
| `skipAlert.test.ts` | – | 0 / 2 | 259 / 0 | S13, S13 |
| `skipAlert.ts` | M | 11 / 4 | 323 / 0 | C68 (16) |
| `tapTempo.test.ts` | – | 0 / 3 | 51 / 0 | – |
| `tapTempo.ts` | – | 3 / 1 | 45 / 0 | – |
| `tempo.test.ts` | – | 0 / 3 | 180 / 0 | – |
| `tempo.ts` | M | 17 / 2 | 300 / 0 | – |
| `tempoProgression.sources.test.ts` | – | 0 / 5 | 337 / 0 | S15 |
| `tempoProgression.test.ts` | – | 0 / 5 | 770 / 0 | S10 |
| `tempoProgression.ts` | M | 19 / 9 | 984 / 0 | B77 |
| `tuner.test.ts` | – | 0 / 2 | 49 / 0 | – |
| `tuner.ts` | – | 2 / 0 | 30 / 0 | – |

### `src/hooks`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `use-mobile.tsx` | – | 1 / 1 | 27 / 0 | – |
| `useAlertSchedule.ts` | – | 1 / 7 | 60 / 0 | – |
| `useAndroidBackButton.test.tsx` | – | 0 / 4 | 101 / 0 | – |
| `useAndroidBackButton.ts` | – | 3 / 4 | 88 / 0 | – |
| `useBusyAction.ts` | – | 4 / 3 | 29 / 0 | – |
| `useCountdown.test.ts` | – | 0 / 3 | 73 / 0 | – |
| `useCountdown.ts` | – | 2 / 1 | 31 / 0 | – |
| `useGoBack.ts` | – | 4 / 1 | 11 / 0 | – |
| `useKeyboardInset.test.tsx` | – | 0 / 3 | 191 / 9 | – |
| `useKeyboardInset.ts` | – | 5 / 1 | 39 / 0 | – |
| `useMetronome.test.ts` | M | 0 / 3 | 471 / 0 | – |
| `useMetronome.ts` | M | 3 / 4 | 487 / 0 | – |
| `usePagination.test.tsx` | – | 0 / 3 | 123 / 0 | – |
| `usePagination.ts` | – | 13 / 1 | 56 / 0 | – |
| `usePracticeClock.test.ts` | – | 0 / 3 | 84 / 0 | – |
| `usePracticeClock.ts` | – | 2 / 1 | 78 / 0 | – |
| `useReferenceTone.test.ts` | – | 0 / 3 | 120 / 0 | – |
| `useReferenceTone.ts` | – | 3 / 1 | 128 / 0 | – |
| `useReminderSchedule.test.tsx` | – | 0 / 4 | 56 / 0 | – |
| `useReminderSchedule.ts` | – | 2 / 5 | 56 / 0 | – |
| `useScheduleTopUp.test.tsx` | – | 0 / 3 | 36 / 0 | – |
| `useScheduleTopUp.ts` | – | 2 / 2 | 19 / 0 | – |
| `useSheetForm.ts` | – | 1 / 1 | 111 / 0 | – |
| `useTuner.ts` | – | 1 / 3 | 218 / 0 | – |
| `useWakeLock.test.ts` | – | 0 / 3 | 46 / 0 | – |
| `useWakeLock.ts` | – | 3 / 1 | 52 / 0 | – |

### `src/infrastructure`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `compositionRoot.ts` | M | 2 / 18 | 90 / 0 | – |

### `src/infrastructure/audio`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `browserAudio.ts` | – | 5 / 2 | 195 / 2 | – |
| `recordings.test.ts` | M | 0 / 11 | 281 / 0 | S24, S25 |

### `src/infrastructure/dexie`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `audioDb.ts` | – | 4 / 1 | 17 / 0 | – |
| `db.ts` | M | 73 / 18 | 341 / 1 | – |
| `migration.test.ts` | – | 0 / 5 | 303 / 0 | – |
| `presentationReads.test.ts` | – | 0 / 4 | 588 / 1 | F11, S38, S78, S98 |
| `presentationReads.ts` | M | 3 / 11 | 897 / 3 | B73 |
| `schedulePrune.test.ts` | – | 0 / 6 | 101 / 0 | – |
| `schedulePrune.ts` | – | 3 / 7 | 217 / 0 | – |

### `src/infrastructure/gateways`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `backupFiles.test.ts` | – | 0 / 2 | 86 / 1 | – |
| `backupFiles.ts` | – | 7 / 2 | 127 / 0 | – |
| `metronomePresets.ts` | A | 1 / 3 | 33 / 0 | – |
| `routineFiles.ts` | A | 2 / 9 | 593 / 0 | – |

### `src/infrastructure/repositories/dexie`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `backupRepository.ts` | – | 8 / 4 | 51 / 0 | – |
| `collectionRepository.ts` | – | 4 / 6 | 640 / 19 | – |
| `helpRequestRepository.ts` | – | 1 / 2 | 72 / 0 | – |
| `lessonRepository.ts` | M | 4 / 3 | 406 / 1 | – |
| `libraryRepository.ts` | – | 3 / 8 | 710 / 0 | C49 (34), B49 |
| `performanceRepository.ts` | M | 3 / 5 | 182 / 0 | – |
| `profileRepository.ts` | – | 2 / 4 | 52 / 0 | – |
| `recordingRepository.ts` | M | 1 / 3 | 36 / 0 | – |
| `repositories.test.ts` | M | 0 / 11 | 1192 / 0 | F24, S28, S258, S259 |
| `sessionRepository.ts` | M | 11 / 8 | 333 / 5 | – |
| `studyRoutineRepository.ts` | – | 7 / 12 | 1495 / 18 | B29, C29 (27), B91, C91 (20), P173 |
| `subjectRepository.ts` | – | 1 / 5 | 210 / 0 | – |
| `taskRepository.ts` | – | 6 / 9 | 1410 / 0 | C99 (33), B99, B159 |
| `tempoProgression.combinations.test.ts` | M | 0 / 11 | 1293 / 0 | S20, S46, S53 |
| `tempoProgressionRepository.test.ts` | M | 0 / 11 | 895 / 1 | S19 |
| `tempoProgressionRepository.ts` | M | 7 / 10 | 493 / 0 | – |

### `src/lib`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `I18nProvider.test.tsx` | – | 0 / 4 | 38 / 0 | – |
| `I18nProvider.tsx` | – | 10 / 3 | 49 / 0 | – |
| `applicationCommands.ts` | – | 23 / 3 | 6 / 0 | – |
| `constants.ts` | – | 6 / 2 | 24 / 0 | – |
| `date.test.ts` | – | 0 / 2 | 262 / 0 | S27 |
| `date.ts` | – | 96 / 1 | 219 / 0 | – |
| `format.test.ts` | – | 0 / 3 | 35 / 0 | – |
| `format.ts` | – | 22 / 8 | 222 / 0 | – |
| `i18n-validation.test.ts` | – | 0 / 5 | 184 / 0 | – |
| `i18n.test.ts` | – | 0 / 2 | 228 / 0 | S35 |
| `i18n.ts` | – | 170 / 6 | 123 / 2 | – |
| `icons.ts` | – | 6 / 1 | 34 / 0 | – |
| `liveLesson.test.ts` | – | 0 / 2 | 123 / 0 | – |
| `liveLesson.ts` | – | 12 / 0 | 81 / 0 | – |
| `pdfExport.ts` | – | 1 / 2 | 148 / 0 | – |
| `pianoFixtureScenarios.ts` | – | 1 / 9 | 695 / 0 | B12 |
| `platform.test.ts` | – | 0 / 2 | 102 / 3 | – |
| `platform.ts` | – | 9 / 4 | 272 / 6 | – |
| `quotes.test.ts` | – | 0 / 3 | 150 / 0 | – |
| `quotes.ts` | – | 4 / 1 | 932 / 0 | S48, S110, S143, L461 |
| `recurrence.test.ts` | – | 0 / 4 | 365 / 0 | S28, S38, S74, S84, S256 |
| `recurrence.ts` | M | 13 / 3 | 309 / 0 | B15 |
| `reminderPresets.ts` | M | 2 / 5 | 171 / 0 | – |
| `repetitionFixtures.ts` | – | 2 / 1 | 19 / 0 | – |
| `routineTemplates.ts` | – | 2 / 1 | 88 / 0 | – |
| `sampleData.test.ts` | – | 0 / 8 | 584 / 2 | – |
| `sampleData.ts` | M | 3 / 14 | 2529 / 0 | F22, B22, C22 (62), S144, P348, L472 |
| `sampleDataGuitar.ts` | – | 2 / 3 | 413 / 0 | F12 |
| `schemas.test.ts` | – | 0 / 4 | 412 / 0 | – |
| `schemas.ts` | M | 30 / 8 | 1137 / 0 | – |
| `sessionDrafts.test.ts` | – | 0 / 2 | 25 / 0 | – |
| `sessionDrafts.ts` | – | 9 / 4 | 184 / 0 | – |
| `subjectColors.ts` | – | 6 / 1 | 34 / 0 | – |
| `utils.ts` | – | 63 / 2 | 9 / 0 | – |

### `src/lib/domain`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `analytics.test.ts` | – | 0 / 2 | 38 / 0 | – |
| `analytics.ts` | – | 2 / 2 | 46 / 0 | – |
| `applyScope.test.ts` | – | 0 / 2 | 63 / 0 | S5 |
| `applyScope.ts` | – | 6 / 1 | 71 / 0 | – |
| `lessonSchedule.test.ts` | – | 0 / 3 | 77 / 0 | S19 |
| `lessonSchedule.ts` | – | 2 / 3 | 75 / 0 | B22, C22 (18) |
| `snapshots.test.ts` | M | 0 / 8 | 302 / 0 | – |
| `streak.test.ts` | – | 0 / 2 | 76 / 0 | – |
| `streak.ts` | – | 3 / 2 | 88 / 0 | – |
| `studyRoutineGenerator.test.ts` | – | 0 / 4 | 1051 / 0 | S66 |
| `studyRoutineGenerator.ts` | M | 6 / 9 | 1091 / 0 | – |
| `subjectLayers.test.ts` | – | 0 / 5 | 84 / 0 | – |
| `subjectLayers.ts` | – | 9 / 2 | 28 / 0 | – |
| `taskAlerts.test.ts` | – | 0 / 4 | 136 / 0 | – |
| `taskAlerts.ts` | M | 3 / 4 | 211 / 0 | – |
| `taskOrder.test.ts` | – | 0 / 4 | 222 / 0 | – |
| `taskOrder.ts` | – | 4 / 2 | 163 / 0 | B23 |
| `taskPresets.test.ts` | – | 0 / 3 | 65 / 0 | S7 |
| `taskPresets.ts` | – | 3 / 3 | 80 / 0 | – |

### `src/lib/language`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `de.json` | – | 1 / 0 | – | – |
| `en.json` | – | 1 / 0 | – | – |
| `es.json` | – | 1 / 0 | – | – |
| `it.json` | – | 1 / 0 | – | – |

### `src/lib/services`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `backup.test.ts` | – | 0 / 6 | 497 / 5 | – |
| `collections.test.ts` | – | 0 / 4 | 415 / 0 | – |
| `collections.ts` | – | 1 / 4 | 89 / 0 | – |
| `helpRequests.test.ts` | – | 0 / 4 | 134 / 0 | – |
| `index.ts` | – | 54 / 10 | 21 / 0 | – |
| `lessons.test.ts` | – | 0 / 4 | 698 / 0 | S73, S206 |
| `library.test.ts` | M | 0 / 6 | 1367 / 0 | F9, S21 |
| `performances.test.ts` | – | 0 / 7 | 252 / 0 | – |
| `profile.test.ts` | – | 0 / 5 | 199 / 0 | – |
| `services.test.ts` | – | 0 / 2 | 30 / 0 | – |
| `sessions.test.ts` | – | 0 / 5 | 336 / 0 | S28 |
| `studyRoutines.test.ts` | M | 0 / 7 | 1974 / 0 | S21, F106, S173, L517 |
| `subjects.test.ts` | – | 0 / 5 | 433 / 0 | – |
| `tasks.test.ts` | M | 0 / 4 | 1647 / 0 | S59, S111, S202, L505, S508, S551 |

### `src/pages`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `Analytics.tsx` | – | 1 / 14 | 181 / 0 | – |
| `Assignments.test.tsx` | – | 0 / 8 | 168 / 0 | – |
| `Assignments.tsx` | – | 2 / 19 | 563 / 0 | – |
| `BulkAddTasksPage.tsx` | – | 2 / 21 | 688 / 1 | F27, B76 |
| `CollectionPage.test.tsx` | – | 0 / 9 | 492 / 0 | S48 |
| `CollectionPage.tsx` | – | 2 / 24 | 864 / 27 | F27, B27 |
| `Collections.tsx` | M | 2 / 17 | 450 / 0 | – |
| `Diary.test.tsx` | M | 0 / 10 | 340 / 0 | – |
| `Diary.tsx` | – | 2 / 47 | 2033 / 20 | F55, B55, C55 (20), B283, B346, L444 |
| `EditTaskPage.test.tsx` | – | 0 / 7 | 225 / 0 | – |
| `EditTaskPage.tsx` | M | 3 / 27 | 791 / 0 | F48, B48, C48 (28), C107 (28), B107 |
| `EventPage.tsx` | – | 1 / 15 | 265 / 0 | – |
| `History.test.tsx` | M | 0 / 7 | 175 / 0 | – |
| `History.tsx` | M | 2 / 24 | 822 / 0 | F38, B38, C79 (20), B79 |
| `Index.tsx` | – | 1 / 35 | 383 / 1 | – |
| `ItemPage.test.tsx` | M | 0 / 9 | 231 / 0 | – |
| `ItemPage.tsx` | – | 2 / 19 | 703 / 32 | F25, B25 |
| `LessonLive.test.tsx` | – | 0 / 10 | 1183 / 0 | S42, S50, S51, S83, S87, S131, S245 |
| `LessonLive.tsx` | – | 2 / 17 | 499 / 0 | B20 |
| `Lessons.test.tsx` | – | 0 / 8 | 178 / 0 | – |
| `Lessons.tsx` | – | 2 / 16 | 170 / 0 | – |
| `Library.tsx` | M | 2 / 32 | 1307 / 33 | F38, B38, B147 |
| `Metronome.test.tsx` | – | 0 / 5 | 166 / 0 | – |
| `Metronome.tsx` | – | 2 / 18 | 450 / 0 | – |
| `NewTaskPage.test.tsx` | M | 0 / 8 | 922 / 0 | S26, S28, S31, S110, S129 |
| `NewTaskPage.tsx` | M | 2 / 26 | 640 / 1 | F42, B42, C117 (23), B117, C143 (19), B143 |
| `NotFound.tsx` | – | 1 / 6 | 31 / 0 | – |
| `PrintSummary.test.tsx` | – | 0 / 7 | 360 / 0 | S34 |
| `PrintSummary.tsx` | – | 2 / 19 | 1093 / 0 | F26, B26, C76 (39), B76 |
| `Profile.test.tsx` | – | 0 / 10 | 254 / 0 | – |
| `Profile.tsx` | – | 2 / 29 | 1358 / 0 | F31, B31, S71, L425 |
| `ReadinessPage.tsx` | – | 2 / 14 | 440 / 2 | B18 |
| `Repertoire.test.tsx` | M | 0 / 10 | 270 / 0 | – |
| `Repertoire.tsx` | – | 3 / 21 | 713 / 0 | F26, B26, C26 (29) |
| `Rhythms.tsx` | – | 1 / 9 | 204 / 0 | – |
| `RoutinePage.tsx` | – | 1 / 6 | 63 / 0 | – |
| `SegmentPage.test.tsx` | – | 0 / 7 | 142 / 0 | – |
| `SegmentPage.tsx` | – | 2 / 10 | 132 / 7 | – |
| `SessionLogPage.test.tsx` | M | 0 / 11 | 1196 / 7 | S23, S32, S35, S55, S116 |
| `SessionLogPage.tsx` | M | 2 / 44 | 1460 / 11 | B178, B273, B311 |
| `SessionPage.test.tsx` | M | 0 / 9 | 269 / 0 | S25 |
| `SessionPage.tsx` | – | 2 / 31 | 909 / 0 | F51, B51, B152 |
| `StudySetup.test.tsx` | – | 0 / 8 | 512 / 0 | – |
| `StudySetup.tsx` | – | 2 / 1 | 3 / 0 | – |
| `Tasks.test.tsx` | M | 0 / 7 | 143 / 0 | – |
| `Tasks.tsx` | M | 2 / 32 | 988 / 0 | F38, B38, C38 (35) |

### `src/presentation/hooks`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `useEntities.test.tsx` | M | 0 / 4 | 100 / 0 | – |
| `useEntities.ts` | – | 56 / 4 | 167 / 11 | – |
| `useLiveLesson.ts` | – | 2 / 3 | 68 / 0 | – |
| `usePresentationControllers.test.tsx` | – | 0 / 3 | 41 / 0 | – |
| `usePresentationControllers.ts` | – | 4 / 1 | 43 / 0 | – |
| `usePresentationQuery.test.tsx` | M | 0 / 5 | 142 / 0 | S22 |
| `usePresentationQuery.ts` | – | 24 / 3 | 107 / 0 | – |
| `useReadiness.ts` | – | 3 / 5 | 78 / 0 | – |
| `useSessionDraft.test.tsx` | – | 0 / 4 | 282 / 0 | – |
| `useSessionDraft.ts` | – | 4 / 2 | 143 / 0 | – |
| `useSkipFallback.ts` | – | 3 / 2 | 22 / 0 | – |
| `useSubjectIndex.ts` | A | 4 / 2 | 17 / 0 | – |

### `src/presentation/utils`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `assignments.test.ts` | – | 0 / 4 | 30 / 0 | – |
| `assignments.ts` | – | 5 / 2 | 27 / 0 | – |
| `deleteWithUndo.test.ts` | – | 0 / 2 | 92 / 3 | – |
| `deleteWithUndo.ts` | M | 10 / 2 | 69 / 0 | – |

### `src/test`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `appNavigation.test.tsx` | – | 0 / 7 | 342 / 0 | S39 |
| `journalFixture.ts` | A | 12 / 3 | 25 / 0 | – |
| `libraryControls.test.tsx` | – | 0 / 12 | 1586 / 0 | F62, S86, S157 |
| `practiceControls.test.tsx` | – | 0 / 8 | 328 / 1 | – |
| `scheduleFixture.ts` | – | 2 / 1 | 93 / 0 | – |
| `setup.ts` | M | 0 / 4 | 28 / 0 | – |
| `stubReads.ts` | A | 2 / 2 | 46 / 0 | – |

### `src/test/architecture`

| File | Change | In / out | IDs / open | Findings |
| --- | --- | --- | --- | --- |
| `import-boundaries.test.ts` | – | 0 / 3 | 119 / 0 | – |
