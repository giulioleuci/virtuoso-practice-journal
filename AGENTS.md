# Virtuoso

A local-first Android app for musicians to track practice sessions, repertoire, lessons and tasks. Native: Kotlin and Jetpack Compose. All data lives on the device, there is no backend. `PRODUCT.md` says what it is for, `DESIGN.md` how it looks.

## Rules
Mandatory: use `ponytail ultra` and `codebase-memory-mcp`.

## Commands

```bash
./gradlew installDebug                                # Build and install on an emulator or phone
./build-apk.sh                                        # Debug APK, copied to ./virtuoso-debug.apk
./gradlew lintRelease testDebugUnitTest               # Lint and tests: run before every commit
./gradlew connectedDebugAndroidTest                   # Tests on a connected device
./gradlew assembleRelease                             # app/build/outputs/apk/release/app-release.apk
./gradlew bundleRelease -PStore                       # AAB for Play, without the update check
./gradlew testDebugUnitTest --tests "*BackupTest"     # One test class
```

Needs JDK 21 or later and the Android SDK (`local.properties` or `ANDROID_HOME`). The debug build is another app (`io.virtuoso.debug`): it installs beside the real journal and never touches it. Device tests uninstall what they tested, so never run them on a build without that suffix.

## Branches

The app was written three times; each version has its own branch, `AGENTS.md` and `CLAUDE.md`. All are on GitHub. All work happens on `main`, in Kotlin: `react-native` and `react` are deprecated and kept only for history.

| Branch | App | Status |
|---|---|---|
| `main` | This one, native: started from the React Native app and shares only its history | current, the only one developed |
| `react-native` | Expo and React Native, TypeScript | deprecated, history only |
| `react` | Web and Capacitor | deprecated, history only |

Never commit to, tag or port changes to the deprecated branches, and never merge one into another. What must stay compatible is the data of those who still use them: backups (`Backup.kt`) and, with `react-native`, the database files. Users move here by exporting a backup there and importing it here, at the first launch or from Settings.

## Stack

Kotlin 2.5, AGP 9.5 with its built-in Kotlin, Compose with Material 3, Navigation 3, `androidx.sqlite` with the bundled SQLite, kotlinx.serialization, coroutines. Versions are in `gradle/libs.versions.toml`. minSdk 26, targetSdk 36 (the newest Robolectric runs), compileSdk 37.2.

## Architecture

One module, `:app`. Sources are in `app/src/main/kotlin/com/virtuoso/practicejournal/`: `core/` is what every feature shares, `feature/<name>/` holds one part of the app each (`today`, `practice`, `metronome`, `sessions`, `library`, `performances`, `questions`, `subjects`, `lessons`, `planning`, `progress`, `reminders`, `maestro`, `settings`, `widget`). Both are cut into the same layers, and a feature has only the ones it needs:

| Layer | Holds | May use |
|---|---|---|
| `domain/` | Records (`core/domain/Entities.kt`), rules and calculations, texts and dates. Pure Kotlin, no Android | `domain` |
| `data/` | Repositories: the only owners of tables and files (`core/data/Db.kt` is SQLite, `Journal.kt` the list of tables) | `domain`, other repositories |
| `core/audio/` | Metronome, reference tone, tuner, recorder, player | `domain` |
| `state/` | State holders (`…Models`, `…Model`, `…Form`): what a screen shows, worked out from repositories, and what can be done from it. Of Compose only its runtime | `domain`, `data`, `audio` |
| `ui/` | Theme, controls, screens: draw a state holder and pass on what is tapped | `domain`, `state`, `audio`, other `ui` |
| root | `AppGraph.kt` (everything put together, by hand), `Provide.kt` (hands it to the screens), `Shell.kt`, `ShellModel.kt`, `Screens.kt`, `App.kt`, `MainActivity.kt` | all of them |

- `ArchitectureTest` fails when a layer uses one above it, `ui` touches `data`, `core` names a feature, features need each other in circles, or something changeable stands outside a class.
- A table has one owner. What a feature needs of another it asks of its repository, never of the table: the constructor in `AppGraph.kt` shows who needs whom. Only `Backup` sees the whole `Journal`.
- No globals and no `object` with state: whatever a class needs is in its constructor, so a test builds an `AppGraph` in memory (`Bench` in `Fixture.kt`) and uses any part of it without a screen. `Context.graph` is only for what Android starts itself (activity, receivers, service).
- No dependency injection framework, no Android `ViewModel`, no interface with one implementation. Add one only for a need that exists.

### State holders

- `val x by live { … }` is a value that follows the journal: worked out when first read, again once a table or a state it was read from changes. It must not reach itself, not even through a branch no longer taken: that overflows the stack.
- A screen takes the `Local…` of its feature and asks it for its holder: `val models = LocalLibrary.current; val model = remember(id) { models.item(id) }`, with every value of the screen it is made from as a key. What must outlive the screen (a filter, the day looked at) is a `rememberSaveable` state the screen passes in; the rest is a `mutableStateOf` field of the holder.
- Writes go through `Feedback`: `attempt { }`, `undoable()` or `SaveOnce` (forms that close once saved), so that a refused save is told and never crashes.
- Texts: `t("key")` of `core/ui/State.kt` while drawing; in a holder the `Texts` it was given, also called `t`. In a callback take `LocalTexts.current` first.

### Optional features

`Feature` (`Entities.kt`) lists the parts that the first launch and Settings can switch off: performances, lessons with the questions for the teacher, and what is played from memory; the profile keeps the ones that are (`hiddenFeatures`, absent = all on). Switching off only hides: data, backups and rules stay as they are. To make another part optional: its entry in `Feature`, its text `features.<name>`, its screens in `Screen.feature` (`Nav.kt`), and `profiles.shows(…)` in the holders whose screens lead to it. One with `optIn` (`maestro`) starts off: the profile names it in `shownFeatures` once it is switched on.

### Maestro AI

`feature/maestro` asks a language model, with the musician's own key, for suggestions. The design and its reasons are in `docs/superpowers/specs/2026-12-31-maestro-ai-design.md`.

- **Providers:** Google, OpenRouter and a server of one's own (`other`). A key, an address and a consent are of the provider, typed once (`MaestroStore`); Anthropic and OpenAI are reached through OpenRouter.
- **Five jobs** (`Job`), each a `Way` with a provider and a model: `main` for texts (required), `score` for the pages (empty = `main`), `quick` for decisions (empty = none), and two spares: `spare`, which `MaestroDesk.send` turns to when a model that writes gives an error or is paused for quota, and `quickSpare`, which `decide` turns to when the one that decides does not answer (not when it is unsure). Only `main` is paused; a test never goes to a spare, and a key refused for one model is not tried on another of that provider. No model picks the model: that was weighed and left out.
- **Suggested** (the model `*`, what `main`, `score` and the spares start with): `suggestion` takes the first of `resources/models/suggested.json` whose provider has a key and that is free or paid for with permission, and holds to what was agreed to (`Way.better` is what would do better once agreed). A spare is never the model it stands in for, a suggested one is always free (`Job.isSpare`), and for pages it is picked from the ranking for scores (`Way.forPages`). A suggested spare counts in `stand` only once it has answered.
- **Money:** paid models are off until allowed, for each job and provider (`MaestroStore.paid`); off, the lists and the suggestion hold free ones only, while a typed name is always taken. `price` says what so many tokens cost (with a Google key, free ones are billed only where paying is allowed); OpenRouter's `usage.cost` is what gets counted. `MaestroDesk` keeps the month's `Spend` and, before a request that would take it past `WARN` of the cap, asks (`Costly`, drawn by `CostlyDialog` from the shell); automations skip it. Every figure is an estimate and the app says so.
- **The models offered** are in `app/src/main/resources/models/`, one file per provider (`decisions` are the ones that only decide): ids, kind, free requests a day, prices, the default and the day they were checked (`Catalog.kt` reads them; the folder's README says where the figures come from). To update them, edit the files; no code changes. A new `kind` needs its text `maestro.model.kind.<kind>`.
- **Waiting:** an answer is waited for as `Limits.wait` says (2 minutes, in the settings), pages of a score at least 5. How that looks is all in `core/ui/Thinking.kt`: a `Btn` with `busy` has the light around it and the stars for an icon, and while `LocalThinking` (something the musician asked for, never what Maestro AI does by itself) `Glow` lights the margins of the shell, of a `Sheet` and of an `Overlay`, each a window of its own; every trouble of what the musician asked is also a toast.
- **The seam:** a flow makes an `Ask` (system prompt, text, schema) and gets a `Reply` through `Send`. `Providers.kt` is the only file that knows a provider. `MaestroDesk` runs one request at a time, counts it before it leaves (`Usage`), repairs an unusable answer once and keeps the result.
- **Quick decisions** (`Decide.kt`): the `quick` model writes nothing and only says how likely each of the answers it is given is ("System One" models, `/decisions` of OpenRouter or of Google, whose question names allow no dots: `Providers.kt` numbers them and names them back). It goes through the same `Ask` and `Send`: `Endpoint.decides` says that `schema` holds questions, and its `system` is empty. `MaestroDesk.decide` answers null without a model, on any failure and past `MOST_QUICK` a day, and every check says null when it is not sure: then the main model is asked as if there were no other. Used to tie a homework (`Work.Kind.tie`, the only one without a fallback), for the session told, for clear homework and to put the right materials first in a text. Learnt by trying: ask `choice`, never yes or no per material; cut a text in parts; each question quotes its own homework, as several in one state answer for each other; names of note values and numbers in letters are left to the main model. The question on the quality was worded again in 0.11.4, tried on 20 sentences with Gemini Decision 2 (the one before missed "it came out well"). The thresholds come from Italian texts on Perplexity's Decider Flash 1.3 and were tried again on a larger set (`resources/models/README.md`): try them again before changing model or wording. One sentence alone is also asked whether it is about next time.
- **Words of the app:** `Extract.names` tells every model that writes what the app calls its things, in the musician's language (`namesOfApp`, added by `MaestroDesk.answered`). When a thing of the app changes its name, its text changes there by itself; a new thing goes in that list. What is sent and asked uses the same words: the stars are `quality`, in the code `confidence`.
- **Behaviour** (`Behaviour.kt`, `ui/Behaviour.kt`, design in `docs/superpowers/specs/2027-01-02-maestro-ai-behaviour-design.md`): one record of choices and set answers in `MaestroStore`. What the app can check it enforces (the schema cannot write what is off, `checkAdvice`/`checkReview` refuse the rest); the rest is a line of the system prompt. Whatever changes an answer must also be in the text sent (`choices`, `musician`), or `MaestroDesk` answers "unchanged".
- **What is sent** is chosen field by field in `Extract.kt`, never a record as it is, and with ids made up for the request. Names of people, names and places of performances and recordings are never sent; notes only if `MaestroStore.notes` allows it. Whatever new is sent goes in the list of the consent (`maestro.sent.…`), in the manual, and raises `SENT` in `MaestroStore.kt`, which asks for the agreement again.
- **What comes back** is data from a stranger: decoded, matched to what was asked and checked (`checkAdvice`, `checkHomework`, `checkCompose`) into records the app itself would accept. Nothing is written before a tap, and what a tap writes can be undone.
- **Looking things up** (`Look.kt`): `Ask.tools` are functions the app runs itself between one request and the next: `look_up` (`Catalogues.kt`: IMSLP and Wikipedia, asked by the phone without a key) and, for a question, `sessions`, `tasks` and `find_material` of `Extract.journal`, which only read and send what the consent lists. `MaestroDesk.sent` goes round: a `Reply.Calls` becomes a `Turn` of the next request, each one counted and paid, until the answer comes or `ROUNDS` are over and `closing` asks for it. `read_page` opens the pages linked in the text, on the phone and at those exact addresses: never let a model choose an address, or a hostile page could have it send the journal away in one. `Ask.searches` (the whole web, only where paying is allowed) is left to the provider. Pages come from strangers: no regex that goes back over them. A model that cannot (`Endpoint.looks`), or refuses, gets the question `bare`; so does a repair.
- **Online** is off until switched on (`MaestroStore.online`) and never used by automations; `ONLINE_GUIDE` and one text for each flow say when to look. Saying it is not enough for small models: an answer that adds a piece or a study without having looked anything up (`namesWorks`) is asked again once with the search forced (`must`). Learnt by trying: Gemini refuses a schema together with a forced call; a schema, functions and its own tools together need `includeServerSideToolInvocations`; it skips the search with little thinking; MediaWiki refuses an address that ends like a file name ("Op.36") without `&*`; CPDL is closed to programs. Google asks for its search suggestions to be shown as they are (`Composed.searches`).
- **The history** (`Past`, `Screen.MaestroPasts`) holds every answer with something to read again, whatever the provider, model or key: one record each in `MaestroStore` (`keep`, `mark`, `drop`), read when it is looked at, at most 500 and two years old (the terms of Google for answers that rest on its search, kept without links: `Composed.kept`). Like the other results it goes when the journal is replaced. An answer leaves its page with its last suggestion saved or discarded (`leave`), or by `clear`; the history keeps all it suggested and what became of each (`saved`, `declined`, `ids`). A model made with `past` shows it on the journal as it is today: days gone by move to today, a change is made again on the record as it has become (`again`, a merge by field and by id), advice finds the task of today or makes one. The session told and the pages of a score stay out of it.
- **The key** is sealed by the Keystore (`Safe.kt`), in a storage of its own in `noBackupFilesDir`, bound to one origin (scheme, host and port), as the consent is. A consent given to a model that only decides covers no more than that. It is never in the profile, a backup, a log, an error, an address or `rememberSaveable`. The log gets the provider, the status and the `Failure`, nothing else.
- **Flows:** the advice for today (`Advice.kt`), days for all homework (`HomeworkPlan.kt`), an analysis of the sessions of a material, a period, a day, the programme of a performance or a routine (`Review.kt`: each point is tied to a line of the request, its figures are the app's, and what to try goes on to the suggestions from a text or to the teacher), a session told in words that fills in the log (`Told.kt`, kept nowhere), the pages of a score that fill in a material (`Score.kt`, kept nowhere either), suggestions from a homework or a free text, and a question with its answer (both `Compose.kt`; `Work.Kind.question` is answered first, with suggestions only where it asks for them, and knows nothing of the one before). The last two answer with new records or changed ones: materials, tasks, series, routines, performances. `Scope` holds what the musician allows, and the schema offers no other kind. Ids below zero stand for materials of other suggestions not saved yet; `Suggestion.resolved` replaces them. A `Suggestion` that changes something keeps the record as it `was`: the card lists each difference, and it can no longer be saved once the journal differs from it.
- **What was planned:** `ReviewOf.skipped` (the last days, whose window `MaestroStore` keeps, and the day of today) and `ReviewOf.routine` send a `PlanAsk` too: tasks planned, done, begun and skipped, counted by `Extract.planOf` by weekday and by title, without days off and those of performances. A routine sends its groups and never its name.
- **Names of performances:** `Extract.nameless` puts the kind in their place, and every name of a task, a routine or a group passes through it before it is sent. A routine made for a performance takes the name of its kind; older ones have that of the performance, so whatever follows one (`eventId`) is masked, unless the musician writes that name in the text. A masked name that comes back changes nothing (`renamed` in `Compose.kt`). Once a performance is deleted nothing tells its name any more: the manual says so.
- **Changes of a routine:** what to try of it becomes the text of a `change_routine` (`ReviewModel.wordsOf`).
- **Said by the app alone:** `Extract.stopped` finds a tempo that has not grown for five sessions, and the hint in practice mode asks the model only on a tap. What the musician says of themselves (`MaestroStore.about`) goes with every request but the test and the session told, and is never in a backup.
- **Pages of a score** (`rememberPages` in `core/ui/Files.kt`) become JPEG on the phone, PDFs too (`PdfRenderer`): the same `Ask.images` for every provider, at most 20 pages and 14 MB, without the data of a photo. `ItemForm.fill` writes only where nothing is written. The model lists the bars of every system before it divides the piece, and a section beyond the last one loses its bars. A model that refuses images (`Trouble.blind`) says nothing about the connection.
- **Text shared by other apps** comes in through the alias `.ShareText`, switched on by `MainActivity` only while Maestro AI is on. It fills in the page and is sent only on a tap.
- **Editing a suggestion** uses the editors of the app: `ItemEditor`, `TaskEditor`, `EditSeries`, `RoutineEditor`, `EventEditor` draw a form made elsewhere, and `Screen.Suggested` makes it from the suggestion.
- **Screens:** `Screen.MaestroHome` (its own tab, in More and the sidebar) leads to every flow, `Screen.Maestro` is its settings. The gear of that page is the one standing way to them: elsewhere only what the settings can mend links there (`Working`, `MaestroModels.mendable`). Provider, model and key are named in the settings alone. Today has a button beside the tuner, there as long as the part is on: advice while tasks are open, then the analysis of the day, or `MaestroHome` with nothing studied (`MaestroModels.row`). The page of a material has an `AskButton`, which starts a question with its title; a material, a routine in the plan, the summary, Progress, the preparation of a lesson and a performance to come have a `ReviewLink`.
- **To add a flow:** one file in `domain` (request, answer, schema, checks), its function in `Extract.kt`, its prompt, its `Work.Kind`, its card.
- **Tests** use no network but a local server and no real key: `Bench.reply` answers what the test says, `Bench.asked` holds what was sent.

### Data

- SQLite is the only copy of the data. `Journal.kt` declares a table per kind of record: an `id` and the record as JSON in `data`. The fields listed there have an index; a `*field` is a list, searchable by any of its values. In a condition, `{field}` is a field of the record and `IN ?` takes a list. Inside a correlated subquery `{field}` means the inner table.
- Ids are `Int`; 0 is a record not saved yet.
- Everything is **synchronous and on the main thread**: `db.transaction { }` commits all of its body or none, and joins one already open. Never catch an error inside a transaction and carry on: what was written before it would be kept.
- `tasks` and `sessions` grow for years: read them by date range, id or item, never whole. Reads block the screen. Ten years of practice (11,000 sessions) must stay fluid.
- Changing the schema: whatever brings old data to a new version is in `core/data/migrations`, one file per conversion, as a function on the JSON of the records. Add yours there and a `Step` for it at the end of `STEPS` (`Steps.kt`; `rewrite` for one that takes the records one by one). `Db.open` runs the ones a file has not had yet, each with its `user_version` in one transaction; the import of older backups runs the same ones, and drafts call the function they need. `BACKUP_VERSION` (now 10) is counted from `STEPS`, or an older app would import what it cannot read. New optional fields need nothing. So far: 1 to 2 made `improved` part of the notes of a session, 2 to 3 made one reminder of the alerts in the profile, 3 to 4 gave series a table of their own, 4 to 5 gave the questions of a session on no material its subject. The files are where the React Native app had them (`files/SQLite/`): keep reading them.
- `Backup.kt` checks a whole file (versions 4 to `BACKUP_VERSION`) before replacing anything. A new field that names another record needs its check there.

| Table | Purpose |
|---|---|
| `profile` | One row (id `me`): settings, language, instrument |
| `subjects`, `techniques` | Study subjects and their practice techniques |
| `library`, `segments` | Pieces, studies, exercises, theory; their sections |
| `collections`, `collectionItems` | Ordered groups of library items |
| `tasks` | Daily tasks: free, on a library item or on a collection. `plan` holds tempo, layers and techniques per section |
| `series` | Tasks that repeat: what is studied, the `rule` of its days, tempo rule and skips. Its days are the tasks with its `seriesId` |
| `sessions` | Practice logs: `marks` per section and a `snapshot` of the names as they were |
| `recordings`, `helpRequests` | Audio clips (files in `files/clips`), questions for the teacher |
| `studyRoutines`, `tempoProgressions` | Routines that draw tasks; tempo ladders of routines and series |
| `recurrences`, `lessons`, `assignments` | Lesson timetable, lesson logs, homework with the `taskIds` planned for it |
| `performances`, `performanceItems` | Events and their programmes |

What Maestro AI keeps (key, limits, results) is in no table: `MaestroStore` has a file of its own, outside backups.

Patterns to know:
- `deletedAt` marks soft deletes: read with `active()`. Snapshots are never rewritten, except for the title of a session of no task and no material (`SessionModel.named`).
- Study methods: `methods` in plans and marks; `assisted` true means the result was reached with them. Readiness and tempo progression read only clean results (`isClean`). Methods added on the fly are offered as the default next time (`Offers.kt`).
- Skips are counted per `Occurrence` (`StudyRoutine.occurrence`), not per title: a group with one task is the same task whatever it draws, sections with a task of their own are each their own. `Task.groups` names the groups a task is the one task of, so that renaming or merging them keeps the count; tasks older than that field are known by their title, and `updateRoutine` names them before it changes. The tasks a day had before their groups were merged count as one.
- `Skips.kt` makes one `SkipNotice` per task, and one per subtask in practice mode. Each thing drawn says one thing: the symbol how it was skipped (`SkipShape`), the dots how many times in a row (`level`), the colour whether it concerns today (`SkipStand`: amber planned today, blue not planned today, grey made up for). How much was left out never counts. A part is what practice mode gives a tab; a piece without sections is one, as `-itemId`.
- What is played from memory (`Memory.kt`): `SegmentMark.fromMemory` is null where it was not asked, `toMemorize` of an item or a section is null when it follows its kind or its item. `Recall` says for a form whether to ask and what the last answer was; a form saves what it shows (`answered`).
- On Today a routine is told by a stripe in the margin, a shade of its subject's colour (`RoutineTag.shade`), named in the legend under the list and to a screen reader: its name is on no card.
- Days off (`Holiday`, `holidayOn`) are never skipped or missed: whatever counts skips, the streak or missed days asks `Profile.isOff(date)`. The profile keeps the ones to count anyway (`countedHolidays`, absent = none).
- `Task.drawn` keeps what a routine drew for a task (`type:id` keys) when it differs from what the task links to: rotation and "already used" read it first (`taskPoolKeys`). A group makes a task per piece, per section or one for all (`StudyGroup.per`), by draw or in rotation. Groups that make one task each and share a `mergeInto` make one together, called like it; each still draws its own amount.
- Today keeps the order of the routine (`routineTaskOrder`: its groups, then `groupTaskOrder`: the materials of each), whatever was skipped, and reads it from `RoutineRepository.ordered`, as the editor shows it: the pools are kept as they were chosen; `DiaryOrder.skipped` is the choice that counts skips.
- A group with an `eventId` follows a performance: `PerformanceRepository.save` and `remove` tell `RoutineRepository.follow` in the same transaction, which adjusts pools and weeks and draws the days ahead again; it stops the day before. `Following.kt` holds the rules. Only the days after today are drawn again, never tasks done or edited by hand.
- `PerformanceRepository.upcoming` is the one source of the performances to come and how ready they are, for whoever is not a page of theirs (the lesson, the summary): empty while they are switched off. `PerformanceItem.position` is the order they are played in, absent until it is changed. A rehearsal (`RehearsalModel`) logs a session for each piece: one mark could not tell which piece without sections it is about. `PerformanceEvent.draws` says what is asked only in part, as at an exam (2 of these scales, 3 of these studies, whole or by the section): `stopsOf` puts them in the order of the programme, `drawn` draws them again at each start. Only the rehearsal knows of them: readiness, lessons and routines take the whole programme.
- `PerformanceItem.segmentIds` holds the sections played of a material not played whole; absent = all of it, and so when none of them is left. Read them through `PerformanceRepository.sections`, and how ready they are through `readiness`. The rehearsal plays them one by one, a routine that follows the performance starts with them (`entriesOf`) and lets go of those taken out (`PerformanceChange.dropped`). What is added never enters a routine by itself: `EventForm.save` names what none studies (`RoutineRepository.sectionsStudied`). A material in a draw has none: the draw says its sections.
- The days of performances (`PerformanceRepository.days`) are rest days for the streak, the skips and the missed days, also with performances switched off. They are not in `Profile.isOff`, or `skipHolidays` would take their tasks away.
- `TaskRecurrence.excluded` and `StudyRoutine.exceptions` (a `RoutineDay` without counts is an excluded day) hold the days changed one by one; `skipHolidays` keeps both off `Profile.isOff` days, but an exception wins. An edited recurrence goes through `reschedule`, which compares the days before and after: a task moved or deleted by hand is not in the difference, so it stays so. `updateRoutine` draws changed exceptions again even outside its range. A day chosen by hand (`TaskRecurrence.included`, a `RoutineDay` with counts) is there also in a pause and on a day off; an included day is one of the `occurrences`, and the pattern gets what is left.
- `pauses` (`Pause`, on routines and on the `rule` of a series) are days that give nothing, whatever else the plan says; past ones stay, because `TaskRepository.restDays` keeps the streak through them. Suspend and resume with `RoutineRepository.pause`, for both kinds; what a pause removes and what the panel announces come from the same `untouched`. A task with a draft stays: `practice` knows the drafts, so their ids are passed in.
- A series holds what its next days will be: `extend` writes them from it, never from another task. Whatever changes the open tasks of a series for good (sections removed or merged, a tempo accepted) changes the series too. `isOver` tells the ended ones; one suspended beyond its end is not over yet.
- `TaskRecurrence.finished` ends a series before its end: `expandTaskRecurrence` stops there and the end asked for stays as it was. It is set by hand (`RoutineRepository.finish`, for the tasks of routines too, whose pools let go of the material) or by `settle`, for a series with `once`: over as soon as everything has been studied since that day. `settle` follows every change of its sessions and ticks, both ways, and its open days plan only what is left; `Series.plan` keeps all of it. Ask `TaskRepository.isDone` whether sessions make a task done: in such a series one section is enough.
- Deleting the last task of a series by hand deletes the series, softly while something still names it.
- A homework names what was planned for it, `taskIds` and `seriesIds`: read them through `LessonRepository.withTasks`, where the first day there is stands for a series.
- A task and its series have an editor each. `EditTask` changes that task alone and marks it `customized`. `EditSeries` goes through `updateSeries`, which writes what changed on the open days from today on: the days gone by stay as they were.
- `Assignment.about` ties a homework to materials and sections (`Picked`, one per material); `homeworkMatches` proposes them from the text, a tap ties them. Read it through `LessonRepository.materialsOf`, which leaves out what the library no longer has.
- A question on no material keeps its `subjectId`, or no lesson would ask it.
- A session on several materials has no `itemId`: whatever reads the history of a material asks `LibraryRepository.sessionsOf`, or splits its sessions with `byMaterial`. Its results on no section name their material (`SegmentMark.itemId`, filled by `SessionLog`), indexed as `-itemId` in `tempoSegmentIds`. A clip on no section names it the same way (`Recording.itemId`).
- Whatever picks a material uses `MaterialFinder`, `MaterialsSheet` or `NewMaterialSheet` (`feature/library/ui/Pick.kt`) over one `MaterialSearch`.
- Series and routines are written a rolling window ahead; `extendSchedule` tops them up whenever the app comes to the front.

### Screens

- `Nav.kt` lists the screens (the calendar is a view of the tasks in the plan, not a tab; `Screen.PrepareLesson` prepares a lesson and leads to it), `Screens.kt` draws them, `Shell.kt` holds the navigation, `Page.kt` the pages and the pinned bar. The window is edge to edge: `Page` keeps content clear of the bars, the camera (`edges`) and the keyboard, and whatever is drawn outside a page does so itself. A screen's root is `Page(...)`, or `LazyPage(...)` when it holds a list that grows with the journal: only its rows in sight are composed, so give each a key (`rows(items, type, key) { }`). Going back returns to where the page was left.
- Every `Tab` of the bar and of the sidebar has its own stack of pages in `Nav`, kept while another is shown: `go` opens a page on the current one, `show(tab)` changes tab and, on the one shown, returns to its root. Back from the root of a tab leads to Today.
- What takes more than a few fields is a page of its own (`EditItem`, `EditEvent`, `EditTeacher`, `EditSeries`, the routine): id 0 makes a new record. A page with unsaved edits calls `rememberPageLeave`, a sheet passes `asks`: every way out then asks first.
- While pages change (`turn` in `Shell.kt`) both are drawn: the one being left takes no taps and `LocalLeaving` is true in it. A page whose record is gone shows `Missing(...)`, which stays blank there.
- A screen draws and passes on; what it shows and what a tap does are in its state holder.
- In a screen `today()` is the one of `core/ui/State.kt`, in a holder `calendar.today`: what reads it is drawn again when the day turns with the app open. Never keep today as a chosen day. The days of a week come from `week()`, beside it, in the order the profile asks for.
- State of a form is a `@Stable` class of `mutableStateOf` fields in `state/`, saved as one record.
- Controls come from `Controls.kt` and `Overlay.kt`, rows and headers from `Parts.kt`, charts from `Charts.kt`, ratings from `Ratings.kt`, colours, sizes and fonts from `Theme.kt` (`C`, `T`, `R4`, `wide`). Compose dialogs and sheets only while they are open. `Sheet` is Android's own on phones and a dialog from 700dp; one that holds a lazy list passes `scrolls = false` and gives the list `drawerEnd()`, so that it scrolls behind the phone's bar. A choice among more than 12 opens a sheet with a search (`ChoiceSheet`).
- `C` is the `Palette` in use, `Light` or `Dark` (`Theme.kt`), and can be read only while composing: a `Canvas` or `drawBehind` takes the colours it needs before drawing. `Appearance` (`core/state`) says which: the profile's `theme` for the app and `widgetTheme` for the widget, each light when absent, never the phone's. What Android draws (bars, first window, splash, calendar and clock, widget) is told by hand in `MainActivity.kt`, `Controls.kt` and `PracticeWidget.kt`, with the colours of `res/values/themes.xml`; there is no `values-night`. What leaves the app (PDF, print) stays light.
- Words need room in every language and text size: next to a control use `Beside`, `Entry` or `SettingRow`, for equal shares `Shares`, for names of days `shrink`, for a fixed size that holds text `.grown`.
- Rows that can change places give `Ruled` an `id`: without it the focus stays on the place, and a second tap on "Move up" moves the wrong row.
- Every control has a name for TalkBack: text, or `label`; a `Slider` whose number means something also has `valueText`. What closes by itself waits for as long as the phone's accessibility settings ask.

### Audio

The metronome writes its own samples on an audio thread (`Sound.kt`), so clicks fall on exact frames; the screen follows the frame being heard. What to play is decided by `ClickTrack` in `core/domain/Click.kt`, without Android and tested. There is one metronome, in `MetronomeDesk` (`core/state`), in one hand at a time: a page or the widget takes it with a `Player`, which says what to play and how the tempo changes. `PlaybackService` (`feature/metronome`) is the foreground service with the notification that controls it, there while a page with a metronome is open; with `metronomeControls` off, only while it plays behind other apps. The metronome and the reference tone exclude each other. They ask for no audio focus, so that one can practice over a backing track; a clip does (`ClipBar`), and stops for a call. The tuner's maths is `core/domain/Pitch.kt`; `Microphone.kt` only listens. Every opening of the tuner starts from A4 = 440 Hz: another pitch is chosen behind its button and never kept, while the presets the musician saves are in the profile (`tunerPresets`).

### Outside the app

- `Context.opening(task)` (`MainActivity.kt`) opens Today, or the practice of a task: for every notification and widget.
- `feature/widget`: `WidgetModel` says what the widget shows and what a tap does, without Android and tested; `PracticeWidget.kt` draws it with `RemoteViews`, which know only a few views and no fonts of the app: its stars and hearts are the glyphs of the icon font as drawables (`widget_star*.xml`, `widget_heart*.xml`). A new button is an entry of `WidgetTap`.
- A session in progress is one `SessionDraft`, kept by `Drafts`: practice mode, the log page and the widget each hold a `Draft` of it and follow the changes of the others. `gone` tells that it was saved or discarded elsewhere.
- Without a screen nothing sends the changes of the state: `App.sendChanges` does, for the widget and the service.
- There is one reminder a day. The alarm carries no words: `Reminders.message` works them out when it rings (`reminderOf`, pure), null = nothing to say, and the receiver plans the next one either way. It can be put off for an hour (its own alarm, `LATER`, which does not outlive a restart of the phone).

### Texts

English (US and UK), Italian, Spanish (Spain and Latin America), Portuguese (Brazil and Portugal), German and Chinese, in `app/src/main/resources/i18n/`, read with `t("key", "name" to value)`. `TextsTest` fails on a key that is missing in a language, asked for but absent, or unused. The explanations of Maestro AI are long: keep them short, or behind an "i" (`Tip`, or the `tip` of `SettingRow` and `RowButton`), and never promise a wait in minutes. Write keys out as literals, or as templates like `"tuner.$status"`, for it to see them.

`en-GB`, `es-419` and `pt-PT` are varieties: `from` in `languages.json` names the language they start from (`en`, `es`, `pt-BR`), and their file holds only the texts that differ. A new or changed text goes in the full languages, and in a variety only where it says it otherwise.

To add a language: its entry in `i18n/languages.json` (code, name, locale, whose country gives the flag; date patterns, words for near days and how a list is joined), its texts in `i18n/<code>.json` and, if there are any, its quotes in `quotes.json`. No code changes. What is left out comes from the first language of the list, which is also the one the app starts in and the one the button at the bottom of Settings goes back to.

### Icons and fonts

- The app icon is drawn in `assets/icon.svg`. `scripts/build-launcher-icons.py` makes every bitmap from it: the logo in the sidebar, `assets/icon.png` (website) and the store icon (`fastlane/metadata/android/en-US/images/icon.png`, read by F-Droid and uploaded to Google Play). The adaptive, themed, splash and status bar icons are the same shapes as vector drawables (`res/drawable/ic_launcher_*.xml`, `ic_stat_icon.xml`): note, arc and pendulum stay inside the 66dp circle that no launcher mask cuts, page and spine run past it.
- Glyphs of the icon font are named in `Icons.kt`. To add one, add its code there and run `scripts/build-icons.py`. `scripts/build-fonts.py` does the same for the text fonts.

## Testing

- `ParityTest`, `ScenarioTest` and `BackupTest` replay results recorded from the TypeScript app this one was ported from (`app/src/test/resources/*.gz`; `scenario-journal.json.gz` is the journal the scenario starts from, and is never replaced). A failure means behaviour changed: when that is the aim, take the case out of the comparison in the test and say why.
- `ui/ScreensTest` opens every screen on a phone, a tablet and in landscape, in all languages: add new screens to it. Its two `readable` tests lay the texts out for real and fail on a word cut in two or squeezed away. `ui/FlowsTest` walks the main flows. Both extend `UiTest` and start from the README journal.
- `StateTest` uses state holders without a screen: the place for what a screen shows and does.
- The clock and the draw of the routines are parameters of `AppGraph`; `Bench` lets a test change them.
- `androidTest/DeviceTest` covers what needs a device: opening a React Native journal, sound, the foreground service.
- Robolectric sees no sound, and layout only in the `readable` tests: look at changed screens on an emulator too.
- Lint treats warnings as errors.

## Screenshots

`landing-page/shots/<language>/*.webp` are the only screenshots: the landing page, the six READMEs and the user manual show the same files, so a retaken image changes in both (on the page once pushed to `main`). `README.it.md` shows `it/`, all the others (`README.md`, `.es`, `.pt`, `.de`, `.zh`) show `en/` until their language has images of its own. Never copy an image elsewhere. Retake the affected images in the same change whenever a UI edit alters that page:

| Image | Page | Regenerate when you change |
|---|---|---|
| `today.webp` | Today, with skip badges and routine cards | `Today.kt` |
| `library.webp` | Library | `Library.kt` |
| `routine.webp` | Routine editor of "Adaptive workshop" | `Routine.kt`, `Schedule.kt` |
| `routine-groups.webp`, `routine-materials.webp`, `routine-when.webp` | Panels of the same routine (user manual only) | `Routine.kt`, `Schedule.kt` |
| `practice.webp` | Practice mode on "Ballade — first theme (slow, voicing)" | `Practice.kt`, `Metronome.kt` |
| `metronome.webp` | Standalone metronome | `Metronome.kt` |
| `metronome-options.webp`, `metronome-more.webp` (user manual only) | "Click options" of the standalone metronome, and the end of it with "More options" opened | `Metronome.kt` |
| `methods-hint.webp` | Today card offering last time's methods | `Hints.kt`, `Today.kt` |
| `methods-practice.webp` | Practice mode, a method ticked, Outcome tab | `Methods.kt`, `Practice.kt` |
| `recent-sessions.webp` | Practice mode, tempo-history chip opened | `Practice.kt`, `Marks.kt` |
| `merge-hint.webp`, `merge-done.webp` | Practice mode on "Ballade — Intro + First theme" before and after "Together from here on" | `Hints.kt` |
| `library-editor.webp` | "Edit item" page of "Ballade", first section opened | `LibraryForms.kt` |
| `teacher-questions.webp`, `teacher-answers.webp` | "Ask the Teacher" from the Library, "Teacher's answers" from the Hanon card on Today | `Questions.kt` |
| `repertoire.webp`, `events.webp` | Repertoire (from the Library) and Performances (from "More") | `Performances.kt` |
| `draw.webp` (user manual only), `rehearsal-start.webp`, `rehearsal.webp` | "End-of-year exam" with 2 studies drawn out of 5 and 2 scales out of 24: the draw, its dress rehearsal before the start and at the second piece | `EditEvent.kt`, `Rehearsal.kt` |
| `sections`, `homework`, `tuner` (landing page only) | Sections tab of "Ballade", "Assignments to schedule", concert pitches of the tuner | `Item.kt`, `Lessons.kt`, `Tuner.kt` |
| `prepare-lesson.webp` | "Prepare the lesson", from Lessons | `Prepare.kt` |
| `widget.webp` | The widget, cut out of the home screen, practicing "Ballade — first theme (slow, voicing)" | `PracticeWidget.kt`, `widget*.xml` |
| `quick-subject`, `quick-scales`, `quick-series`, `quick-exam`, `quick-today` (quick-start guide only) | Onboarding, scale form, new series, new performance, Today, on an empty app | The same screens, or anything on the guide's path |
| `maestro-advice.webp`, `maestro-text.webp`, `maestro-changes.webp` | "Advice for today", "Suggestions from a text" before and after the analysis; the answers are the examples in `shots.py` (`example`), served by the script itself without a key | `AdviceSheet.kt`, `FromText.kt` |
| `tablet.webp` | Today on a tablet (1920x1200) | `Today.kt`, `Shell.kt` |

Changes to `Theme.kt`, `Controls.kt` or `Shell.kt` affect all of them: retake all. Screenshots are in the light theme. Every image is 864x1920 (the READMEs show each at `width="160"`), except the widget and the tablet.

**Always from the same journal:** `docs/readme-screenshots/fixture.json`, a fictitious backup in English; `<language>.json` beside it holds its texts in another language, by their English (a text it lacks stays English). `shots.py` moves its dates so that the day it was made becomes today (lessons are off that day, so Today opens on the tasks). In it holidays count like any other day, or the notices of skipped tasks would depend on when the images are made. Never hand-edit data for a screenshot.

Procedure: start a 1080x2400, 420 dpi emulator, `./gradlew installDebug`, then `python3 docs/readme-screenshots/shots.py` (needs Pillow and `adb` on the PATH). It erases the debug app's data, imports the journal, walks the app and writes every image, once per language; languages and names of its steps as arguments (`it today`) take only those. In the script, `t(…)` is a text of the app by key or of the journal by its English. To add a language: its code in `LANGUAGES`, its `<language>.json`, and the paths in its README. To add a scenario: import the journal, edit it in the app, export a backup, save it over `fixture.json` and keep the tests green.

## User manual

`docs/user/en/README.md` and `docs/user/it/README.md` explain the app to the people who use it; the landing page and the READMEs link to them. They refer to version **0.11.7**.

`docs/user/en/quick/README.md` and `docs/user/it/quick/README.md` are the quick-start guide: onboarding with piano, a piece, major and melodic minor scales, a routine in two groups, a series and an exam. The landing page and both manuals link to it. A change on that path updates both guides; `shots.py quickstart` walks it on an empty app and takes its `quick-*.webp` images, so it fails when a step no longer works.

- A change that alters what a user sees or does (a screen, a label, a default, a limit, a rule of the routines) updates both languages in the same change, with the screenshots it touches.
- Texts of the app are quoted in bold exactly as in `i18n/en.json` and `i18n/it.json`: when you rename a label, search for it in the manual too.
- The version is written at the top of both manuals, here and in `CLAUDE.md`. Raise it in all four at a release, once the manual has been checked against that version.
- Images come from `landing-page/shots/<language>/`, and only where words are not enough. Plain sentences, no marketing.

## Landing page

`landing-page/` is a self-contained folder: a push to `main` that touches it publishes it at https://giulioleuci.github.io/virtuoso-practice-journal/ (`.github/workflows/pages.yml`). It tells whoever has 0.4.0 or earlier that this is a new installation.

## Releases and APK updates

- **Version:** `versionName` in `gradle.properties` is the single source (SemVer). `versionCode` is the commit count (`BUILD_NUMBER` overrides it), in local builds too: a build from fewer commits cannot be installed over a newer one.
- **In-app check:** `UpdatesModel` asks `releases/latest` (`Updates.kt`) at launch, unless switched off in Settings, and whenever "Check now" is tapped. A newer version fills the screen (`UpdateScreen`): download `releases/latest/download/virtuoso.apk` in the browser, remind at the next launch, or ignore that version. At launch it shows only over an untouched Today. Installing is manual. The switch and the ignored version are in `Storage`, never in the profile or a backup. A build for a store has none of this (`SettingsModels.updates` is null, the one gate): it is made with `-PStore` (`./gradlew bundleRelease -PStore` for Play, `gradleprops: [Store]` in an F-Droid recipe). When you touch it, run the unit tests with `-PStore` too.
- **Package id:** `io.virtuoso`. Releases up to v0.4.0 and the earlier apps have other ids: the new one installs beside them and data moves by backup export and import (audio recordings stay behind). The notes of the first release with this id must tell users to export a backup first.

### Releasing a new version

Releases are fully automated from a tag; never build or upload the APK by hand.
1. Work committed and pushed on `main`, lint and tests green.
2. Bring the user manual up to date and raise the version it refers to. Set `versionName` in `gradle.properties`, commit as `chore(release): vX.Y.Z`, then `git tag -a vX.Y.Z -m vX.Y.Z`.
3. `git push --follow-tags`.
4. The Release APK workflow checks that tag and version match, runs lint and tests, builds and publishes `virtuoso.apk` with generated notes (`gh run watch`, `gh release view vX.Y.Z`).

A `v*` tag releases the app of the branch it is on, and all three share the releases page and its `releases/latest`: a tag here offers this app to everyone who has an earlier one.

### Signing

- Release APKs are signed with the author's key: `~/.chiavi/virtuoso.jks`, alias `virtuoso`, password in the Gradle property `virtuosoKeyPassword` (`~/.gradle/gradle.properties`). Never commit either one.
- CI needs them as repo secrets `RELEASE_KEYSTORE_B64` (`base64 -w0 ~/.chiavi/virtuoso.jks | gh secret set RELEASE_KEYSTORE_B64`) and `RELEASE_KEY_PASSWORD`.
- Android refuses an update signed with a different key: losing this one means a new installation for everyone. Keep offline copies.
- Debug builds use the machine's debug key.
