# Routines, performances and updates

Status: draft, waiting for approval. Nothing here is implemented. Read against `54921c9`.

Four parts, each released alone, in this order of work:

1. [How a routine makes its tasks](#part-1-how-a-routine-makes-its-tasks), starting from the correction of a defect.
2. [Performances on a page of their own](#part-2-performances-on-a-page-of-their-own).
3. [Routines that follow a performance](#part-3-routines-that-follow-a-performance), which needs both.
4. [Updates of the GitHub APK](#part-4-updates-of-the-github-apk).

## Words

The app says "performance", never "recital" or "event". Every text uses the word its language already has:

| en, en-GB | it | es | es-419 | de | pt-BR, pt-PT | zh |
|---|---|---|---|---|---|---|
| performance | esibizione | actuación | presentación | Auftritt | apresentação | 演出 |

- The names in the examples below ("October concert", "End-of-year exam") are names given by a musician, not texts of the app.
- Some texts of today still say "event": they are corrected in [part 2](#part-2-performances-on-a-page-of-their-own).
- Names in the code (`eventId`, `Screen.Event`, `EventModel`) stay: they are not shown, and the stored ones are in backups.

# Part 1. How a routine makes its tasks

## Decided by the musician

1. Each group says what becomes one task: a **piece** (as today), a **section**, or the whole **group**.
2. Each group says how its materials are chosen: by **draw** (as today) or in **rotation**.
3. The defect below is corrected first.

## Not goals

One task for the whole day, two tasks for a piece shared by two groups, filling a number of minutes. "Everything every day" needs nothing: the amount is set to all the materials.

## First: the defect

When a routine is drawn again, it counts what it has already given to respect "at most n times a week" and "avoid two days in a row". It reads this from the tasks, and a piece written with its sections is taken for those sections: the piece itself looks never drawn.

Reproduced on 2026-12-25 with a throwaway test: four pieces, two a day, at most once a week. After a redraw two pieces already given on the 21st come back on the 23rd of the same week. It happens in a group joined in one task and for pieces with planned methods, and not for plain pieces. An adaptive routine is drawn again after every session, so there it is frequent.

**Correction:** a task remembers what it was drawn from, `Task.drawn: List<String>? = null`, the keys of the pool entries. It is written only where the task alone would say something else, so tasks already in the journal and the results recorded from the TypeScript app stay valid. `taskPoolKeys` reads it first. Nothing else changes, and tasks made before the correction are counted as today.

## How it behaves

In "Groups", the switch "Join in one task" becomes two choices:

```
One task for each     ( Piece )  ( Section )  ( Group )
Materials chosen      ( By draw )  ( In rotation )
```

### One task for each

| Choice | Effect |
|---|---|
| Piece | As today: sections of one piece drawn on a day are one task, also from different groups with this choice |
| Section | Every material or section drawn is a task of its own, so a day has as many tasks as its amount. Sections studied together stay one task. A piece picked whole stays whole |
| Group | As the switch does today, with its limits: collections, and pieces without sections after the first, stay tasks of their own |

### Materials chosen

- **By draw** is what happens today, with the adaptivity of the routine.
- **In rotation** takes the materials given least recently, and among equals follows the order shown in the "Order" tab. All of them come round before one returns. A new material enters first.
- A material counts as given when its task was written, studied or not: the plan of the coming days stays predictable. A missed task is taken up again as today, from the task itself.
- The weekly limit and "avoid two days in a row" hold in both.
- Adaptivity concerns only the groups by draw. A routine with none is not drawn again after a session.

## How it is built

- **Data:** `StudyGroup.combine` stays for "Group", so old routines and backups need nothing. Two optional flags join it: `perSection` and `rotate`. `Validation.group` refuses `combine` and `perSection` together.
- **Rotation keeps no position:** the last day of each material comes from the tasks of the routine, already read by `generate`. `lastUsed` then looks at all of them, not only at the day before; the check on two days in a row compares dates and does not change.
- **Order:** `RoutineForm.studied` moves to `planning/domain`, and the generator uses it for rotation.
- **Tasks kept when a routine is drawn again:** today one kept task holds back every other of the same piece on that day, and hand-edited copies that share a piece and a day are reduced to one. With a task per section both would lose tasks, the second also what was edited by hand. For groups by section the comparison therefore looks at the sections too.
- **Shared routine files** carry both choices. Earlier versions ignore them: draw, and a task per piece.

## Tests

- **The defect:** the case above, in a joined group and with planned methods, for the weekly limit and for two days in a row; it fails today.
- **By section:** two sections of one piece give two tasks; joined sections give one; a redraw keeps the task done and the one edited by hand, and brings back the other; a group by piece and one by section in the same routine.
- **Rotation:** everything comes round before a repeat, over a change of week, an extension of the schedule and a redraw; a material added, removed or reordered; the custom order; amounts larger than half the group.
- **Old data:** a routine with `combine` and one without give the same tasks as today; `ParityTest` stays whole.
- **Backup** and shared file round trips; `readable` tests on the two choices in every language.

# Part 2. Performances on a page of their own

## Decided by the musician

Performances leave the Library and get a page of their own. Switching them off must be handled.

## How it behaves

- **Where:** a new entry, "Performances", with its own stack of pages like the others. On a tablet it is in the sidebar, after Lessons. On a phone the bar has no room for a sixth place, so it is in "More", next to Progress.
- **The page:** what the "Performances" tab of the repertoire shows today: search, filters, list, "New performance".
- **The Library** loses its "Events" button and keeps Collections and Repertoire. The Repertoire page loses its two tabs and shows only the repertoire.
- A performance, its editor and the preparation of a piece go back to the new page.

### Switched off

- The entry disappears from the sidebar and from "More", as Lessons does today.
- Whoever is on it, or on one of its pages, finds themselves on Today; pages of it left open under another tab are forgotten.
- Library and Repertoire do not change, since nothing in them leads to performances any more. The limits on what a repertoire accepts do not depend on it.
- Switched on again, the entry returns with everything in it. Routines: see [part 3](#with-performances-switched-off).

### Texts to correct

The entry and the title use the word already in the "Performances" tab. These still say "event" in most languages and take the word in the table above: `event.back`, `event.notFound`, `event.deleteTitle`, `event.emptyProgrammeHint`, `filters.searchEvents`. `library.events` goes away with its button. German already says "Auftritt" everywhere but in the search. Latin American Spanish needs its own version of each, since it starts from the Spanish one and has a different word.

## How it is built

- `Tab.performances` with `Screen.Performances` as its root; `Screen.Repertoire` loses its parameter. `Screen.feature` names the new screen, and `Nav.forget` already does the rest for a tab switched off.
- `RepertoireScreen` splits in two along the `if` it already has. `LibraryModels.showsPerformances` goes away; `PerformanceModels.showsEvents` serves the shell instead of the page.
- `performances.tab` becomes `nav.performances`.

## Tests

- `ScreensTest`: the new screen, with the repertoire alone. The bar, "More" and the sidebar in the `readable` tests, in every language.
- `FlowsTest`: the test on performances switched off starts from the new page and checks the sidebar, "More", the pages forgotten and the return to Today.
- `TextsTest` covers missing and unused keys.

## Also to update

`AGENTS.md` (screens, screenshots table), `DESIGN.md` (what "More" holds), `PRODUCT.md`. `shots.py` reaches the page by the new way. Screenshots: `library`, `repertoire`, `events`, and `tablet` for the sidebar.

# Part 3. Routines that follow a performance

## Why

A concert, an exam or an audition has a programme, and a routine decides what is studied each day, but the two do not know each other. The musician picks the same pieces twice and keeps both lists aligned by hand.

## Decided by the musician

1. A routine stays linked to the performance and follows its changes; it is not a one-time copy.
2. When the performance has passed, the group linked to it stops. The other groups of the routine go on.
3. A routine need not study the whole programme. An exam may ask for scales that belong to a separate "daily technique" routine, which must stay independent of the exam.
4. Every material of the library can be in a programme, theory included.
5. Deleting a performance that routines follow asks what to do with each of them: go on as before, or remove the materials in its programme. When that leaves a routine empty, the app says beforehand that the routine will be deleted too.
6. One performance can give several groups, each with a name of its own. In a second group the materials already selected in the groups before it start deselected.

## Not goals

- No automatic phases (more run-throughs in the last week, rising amounts).
- No maintenance practice after the performance.
- No routine that spans several subjects.

## How it behaves

### The link is on the group

A group of a routine may follow one performance. The same routine can hold an "October concert" group and a "Daily technique" group that follows nothing. Several groups, in one routine or in several, may follow the same performance.

The group keeps its own list of materials, as today. That list is the chosen part of the programme. It may also hold materials that are not in the programme.

### Starting a routine from a performance

"Create routine" on the performance page opens the routine editor, filled in: name, subject, length up to the performance, balanced adaptivity and one group, linked and named after the performance. Study days are left to choose. Nothing is saved before "Create".

The subject is the performance's, or the one most of its pieces have. Pieces of another subject cannot enter, since a routine has one subject: the performance page goes on showing them as in no routine.

### Several groups from one performance

Once a group follows a performance, the editor offers a second button beside "Add group":

```
Slow pieces          follows "October concert"      2 materials
Fast pieces          follows "October concert"      3 materials

[+ Add group]   [+ Add group from "October concert"]
```

- The new group is linked to the same performance. Its name is empty and must be given, as for every group today.
- **What starts selected**, in the first group as in those after it: the pieces of the programme that no other group of this routine holds and no other routine studies. A piece held only by its sections or through a collection counts as held. A group of another routine that stops before this performance does not count.
- So a piece selected in an earlier group starts deselected, and one left out of it starts selected in the next. Scales studied in "Daily technique" start deselected in all of them.
- This is only the starting point: in Materials every piece can be selected or not, also in two groups at once. The groups already made never change.
- When nothing is left the new group starts empty.
- With groups that follow different performances there is one button for each performance.
- The buttons are there for a saved routine too, not only while creating one.

### In the routine editor

- Each group has "Follow a performance": a choice among upcoming performances, or none. Choosing one adds no material by itself.
- In Materials, a linked group has one more entry in the kind filter: the programme of its performance. Each piece says which other groups hold it, as today, and now also which other routines.
- A linked group may be empty: it waits for its materials and is not an error.

### On the performance page

Every piece says which routines study it, linked or not. This is where the exam shows that the scales are taken care of elsewhere.

```
Prelude and Fugue in C minor     Exam preparation
Major scales                     Daily technique
Study op. 25 no. 1               in no routine   [Add]
```

"Add" puts the piece in a linked group. With more than one it asks which; with none it starts a new routine, as "Create routine" does.

### When the performance changes

| Change | Effect |
|---|---|
| A piece is added | Nothing enters a routine by itself. The message after saving says how many pieces are in no routine; the performance page offers "Add" |
| A piece is removed | It leaves the groups linked to this performance, with its sections. Unlinked groups keep it |
| The date moves | Linked groups stop the day before the new date |
| The performance is deleted | The app asks, routine by routine: see below |
| Name, venue, notes | Nothing |

- When the date moves later, a routine that reached the old date is lengthened to reach the new one, up to the 48 weeks the editor allows. A routine that ended earlier keeps its length.
- Changes reach the days from tomorrow on. Tasks done, studied or edited by hand stay: `regenerate` already works this way.
- A redraw covers the whole routine from tomorrow, its other groups included, like any edit of a routine today. It runs only when the date moved or a removed piece was really in a linked group.
- The message after saving names the routines that changed.

### Deleting a performance

A performance that no routine follows is deleted as today. Otherwise the confirmation, from the list and from the performance page alike, asks about each routine with a linked group:

```
Delete "End-of-year exam"?
The programme is removed. Materials and sessions stay.

Exam preparation
  (o) Go on as before
  ( ) Remove the materials in the programme
      ! Nothing would be left in it:
        the routine will be deleted too.

My daily practice
  (o) Go on as before
  ( ) Remove the materials in the programme

                 [Cancel]  [Delete performance]
```

- **Go on as before** is chosen at the start, since it loses nothing. The groups keep their materials and lose the link, so they go on until the routine ends. For a performance already past those groups had stopped: the choice then says that they start again.
- **Remove the materials in the programme** (Italian: "Rimuovi i materiali in programma") takes them, with their sections, out of the linked groups. A linked group left empty is deleted; one that also holds other materials stays, without the link. Unlinked groups are never touched, even when they hold the same materials.
- **A routine with no group left** is deleted. The warning appears under the choice as soon as it is made, before anything is deleted, and the button becomes "Delete performance and routine".
- Materials, sessions and history stay in every case. A routine that goes on is drawn again from tomorrow. A deleted one also loses its open tasks of today, as when a routine is deleted by hand.
- Performance and routines change together or not at all.

### With performances switched off

Switching performances off only hides, as for every optional feature: programmes, links and routines stay as they are, and switching them on again finds everything in place.

- Nothing of this part is left on the screens: no "Follow a performance", no "Add group from …", no programme among the kinds of material, no "Create routine" from a performance, since its page is gone too.
- A linked group still stops the day before the performance: switching a part off must not redraw anybody's days. So that this has a reason on the screen, the group says "Until 11 March" without naming a performance, with a button that removes the limit. Removing it removes the link.
- Editing and saving a routine keeps the links it has. An empty linked group stays valid.
- "Already in another routine", in Materials, stays: it is about routines.

### Every material in a programme

A programme accepts every kind of material: pieces, studies, technique, exercises and theory. Repertoire still accepts only pieces and studies.

- The performance editor lists the whole library, so its search gets a filter by kind beside it.
- Theory has no tempo: the performance page and the preparation page of a theory material leave out the tempo bar, the timeline and the best tempi, as its own page already does.
- A collection is not an entry of its own: a programme names materials, and those of a collection are ticked one by one.

## Approaches considered

| Approach | Why not |
|---|---|
| A. A filter by performance in Materials | A copy: it does not follow the programme. Its useful part survives as the filter of a linked group |
| B. A routine created from the performance, then independent | Same limit |
| **C. A linked routine** | **Chosen** |

Within C:

- **Link on the routine** instead of the group: the whole routine would stop at the performance, against decision 2.
- **List read live from the programme** instead of kept in the group: it could not hold a chosen part, and the methods and repetitions planned on each entry would need a place of their own.
- **New pieces entering by themselves**: the scales of an exam would end up in the wrong routine, against decision 3.

## How it is built

- **Data:** `StudyGroup.eventId: Int? = null`. Optional, so no schema change. The date is never copied: it is read from the performance.
- **Generation:** `RoutineRun` gets the day each linked group stops; `generateRoutineTasks` skips a group from that day on. `RoutineRepository` reads the dates from `PerformanceRepository`.
- **Following:** `PerformanceRepository.save` and `remove` call a function given by `AppGraph`, within the same transaction, with the performance before and after and the pieces removed. `RoutineRepository` applies it. `planning` then depends on `performances` and never the reverse, as `ArchitectureTest` wants.
- **Deleting:** one pure function in `planning/domain` answers what is left of a routine without a performance, null when nothing is. The dialog uses it for the warning and `RoutineRepository` to do it, so the two cannot disagree. `PerformanceRepository.remove` hands on the routines chosen for removal. A routine left with nothing goes through `removeRoutine`.
- **Where a piece is studied:** a pool entry for the piece, for one of its sections, or for a collection that holds it. `RoutineRepository` answers, `EventModel` shows.
- **What a new group starts with:** one pure function in `planning/domain`, from the programme, the groups of the draft and the other routines. `RoutineForm` uses it for the first group and for `addGroup(eventId)`. Names need nothing new: `StudyGroup.name` is there and already required.
- **Empty groups:** `createRoutine` and `RoutineForm.noMaterials` accept an empty group only when it is linked; `collectRoutineWarnings` skips it.
- **Kinds:** the limit on programmes goes away and nothing replaces it: out of `PerformanceRepository.save`, `EventForm.pieces` and the programme check of `Backup`. A material in a programme can then change kind freely, so `MaterialUser.performs` has no use left and is deleted. `performable` stays, for the repertoire alone. Texts that name only pieces and studies, or the programme among the limits, are corrected (`performances.hint`, `event.emptyProgramme`, `performances.error.material`, `library.error.performable`).
- **Navigation:** `Screen.Routine` gets the performance, for a new routine.

### Backup and sharing

- `Backup.kt` checks that `eventId` names a performance of the file.
- Earlier versions ignore `eventId`: the routine arrives unlinked. They refuse a whole backup whose programme holds technique, an exercise or theory. Release notes must say so.
- A shared routine file does not carry the link.

## Tests

- **Generator:** a linked group draws nothing from the day of the performance on, while the others go on.
- **Repository:** a piece removed leaves linked groups with its sections and stays in unlinked ones; one added enters nothing; the date moved both ways; tasks done, studied or customized kept; nothing redrawn when only the name changes.
- **Deleting a performance:** both choices, and a different one for each of two routines; a linked group that also holds other materials; an unlinked group with the same materials; the last group gone deletes the routine and only then warns; a past performance; a failure halfway leaves everything as it was.
- **State:** what the first, second and third group from a performance start with: pieces of earlier groups deselected, also when held by section or by collection; pieces of other routines, a group that stops before the performance included; nothing left; pieces of another subject; earlier groups unchanged.
- **Switched off:** no text or button of this part on the routine pages; a routine edited and saved keeps its links; the limit shown and removed; tasks identical before and after the switch.
- **Backup:** round trip with a link, and refusal of a link to a missing performance.
- **Screens:** the editor opened from a performance and the deletion dialog in `ScreensTest`, a routine with two groups from one performance and deletion with its warning in `FlowsTest`.
- **Kinds:** a performance saved with one material of each kind, and its backup round trip; the repertoire still refuses the other three; `readable` tests on a programme with theory.
- `ScenarioTest` replays performance saves recorded from the TypeScript app. A case that expects a kind to be refused comes out, with the reason.

## Also to update

Texts in every full language, `AGENTS.md`, `PRODUCT.md` (what a programme accepts), screenshots `routine.webp` and `events.webp` if their pages change.

## Left to the builder

Wording, icons, and where exactly the routine names sit in each row of the performance page.

# Part 4. Updates of the GitHub APK

## Why

Today a newer release shows as a short message at the bottom of the screen, at every launch, with "Download" as its only answer. It is easy to miss, cannot be refused for good, and nothing lets the musician check when they want to.

## Decided by the musician

1. A larger screen shows the version in use and the one to download, with an arrow between them.
2. Three answers: download (the prominent one), ask again at the next launch, ignore this version.
3. An ignored version gives no more notices. A later one does.
4. Settings can switch the automatic check off, and have a button that checks now. It leads to the same screen, or says that this is already the latest version.
5. None of this touches an app that does not come from GitHub.

## Not goals

- Downloading or installing from inside the app: the browser downloads, Android installs, as today.
- Checking in the background, or a system notification.
- Release notes on the screen.

## The update screen

It fills the screen on a phone; on a tablet its content stays in a centred column. It replaces the short message.

```
            New version available

               0.5.1  →  0.6.0
             in use       new

   The download opens in the browser. Install it
   over this app: your journal stays as it is.

   [             Download              ]
   [    Remind me at the next launch   ]
           Ignore this version
```

| Answer | Effect |
|---|---|
| Download | Opens the APK in the browser and closes the screen. If the update is not installed, the next launch offers it again |
| Remind me at the next launch | Closes the screen. Back does the same |
| Ignore this version | No more notices at launch for this release |

- TalkBack reads the two versions as a sentence ("from 0.5.1 to 0.6.0"), not the arrow.
- At launch it appears only once the first setup is done, and only while Today is still the page shown with nothing open on it. The answer from GitHub can take seconds: if by then the musician has opened a page or started to practice, or the app was opened from a widget, a notification or a shortcut, it waits for the next launch.
- Rotating the device or changing theme does not lose it.

## In Settings

A new section, "Updates", before "Data":

```
Updates
Check for new versions at launch            [on]
Check now                            Version 0.5.1
```

- The check at launch is on until switched off. Off means that the app never contacts GitHub by itself.
- "Check now" always asks GitHub, whatever the switch says, and shows a version even when it was ignored. While it waits it says so and takes no second tap.

| Result | What appears |
|---|---|
| A newer version | The update screen. With the check at launch off, the other two answers would mean nothing: "Not now" takes their place |
| Nothing newer | "You already have the latest version", with its number |
| No answer (offline, GitHub refuses) | "Could not check for new versions. Check the connection and try again." Never "already the latest" |

## Only for the APK from GitHub

- Everything stays behind `BuildConfig.STORE`, as `CLAUDE.md` asks: a build made with `-PStore` makes no request, shows no screen and has no "Updates" section.
- **The build decides, not who installed it.** Android can name the app that installed another, but an APK from GitHub is installed by a browser or a file manager like any other file, so that answer does not say where it came from. The flag cannot be wrong, provided every store build is made with it.
- **The choices stay on the device,** in `Storage`, and not in the profile. They concern this installation and not the journal, so a backup never carries them to a phone where the app comes from a store.

## How it is built

- **`Updates.kt`:** the check tells a missing answer from a version. Today both a failure and no release give null.
- **One state holder** in `feature/settings/state` for launch and Settings: the check, the version found, the switch and the ignored version. The version in use and the request are parameters, so tests need no network. `ShellModel.offerUpdate` goes away.
- **One screen** in `feature/settings/ui`, on the solid `Overlay` that the materials of a routine already use. The shell shows it at launch, Settings on request.
- `isNewer` and the address of the APK stay as they are.
- `update.available` is replaced by the new texts, in every full language.

## Approaches considered

| Approach | Why not |
|---|---|
| Keep the short message and add buttons to it | No room for three answers and two versions |
| Choices kept in the profile | They would travel with backups, to store builds too |
| Tell the source at run time from the installer | Unreliable for a file installed by hand |
| **A solid overlay, choices in `Storage`, build flag** | **Proposed** |

## Tests

- **State:** newer, same and older release; no answer; an ignored version is silent at launch, a later one is not, and "Check now" shows both; with the switch off no request is made at launch; not before the first setup.
- **Screens:** the update screen in `ScreensTest`, in all languages and in the `readable` tests; the three answers and "Check now" in `FlowsTest`; not shown over an open page.
- **Store build:** the unit tests run once more with `-PStore`, where the section is absent and no request is made.
- **By hand on an emulator:** a release build with a lower `versionName`, from the screen to the browser.

## Also to update

`AGENTS.md` ("Releases and APK updates") and its README counterpart if it describes the notice.
