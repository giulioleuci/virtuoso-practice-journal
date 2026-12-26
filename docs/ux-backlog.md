# UX backlog: decide with the developer, then build

23 changes the developer picked from a UX analysis of the app (end user: a classical music student). Each line says the direction, not the design. **What to build and how is the developer's call, and you find it out by asking.** Numbers are the ones of the analysis, so gaps are intended and unlisted numbers are out of scope.

Written on 2026-12-26 against version 0.6.4, from reading the code. Nothing was tried on a device.

## Status

Steps 1 and 2 are done (2026-12-26, 67 questions). All answers and the design of every package are in one file: [`superpowers/specs/2026-12-26-ux-backlog-design.md`](superpowers/specs/2026-12-26-ux-backlog-design.md). Where the text below differs, the design wins. Everything decided is built, and ships with 0.7.0.

| Package, in order of work | Decided | Dropped | Built |
|---|---|---|---|
| A. Data safety | 1 | | yes |
| B. Today and study | 8, 2 | | yes |
| C. Notes and sessions | 15, 12, 14, 17, 13 | | yes |
| D. Plan | 21, 18, 22, 19 | 20 (tasks and series keep their own tabs) | yes |
| G. Lessons and questions | 35, 33 | | yes |
| F. Library | 27, 29 | | yes |
| E. Routines | 23, 24 | | yes |
| H. Reminders and settings | 47, 49, 50, 51 | | yes |

Added on the way: stars measure quality instead of confidence (C), a series can be ended today (D).

Deferred: exporting all recordings together; routines that insist on sections not yet known from memory.

## Step 1: analyze

Read `AGENTS.md`, `PRODUCT.md`, `DESIGN.md` and `docs/user/it/README.md`, then trace in the code the flow behind every item (codebase-memory-mcp first). Run `git status` and ask the developer what to do with any uncommitted work you find.

Done when, for each of the 23 items, you can state: how it behaves today (with `file:line`), what the change would touch (screens, stored data, backups, texts, manual, screenshots, widget), which other items it collides with, and whether the claim below still holds.

## Step 2: brainstorm and grill

Invoke `superpowers:brainstorming` and `grilling`. The developer asked for **very many questions**: be relentless, one question at a time, each with concrete options, your recommendation and its cost, and a text sketch whenever it is about a screen. Ask in Italian. Facts you can read in the code you read; choices you ask.

Start by asking the order of the work packages. Then, package by package, cover for every item:

- why it matters and what "done well" looks like for the student
- the behaviour, step by step, and where it sits on screen (phone and tablet)
- what goes away or moves, and who would miss it
- edge cases: empty, one, many; existing data; old backups; switched-off features
- defaults, settings, exact wording
- smallest version worth shipping, and what waits

The questions under each item are seeds. Each answer opens more: follow them.

Done when every item is marked **decided**, **dropped** or **deferred** by the developer, and no choice rests on your own assumption.

## Step 3: design, plan, build

The developer asked for one design for all the packages, to be built from directly, without `superpowers:writing-plans`. Code starts when the developer says so. The rules of `AGENTS.md` apply to every change (manual in both languages, texts in all languages, screenshots, tests).

## Items

### A. Data safety

**1. Keep recordings out of Android's cloud backup.** `AndroidManifest.xml` has `allowBackup="true"` and no exclusion rules. Per Android's documentation the cloud backup stops altogether past 25 MB, so clips in `files/clips` can leave the journal itself without a copy. Android 12+ and older versions read different rule files; `minSdk` is 26.
Ask: should recordings still go in a phone-to-phone transfer? Should the app tell the user that recordings are not backed up?

### B. Today and study

**2. "Study now" from the library:** creates today's task and opens practice. Today it takes Plan, form, save, Today, play.
Ask: from which places (item row, item page, section, collection)? Which sections, tempo and minutes does the task start with? What if a task for that item is already open today? Does a task left unpracticed count as skipped?

**8. Two buttons per task row (play, tick), plus a menu for the rest.** The developer's words: "dettaglio con menu hamburger, con altri link utili, in fondo a destra al nome dell'attività": a menu button at the far right of the task's name, holding the detail and other useful links; "log" moves out of the row. Code: `today/ui/Today.kt`.
Ask: which entries (detail, log, edit, move, delete, library item, sections, history, teacher's answers)? Is the detail a new page, a sheet or the existing edit page? Should tapping the title do anything? What about done tasks, select mode, tablet, widget?

### C. Notes and sessions

**12. Quick note during practice.** Today notes are written only on the log page.
Ask: per session or per section? Where on the practice screen? Reachable while the metronome runs, or with the pedal?

**13. Passage state: from memory / with score.** New information; no field exists.
Ask: on the piece, the section or the session? Which values? Set by hand or from sessions? Shown where (library, repertoire, performance readiness)? Does anything read it (routines, reminders)?

**14. Editing a saved session: add duration, "improved", "next focus".** `practice/ui/Session.kt` edits date, marks and notes only.
Ask: also title, piece, subject, recordings?

**15. Merge "notes" and "improved" into one field.** "Next focus" stays separate.
Ask: what happens to old "improved" texts in the journal, CSV, print summary and backups? Label of the merged field?

**17. Summary after saving: only "Next" and "Close".** `practice/ui/Log.kt`, `SummarySheet`, now also has "Don't show" and "Open session".
Ask: how is the summary switched off and the session opened afterwards? What does "Close" show when there is no next task?

### D. Plan

Items 18 to 22 reshape the same screens (`planning/ui/TaskForms.kt`, `Plan.kt`): design them together.

**18. New task: search the piece first, take the subject from it.** Today the subject comes first and the item picker waits for it.
Ask: how does a free task (no item) get its subject? Create a new piece from the search?

**19. "Importance": split category from priority, or cut to three.** `TaskImportance` (`Entities.kt`) is preparation, warmup, technique, high, medium, low. These names are stored in the journal and in backups.
Ask: split or cut? How do existing values map? Is priority needed at all?

**20. Merge the Tasks and Series tabs.**
Ask: how does a series look in the list, and where is it edited or stopped? Which filters stay?

**21. Calendar as a view of the tasks, not a tab.** (`PlanTab` in `Nav.kt`.)
Ask: what switches the view? Is the choice remembered? Are routines in it?

**22. "From the library" becomes multiple selection inside New task.** Today it is a separate bulk screen.
Ask: one task per piece or one for all? Shared settings (date, repeat, tempo)? Does anything of the bulk screen get lost?

### E. Routines

**23. Duplicate a routine.**
Ask: copy groups, materials, days and options? Name and start date of the copy?

**24. Suspend a routine until a date** (exams, holidays). Look first at holidays, `skipHolidays` and `StudyRoutine.exceptions`.
Ask: one routine or all? What happens to tasks already drawn? Do rotation, streak, skip notices and tempo progression pause too? Resume early?

### F. Library

**27. Scales and arpeggios in all keys at once.** Look first at the circle-of-fifths fields (`TechniqueFields` in `library/ui/LibraryForms.kt`).
Ask: one item with 24 sections or 24 items? Which forms (major, minor kinds, arpeggios, octaves)? Enharmonic keys? Key names per language? Into a collection?

**29. Create a new item from inside a collection.** Today only existing items can be added.
Ask: which kinds of collection? Quick form (title only) or the full page? Reference and page asked at once?

### G. Lessons and questions

**33. "Prepare the lesson" page:** pieces studied, open questions, homework. Much of it already exists in the next-lesson card, the questions screen and the print summary (`progress/ui/Print.kt`).
Ask: does it replace any of those? Since when does it count (last lesson)? Printable, shareable? Used during the lesson too?

**35. Tie homework to a piece and section as it is written.** Today it creates free tasks from text unless "more options" is opened.
Ask: required or optional? Pick from a list or recognise the title while typing? A piece not in the library yet? Homework covering several pieces?

### H. Reminders and settings

**47. One reminders section: one time, three conditions.** Today: daily reminder, recurring-task alert, missed-days alert (`reminders/`, `Settings.kt`).
Ask: what becomes of the separate times and weekdays, and of the settings people already have? Several conditions true at once: one notification saying what?

**49. Remove the reminder tone presets** (gentle, motivational, playful, minimal).
Ask: which single text stays? Does custom text stay? "Include context"? What about users who chose a preset?

**50. Hide the sample data, still reachable by the user.** The developer's words: "nascondili ma rendili comunque attivabili dall'utente". Now under Advanced in `Settings.kt`; loading a sample replaces the whole journal.
Ask: what reveals it (a tap sequence, a switch, a link)? Once revealed, does it stay? Also offered at first launch?

**51. Skip thresholds and grace day under "Advanced".**
Ask: what else belongs there? Collapsed section or separate page?
