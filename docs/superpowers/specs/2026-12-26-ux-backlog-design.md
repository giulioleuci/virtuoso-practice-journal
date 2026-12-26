# UX backlog: one design for packages A to H

Status: decided with the developer on 2026-12-26 in 67 questions, waiting for the go-ahead to build. Nothing here is implemented. Read against `48869e8` (0.6.4). Nothing was tried on a device.

This document is meant to be built from directly, without a separate plan. It covers the 23 items of `docs/ux-backlog.md`: 22 decided, one dropped (20). Numbers in brackets are the ones of the backlog.

- What is written plainly was decided by the developer.
- What is marked **[call]** was settled while writing, to fill a gap. It follows the decisions around it and can be overruled without reopening them.
- Paths are relative to `app/src/main/kotlin/com/virtuoso/practicejournal/` unless they start with another folder of the repository.
- Texts are given in English and Italian. The other languages follow the [words](#words).

## Contents

1. [Why, goals, limits](#why-goals-limits)
2. [How to work through it](#how-to-work-through-it)
3. [Words](#words)
4. [Shared foundations](#shared-foundations)
5. [A. Recordings and backups](#a-recordings-and-backups) (1)
6. [B. Today and practicing at once](#b-today-and-practicing-at-once) (8, 2)
7. [C. Notes, sessions, quality, memory](#c-notes-sessions-quality-memory) (15, 12, 14, 17, 13)
8. [D. The plan](#d-the-plan) (21, 18, 22, 19; 20 dropped)
9. [G. Lessons](#g-lessons) (35, 33)
10. [F. Library](#f-library) (27, 29)
11. [E. Routines and series](#e-routines-and-series) (23, 24)
12. [H. Reminders and settings](#h-reminders-and-settings) (47, 49, 50, 51)
13. [After the last package](#after-the-last-package)
14. [Calls to check](#calls-to-check)

# Why, goals, limits

The app is used by classical music students, often with the instrument in their hands. It already holds what they need, but too often one step too far: practicing a piece from the library takes a form and a page change, a note on a passage is hidden in a closed row, the plan asks for a subject before it lets one look for a piece.

**Goals**

- Fewer steps for what is done every day: start, note, log, plan.
- One name and one place for each thing. The same row behaves the same way wherever it appears.
- Say what the app does with the student's data, and lose none of it.

**Not goals**

- Exporting all recordings together. Deferred.
- Routines that insist on sections not yet known from memory. Deferred: first see whether the data gets filled in.
- Changing the piece or the subject of a saved session.
- One task for several pieces. A task stays tied to one material; collections and routines already cover study as a block.
- Personal days off typed in the settings. Suspending covers holidays away from the instrument.
- A column for "from memory" in the CSV **[call]**.

**What would make this a failure even if it works**

- A text written by the student that is lost, cut or changed by the migration.
- A task that disappears while it holds anything the student did.
- A reminder that stops arriving for someone who had one.
- Meaning words put next to a rating. What each star is worth belongs to the student.

**Constraints**

- The rules of `AGENTS.md` hold, in particular: layers, no new globals, no framework, one owner per table, everything synchronous on the main thread, ten years of practice (11,000 sessions) stay fluid.
- Stored names never change: `confidence`, `TaskImportance.high`, `notes` and the rest keep their names although the words on screen change.
- Backups of versions 4 to 6 must still import.
- Every text exists in the six full languages, and in a variety only where it differs.

# How to work through it

Order: **A, B, C, D, G, F, E, H**, as the developer chose. Each package leaves the app complete and is committed alone, on `main`. Commit only when the developer has asked for it.

For every package:

1. `git status`, and the graph of codebase-memory indexed.
2. Tests first for the rules (domain and state), then the code, then the screens.
3. Texts in six languages; remove the keys that are no longer used (`TextsTest` fails otherwise).
4. The manual in both languages (`docs/user/en`, `docs/user/it`), written with the `humanizer` skill, quoting the labels exactly.
5. `./gradlew lintRelease testDebugUnitTest`, then a look at the changed screens on an emulator: phone, tablet, dark theme, largest text.
6. `ponytail-audit` over the package, fixing what it finds.

**Screenshots [call].** Nearly every image changes in more than one package. If the packages are built one after the other, retake them all once, at the end. If one is released alone, retake its own in the same change, as `AGENTS.md` asks.

**When a recorded result changes.** `ParityTest`, `ScenarioTest` and `BackupTest` replay the TypeScript app. The behaviours that change on purpose are the merge of the two texts (C), the pauses (E, only where a pause exists) and the reminders (H). Take only those cases out of the comparison and write why in the test.

**What the code already does.** Before writing a helper, look for it. In particular: `Feedback.undoable`, `SaveOnce`, `EditSection` (a closed row that shows its value), `ConfirmDialog`, `Sheet`, `ChoiceSheet`, `MenuButton`, `ComposerSearch`, `syncPlan`, `linkedTitle`, `bulkTasks`, `Context.share`, `matchesSearch`, `Storage`.

# Words

New terms, one per language. Existing words of the app stay as they are; where a language already has one for the thing, that one wins over this table.

| en | it | es | pt-BR | de | zh |
|---|---|---|---|---|---|
| Quality | Qualità | Calidad | Qualidade | Qualität | 质量 |
| How did it sound? | Come suonava? | ¿Cómo sonaba? | Como soou? | Wie klang es? | 听起来怎么样？ |
| How did it go? | Com'è andata? | ¿Cómo ha ido? | Como foi? | Wie lief es? | 练得怎么样？ |
| From memory | A memoria | De memoria | De memória | Auswendig | 背谱 |
| Practice (button) | Studia | Practicar | Praticar | Üben | 练习 |
| Practice now | Studia ora | Practicar ahora | Praticar agora | Jetzt üben | 现在练习 |
| When in the session | Quando nella sessione | Momento de la sesión | Momento da sessão | Wann in der Sitzung | 在练习中的时段 |
| Before the others | Prima degli altri | Antes que las demás | Antes das outras | Vor den anderen | 先于其他 |
| At the end | Alla fine | Al final | No final | Am Ende | 最后 |
| Details | Dettaglio | Detalles | Detalhes | Details | 详情 |
| Suspend / Resume | Sospendi / Riprendi | Suspender / Reanudar | Suspender / Retomar | Aussetzen / Fortsetzen | 暂停 / 恢复 |
| Paused | In pausa | En pausa | Em pausa | Ausgesetzt | 已暂停 |
| Duplicate | Duplica | Duplicar | Duplicar | Duplizieren | 复制 |
| End today | Termina oggi | Terminar hoy | Encerrar hoje | Heute beenden | 今天结束 |
| Prepare the lesson | Prepara la lezione | Preparar la lección | Preparar a aula | Stunde vorbereiten | 准备课程 |
| Continuity | Continuità | (word in use: `diary.continuity`) | id. | id. | id. |

Rules:

- **"Ignore" / "Ignora" is the one name** for leaving a task out. `diary.bulkArchive` ("Set aside", "Accantona", "Archivar", "Beiseitelegen", "搁置") becomes `common.ignore` everywhere. The key goes.
- **"Plan" and "Practice" are different promises.** "Practice" starts at once; "Plan" opens a form. Nothing that opens a form may be called "Practice" or "Study".
- "Series" always means tasks that repeat. The run of practice days is "Continuity", never "series" or "streak".
- Notes of materials, sections, tasks and lessons are still "notes". Only the text about a session changes its name.

# Shared foundations

Used by more than one package. Build each with the first package that needs it.

## Steps of the database

`Db.open` creates the schema at version 1. From now on it also runs steps:

- `Db` takes a list of steps next to its `extras`; step *n* brings the file from version *n* to *n + 1*. The list stands in `Journal.kt`, so `Db` keeps knowing nothing of the records.
- A file at version 0 is created or adopted as today and then goes through the steps too: a database of the first React Native versions can hold old texts.
- Every step runs in one transaction together with `PRAGMA user_version`. All of it or nothing: if it fails, the file is as it was and the error is not swallowed.

| Step | Package | What it does |
|---|---|---|
| 1 → 2 | C | "What improved?" goes into the text of the session |
| 2 → 3 | H | One reminder in place of three notices |

The same change is needed in three places: the database, a backup being imported and, for the texts, drafts still open. **Write each conversion once**, as a pure function on the JSON of the record in `core/domain` (`fun JsonObject.withOneText(): JsonObject`, `fun JsonObject.withOneReminder(): JsonObject`), and call it from all of them. It must work on the JSON because the old fields leave the classes, and `ignoreUnknownKeys` would drop them silently.

## Version of the backups

`BACKUP_VERSION` goes to 7 with package C and to 8 with package H. Supported: from 4 to the current one. The conversions run **only on files older than the version that brought them**. This is needed for the reminders: a new file with reminders off and "I skip 3 days" on would otherwise be switched on again by the import.

## Optional fields

All new fields are optional, so nothing else changes in the schema:

| Record | Field | Package |
|---|---|---|
| `SegmentMark` | `fromMemory: Boolean?` | C |
| `LibraryItem` | `toMemorize: Boolean?` (absent: by kind) | C |
| `Segment` | `toMemorize: Boolean?` (absent: like its material) | C |
| `Feature` | new entry `memory` | C |
| `Assignment` | `about: List<HomeworkTarget>?` | G |
| `TaskRecurrence`, `StudyRoutine` | `pauses: List<Pause>?` | E |
| `Profile` | `reminderTasks: Boolean?`, `reminderEmptyDays: Boolean?` (absent: on) | H |

Fields that go: `Session.improved`, `SessionDraft.improved` (C); `Profile.structuredTechnique` (F); `Profile.alertTime`, `recurringAlertEnabled`, `recurringAlertDays`, `reminderPreset`, `reminderCustomBody` (H).

## Task detail and task menu

Decided for Today, used again in the plan. Two composables in `feature/today/ui`, with their state in `feature/today/state`: `TaskSheet` (the detail) and `TaskMenu` (the ⋮). Interfaces may use each other across features, so `planning/ui` can call them. `ArchitectureTest` looks for circles in `domain` and `data` only.

What the entries do lives in one state holder, `TaskActions` **[call]**: open, log, edit, move, ignore, delete the session, delete the task. Today and the plan ask it, so an action cannot behave in two ways.

## Short creation panel

One sheet to create a material from a title, used by the new task (D), the homework (G) and a collection (F). Described in [D](#the-short-panel-new-material).

# A. Recordings and backups

## Decided

- Recordings are left out of every copy Android makes: cloud, device to device, to another platform, on every version. Journal and settings stay in.
- The app says so in Settings and under the saved recordings of a session.
- Each saved recording can be shared, one at a time.
- Google's backup is explained in the manual only.

## Why

Android stops backing up an app altogether once its data passes 25 MB. A few recordings are enough to leave the journal itself without its copy.

## The rules files

In `app/src/main/AndroidManifest.xml`, on `<application>`: keep `allowBackup="true"`, add `android:fullBackupContent="@xml/backup_rules"` and `android:dataExtractionRules="@xml/data_extraction_rules"`.

- `res/xml/backup_rules.xml` (Android 11 and earlier): `<full-backup-content>` with `<exclude domain="file" path="clips"/>`.
- `res/xml/data_extraction_rules.xml` (Android 12 and later): the same `<exclude>` inside each of `<cloud-backup>`, `<device-transfer>` and `<cross-platform-transfer>`. A section left out means "everything goes", so all three are needed. `<cross-platform-transfer>` wants a `platform` attribute: take its exact form from [the documentation](https://developer.android.com/identity/data/autobackup) and let lint confirm it.

Only `<exclude>`, never `<include>`: an include would leave out everything not named, the database first.

After a restore the old recordings show the text that already exists for a missing file.

## The notice

`AudioNotice` (`feature/practice/ui/Recordings.kt`) already stands in Settings. New text, small and muted:

- en: "Recordings stay on this device only: no backup includes them. If you change device or erase the app's data, they are lost."
- it: "Le registrazioni restano solo su questo dispositivo: nessun backup le include. Se lo cambi o cancelli i dati dell'app, vanno perse."

It also appears under the recordings of a saved session (`Session.kt`), only when there is at least one. Not in the recorder and not in the pages of the material.

## Share

An icon button "Share" / "Condividi" next to the name of every **saved** recording, in three places: the session page, the material page and the section page (`Clips` in `library/ui/Item.kt`, the clip list in `Recordings.kt`).

```
Recordings
12 Dec · ♩ = 92 · First theme            ⤴
▶ ━━━━●────────────  0:42
```

- It hands the file to `Context.share(name, "audio/mp4") { … }`, which copies it to `exports`.
- Name of the file: `<material> - <title of the recording, or the section> - <date>.m4a`, for example `Ballade - Primo tema - 2026-12-12.m4a`. The parts that are missing are left out. A session without a material gives its own title. Characters a file name cannot hold (`/ \ : * ? " < > |` and line breaks) become a space; each part is cut at 60 characters **[call]**.
- No button when the audio is not on the device, and none on recordings not saved yet.
- The name is built by a pure function in `core/domain`, with a test.

## Manual

In "Back up your journal" / "Fare un backup del diario":

- it: "Se nel telefono è attivo il backup di Google, Android può conservare una copia del diario nel tuo account e rimetterla quando reinstalli l'app. Non è garantito: esporta comunque un backup ogni tanto."
- en: "If Google backup is on, Android may keep a copy of your journal in your account and put it back when you reinstall the app. This is not guaranteed: export a backup now and then anyway."

Correct the sentence that says the journal is only on this device, and add sharing a recording.

## Approaches considered

Leaving recordings in device-to-device transfer, where the limit does not apply, was offered and refused: one rule everywhere is easier to explain. Moving the clips to `noBackupFilesDir` would need no rules file, but it means moving existing files and breaks the folder shared with the React Native app.

## Tests

The file name (parts missing, odd characters, title over section). The two rules files: a unit test reads the XML and checks the exclusion in every section. On an emulator: `adb shell bmgr backupnow io.virtuoso.debug`, uninstall, reinstall: journal back, clips absent.

# B. Today and practicing at once

## B1. The row of a task (8)

### Phone

```
 ▶   Ballade — first theme           ⋮
     Routine: Adaptive workshop
 ○   ▓▓▓▓▓▓░░░  ★ 3.5  ♥ 4
```

- Left column: play and circle. The notebook and the pencil leave the row.
- ⋮ at the far right of the name.
- A done task has only the ticked circle on the left.

### Tablet

Circle on the left, play on the right as today, ⋮ in place of the notebook button.

### Taps

| Tap | Effect |
|---|---|
| Name | Opens the detail |
| Name, while selecting | Ticks or unticks the task |
| ⋮ | Opens the menu; hidden while selecting |
| Play, circle | As today |

The five-second bar after the circle, and the notices under the title (skips, methods offered, teacher's answers), do not change. The widget does not change in this package.

### The menu

Task still to do:

```
Details                      Dettaglio
Log results                  Registra i risultati
Open the session *           Apri la sessione
────────
Edit                         Modifica
Move to tomorrow             Sposta a domani
Ignore                       Ignora
────────
Open the piece               Apri il brano            (when it has one)
Teacher's answers            Risposte del maestro     (when there are some)
────────
Delete the session *         Elimina la sessione
Delete the task              Elimina l'attività
```

Task done:

```
Details
Open the session *     or   Log results               (when it has none)
Log another session *        Registra un'altra sessione
────────
Open the piece
Teacher's answers
────────
Delete the session *
Delete the task
```

\* Only when the task has at least one session. That also happens on a task still to do: logging some of its sections leaves it open.

- "Open the session" and "Delete the session" act on the latest one.
- "Move to tomorrow" is `TaskRepository.moveTasks`, one tap, with "Undo". Undoing puts the row back exactly as it was, `customized` included. A task of a routine becomes customized when moved, as today, so the routine does not write it again. On a day other than today, tomorrow is still the day after **today** **[call]**.
- "Ignore" also has "Undo" **[call]**, like in "Unfinished".
- "Open the piece" opens the material whatever its kind; the text says "piece" for all of them, as elsewhere in the app **[call]**.
- "Delete the task" uses the dialog of the plan (`DeleteTask` in `planning/ui/Plan.kt`, to be shared): just this one or the entire series; otherwise a plain confirmation. Sessions stay in the history.

### Deleting the session

```
Delete the last session?
Today, 25 min, ★ 3. 1 recording goes with it.
The task will be to do again.
This cannot be undone.
                       [ Cancel ]  [ Delete ]
```

- Second sentence only when there are recordings, with their number. Third only when the sessions left no longer cover the plan (`planCovered`): the app must work it out before asking.
- `SessionLog.deleteSession` already deletes the audio and lets the completion follow. A task ticked by hand and also logged goes back to do as well, because `syncDone` decides: the sentence must say the truth in that case too.

### The detail

A `Sheet` (a dialog from 700dp, as every sheet), to read:

```
Ballade — first theme
Piano · Routine: Adaptive workshop

To study
  Bars 1–8       ♩ = 72 → 92
  Bars 9–16      ♩ = 60 → 92
Methods: hands separately, rhythms
Notes: mind the pedal

Last time: 12 Dec, ♩ = 72, ★ 3

[ ▶ Practice ]              Edit
```

- "To study" / "Da studiare": a line per entry of the plan. The tempo reads "last reached → target"; only the target when nothing was reached; nothing for a material without tempo. A task on the whole material shows one line.
- Methods and notes only when there are some. The notes are the execution notes of the task.
- "Last time" / "Ultima volta" is the latest session on the same material (`SessionRepository.last`). Absent when there is none.
- For a done task: "Today" / "Oggi" with the results of the day in place of "Last time", and "Open the session" in place of "Practice". Without a session: "Log results". "Edit" is not shown.
- Opened from a day in the past or in the future, "Practice" is there all the same: play works on every day today.

### Unfinished

In "Unfinished" / "Non completate" the name opens the detail. The buttons "Today" and "Ignore" stay. No ⋮.

### Texts that go

`diary.bulkArchive`. Check the pencil's label too: on a done task "Edit" opened a session.

## B2. Practice now (2)

### Where

| Place | Change |
|---|---|
| Row of the library | Main button "Practice" / "Studia". "Plan" goes to the top of its ⋮ |
| Page of the material (overview and sessions) | `[ Plan ] [ ▶ Practice now ]` |
| Row of a section | Play icon next to the clock and the plan icons, all three with a label |
| Page of a section | As the page of the material **[call]** |
| Readiness of a piece for a performance | `[ Plan ] [ ▶ Practice now ]` |

Not on collections. Their button "Study the collection" (`collection.study`) becomes **"Plan the collection" / "Pianifica la raccolta"**, because it opens a form.

### What it does

1. **A section, or a material without sections:** starts at once.
2. **A material with sections:** a short sheet.

```
What are you practicing?            Che cosa studi?
○ The whole piece                   Brano intero
● Some sections                     Alcune sezioni
  ☑ First theme      ★ 3
  ☑ Bridge           ★ 2
  ☐ Second theme     ★ 4
  ☐ Coda             never          mai
                     [ ▶ Practice ]
```

Ticked at the start: the sections of the latest session on the material; "The whole piece" when that session was on the whole of it; all the sections when it was never practiced. The button needs at least one section.

The app creates a task for today, linked to the material, with `linkedTitle` as its name and `syncPlan` for its sections, and opens practice mode on it.

### When today already has one

A task of today counts when it is linked to the same material, not done and not ignored. If there are several, the one with a draft comes first, then the first in the order of the day **[call]**.

- **From the material:** the sheet starts from the sections of that task, under the line "Planned today by your task" / "Previste oggi dalla tua attività".
  - Same sections: that task opens. A draft goes on from where it was, with the time already counted.
  - Different sections: a question.

```
Change today's task?
"Ballade" has First theme and Bridge.
You added Coda and removed Bridge.

[ No, make another ]   [ Yes, change it ]
```

  "Yes" is the proposed answer. It changes only this occurrence, never the series or the routine, and marks a routine's task as customized. Sections that already hold something in the draft, or were logged today, stay in the plan even when unticked **[call]**.
  "No, make another" / "No, creane un'altra" always creates a new task with exactly the chosen sections.
- **From a section:** if any open task of today plans that section, also one that joins several materials **[call]**, it opens on that section without asking. If today's task on the material does not plan it, the same question appears, with the section as an addition.

### Leaving

A task made by "Practice" disappears when practice mode is closed if **nothing happened**: no rating, note, repetition or recording, no question for the teacher, and less than one minute on the practice clock. Its draft goes with it. Otherwise it stays in Today with its draft.

- `SessionDraft.hasContent` and `practiced(now) < 60_000` say it. The answer "from memory" (C) filled in by the app does not count as content.
- Only the task made by this very tap, remembered in memory by the state holder. If the phone ends the app, the task stays. Planned tasks never disappear, and neither does today's task that was reused.
- Going from practice mode to the log page is not leaving.
- If the reused task was changed ("Yes, change it") the change stays.

### Where one ends up [call]

Closing without logging returns to the page where "Practice" was tapped. After logging, the app shows Today, where "Next" offers the following task. Today keeps its own page stack: opening practice from the library must not empty it.

### Code

- `StudyModel` in `planning/state`: finds today's task, works out the preselection, creates, changes, and tells what was made. Its rules are pure functions in `planning/domain` (`startingSections`, `todaysTaskFor`, `sectionChanges`), tested without a screen.
- The interface asks for it through one composable, `rememberStudy()` in `planning/ui`, that returns `(LibraryItem, sectionId?) -> Unit` and shows the sheet and the question. The five places only call it.
- `Nav.study` in `library/ui/Library.kt` now means "plan": rename it `plan`.

### Approaches considered

Always all sections (one tap, but leaves the task half done and it comes back tomorrow as unfinished); always the whole piece (the history of the sections stops growing); a free session without a task (no plan, no skip count, no link with the routine). The sheet costs one tap and is right in all three respects.

## Tests for B

- `StateTest`: menu entries by state (open, partly studied, done with and without sessions, without a material, lessons switched off); undo of a move on a routine's task; the three sentences of the deletion.
- `StateTest`: practice from a material with a planned task, with a draft, with more and fewer sections, both answers; disappearing at 59 seconds and staying at 60; staying with a single note.
- `FlowsTest`: library → practice → close → library, task gone; library → practice → log → Today.
- `ScreensTest`: both sheets, phone, tablet, landscape, all languages.

## Manual for B

Rewrite "Today" for the row, the menu and the detail; a new part "Practice at once" with the rule about today's task and the one about the task that disappears; "Ignore" wherever "Set aside" was.

# C. Notes, sessions, quality, memory

## C1. Stars measure quality

The stars no longer ask how sure one felt, but **how it sounded**, as someone listening from outside would hear it.

- Question next to the stars: **"How did it sound?" / "Come suonava?"**. It replaces `practice.howDidItGo`, whose words now belong to the [text of the session](#c2-one-text-how-did-it-go-15).
- Name in charts, rules, readiness, widget: **"Quality" / "Qualità"**.
- The stored field stays `confidence`, and so do its names in the code (`RatingKey.confidence`) and in the CSV.
- The rules do not change: low quality is studied more often, 4 or more lets the tempo rise, 1 or 2 counts as low.
- Ratings already given stay and count as quality. No notice in the app: manual and release notes explain it.

### No words beside a rating

For stars, relaxation, mood and focus the app shows symbols only. Remove the texts `rating.<key>.1` to `.5` and `rating.scaleHint`. TalkBack reads "3 of 5" / "3 su 5" after the name of the rating, in the app and in the widget (`PracticeWidget.kt` reads `rating.$action.$n` today).

### Texts to change, in all languages

`session.confidenceLabel`, `practice.howDidItGo`, `practice.lastSafety`, `diary.confidenceAvg` ("Average quality" / "Qualità media"), `diary.firstHint`, `studyRoutine.adaptivityDesc` and the `Balanced`, `Aggressive`, `Obsessive` ones ("favors what sounds worst" / "favorisce i materiali che suonano peggio"), `analysis.confidenceTrend`, `drilldown.noSegments`, `drilldown.noConfidence`, `progress.subtitle`, `progress.confidence`, `rating.missingSummary` and its plural, `evidence.lowConfidence` ("Low quality: …" / "Qualità bassa: …"), `evidence.noRating`, `tempo.confidence` ("Minimum quality" / "Qualità minima"), `tempo.source`, `tempo.evidence`, `wholeHint.text`, `mergeHint.text`. Then search every language for the words of confidence and sureness: in Italian `diary.confidenceAvg` says "Confidenza" where the rest says "Sicurezza".

Also `PRODUCT.md`, `DESIGN.md`, the landing page (`landing-page/`), the six READMEs.

### In the manual

A suggested reading for each rating, clearly a suggestion: **every student may give each value the meaning they want**; what matters is to stay consistent. For the stars:

1. It stops or gets lost / Si ferma o si perde
2. Evident mistakes / Errori evidenti
3. It holds, with imprecisions / Regge, con imprecisioni
4. Good, small blemishes / Buono, piccole sbavature
5. Ready for an audience / Pronto per un pubblico

The rating is for the tempo it was played at: a slow, clean passage can deserve 5. Write similar scales for relaxation, mood and focus, reusing the words the app loses.

## C2. One text: "How did it go?" (15)

"Notes" and "What improved?" become one field.

| Where | New text |
|---|---|
| Field, on the log page and on the session | "How did it go?" / "Com'è andata?" |
| Its placeholder | "What got better, a difficulty, a thought…" / "Che cosa è migliorato, una difficoltà, un pensiero…" |
| Second field, unchanged | "What will you work on next time?" / "Su cosa lavorerai la prossima volta?" |
| History of the notes | "How it went before" / "Com'è andata le altre volte" |
| Printed summary | "How it went" / "Com'è andata" |
| Session without a text | "You did not write how it went" / "Non hai scritto com'è andata" |

The title of the log page (`logPage.title`, "How did the practice go?") would repeat the field: it becomes "Log results" / "Registra i risultati" **[call]**.

### Merging the old texts

All at once, at the first launch after the update and when an old backup is imported. `withOneText`:

- `improved` blank or absent: nothing changes, the field goes.
- `notes` blank: `notes` becomes `improved`, exactly as it was.
- Both: `notes`, an empty line, `improved`. **No trimming and no cutting**: every character of both is still there.

Applied to: sessions in the database (step 1 → 2: read only the rows whose `improved` is not blank, convert them in Kotlin, write them back in the same transaction); sessions of backups older than 7, before they are decoded; drafts in `Storage` (`Drafts.read`, on the JSON, before decoding). A draft already open in the widget is one of these.

### Limits and exports

- `notes` of a session goes from 2000 to **5000** characters (`Validation.kt`, `Log.kt`, `Session.kt`): two full old texts always fit. `nextFocus` stays at 2000, and so do the notes of a section.
- CSV: `notes` holds the merged text. The column `improved` stays where it is, empty, so that nobody's sheet shifts.

### Tests

The three cases, plus line breaks, emoji, texts of 2000 characters each. The step on a file of version 1 made from the README journal with old texts added: same number of sessions, every old text found again as a substring, `sessions_results` and the two link tables unchanged. A failure halfway leaves the file at version 1. An imported version 6 and the migrated database give the same sessions. A draft with `improved` opens with both texts. Measure the step on 11,000 sessions: it runs once, and must stay under a couple of seconds on a slow phone.

## C3. A note while practicing (12)

A pencil button in the player row of practice mode, next to the microphone and the question for the teacher.

```
Note · Bridge
12 Dec: thumb too early at bar 12
┌────────────────────────────────────┐
│                                    │
└────────────────────────────────────┘
All notes                    [ Done ]
```

- It writes the note of the **section in hand** (`SegmentMark.notes`). On a material without sections, and on a task on the whole of one, it writes "How did it go?" of the session, and the panel has that name.
- A dot on the button when there is already a note.
- Above the field, the last note written on that section, with its date; at most three lines, then cut **[call]**. Nothing when there is none.
- "All notes" / "Tutte le note" opens the history that exists (`NotesHistory`), which also stays in ⋮.
- Metronome and practice clock go on while one writes. The text is in the draft as it is typed; "Done" only closes.
- The note leaves the "Outcome" tab, where mood and focus stay: rename that closed row to match. On the log page it stays where it is.
- No pedal command.
- The player row is tight on a small phone: check it at 320dp and with the largest text. If it does not fit, the three icons go on a line of their own **[call]**.

The last note comes from the sessions of the material that the model already reads (`PracticeModel.noted`).

## C4. Editing a saved session (14)

Editable: date, **duration**, ratings and results, "How did it go?", "What will you work on next time?" and, **only for free sessions**, the title.

- The duration is also shown when reading: "Sat 12 Dec · 25 min". Nothing after the date when it was not measured.
- `SessionModel` copies the new fields when it saves; the controls are those of the log page (`DurationField`).
- The title of a free session is `snapshot.taskTitle`. It cannot be left blank. This is the only exception to "snapshots are never rewritten": write it in `AGENTS.md`.
- Not the piece and not the subject: ratings hang on its sections. Whoever logged on the wrong piece deletes and logs again.

## C5. After saving (17)

The summary keeps two buttons:

```
Since last time
First theme   72 → 76   +4
▓▓▓▓▓▓▓░░░ 82%

[ Close ]   [ ▶ Next: Hanon no. 5 ]
```

- "Next" only after practice mode, as today. Without a next task, only "Close" / "Chiudi".
- "Don't show" and "Open session" go, with `neverSumUp`. The switch in Settings stays (`profile.showSummary`); the session opens from the ⋮ of the task.

## C6. From memory (13)

### The idea

At every session, for each section, one says whether it was played from memory. The state of the piece is worked out from the last answers, like tempo and quality: no hand-kept flag to go stale.

### What is to be memorised

`LibraryItem.toMemorize` is the aim: **on by default for pieces and studies**, off for technique, exercises and theory. The default is a property of `LibraryKind` (`memorized`), so materials already in the library follow it without being written.

On the page of the material:

```
To be memorised                    (●)      Da studiare a memoria

  Section "Cadenza"
  From memory   [ Like the piece ▾ ]        A memoria [ Come il brano ▾ ]
                  Yes / No                               Sì / No
```

A section follows its material unless told otherwise (`Segment.toMemorize`).

### The answer

A switch **"From memory" / "A memoria"** where the aim is on:

- practice mode, "Outcome" tab, under stars and hearts;
- log page, **in sight under the stars**, not in a closed row;
- editing a saved session;
- the widget.

The first time it is off. Then it starts from the last answer on that section.

- `SegmentMark.fromMemory` stays null until it is touched. What is shown is `mark.fromMemory ?: last answer ?: false`, and that is what is saved for each section studied. The filling in happens in one place, where the log form saves, so page, practice mode and widget agree.
- What the app filled in is not content: it neither keeps a draft alive nor makes a section count as studied in the widget.
- A result on several sections together shows the switch if at least one is to be memorised, and answers for those that are. It starts on when all of them were from memory **[call]**.
- A result on the whole piece answers for all of its sections to be memorised **[call]**.
- Study methods make no difference: only the score in front of the student does **[call]**.

### The count

`core/domain/Memory.kt`, pure:

- parts of a material: its current sections to be memorised, or the material itself when it has no sections and is to be memorised;
- a part is known when the latest answer covering it, by date and then by time, is yes;
- result: known, total, names of the others. Total 0: nothing is shown.

It reads the sessions of the material (`sessions.ofItem`), as readiness does. For the starting answer use the sessions that studied those sections (`SessionRepository.studying`), so that tasks joining several materials count too.

### Where it shows

| Place | What |
|---|---|
| A session, and the history of a section | "· from memory" / "· a memoria" next to the result |
| Analysis of the material | Chart "Sections from memory over time" / "Sezioni a memoria nel tempo", from 0 to the total of today |
| Repertoire | "From memory: 3 of 5" / "A memoria: 3 su 5" under the bar |
| Performance and readiness | The same, and "Still with the score: Bridge, Coda" / "Ancora con lo spartito: Ponte, Coda" |

Not in the general analysis, which adds up different materials. It influences no routine and gives no notice.

### Switching it off

A new entry `memory` in `Feature`: "Playing from memory" / "Studio a memoria", in "Parts of the app" and at the first launch, on by default. Off, it hides the switches, the aim, the counts, the chart and the button of the widget. Data stay. It has no screen of its own, so `Screen.feature` does not change.

### The widget

A button "From memory" next to stars and hearts, only when the section is to be memorised; otherwise the widget is as it was.

- `WidgetTap.memory`, `WidgetPractice.memory: Boolean?` (null: not shown), drawn with `widget_choice.xml`, lit when on.
- In the small size it appears on the page of the outcome. Check that it fits at the smallest height that shows the outcome, with the largest text.

### Approaches considered

A fixed state chosen by hand on the piece: no weight during practice, but it goes stale and has no history. Both together: two facts that can contradict each other. A mark on every session costs one glance and corrects itself.

## Tests for C

Besides those above: latest answer wins, a section added later, a section deleted, several sections together, the whole piece, the same day twice, aim changed after the answers; feature off hides everything (`StateTest`); the widget saves what it shows; `LogForm` fills in the untouched answers. `ScreensTest` for note panel, session editing, item page. `NoticesTest` untouched.

## Manual for C

Ratings (quality, no words, suggested scales), the one text, the note while practicing, editing a session, the summary and where its switch is, "From memory" as a part of its own.

# D. The plan

## Decided shape

Three tabs: **Tasks, Series, Routines** (Attività, Serie, Routine). Item 20, merging tasks and series, is **dropped**: series are filled in differently and are worth a tab. The calendar becomes a way to look at the tasks.

## D1. List and calendar (21)

### Phone, and any window under 900dp

A selector at the end of the search row, `[ ≡ | 📅 ]`, "List" / "Elenco" and "Calendar" / "Calendario".

- The last one used is remembered on the device, in `Storage` (`virtuoso-plan-view`), not in the profile and not in a backup. The first time: the list.
- Search and filters hold for both. The dots of the calendar and the tasks of the day are the ones that pass.
- "New task" starts from the day chosen in the calendar.

### From 900dp

Calendar and list side by side, no selector:

```
┌───────────────────┬──────────────────────────────┐
│ December 2026     │ 🔍 Search…          [filters] │
│ M  T  W  T  F  S  S  [ Sat 26 Dec ✕ ]            │
│ 21 22 23 24 25[26]27  Ballade — first theme    ⋮ │
│ 28 29 30 31       │   Hanon no. 5  ↻           ⋮ │
└───────────────────┴──────────────────────────────┘
```

- The list shows all the coming tasks. Tapping a day narrows it to that day; the chip with ✕, or the same day again, brings all back. No day is chosen when the page opens.
- "New task" starts from the chosen day, today without one.
- A chosen day shows its tasks whatever "From today on" says, or a past day would look empty **[call]**.

### Code

`TaskListModel` and `MonthModel` read one `PlanFilter`, with a new `day: String?`. `PlanTab.calendar` goes: check who opens it (`Screen.Plan(PlanTab.calendar)`). The month needs only the days with tasks and their number, read by date range. The list stays lazy; the calendar is a column of its own that does not scroll with it.

## D2. The rows

**Tasks.** The name opens the same detail as in Today; ⋮:

```
Details
Log results               (only today's)
Move to today             (tasks of another day)       Sposta a oggi
Edit
Open the series / Open the routine                     Apri la serie / la routine
────────
Open the piece
────────
Delete the task
```

A done task has the "done" menu of Today. No play and no circle: here one organises, in Today one plays. Pencil and bin go. A small ↻ marks what repeats.

"Open the series" goes to the editing of the series, "Open the routine" to its page.

**Series.** ⋮ with "Edit", "Suspend" (E), "End today", then "Delete the series".

> **End "Hanon no. 5"?** From tomorrow it will not be planned any more. Past tasks stay. `[ Cancel ] [ End ]`
> **Terminare "Hanon n. 5"?** Da domani non verrà più pianificata. Le attività passate restano.

- Sets the end date to today and takes away the future tasks not done. The past and today's open task stay. Later tasks moved or edited by hand stay too, as in every rescheduling: the panel says how many, if any **[call]**.
- Not offered for a series that has not begun: there one deletes it **[call]**.
- Ended series, also those ended by themselves, go to a closed section **"Ended" / "Terminate"** at the bottom. Editing one and removing the end date starts it again, from today on.
- The two kinds of deletion must be told apart. "Delete the series" also deletes past tasks without a session: its dialog must say so.

**The task that holds a series.** The rule of a series lives in its first task, and `reschedule` lets it take the place of the next one when its own day goes. When no next one is left (ended, or paused to the end), delete that task **softly, always**, never for good, and list a series while its root is active, or while any active task still points at it, or while a pause of it is not over. "Delete the series" clears the pauses, so that nothing comes back. Without this, ending a series whose root was moved ahead would lose it.

## D3. New task (18, 22)

### One search

The page opens on one field:

```
New task
What are you going to practice?          Che cosa studi?
┌──────────────────────────────────────┐
│ 🔍 balla                        [⚙]  │
└──────────────────────────────────────┘
  Ballade no. 1       Chopin · Piano
  Ballade op. 118     Brahms · Piano
  Ballades            collection · 4 pieces
  ─────────────
  + Create "balla" in the library        + Crea "balla" in libreria
  ✎ Use "balla" as a free task           ✎ Usa "balla" come attività libera
```

- Materials and collections of every subject, told apart by the coloured dot. Matching as today: title, author, catalogue number.
- The subject comes from what is picked. It is asked only for a free task, with the last one used proposed, and not at all when there is a single subject.
- The choice between free, material and collection goes: what is tapped says it.
- Before typing: the materials practiced lately, up to eight; for a new journal, the last ones added **[call]**.
- The filters of today (author, collection, technique, favourites, repertoire) behind the icon.
- At most eight results in the page, then "Show all (23)", which opens a sheet with the whole list **[call]**.
- Opened with a material already known (from the library, a performance, a homework) the field is filled and nothing is searched.

### The short panel: new material

```
New material                             Nuovo materiale
Title      [ Ballade no. 1           ]   Titolo
Author     [                         ]   Autore
Type       [ Pieces ▾ ]                  Tipo
Subject    [ Piano ▾ ]                   Materia
More details                  [ Add ]    Altri dettagli   [ Aggiungi ]
```

- The title is what was typed. The subject starts from the last one used and is hidden when there is only one.
- "Add" saves, picks it and leaves one where one was.
- "More details" opens the full page with what was written so far; saving there comes back with the material picked, going back leaves the panel as it was.
- If the subject already has a material with the same title (compared without case, accents and outer spaces): "Already in the library: Ballade no. 1 (Chopin)" with "Use it" / "Usa questo". "Add" still works: two pieces can share a title.
- Composable `NewMaterialSheet` in `library/ui`, state `QuickItemForm` in `library/state`, on top of `library.saveItem`. Reused by G and F.

### Several materials (22)

The first tap picks one. "Add more" / "Aggiungi altri" opens the list with tick boxes:

```
What are you going to practice?
 [ Ballade no. 1 ✕ ] [ Hanon no. 5 ✕ ] [ + Add more ]

 3 materials, 3 tasks
   Ballade no. 1       the whole piece ▾
   Hanon no. 5         —
   C major scale       —
```

- One task per material, with the same day, repetition, notes and moment of the session. Sections are chosen for each.
- Tempo follows the target of each material and is not set here. The rows "Tempo and methods" and "Title" are not shown.
- The sheet keeps what the bulk page has: select all the found ones, choose by collection (all its materials are ticked), the repertoire filter.
- A collection tapped as the first choice is one task on the collection, as today. Inside "Add more" it ticks its materials **[call]**.
- The button says how many tasks it makes: "Create 3 tasks" / "Crea 3 attività". The limit of `MAX_BULK_TASKS` stays, days included.

The page "From library" goes, with its button and `Screen.BulkTasks`, `BulkScreen`, `BulkForm`. Only the plan opens it today. `bulkTasks` in `Schedule.kt` stays and does the work.

### The form

In sight, what is always decided; the rest in closed rows that show their value (`EditSection`):

```
What are you going to practice?   [ Ballade no. 1 ✕ ]
Sections         [ First theme ] [ Bridge ] [ + ]
Day              [ today ] [ tomorrow ] [ choose… ]
Repeat           [ no ▾ ]
─────────────────────────────────────────
Tempo and methods        ♩ = 92, hands sep.  ›     Tempo e metodi
When in the session      Normal              ›     Quando nella sessione
Title                    Ballade — First…    ›     Titolo
Execution notes          —                   ›     Note di esecuzione

              [ Cancel ]  [ Save ]
```

- "Repeat" opens what it opens today: days, end, tempo progression, skip thresholds, order of the sections.
- Offers (methods, joining sections) stay, in "Tempo and methods"; an offer opens its row, or nobody would see it **[call]**.
- An error in a closed row opens it.
- "Edit task" has the same layout, without several materials, and with the scope of the change where it is today.

### Code

`NewTaskForm` holds `picked: List<Picked>` (material and sections). With one, or with a collection or a free task, `TaskForm` works as today; with more, saving goes through `bulkTasks` and `createTasks` in one transaction. `ItemPicker` loses its tie to a subject and becomes the shared search. `TaskPrefill` takes a list of materials with their sections in place of `item` and `sections`; keep the old call sites short with a helper.

## D4. When in the session (19)

"Importance" only decides the order of the day. Its name now says so.

| Stored | Today | Becomes en | it |
|---|---|---|---|
| (label) | Importance | When in the session | Quando nella sessione |
| `preparation` | Session prep | unchanged | unchanged |
| `warmup` | Warm-up | unchanged | unchanged |
| `technique` | Technique | unchanged | unchanged |
| `high` | High | Before the others | Prima degli altri |
| `medium` | Medium | Normal | Normale |
| `low` | Low | At the end | Alla fine |

Stored values and order do not change. The groups of the routines use the same control and get the same names. `diary.sortRoutine` ("Importance, then routines") becomes "By moment, then routines" / "Per momento, poi routine" **[call]**.

## Approaches considered

Two tabs, tasks and rules: offered twice, refused, since many students know series and not routines. Two fields for importance (category and priority): more precise, but two choices on every task, new data in the backups and a rule to combine them. Search on top with the three-way choice kept: smaller change, but it keeps a step the search can work out.

## Tests for D

- `StateTest`: filter by day with search and subject; view remembered; new task from the chosen day; search across subjects; free task with one and with two subjects; duplicate title; three materials for four days; prefill from each place.
- Series: end today with the root in the past, today, moved ahead; reopening; past tasks untouched; ended by itself.
- `FlowsTest`: new material from the new task, then saved; "More details" and back.
- `ScreensTest`: plan at 899 and 900dp, form open and closed, sheet of the materials.

## Manual for D

"Plan" nearly rewritten: tabs, calendar, menu of the rows, ending a series against deleting it, new task, several materials, "When in the session".

# G. Lessons

## G1. Homework on pieces (35)

A homework is still a text. It **can** be tied to one or more materials and sections.

```
Homework
┌──────────────────────────────────────┐
│ Ballade, bridge hands separately     │  [+]
└──────────────────────────────────────┘
 About:   [ + Ballade no. 1 · Bridge ]   [ other… ]
```

"About" / "Riguarda", "other…" / "altro…".

- While one types, the app recognises titles and sections among the materials of the subject and proposes them. One tap ties; it never ties by itself. Without taps it stays a plain text.
- What is tied shows as a chip with ✕, before the proposals.
- "other…" opens the search of [D3](#d3-new-task-18-22), short panel included.
- Same on the live lesson, on the homework of the preparation page and when editing one already written.

### Recognising

`homeworkMatches(text, items, sections, recent)` in `lessons/domain`, pure **[call]**:

1. Compare words in lower case, without accents, split at anything that is not a letter or a digit. Words of one or two letters do not count, numbers do.
2. A material is a candidate when a word of its title with three letters or more is in the text. If both text and title have numbers, they must share one: "Hanon 5" proposes no. 5 and not no. 7.
3. Order: share of the words of the title that were found, then the most recently practiced.
4. A section goes with its material when all the words of its name are in the text.
5. At most three proposals, without those already tied.

### Data

```kotlin
@Serializable data class HomeworkTarget(val itemId: Int, val segmentIds: List<Int> = emptyList())
// Assignment
val about: List<HomeworkTarget>? = null
```

- One target per material; its sections together.
- It names other records, so `Backup.kt` checks it: the material is there, and the sections are of that material.
- Deleting a material or a section must take it out: `LessonRepository` becomes one of the `MaterialUser`s of the library (`AppGraph.kt`, the list given to `LibraryRepository`), with the undo that `forget` returns. A homework left without targets is a plain text again.

### Planning it

- One task per material and per day, linked to the material with its sections; the button says the number: "Create 12 tasks" / "Crea 12 attività" (3 materials, 4 days).
- The text of the homework goes in the execution notes of each task; the title is that of the material **[call]**. Without targets: a free task with the text as its title, as today.
- "More options" opens the new task with the materials already picked.
- A homework is done when all its tasks are: `isOpenAssignment` already says so, ignored tasks included.

## G2. Prepare the lesson (33)

A new page, `Screen.PrepareLesson(recurrence: Int, date: String)`, in the feature `lessons`:

```
‹ Lessons
Prepare the lesson
Teacher Bianchi · Tue 29 Dec, 17:00            [ ⎙ ]

Practiced since the last lesson (15 Dec)
  Ballade no. 1      6 times   72 → 80   ★ 3.8
    Bridge           4 times   60 → 72   ★ 2.5
  Hanon no. 5        3 times   92        ★ 4

Homework                          2 done of 3
  ✓ Bridge hands separately
  ○ E major scale

Questions for the teacher
  ☐ Pedal at bar 12?               Ballade
  [ + Add a question ]

              [ ▶ Start the lesson ]
```

Italian: "Prepara la lezione", "Studiato dall'ultima lezione (15 dic)", "Compiti", "2 fatti su 3", "Domande per il maestro", "Aggiungi una domanda", "Inizia la lezione".

- **Period:** from the day after the last lesson recorded with that teacher, to today. If none was ever recorded: from the day after the previous date of the timetable; if there is none either, the last 14 days, and the heading says "in the last 14 days" **[call]**.
- **Practiced:** sessions of the subject of the teacher, one row per material with a row per section under it, most practiced first (`pieceReport`, which has no quality yet: add it). Tempo: the last clean result before the period, or else the first in it, → the last clean one in it; a single number when they are equal. Stars: the mean of the latest results of its sections. Quality only, no hearts **[call]**.
- **Homework:** what was given at the last lesson and what is still open from earlier ones. Plan, ignore, edit from here, as on the card of today.
- **Questions:** the open ones on the subject. Ticking one resolves it, as today. "Add a question" asks for the text and, if one wants, the material.
- **⎙** opens the print page set to the same subject and period: `Screen.Print` gets `from` and `to`, shown as a custom range.
- **Start the lesson** opens the live lesson of that teacher and day; "Resume" when it is under way.

Reached from the card of the next lesson and, on the day itself, from the lesson banner in Today. Nothing appears the day before.

The card of the next lesson keeps teacher, day and subject, with two buttons: **"Prepare"** and **"Log"**. The homework field, the homework and the questions leave the card. The page with all the questions stays.

The calculation joins `lessons` and `progress`. `progress/data` already uses `lessons/data`, so it cannot stand in the domain or data of `lessons` without making a circle: read it in `lessons/state`, with a pure function in `progress/domain`.

## G3. During the lesson

```
Lesson in progress                      [ Finish ]
Teacher Bianchi · Tue 29 Dec

Questions to ask (2)                    Domande da fare (2)
  Pedal at bar 12?      Ballade
     [ Write the answer ]   [ Resolved ]
  …
Homework   [ …                         ] [+]
Notes      [ …                         ] [+]

Preparation ›
```

- The open questions stand on top: three, then "Show all" / "Mostra tutte". Without questions the part is not there.
- "Write the answer" / "Registra risposta" opens in place, under the question; saving it also resolves it, as the questions page does. "Resolved" / "Risolta" without an answer has "Undo".
- "Preparation" / "Preparazione" is a closed row with what was practiced and the earlier homework: the same composables as the page.
- A lesson of the past, reopened to be corrected, shows neither the questions nor the preparation **[call]**: they are of today, not of then.

## Tests for G

Recognition: the two examples, similar titles, numbers, accents, several sections, an empty library, 500 materials typed letter by letter without a hitch. Deleting a tied material and undoing. Backup with a broken target refused. Period of the preparation in the four cases. Twelve tasks. `ScreensTest` for the new page, also with everything empty and in all languages; the live lesson with five questions.

## Manual for G

"Lessons" rewritten around preparing, being at the lesson, planning the homework. Screenshots: `homework` of the landing page, and the pages of the lessons if they are shown.

# F. Library

## F1. All the keys at once (27)

On the page of a material of kind **technique** or **exercise**, a closed row **"Scale, arpeggio or cadence" / "Scala, arpeggio o cadenza"**, always there. It takes the place of the fields that a setting used to switch on. The setting ("Structured scales, arpeggios and cadences", `Profile.structuredTechnique`) goes, with its text.

```
[ Scale ] [ Arpeggio ] [ Cadence ]
Key        (●) One: D, from the circle    ( ) All
           Tonalità:  Una / Tutte
Type       ☑ Major   ☑ Harmonic minor   ☐ Melodic minor  …
Variants   ☑ hands separately
Order      (●) Circle of fifths   ( ) Chromatic: C, C♯/D♭, D…
Tempo      ♩ = 100   (for all)

2 materials with 12 sections each              [ Create ]
Nascono 2 materiali da 12 sezioni              [ Crea ]
```

- **One:** as today. One type, the circle, the title written by itself.
- **All:** only when creating a new material. Types can be several, "Major" ticked at the start (for the cadences, the first of the list). Each ticked type makes **one material with twelve sections**, one per key.
- With "All" the title, the sections and the target of the page are not used: their fields hide while it is chosen, and "Create" takes the place of "Save" **[call]**. Subject, author, notes, techniques and collections go to all of them.
- The tempo is the target of the material, which its sections inherit. It can be left empty.
- Variants, as today, are stored in the technique of the single key. With "All" they go in the title, after a comma: "Major scale in all keys, hands separately" **[call]**.
- Title: "Major scale in all keys" / "Scala maggiore in tutte le tonalità" **[call]**: the plural "Major scales" would take two dozen more texts per language.
- Sections are named after the key and are plain sections from then on: they can be removed, renamed and put in another order. `LibraryItem.technique` stays empty for these materials, as it names a single key.
- Octaves are not asked.
- All in one transaction. Afterwards the app goes back to the library, on that kind, and says how many it made.

## F2. Enharmonic keys

Shown together wherever a key is chosen or named by the app: the circle, the sections of "All", the information under the circle. Only keys that exist, with seven accidentals at most, and without B/C♭.

| Mode | Pairs | Signature |
|---|---|---|
| Major | F♯/G♭ | 6♯ / 6♭ |
| | D♭/C♯ | 5♭ / 7♯ |
| Minor | G♯/A♭ | 5♯ / 7♭ |
| | D♯/E♭ | 6♯ / 6♭ |
| | B♭/A♯ | 5♭ / 7♯ |

All the others have one name, B and E included. In Italian: Fa♯/Sol♭, Re♭/Do♯; Sol♯/La♭, Re♯/Mi♭, Si♭/La♯.

- The stored value is still one tonic, the first of the pair. No data change.
- In `Music.kt`: the second name of each pair by mode, and its signature (the first one plus or minus 12). `keyInfo` gives both. Test all 24 keys.
- The names of the related keys and of the chords go through the same function: the fifth degree of F♯ now reads "D♭/C♯", where today it is only D♭.
- The titles written by the app keep one name, the stored one **[call]**: existing titles stay untouched, and the app still recognises them as its own.
- In the circle a pair needs two lines in its 44dp button. There the small relative key may go, since it is written underneath. The two `readable` tests decide.

## F3. A new material from inside a collection (29)

The search at the end of a collection also offers `+ Create "study in c" in this collection` / `+ Crea "studio in do" in questa raccolta`, once something is typed. It opens the [short panel](#the-short-panel-new-material) with two more fields:

```
New material
Title    [ Study in C              ]
Author   [ Chopin ]   Type [ Studies ▾ ]
Number   [ 12 ]       Page [ 34 ]
             [ Add and go on ]   [ Add ]
```

- For both kinds of collection. Author and subject start from those of the collection.
- Number is `CollectionItem.reference`, page is `pageStart`; both optional.
- "Add and go on" / "Aggiungi e continua" saves and keeps the panel open: title empty and in focus, type, author and subject kept, **the number one further** when it ends with digits ("12" → "13", "no. 12" → "no. 13"), the page kept **[call]**. Copying the index of a book of studies must need no other tap.
- Saving the material and its place in the collection is one transaction. When the title is already in the library: "Use it" adds that one here, with number and page.

## Tests for F

Sections and names for each type and order; pairs and signatures; two types, two materials; the row on a material that already has a technique; numbers that go up. `ScreensTest` with the row open.

## Manual for F

All keys at once, with the advice to let a routine draw or rotate the sections; the enharmonic names; copying an index into a collection. The manual never mentioned the old setting.

# E. Routines and series

## E1. Duplicate (23)

"Duplicate" / "Duplica" in the ⋮ of the routine, above "Export". It opens the page of the routine with a copy **not saved yet**. Its tasks are born when one saves; leaving saves nothing.

| Copied | Not copied |
|---|---|
| groups, materials, sections, methods | days changed one by one (`exceptions`) |
| days, amounts, weeks, adaptivity, order | tasks already made |
| tempo rule and repetitions | tempos reached: the progression starts again |
| skip thresholds, days off, link to a performance | pauses |

- Name: "X (copy)" / "X (copia)", cut to fit the 80 characters. Start: tomorrow.
- Groups get new ids, and the amounts per day follow them. Otherwise skips and tasks of the two routines could be taken for each other.
- `Screen.Routine` gets `copy: Int?`; `RoutineForm` starts from that routine with `initial == null`, so it is new in every respect. It is not the file of `RoutineSharing`, which leaves out tempo rule and repetitions.
- As a new page with content already in it, going back asks before leaving only if something was changed **[call]**.

## E2. Suspend (24)

For a **routine** or a **series**, from its ⋮:

```
Suspend "Adaptive workshop"           Sospendi "Laboratorio adattivo"
From   [ 24 Dec 2026 ]                Da
To     [  6 Jan 2027 ]                A       resumes on the 7th / riprende il 7
☐ Suspend the other routines and series too (3)

9 tasks will be removed. 1 stays: you changed it by hand.

              [ Cancel ]   [ Suspend ]
```

- Both days are included. "From" starts at today and cannot be in the past; "To" is required and not before "From".
- "Suspend the other routines and series too (n)" / "Sospendi anche le altre routine e serie (n)" counts those not ended. Hidden when there are none.
- The line with the numbers follows the dates and the tick.

### In the lists

The row turns grey, with "Paused until 6 Jan" / "In pausa fino al 6 gen" and a button **"Resume" / "Riprendi"**. Before it begins: "Paused from 24 Dec to 6 Jan" / "In pausa dal 24 dic al 6 gen", not grey, and the routine goes on until then.

- "Suspend" on one already paused opens the same panel with its dates, to change them **[call]**.
- "Resume" ends the pause yesterday, or cancels one that has not begun. The days left are filled again, today included. If several are paused it asks: "Only this one" / "All of them".
- After its last day a pause is over by itself.

### What happens to the tasks

In the days of the pause, today included if it begins today:

- **removed:** still to do and never touched;
- **kept:** done, with a session, with a draft, moved or edited by hand, or added by hand.

The panel gives the numbers before. After an early return, a routine that draws can give other materials than before.

- Rotation goes on from the last materials planned, and the tempo progression stands still: neither needs anything, since both look at what is there.
- A routine still ends on its own day, and a series with an end date on its own. "10 times" means ten times, pause or not, as for the excluded days **[call]**.
- A day changed one by one inside the pause gives nothing, and is there again afterwards **[call]**.

### Data

```kotlin
/** Days without tasks, both included. */
@Serializable data class Pause(val from: String, val to: String)
// StudyRoutine and TaskRecurrence
val pauses: List<Pause>? = null
```

A list, because past pauses still count: for "Continuity", and for the number of times of a series. At most one of them is not over yet: suspending again replaces it. `Validation.kt` checks the dates and their order, also for a backup. `shiftBackup` moves days by their value and needs nothing.

### Code

- `StudyRoutine.countsOn` and `expandTaskRecurrence` give nothing on a paused day, before looking at anything else. All the rest follows: generation, topping up, groups on a performance, the calendar of the routine page.
- Routine: change `pauses`, then draw the days concerned again (`updateRoutine` with a range from the first to the last day of the old and of the new pause).
- Series: `reschedule`, which compares the days before and after. It begins tomorrow, except when today's exclusion changes: a pause that touches today is the same case.
- `RecurrenceState` must carry `pauses` through an edit, as it does with `excluded`, and `changedTo` must count with them.
- **Drafts.** `regenerate` and `reschedule` do not know them, because they belong to `practice/data`, which already depends on `planning/data`. Give both a set of ids to keep, worked out in `planning/state` from `Drafts`.
- Removing and drawing again for all of them is one transaction, and so is resuming.
- The numbers of the panel come from the same function that chooses what to remove, or they will disagree one day.
- See [the task that holds a series](#d2-the-rows): a pause that reaches beyond the end of the series is the case described there.

### Continuity

A day is neutral when **a routine or a series is paused on it and no task is planned on it, from any source**. Like a day off, it adds nothing and breaks nothing. A task put there by hand is enough to make it count. A day practiced counts anyway.

- `TaskRepository.restDays()` gives those days, from the pauses of routines and series and from the dates of the tasks (index only). `TodayModels` and `Reminders` add it to `isOff` in `streakOf`.
- Pauses of deleted routines still count while their row is there; when it is gone, so are they **[call]**.
- Skips and missed days need nothing: without tasks there is nothing to skip.

## Approaches considered

One general pause, "I am not practicing from … to …": right for holidays, but not for the exam where one thing stops and the others go on. Keeping the tasks hidden as "paused": gives them back identical, but it is one more state to respect in Today, plan, widget, reminders and counts.

## Tests for E

Copy: every row of the table, new ids, nothing written before saving. Pause: today, future, one day, across a rotation, on an adaptive routine, with an exception inside, with a group on a performance, on a series "10 times", every 3 days, beyond the end; kept tasks of each kind; early return; all together and back; an edit of the routine or of the series during the pause; the app closed for the whole pause. Continuity: the four combinations of paused and planned, a practiced day inside, the record. `ParityTest` must not move without pauses.

## Manual for E

"Duplicate a routine", "Suspend": what goes, what stays, what happens to the continuity.

# H. Reminders and settings

## H1. One reminder (47)

```
Reminders                                 (●)
Time       [ 18:00 ]
Days       M T W T F S S

Remind me when                            Avvisami quando
 (●) there are tasks to do                 ci sono attività da fare
 (●) nothing is planned                    non c'è nulla in programma
 (○) I skip  [ 3 ]  planned practice days  salto [ 3 ] giorni di studio previsti

Text of the message                    ›  Testo del messaggio
```

**One notification a day**, at that time, with what is true at that moment:

```
Time for your daily practice.
Today:
• Ballade — first theme
• Hanon no. 5
• E major scale
• Solfège, unit 4
• Sonata, review
and 2 more
Last practice: Tuesday 22 Dec. Furthest behind:
Ballade (3 times), E major scale (2).

   [ Start ]        [ In an hour ]
```

Italian: "Oggi:", "e altre 2", "Ultimo studio martedì 22 dic. Più indietro: Ballade (3 volte), Scala di Mi (2)."

### Rules

- **Tasks to do:** the tasks of today not done and not ignored, in the order of Today. At most five, then "and n more".
- **Nothing planned:** no task at all today: "Nothing is planned for today." / "Oggi non c'è nulla in programma.". If there were some and they are done, there is nothing to say. Not sent on days off and on [neutral days](#continuity): the student has already said so.
- **Skipped days:** as `missedDays` counts them, days off left out, today never counted. The lines on the last practice appear only when this is on and the number is reached, and never when one has practiced today.
  - "Furthest behind": at most two names, those skipped the most times in a row, with the number that Today shows. Look among the tasks open today and the unfinished ones of the last planned days, one per `Occurrence` **[call]**. Without names the line stops after the date. Someone who never practiced gets no date **[call]**.
- None is true: no notification that day.
- "Start" and "In an hour" as today. After an hour the text is worked out again.
- Neutral tone, no reproach.

### Code

- `Reminders.notices()` gives only the next time. What to say is worked out **when it rings**, in a pure function that takes tasks, skips, days practiced and profile and answers null when nothing is true. `NoticeReceiver` shows it or stays silent, and sets the next one either way.
- `planAlerts` and the range `ALERTS` go. At the first start after the update the alarms and notifications of that range must still be cancelled once: `arm` does it today.
- `missedDays` stays. Today's button "Set up a practice reminder" stays, and opens this part.
- The days are one picker of weekdays. `reminderFreq` stays as it is stored: daily with seven days, custom otherwise.

### Those who already have notices

Converted by step 2 → 3 and at the import of a backup older than 8, without a notice in the app (release notes only):

| Before | After |
|---|---|
| Daily reminder on | "tasks to do" and "nothing planned" on; its time and days |
| Reminder off, recurring tasks on | Reminders on, "tasks to do" on, "nothing planned" off; time and days of the alerts |
| Missed days on | the same, with the same number |
| Reminder off, only missed days on | Reminders on, the other two off; time of the alerts, every day |
| Different times or days | those of the reminder; if it is off, those of the alerts |
| All off | all off |

`reminderEnabled` absent means on, as today. The time of the alerts, when absent, was 09:00. A new journal, once reminders are switched on, has "tasks to do" and "nothing planned" on and the third off, at 3.

`withOneReminder` works on the JSON and has a test for each row and for the combinations.

## H2. The text (49)

The tones go (gentle, motivational, playful, minimal), with their 24 sentences per language.

```
Text of the message
┌──────────────────────────────────────────┐
│ Time for your daily practice.            │
└──────────────────────────────────────────┘
Leave it empty for the standard sentence.     Lascia vuoto per usare la frase standard.
☐ Add the days of continuity                  Aggiungi i giorni di continuità
```

- One field, which becomes the **title** of the notification. Empty: `profile.reminderBody`.
- It is stored in `reminderCustomTitle`. Conversion, only for whoever had chosen their own text: the title, or the body when the title is empty. Whoever had a tone gets the standard sentence, silently.
- The continuity is off at first and adds "12-day streak" as the last line, in the words of `profile.reminderContextStreak` brought to "Continuity". `reminderIncludeContext` keeps this one meaning, so whoever had "Include progress" on keeps the days **[call]**: the tasks are now always there.

## H3. Sample data (50)

The section "Developer options" goes. In the dialog "About" at the end of Settings, a small link **"Load sample data…" / "Carica dati di esempio…"**. Not at the first launch.

After choosing the set, two confirmations in a row:

1. What is about to happen: everything in the journal is erased and replaced, recordings included. Buttons: "Cancel", **"Export a backup first" / "Esporta prima un backup"** (shares the file and stays here), "Continue".
2. "This cannot be undone." Button: **"Replace the whole journal" / "Sostituisci tutto il diario"**.

With an empty journal the first does not offer the export **[call]**; the two questions remain.

## H4. Advanced (51)

A closed row **"Advanced" / "Avanzate"** at the end of "Practice preferences", with four settings that change the counts:

- Thresholds of the skipped tasks / Soglie delle attività saltate
- Grace day for the **continuity** / Giorno di grazia per la **continuità** (was "for streak", "per la serie")
- Carry over unfinished tasks (days) / Riporta non completate (giorni)
- Late recovery (days) / Recupero tardivo (giorni)

Values and defaults do not change. Use the existing labels, apart from the renamed one; the row shows no value. In sight stay: the widget, the rhythms, days off, first day of the week, count-in, the switches of the metronome, the quote, the summary after saving.

## Approaches considered

The three conditions of today under one time: "daily reminder" and "recurring tasks" would go on saying nearly the same thing. A message once for those who lose a second time: code for few people and one version. Seven taps on the version number for the samples: only who reads the manual would find them, and it is hard with TalkBack.

## Tests for H

`NoticesTest` rewritten: each condition alone and together, five and six tasks, all done, day off, paused day, practiced today, names behind, wrong time of day, a day not chosen, put off for an hour across midnight. Conversions as above, from the database and from a file, and the import of a new file with reminders off and skipped days on, which must stay off. `StateTest` for settings and for the two confirmations.

## Manual for H

"Reminders" rewritten; where the sample data are; what is in "Advanced". Release notes: the times that become one, the tones that go.

# After the last package

## Documents

- **`AGENTS.md`:** steps of the database and version of the backups; `memory` among the optional features; `fromMemory`, `toMemorize`, `pauses`, `about` in "Patterns to know"; the exception of the title of a free session; the rule of the task that holds a series; the reminder worked out when it rings; `Screen.PrepareLesson`; the calendar no longer a tab; the table of the screenshots.
- **`PRODUCT.md`, `DESIGN.md`:** quality in place of confidence; no words beside a rating; the row of a task and its menu.
- **Landing page and the six READMEs:** the same words, wherever confidence, tabs or reminders are named.
- **`docs/ux-backlog.md`:** mark the items as built.

## Screenshots

Retake all of them with `shots.py`, in English and Italian. The script itself needs work: the buttons it taps have moved (log from the ⋮, new task, "Practice"). Add to the fixture, from the app and not by hand: some answers "from memory", so that repertoire, performance and widget show them. New images worth considering for the manual: the detail of a task, the new task, preparing a lesson.

## Release

This is 0.7.0. Release notes must say, plainly:

- the stars now measure how it sounded; old ratings stay;
- "Notes" and "What improved?" are one text, and nothing was lost;
- reminders arrive once a day, at one time;
- recordings are in no backup, and can be shared;
- backups made with 0.7.0 cannot be opened by earlier versions.

Release only when the developer asks, with the procedure in `AGENTS.md`.

## Left to the builder

Names of functions and files where this document gives none; how state is split between holders; the exact wording in the languages other than English and Italian; icons, chosen among those in `Icons.kt` where possible; spacing and order inside a sheet, following `DESIGN.md`. Whatever changes what the student sees beyond this document is a question for the developer.

# Calls to check

Made while writing, not in the interview. The ones that weigh most:

1. **B:** after "Practice" from the library, closing goes back to the library, logging goes to Today.
2. **B:** sections already studied today stay in the task even when unticked.
3. **C:** the title of the log page becomes "Log results", as its old one would repeat the new field.
4. **C:** playing the whole piece from memory, or with the score, answers for all its sections.
5. **D:** tapping a collection first makes one task on the collection; inside "Add more" it ticks its materials.
6. **G:** the text of a homework tied to pieces goes in the notes of the tasks, whose title is that of the piece.
7. **G:** without any earlier lesson, the preparation shows the last 14 days.
8. **F:** materials in all keys are called "Major scale in all keys"; the title of a single key keeps one name.
9. **E:** a series of "10 times" makes ten all the same; a routine still ends on its own day.
10. **H:** whoever had "Include progress" on keeps the days of continuity.
11. **All:** screenshots are retaken once, at the end, if the packages are built in a row.
