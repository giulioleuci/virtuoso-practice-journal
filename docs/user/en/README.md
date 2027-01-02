# Virtuoso user manual

This manual describes Virtuoso 0.11.7 for Android phones and tablets. [Leggilo in italiano](../it/README.md). New to the app? Start with the [quick-start guide](quick/README.md).

Virtuoso is a practice journal for musicians. You tell it what you are studying, it shows you what to practice today, and it keeps a record of how each session went. Everything stays on your device: there is no account and no server.

## Contents

- [Install and first launch](#install-and-first-launch)
- [Find your way around](#find-your-way-around)
- [Study subjects](#study-subjects)
- [Library](#library)
- [Today](#today)
- [Plan single and repeating tasks](#plan-single-and-repeating-tasks)
- [Routines](#routines)
- [Practice mode](#practice-mode)
- [Log a session](#log-a-session)
- [Tempo progression](#tempo-progression)
- [Lessons and questions for the teacher](#lessons-and-questions-for-the-teacher)
- [Performances and repertoire](#performances-and-repertoire)
- [Progress, history and summary](#progress-history-and-summary)
- [Metronome](#metronome)
- [Tuner and rhythm editor](#tuner-and-rhythm-editor)
- [Widget and notifications](#widget-and-notifications)
- [Maestro AI](#maestro-ai)
- [Settings, backups and updates](#settings-backups-and-updates)
- [Common questions](#common-questions)

## Install and first launch

You need Android 8.0 or later. Download `virtuoso.apk` from the [website](https://giulioleuci.github.io/virtuoso-practice-journal/) or from the [latest release](https://github.com/giulioleuci/virtuoso-practice-journal/releases/latest), open it and confirm the installation.

The first launch asks a few questions:

1. Your language, and a light or dark theme.
2. Your name. You can tap **Skip name**. If you already have a journal, tap **Import backup** here: it brings everything with it and the remaining questions are skipped.
3. Which parts of the app you need. Performances and lessons can be switched off, and switched on again later in Settings. [Maestro AI](#maestro-ai) starts switched off.
4. Which holidays you take off. What you do not practice on them does not count as [skipped](#skipped-tasks). All eight start switched on.
5. What you study. Choose at least one instrument or theory subject, or type your own, then tap **Begin**.

If you have never used the app, this order works well: add two or three pieces to the [library](#library), plan a [task](#plan-single-and-repeating-tasks) for today, practice it and log it. Build a [routine](#routines) once you have enough material to rotate.

## Find your way around

The bar at the bottom has five entries. On a tablet the same entries are in a column on the left.

| Entry | What it holds |
|---|---|
| **Plan** | Tasks, as a list or in the calendar, series and routines |
| **Lessons** | Teachers, timetable, homework |
| **Today** | What to practice today. The app opens here |
| **Library** | Pieces, studies, technique, exercises and theory |
| **More** | Performances, Progress, Study subjects, Summary, Settings |

These words come up throughout the manual:

- A *subject* is something you study, such as Piano or Harmony.
- A *material* is an item in the library, such as a sonata or a scale. It can be divided into *sections*.
- A *task* is something to practice on a given day.
- A *session* is the record of practice you have done.
- A *routine* writes tasks for you, day after day, from materials you choose.

## Study subjects

Open **More**, then **Study subjects**. Add an instrument or a theory subject, or tap one to edit it. Each subject has three lists, which you fill in as you need them:

- **Work aspects** are what you concentrate on, such as right hand, analysis or listening.
- **Techniques** are the technical points you want to track, such as legato or slow practice.
- **Study methods** are aids you practice with, such as hands apart or dotted rhythm. They matter when you log a result: see [study methods](#study-methods).

**Appearance** sets the color that marks the subject on every screen.

## Library

Tap **Add to library**. Choose the material type and the subject, and give it a title. Everything else is optional.

| Type | Use it for | Can join the repertoire |
|---|---|---|
| **Pieces** | Works you perform | Yes |
| **Studies** | Études | Yes |
| **Technique** | Scales, arpeggios, cadences | No |
| **Exercises** | Exercise books, sight-reading, rhythm | No |
| **Theory** | Harmony, history and the like, without a tempo | No |

Set a **Target tempo** whenever you have one in mind: a number and the note value it counts. The app uses it to show how close you are, to choose materials in adaptive routines and to work out tempo progressions.

### Sections

<img src="../../../landing-page/shots/en/library-editor.webp" alt="The editor of a piece with one section open" width="260">

Splitting a piece into sections lets you plan, practice and rate each passage separately. In the editor, type a name under **Sections** and tap **+**. Open a section to set:

- its first and last bar;
- its target tempo, inherited from the material or specific to the section;
- whether it is to be memorized, when it differs from the piece;
- notes, work aspects and techniques.

The arrows put the sections in the order they have in the score.

The clock icon beside a section opens its history, with the recordings you made of it, newest first, each with its date and the tempo of that session. For a material without sections, the same list is under **Sessions**.

### Scales, arpeggios and cadences

For **Technique** and **Exercises** the editor has one more row, **Scale, arpeggio or cadence**. Open it and choose what you are adding, then the type and the key on the circle of fifths. The title writes itself. Keys that have two names show both, such as F♯ and G♭, each with its signature.

A new material can be made in every key at once: next to **Key**, choose **All**. You can select more than one type. Each type becomes a material with twelve sections, one per key, by fifths or in chromatic order, and the target tempo applies to all of them. They are ordinary sections, so you can remove, rename or move them.

If you don't want to practice all of them every time, put the material in a [routine](#routines) and let it draw or rotate the sections.

### Share a recording

The **Share** button beside a saved recording hands it to another app, so you can send it to your teacher or put it in a cloud drive. It is on the page of the session, on the page of the material and in the history of a section. Recordings stay on this device only, and are lost if you change it.

### Use a material

Tap a title in the library to open its page, with an overview, its sections, its sessions, charts and your questions for the teacher. **Practice now** [starts at once](#practice-at-once), **Plan** creates a task for a day you choose. In the list, **Practice** does the same as **Practice now**. The star marks a favorite, and the menu with three dots has **Plan**, **Edit**, **Analysis**, **Add to repertoire** and **Delete**. While Maestro AI is switched on, **Ask** beside the title opens a [question](#asking-a-question) that already begins with the name of the material.

Each row of the library also shows how the material is doing, as on Today: the bar toward the target tempo, the stars and the hearts. The figures come from the sessions of the last eight weeks, so a material you have not touched since then has none. On a phone, tags and techniques are left out of the row to make room. Search still finds them, and the page of the material lists them.

### Practice at once

**Practice** in the library and **Practice now** on the page of a material, of a section or of a piece you are preparing for a performance start practice mode without planning anything first. The triangle beside a section does the same for that section.

If the material has sections, the app asks **What are you practicing?** Choose **The whole piece** or **Some sections**. The sections of your last session are already ticked, or all of them if you have never practiced the material.

The practice becomes a task of today, so it appears in Today and in your history like the others. If you close practice mode with nothing entered and less than a minute on the clock, that task disappears. If you wrote, rated, counted or recorded something, or asked the teacher a question, it stays.

When today already has a task on the material, the app uses that one:

- With the same sections it opens the task, and a session you had begun goes on from where it was.
- With other sections it asks **Change today's task?** **Yes, change it** gives today's task the sections you chose and leaves the rest of its series or routine alone. A section you had already logged or rated today stays in it. **No, make another** leaves the task as it is and creates a second one.
- From a single section, it opens any task of today that has that section.

When you close practice mode you are back on the page you started from. After you log the session, the app shows Today with the next task.

### Manuals and collections

A manual or collection is an ordered list of materials: a book of studies, an exam program, the scales of the term. A manual entry can also carry its printed number and pages. The same material can be in several lists while keeping one history. Open **Manuals and collections** at the top of the library, create a list, then add materials from the bottom of its page.

If a material is not in the library yet, type its title in the search and tap **Create “…” in this collection**. Besides title, author and type you can give its number and page. **Add and go on** saves it and gets the next entry ready, with the same author, the same type and the next number, so you can copy the index of a book with nothing else to tap. If the title is already in the library, the app says so and you can use that one.

**Plan the collection** plans a task on the whole list.

## Today

<img src="../../../landing-page/shots/en/today.webp" alt="Today, with the date, the tools and the first tasks" width="260">

Today shows the tasks of the chosen day grouped by subject, and what needs your attention.

The top row holds the date and the buttons. **+** logs a session, and beside it are the metronome and the tuner. The arrows go to the day before and the day after. Tap the date to open the week: a dot marks the days that have tasks, and a swipe goes to the week before or after. On any day other than today the date is filled with colour, and you get back to today with the arrows or from the week. On a very narrow phone the buttons sit on a second row.

The tasks of a routine have a coloured line in the margin, unbroken between neighbours. Each routine has a shade of its subject's colour, and a legend under the list says which is which. When the teacher has answered about the material, a blue square with the number of answers sits beside the three dots: tap it to read them. A task that is done turns gray all over, its tick and line included.

On each task you can use:

- The triangle, which starts [practice mode](#practice-mode).
- The circle, which marks the task as done in one tap. A bar appears for five seconds with **Undo**, **Log results** and **Question for the teacher**; with TalkBack it stays until you close it. No rating is recorded unless you add one.
- The title, which opens the detail: the sections to study with the last tempo you reached and the target, the methods, the notes and the last session on the same material. You can start practicing from there.
- The menu with three dots, for everything else.

The menu changes with the task:

| Entry | What it does |
|---|---|
| **Details** | Opens the detail, like the title |
| **Log results** | Opens the [log page](#log-a-session), for practice you have already done |
| **Open session** | Shows the latest session logged on the task |
| **Log another session** | Adds a session to a task already done |
| **Edit** | Changes the task. Not offered on a task already done |
| **Move to tomorrow** | Moves it to the day after today, whatever day you are looking at. **Undo** puts it back |
| **Unignore** | Brings back a task you ignored. It is there only for those |
| **Finished: stop planning it** | Stops a task that repeats, whatever end was set: see [finish a task for good](#finish-a-task-for-good) |
| **Open the piece** | Opens the page of the material |
| **Teacher's answers** | Shows what the teacher answered about the material |
| **Delete session** | Deletes the latest session with its recordings, after telling you what goes with it. If the sessions left do not cover the task, it is to do again |
| **Delete task** | Deletes the task. For a series it asks whether to delete just this one or all of it |

The bar under a title shows how much of the target tempo you have reached. The stars are your average quality and the hearts your average relaxation. A task that brings several materials together shows the average of them, and what you record on it counts for each one, here and in the library.

If you keep missing a task of a series or a routine, a notice says how many times in a row you skipped it. See [skipped tasks](#skipped-tasks).

Under the top row, a bar shows how many of the day's tasks are done. The menu with three dots beside it has **Select**, which works on several tasks at once (complete them, move them to tomorrow or delete them), and the order of the list. With tasks on more than one subject, a button to filter them appears too. The usual order, **By moment, then routines**, follows **When in the session**: session prep, warm-up, technique, before the others, normal, at the end. Within the same moment, the tasks of a routine keep the order of its editor: group after group and, in each group, material after material. How often you skipped them does not count. If you want the neglected ones first, sort **By moment, then most skipped**: a day skipped whole counts 1 and a day skipped in part counts half; on a tie, the task with more whole days comes first. The count goes back 60 days, like the [skipped tasks](#skipped-tasks) notices.

Under the tasks, **Unfinished** lists what was left over from the last two days. Tap a title to read its detail, then move the task to today or ignore it. Ignored tasks can be restored from the list below.

**Continuity**, at the bottom of the page, counts the days you have practiced in a row and shows your best run. A single missed day does not break it, though it is not counted; two missed days in a row do. [Days off](#days-off) are never missed days, and neither are the days of a [pause](#suspend-a-routine-or-a-series) with no task. If you want every missed day to break it, switch off **Grace day for continuity** in Settings, under **Advanced**.

### Skipped tasks

The notice appears on today's tasks that belong to a recurring series or a routine. It looks at the earlier days on which the same task was planned. Single tasks never get one.

Each earlier day of the task falls into one of three cases:

- Done: you marked it as done, or your sessions cover all its sections. A task without sections is done after one session. In a series set to [stop once everything has been studied](#finish-a-task-for-good), one section is enough.
- Skipped in part: you studied some of its sections and left out others.
- Skipped whole: you studied none of it. Ignoring the task under **Unfinished** does not change this.

What counts as a section here is each name you see at the top of practice mode: a section, several sections joined together, or a piece without sections. When a **Group** puts a piece without sections beside the sections of other pieces, the task is done only once you have studied that piece too.

In a series, the same task is the one with the same title. In a routine it depends on the group: with **Piece** it is the same piece, with **Section** the same section, and with **Group** it is the task of that group, whatever was picked for it. A group keeps its count when you rename it or join it to others with **Merge into**. After a merge, the tasks the groups had on the same day count as one: if you did one and not the other, that day was skipped in part.

To get the count, the app goes back from yesterday and counts the days skipped, whole or in part, until it finds a day on which the task was done. Days on which the task was not planned do not matter. Skips older than 60 days are not counted.

The symbol tells how the task was skipped:

| Symbol | Meaning |
|---|---|
| Crossed circle | Skipped whole every time |
| Circle filled by half | Skipped in part every time |
| Circle filled by three quarters | Whole on some days, in part on others |

The dots tell how many times in a row: one dot from the first skip, two from the third, three from the fifth. How much of the task you left out does not matter.

The color tells whether it concerns today:

| Color | Meaning | Examples |
|---|---|---|
| Amber | What you skipped is planned today | **Skipped last time**, **Partly skipped 6 times in a row**, **Skipped 4 times in a row, 3 entirely** |
| Blue | You skipped something that is not planned today | **Recently skipped something not planned today** |
| Gray | You have made up for it | **Skipped 3 times in a row, then resumed**, **Skipped 2 times in the last 7 days** |

A task shows one notice at a time, the first of these that applies:

1. You did not complete it the last time. The notice is amber and counts the times in a row. If only some of what you skipped is planned today, it ends with **and something not planned today**. If none of it is, the notice is the blue one.
2. You completed it the last time, but a section skipped earlier is still waiting. This happens when the sections change from day to day. The notice is amber, **Recently skipped something planned today**, or blue if that section is not planned today. The dots are those of the section that has waited longest.
3. You completed it and nothing is waiting. The notice is gray. It says **then resumed** when the skips came in a row, and gives their number in the last 7 days when you completed the task between one skip and another.

A section stops waiting when you study it, also in another task or in a session without a task, or 7 days after you last skipped it. The gray and blue notices disappear after 7 days too.

In practice mode the symbol and dots of the section in front of you sit beside its name, without words. Amber means that you skipped it the last time it was planned, gray that you have studied it since. A section without a symbol was not skipped recently. For example, if you always leave out the coda and study the rest, after six days Today shows **Partly skipped 6 times in a row**, and in practice mode only the coda has a crossed circle with three dots.

In Settings, **Skipped-task notice** changes how many skips light each dot, how many days a skip keeps counting (**Count skips (days)**) and for how many days the gray and blue notices stay (**Look back (days)**, 0 to switch them off). A series or a routine can have numbers of its own.

### Days off

These holidays do not count as skipped:

- December 24, 25, 26 and 31
- January 1
- Easter Sunday and Easter Monday, which the app works out for every year (Western calendar)
- August 15

If you leave a task undone on one of these days, whole or in part, the day is passed over: it adds nothing to the count and does not end it. If you do practice, the task counts as done and the count ends as usual. Days off do not break **Continuity** either, do not use up its day of grace, and are left out of the alert about planned practice days missed in a row. The day of a [performance](#performances-and-repertoire) is treated in the same way.

The first launch asks about each of the eight days, and all of them start as days off. To change them later, open **Days off** in Settings and switch off the ones to count like any other day. The change also applies to days already past. Tasks are still planned on these days, unless a series or a routine has **No tasks on days off** switched on.

## Plan single and repeating tasks

### The Plan page

**Plan** has three tabs: **Tasks**, **Series** and **Routines**.

**Tasks** shows what there is to do from today on. The two buttons at the end of the search row choose between a list and a calendar, and the phone remembers the last one you used. In the calendar, tap a day to see its tasks underneath. On a tablet the calendar and the list are side by side: tap a day to narrow the list to it, and tap it again to see everything. Search and filters work on both.

Tap a task to read its detail. The menu with three dots lets you edit it, move it to today, open the piece, the series or the routine it comes from, stop planning it, or delete it. The small circular arrow marks what repeats.

### A single task

Open **Plan** and tap **New task**. If you have chosen a day in the calendar, the task starts from that day.

1. Under **What are you going to practice?** search by title, author or collection, across all your subjects. Before you type, you see the materials you practiced lately. Tap what you want to practice, and the subject follows from it.
2. If the material is not there, tap **Create “…” in the library**. Title, author, type and subject are enough. The rest is under **More details**. If the subject already has a material with the same title, the app shows it and you can use that one.
3. If you only need a title, tap **Use “…” as a free task**.
4. Choose the sections to work on. With none selected, the task is on the whole item.
5. Choose the day, then save.

The rows below show how the rest is set, and open to change it:

- **Tempo and methods**: minutes, target tempo, work aspects, techniques, study methods and repetitions, for each section. **Copy the first section to all** saves typing. The link icon joins a section to the one before, so that you practice them as one.
- **When in the session**: the place of the task in the order of Today, which is session prep, warm-up, technique, before the others, normal, at the end.
- **Title** and **Execution notes**.

If you plan minutes, practice mode counts them down and moves you on to the next section.

### Several tasks at once

After choosing a material, tap **Add more** and tick the ones you want. A collection ticks all its materials. The app makes one task for each material, with the same day, repetition and notes, and the target tempo of each. Sections are chosen material by material. The button at the bottom says how many tasks it will create.

### A repeating task

In the **Series** tab of **Plan**, tap **New series**: it is the page of a new task with the repetition already on, every day. When you start from **New task**, **Repeat** turns it into a series: every day, Monday to Friday, on specific days, or every so many days. The series can end on June 30, at the next lesson, on a date, or after a number of times. A small calendar shows the days that get a task.

Tap a day in that calendar to exclude it: the series puts no task there. Tap it again to put it back. Tap a day that has none, even a holiday or a paused one, to add a task there: it gets a dot, and tapping it again takes it away. You can choose from today, or from the start of the series, up to its end. **No tasks on days off** leaves out the holidays that are switched on as [days off](#days-off) in Settings. If the series ends after a number of times, days left out in either way do not count: the series goes on until it has all its tasks. A day you add is one of those times: the series plans one fewer at the end.

To edit a series, tap it in the **Series** tab, or choose **Open the series** in the menu of one of its tasks. Here you change its title, sections, tempo and methods, notes and advanced options. **Apply the change** asks from when they count: from the current day, which is today, from the following days, or in a range. Days already studied, done, edited by hand or in the past stay as they are. The material cannot be changed: to move on to another piece, end the series and create a new one.

**When** holds the start date and the repetition. You can choose other weekdays or another pattern, move the end, and exclude days. A new repetition starts tomorrow and applies to the whole series, whatever you choose under **Apply the change**. Today's task stays, unless you exclude today in the calendar. The start date can be moved only until the series has begun.

If you edit a single task of a series instead, the change is for that task only, and from then on the series leaves it alone. **Open the series**, at the bottom of the page, leads to the whole series. When you delete a task, you choose between **Just this one** and **Entire series**.

The **Series** tab lists all your series with their days. **Suspend**, in the menu with three dots, [stops one for some days](#suspend-a-routine-or-a-series). The same menu has two ways to close it:

- **End today** takes away the tasks from tomorrow on and keeps the past ones. Later tasks that you moved or edited by hand stay too, and the app tells you how many there are.
- **Delete the series** takes away all its tasks, past ones without a session too. The ones you have studied stay in the history.

Series that are over are under **Ended**, at the bottom of the tab. To take one up again, open it, tap **When** and change its end: it starts again from today.

### Finish a task for good

Some work is over before the end you set. You may need two days for a harmony exercise you had planned for the whole week.

When you see that it is finished, open the menu with three dots of the task and tap **Finished: stop planning it**. The same button is on the page of a saved session. The task counts as done, and then:

- a series ends. Later tasks that you moved, edited or studied stay;
- a routine takes the material, or the sections the task was about, out of its groups and draws the coming days again. The material stays in the library, and you can put it back by editing the routine.

**Undo** appears for a few seconds. The entry is there only while the task would come back, and not on tasks still to come. A task that joins several materials of a group doesn't have it: edit the routine instead.

A series can also stop by itself. In **Repeat**, or in **When** for a series you already have, switch on **Stop once everything has been studied**. Take a sonata you sight-read one movement at a time, with the three movements chosen as sections. The first day lists all three. Once you have logged one, the task of that day is done and the next day lists the other two. After the last movement the series is over, even if its end date is weeks away. If the end date comes first, or the number of times you set, the series ends there.

- A section counts as studied after one session, whatever the rating.
- Ticking the circle without logging anything counts as having studied all the sections of that day.
- If you delete a session, its sections come back, and so does the series if it was over.
- With no sections chosen, the first session ends the series.
- Switched on in a series that has already begun, it counts from that day.

Use a series when the same task comes back on fixed days. Use a routine when you want the app to choose from a pool of materials.

## Routines

A routine plans your practice for weeks at a time. You choose the materials, how many a day and on which days, and it writes the tasks into your journal. They are ordinary tasks, which you can practice, edit or move like any other.

### How a routine is put together

- It belongs to one subject.
- It contains one or more *groups*. A group is a pool of materials with a purpose, such as Warm-up, Technique or Repertoire.
- For each weekday you say how many materials to take from each group.
- On each study day the routine picks that many materials from each pool and writes the tasks.

Before you begin, make sure the materials are in the library under the right subject.

### Build your first routine

This example is a piano routine for Monday to Friday, with two scales and one piece a day.

1. Open **Plan**, choose the **Routines** tab and tap **New routine**.
2. Type a name, or leave it empty to get "Piano routine". Check the **Subject**.
3. Open **Groups**. There is already one, "Piece of the day". Rename it "Repertoire" and leave **One task for each** on **Piece** and **Materials chosen** on **By draw**.
4. Tap **Add group** and call it "Scales". Set **When in the session** to **Warm-up**, **One task for each** to **Group**, and **Materials chosen** to **In rotation**. Move it to the top with the arrow, then tap **Done**.
5. Open **Materials**. With "Scales" selected at the top, tick your scales. Select "Repertoire" and tick your pieces. Tap **Done**.
6. Open **When** and tap **Mon–Fri**. Every group gets one material a day. Under **Customize the week**, with Monday selected, raise "Scales" to 2 and tap **Copy to Mon–Fri**. Tap **Done**.
7. Open **Advanced** and choose how many weeks to generate. Leave the rest as it is.
8. Tap **Create routine**.

Today now shows one "Scales" task holding two scales, and one task on a piece. Tomorrow the next two scales take their turn.

<img src="../../../landing-page/shots/en/routine.webp" alt="The routine editor, one row for each part" width="260">

Each row of the editor opens a panel. **Done** closes the panel and keeps your changes in the draft. Nothing is written until you tap **Create routine** or **Save routine**. If something is missing, the page lists it under "Still needed to save".

### Groups

<img src="../../../landing-page/shots/en/routine-groups.webp" alt="The Groups panel with the settings of one group" width="260">

The order of the groups is the order of their tasks on Today among tasks with the same **When in the session**. Change it with the arrows.

**One task for each** decides how what was picked becomes tasks:

| Choice | Result | Good for |
|---|---|---|
| **Piece** | One task per piece. Sections picked from the same piece go into the same task | Repertoire |
| **Section** | One task for every section picked | Difficult passages you want to tick off one by one |
| **Group** | A single task with everything picked that day, named after the group | Warm-ups, scales, sets of short exercises |

With **Group**, if everything picked that day comes from one material, the task keeps the material's name.

**Merge into** appears when you choose **Group**. Groups with the same name in this field make one task between them. For example, "Scales" and "Arpeggios", both set to **Group**, can merge into "Technique": each still picks its own number of materials, and you find one "Technique" task on Today. If their importance differs, the more urgent one counts.

**Materials chosen** decides how the pool is used:

- **By draw** picks at random. In **Advanced** you can make the draw favor what needs work.
- **In rotation** gives each material in turn, starting from the one you were given least recently. Your results do not affect it. Choose it when everything should come round equally.

**Follow a performance** ties the group to a concert, exam or audition. See [routines for a performance](#routines-for-a-performance).

### Materials

<img src="../../../landing-page/shots/en/routine-materials.webp" alt="The Materials panel, with groups at the top and pieces to tick" width="260">

Choose the group at the top, then use the three tabs.

**Choose** is where you tick materials. You can search, filter by type, repertoire, collection or performance program, and tick everything shown with one button. To use only some passages of a piece, tap **Sections** next to it and tick those instead of the whole piece. A collection can be ticked whole or opened. The app tells you when a material is also in another group or another routine.

**Order** sets the order of the sections inside a task: as in the piece, furthest from target first, alphabetical, or your own. Here you can also join neighboring sections, which are then always picked together.

**Repetitions and methods** adds planned repetitions and study methods to a material every time it is picked.

### When

<img src="../../../landing-page/shots/en/routine-when.webp" alt="The When panel, with study days and the amounts for each group" width="260">

Switch on the days you study. With a single group, set **Items per study day**. With more groups, go to **Customize the week**, tap a day and set an amount for each group, up to 10. A day with only zeros is a rest day. **Copy to Mon–Fri** and **Copy to all days** repeat the amounts of the selected day. **Even out the week** gives every study day the amounts of the first one.

Below, a calendar shows the days that will get tasks. Tap a day, from today to the end of the routine, to change that day only:

- **Exclude this day** leaves it without tasks.
- The amounts of each group can be higher or lower than usual, also on a day that is normally for rest. The weekly limit in **Advanced** still applies.
- **Same as the week** removes the change.

Excluded days are crossed out and changed ones have a dot. When you save, these days are updated whatever you choose under **Apply the change**, today included. Tasks you have studied, completed, moved or edited by hand stay.

**No tasks on days off** leaves out the holidays that are switched on as [days off](#days-off) in Settings. To study on one of them, tap it in the calendar and give it amounts of its own. The same goes for a day in a [pause](#suspend-a-routine-or-a-series).

If you switch a holiday on or off in Settings later, tasks already written for the next two weeks do not change. For a routine, **Regenerate tasks** brings them up to date.

Two warnings may appear:

- A day asks for more items than the group holds. Add materials or lower the amount. If the group holds whole pieces that have sections, the routine uses the sections instead.
- The repetition limit cannot fill the week. Add materials, or raise the limit in **Advanced**.

### Advanced

| Option | What it does | Starts at |
|---|---|---|
| **Start date** | First day of the routine | Today |
| **Weeks to generate** | How long it lasts, from 1 to 48 weeks | 4 |
| **Max repetitions per item per week** | How often the same material can come back in a week | The number of study days |
| **Adaptive draw** | How much the draw favors what needs work | **Uniform** |
| **Avoid back-to-back days** | Does not draw the same item two days in a row | On |
| **Tempo progression** | Suggests a new tempo when you are ready: see [tempo progression](#tempo-progression) | Off |
| **Skipped-task notice** | Its own thresholds in place of the ones in Settings: see [skipped tasks](#skipped-tasks) | As in Settings |

The adaptive draw has four levels. **Uniform** gives every material the same chance. **Balanced** brings back a bit more often what you are less sure of. **Insistent** does so strongly, and **Obsessive** picks almost nothing else.

A material becomes more likely when its recent quality is low, when you have not practiced it for days (the effect grows for two weeks), and when you are far from its target tempo. A material you have never practiced has a high chance too. The draw needs ratings to work with, so log the quality.

### Two more examples

A technique routine with little setup: one group, "Technique", with all your scales, arpeggios and exercises. Choose **Group** and **In rotation**, three items per study day, Monday to Saturday. You get one task a day, and every item comes round before any is repeated.

A routine for difficult passages: one group, "Trouble spots", where you tick single sections from several pieces. Choose **Section** and **By draw**, two items per study day, and set the adaptive draw to **Insistent**. As a passage becomes secure it comes up less, and the weaker ones take its place.

### After you save

The routine writes about two weeks of tasks and adds more each time you open the app, until its last week.

If the draw is adaptive, logging a session redraws the days ahead with your new ratings. Only the days after today change. Tasks that you have studied, completed, moved or edited by hand are kept.

On the **Routines** tab you can:

- tap the pencil to edit a routine. **Apply the change** then asks from which day the new version counts;
- tap **Regenerate tasks** to draw the coming days again;
- use the menu to suspend the routine, duplicate it, export it as a file or delete it. Deleting it removes its future tasks and keeps the past ones.

### Duplicate a routine

**Duplicate**, in the menu of a routine, opens a copy with the same groups, materials, days and options. Change what you need and save it: until then it does not exist. The copy starts tomorrow. Days changed one by one and pauses are not copied, and the tempo progression starts again from the beginning.

### Suspend a routine or a series

If you will not practice for a while, or want to stop one thing while the rest goes on, use **Suspend** in the menu of the routine or series. Choose the first and the last day of the pause, both included. **Suspend the other routines and series too** stops everything together.

Before you confirm, the app says how many tasks it will remove. The ones you have done, studied, started, moved or edited by hand stay.

During the pause the row is gray and shows how long it lasts. After the last day everything resumes by itself. Days you choose by hand in the calendar, of a routine or a series, stay even inside a pause. To come back earlier, tap **Resume**: the days left are filled again, today included. If you suspended several, you can resume only that one or all of them. A routine that draws may offer other materials than before.

A routine still ends on its last day, and so does a series with an end date. A series that ends after ten times has ten, pause or not.

Days of a pause with no task planned do not break **Continuity**. If other routines or series go on, or you add a task by hand, that day counts like any other.

### Start from a template or a file

**Import**, under the list on the **Routines** tab, offers two ready-made routines, **Daily technique** and **Reading and rhythm**, and **From file…** for a routine that someone sent you. Materials are matched by title and composer, and missing ones are added to your library. A shared file does not contain the tempo progression or the planned repetitions.

### Routines for a performance

A group can follow a performance, so that you study its program until the day before.

- From a performance: open it, and tap **Create routine**. The new routine and its group take their name from the type of performance, such as "Exam", and you can change it. The group holds the program, and the routine reaches the day of the event and uses the **Balanced** draw.
- From a routine: in **Groups**, choose the performance under **Follow a performance**. The field is there only if you have a performance ahead. Then pick the pieces in **Materials**, where a filter shows the program, and check in **Advanced** that the weeks reach the day.

Once a group follows a performance, **Add group from** and its name creates another group with the pieces of the program that no group or other routine holds yet. This way you can split a program, for example into secure pieces and pieces to build up.

A program with pieces from different subjects needs one routine per subject. If only some sections of a piece are in the program, the group starts with those. When you take a piece or a section out of the program, it leaves the group too. What you add to the program does not join the group by itself: when you save, a message lists the pieces and sections that no routine studies yet, and you pick them in **Materials**. If you postpone the event, a routine that reached the old date gets longer. If you delete the performance, the app asks whether the routine should go on as before or drop the materials in the program.

### If the routine does not do what you expect

| What you see | What to check |
|---|---|
| Fewer tasks than planned | The group holds too few materials, or the weekly limit in **Advanced** is too low |
| The same piece keeps coming back | Lower the adaptive draw, add materials, or switch the group to **In rotation** |
| One long task where you wanted several | Set **One task for each** to **Piece** or **Section** |
| Several tasks where you wanted one | Set it to **Group**, and use **Merge into** to join groups |
| A change does not appear today | Changes count from the following day unless you choose **From the current day** |
| A day has no tasks | It may be excluded in the calendar under **When**, or be a holiday with **No tasks on days off** switched on. Or the routine is suspended |
| No more tasks | The routine has reached its last week. Edit it and raise **Weeks to generate** |

## Practice mode

<img src="../../../landing-page/shots/en/practice.webp" alt="Practice mode with the metronome and the repetitions" width="260">

Tap the triangle on a task. The ✕ at the top left closes, and the title opens to show the piece and the notes. The clock at the top starts by itself. Tap it to pause: it turns blue while stopped.

The metronome starts at the tempo to work at. Change it with the slider or the buttons, or tap the beat on the dial. Tapping one of the beat marks changes its accent. **Start** is on the right of the row of buttons under the metronome, and **Finish & log session** is at the bottom. The button with the sliders, under the metronome, opens the click options, described under [Metronome](#metronome). The three badges under the metronome show the target tempo, the last tempo and the last quality; tap the last tempo to see your last three sessions on that section.

If a task has several sections, there is a bar for each above the name: green for the rated ones, coloured for the one you are playing. Move between them with the arrows or by tapping a bar. Each keeps its own tempo and results. If the teacher has answered about the material, the blue square beside the name opens the answers.

Under the metronome is a row of buttons: record, question for the teacher, note and click options, then **Start**. The microphone records a clip, which is saved with the session. While you listen to a clip, music from other apps pauses; a call pauses the clip. The question mark saves a question for the teacher.

The pencil opens a **Note** on the section you are playing, under the last one you wrote. Clock and metronome go on, and the text is saved as you type. A dot on the pencil means that there is a note already. When you practice the whole piece, this is where you write how the session went. **All notes** opens the earlier ones.

Further down you switch between two views:

- **Repetitions** counts how many times you played a passage. **Add a passage** creates one, for example bars 12 to 14 at a slower tempo.
- **Outcome** is where you rate the section.

The menu with three dots has **Finish later**, which keeps everything as a draft, the tuner (it opens over the page, and is not there while you record), the teacher's answers, earlier notes, the order of the sections and a choice for read-throughs whose tempo should not be logged. When you have planned minutes, it also sets rounds and breaks.

Tap **Finish & log session** when you are done.

### Foot pedal and keyboard

A Bluetooth page-turner pedal or a keyboard works in practice mode and on the metronome, so your hands can stay on the instrument:

| Key | What it does |
|---|---|
| Page Down, right arrow, down arrow | Counts one more repetition of the passage you counted last. With no passage, raises the tempo by one BPM |
| Page Up, left arrow, up arrow, space | Starts or stops the metronome |

The keys do nothing while you are typing in a field.

With a keyboard you can also use the rest of the app: Tab moves from one control to the next, a ring shows where you are, and Enter activates it.

### Study methods

<img src="../../../landing-page/shots/en/methods-practice.webp" alt="The Outcome tab, with a study method ticked and the quality rated" width="260">

Study methods are aids such as hands apart, slowing down or rhythm variations. Tick the ones you use while practicing. Under **Outcome**, the app then asks whether the result you are rating was played **Without methods** or **With methods**.

Only results without methods count toward readiness and tempo progression, because they show how you play the passage as written. Results with methods stay in the history.

If you add a method while practicing, the next task on the same material offers to make it a default.

### Practicing sections together

When neighboring sections all hold their target tempo with high quality, the app suggests practicing them as one. **Together from here on** joins them in this task and the following ones.

## Log a session

You reach the log page with **Log results** in the menu of a task, or with the **+** button on Today for something you had not planned. In that case choose a material or type a title, and a date up to three days back.

For each section:

1. If you did not study it, leave it blank. When you save, the app lists the sections you left blank and asks you to confirm that you did not study them. **Cancel** takes you back to fill them in. You can also switch off **Studied** yourself.
2. **How did it sound?** Give the quality 1 to 5 stars. This is the only rating the app requires. Use the whole scale: routines and tempo progressions rely on it. See [ratings](#ratings).
3. Enter the tempo you reached, if there is one.
4. If you used study methods, say whether the result was played with or without them.
5. If the material is to be memorized, say whether you played **From memory**. See [playing from memory](#playing-from-memory).

Relaxation, mood, focus, aspects, techniques and notes are optional. Mood and focus are only for you: they never change plans or routines.

You can also write how it went and what you will work on next time, correct the practice time, add recordings and ask the teacher something. **Start from these values** fills in the last session's results. If you leave halfway, the draft waits for you. With Maestro AI you can also [tell the session in words](#telling-a-session).

After **Save session** a summary compares the result with the last one and with your target. When you come from practice mode, **Next:** with the title of a task takes you straight into practicing the first task still open today; **Close** takes you back to Today. If you would rather not see the summary, switch off **Show a summary after saving** in **Settings**: the next task will then appear at the bottom of Today.

On the page of a saved session, **Edit** corrects date, practice time, results, methods and texts. A session of no task and no material can also take another title. From the same page you can delete it and use its results to update the next task or create a new one.

### Ratings

The app shows symbols only: stars for quality, hearts for relaxation, dots for mood and focus. What each value means is up to you, on your own or with your teacher, as long as it stays the same. If you are not sure where to start, you can use these scales:

| | Quality ★ | Relaxation ♥ | Mood ● | Focus ● |
|---|---|---|---|---|
| 1 | It stops or gets lost | Very tense | Very negative | Very low |
| 2 | Evident mistakes | Tense | Negative | Low |
| 3 | It holds, with imprecisions | Somewhat loose | Neutral | Medium |
| 4 | Good, small blemishes | Relaxed | Positive | High |
| 5 | Ready for an audience | Completely relaxed | Very positive | Very high |

Quality is about the tempo you played at: a slow, clean passage can deserve a 5.

Up to version 0.6 the stars were called "confidence". The ratings you already gave stay, and count as quality.

### Playing from memory

Pieces are to be memorized, other materials are not. You can change this for each material when you edit it, with **To be memorized**, and for a single section with **From memory**: **Like the piece**, **Yes** or **No**.

Whatever is to be memorized has **From memory** under the stars and hearts. It starts from your last answer, so you only touch it when something changes. The latest answer on each section counts, and a result on the whole piece answers for all its sections.

The app uses these answers to tell you how many sections you know from memory in the repertoire and in the readiness of a performance, where it also lists the ones you still play with the score. The **Analysis** tab of a piece has a chart of the sections known from memory over time. Routines and tempo progressions ignore them.

If you do not need it, switch off **Playing from memory** under **Parts of the app** in **Settings**. The answers you gave stay.

## Tempo progression

A progression suggests when to raise the tempo and by how much. It is off until you switch it on, in **Advanced** for a repeating task or a routine.

| Setting | Meaning | Starts at |
|---|---|---|
| **Required successes** | How many good sessions before an increase | 3 |
| **Session window** | Counts the successes within the last sessions. If empty, they must be consecutive | Empty |
| **Minimum quality** | The lowest quality that counts as a success | 4 |
| **Minimum relaxation** | The same for relaxation. If you set it, rate relaxation every time | Empty |
| **Increase** | A fixed step, or a percentage of the target, of the tempo reached or of what is missing | 2 BPM |
| **Optional decrease** | Lowers the tempo after some failures in a row | Off |
| **Wean off the metronome at target** | At the target tempo, suggests fewer clicks | Off |

A session is a success when you reach the working tempo without study methods and with the quality you asked for. The tempo never goes past the target.

The app never changes a tempo by itself. When the rule is met, **Review update** shows the new tempo and the tasks it would change, and you confirm. In practice mode the same suggestion appears as **Try** followed by the new tempo.

## Lessons and questions for the teacher

### Teachers and timetable

Open **Lessons** and tap **Add a teacher**. Choose the subject, the day, the time and whether lessons are weekly, bi-weekly or monthly. You can add more than one day.

### Preparing the lesson

<img src="../../../landing-page/shots/en/prepare-lesson.webp" alt="Prepare the lesson: what was practiced since the last one, with sessions, tempos and stars" width="260">

The **Lessons** page shows the next lesson of each teacher. Tap **Prepare the lesson**, which on the day itself is on Today too. The page gathers what you need:

- **What you have practiced since the last lesson**: for each piece and section, how many sessions, from which tempo to which, and the quality of the latest results. If there was no lesson before, you see the last 14 days.
- **The homework** of the last lesson, with what is already done, and what is still open from earlier lessons. You can plan it, edit it or ignore it from here.
- **Upcoming performances** with pieces of this subject: when they are, and up to three pieces with the most left to do. Tap one to open it. With performances switched off, or none planned, this part is not there.
- **The questions for the teacher** that are still open. Tick one to mark it as resolved. **Add a question** writes a new one, on a piece or in general.

The printer icon opens the summary to print, already set to the same period.

### During the lesson

Tap **Start the lesson**. The questions to ask are at the top: tap **Record answer** to write what the teacher said, or **Resolve** if there is nothing to write.

Below them, type each piece of homework and each note, and tap **+**: every entry is saved at once. You can leave the page and come back with **Back to lesson**. **Preparation**, at the bottom, opens what you practiced and the earlier homework again. Tap **Finish lesson** at the end.

For a lesson that is not in the timetable, or on another day, tap **Log** on the **Teachers** tab and change the date.

### Homework

While you type homework, the app recognizes the titles and sections of your materials and suggests them next to **About**. Tap a suggestion to tie it to the homework. **other…** searches all your materials. If you tie nothing, the homework stays a plain text.

Homework you have not planned yet is announced on Today and on the Lessons page. Open the notice, tap **Make task** on an assignment and pick one or more days. If the homework is about some materials, you get a task for each material on each day, with the text of the homework in the execution notes. Otherwise you get a free task with the text as its title.

If you use Maestro AI, it can [propose tasks for all of it](#tasks-for-all-your-homework). You can also link the homework to a task you already have. **More options** opens the full task editor. The cross ignores homework that needs no task. Homework is done when all its tasks are.

### Questions

You can write a question from the library, from practice mode, while logging or while preparing a lesson, and say which section it is about. **Recap**, on the Lessons page, shows all open questions and the answered ones, by subject and piece. Once there is an answer, the task on Today and practice mode show a blue square with the number of answers, so you have them at hand while you practice.

## Performances and repertoire

<img src="../../../landing-page/shots/en/events.webp" alt="The list of performances with their readiness" width="260">

Open **More**, then **Performances**, and tap **New performance**. Enter a name, the type (concert, exam or audition), the date and the venue, and tick the program. It can hold any material in the library.

Once you choose the **Subject**, the list shows only its materials. To add one from another subject, tap the filter above the list to remove it. What you have already ticked stays in the program. You can also filter by type, author, collection, technique, favorites and repertoire.

If you play only part of a material, tick it, open **Sections (optional)** under its title and choose the sections. With no section chosen, the whole material is in the program. **Program readiness** counts only the sections you chose.

To change the order of the pieces, open **Order of play** and use the arrows. The dress rehearsal follows this order.

**Program readiness** shows each piece with tempo reached, quality and relaxation, the sections still to tackle and the routines that study it. Tap a piece to see where these figures come from. A piece that is in no routine can be added to one from here.

The day of a performance never counts as [skipped](#skipped-tasks) and does not break **Continuity**, even if you log nothing. This stays true if you switch performances off later.

### Dress rehearsal

A dress rehearsal takes you through the program in order, as on the day, and times each piece. You can do one up to the day of the performance.

1. Open the performance and tap **Dress rehearsal**. You see the list of what you will play.
2. Tap **Start** and play the first piece. The screen stays on and shows which piece comes next. If you chose only some sections of a piece, you play them one at a time, each with its own time and rating.
3. Tap **Next piece** when you move on, and **Finish** after the last one. **Stop here** ends the rehearsal early.
4. Rate the pieces, then tap **Save session**.

<img src="../../../landing-page/shots/en/rehearsal.webp" alt="A dress rehearsal at the second piece, with its time, the next piece and the way back to the first" width="260">

If you tap **Next piece** or **Stop here** by mistake, tap **Back to** with the name of the piece. Its time goes on from where it was, and it includes what you played in the meantime. After **Finish** or **Stop here**, the time spent on the ratings is left out, and the ratings you gave are still there when you come back.

Every piece with a quality becomes a session of its own, marked "(dress rehearsal)" in the history. Pieces without a quality are not logged. If you do not touch **From memory**, what the app knows about that piece stays as it was. Nothing is logged until you save: if you leave before then, the app asks first.

### Programs drawn at random

Some exams ask only for part of what you present, for example 2 scales out of all of them and 3 studies out of 5. A random draw makes the dress rehearsal do the same.

1. Open the performance, tap **Edit program**, then **Add a random draw**.
2. Give it a name, such as "Studies", and write how many are drawn.
3. Tap **Materials** and tick what to draw from. Any composer, work or collection will do. What you tick joins the program.
4. For a material with sections, open **Sections (optional)** and choose the ones to draw from. Each is drawn by itself, like the keys of a scale or the studies of a book. With no section chosen, the material is drawn whole.
5. Tap **Done**, then **Save**.

<img src="../../../landing-page/shots/en/draw.webp" alt="A random draw of 2 studies out of 5" width="260">

Add one draw for each point of the exam. Some examples:

| The exam asks for | What to set |
|---|---|
| Two studies chosen at random from the five you present | A draw of 2 with the five studies |
| One prelude and fugue out of three | A draw of 1 with the three pieces |
| Two scales in any key | A draw of 2 with the scales and all their keys under **Sections (optional)** |
| One major and one minor scale | Two draws of 1, one with the major keys and one with the minor keys of the same material |
| One study from a book | A draw of 1 with the book, choosing under **Sections (optional)** the studies you have prepared |
| A sonata you play in any case | No draw: tick it in the program |

<img src="../../../landing-page/shots/en/rehearsal-start.webp" alt="The program of an exam: two set pieces, two studies out of five and two scales out of twenty-four" width="260">

Every rehearsal draws again when you tap **Start**, and everything outside a draw is always played. **Program readiness** and the routines that follow the performance keep counting the whole program, since any of it may come up. To change or remove a draw, tap it in the list above the materials.

### Repertoire

The repertoire is the list of pieces and studies you keep ready to play. Add them from the menu of a material in the library, and find them under **Repertoire** at the top of the library.

## Progress, history and summary

**More**, then **Progress**, has two tabs.

**Analytics** shows sessions, days and minutes of practice, how your time is split between subjects or pieces, and the weekly trend of quality, mood, focus and relaxation. The **Repertoire** filter at the top limits the whole page to what is in the repertoire now, or to everything else, so you can compare upkeep with new material. A session on no material counts as outside the repertoire. Choose a library item in the filters to see its tempo week by week. **PDF** exports the page.

**History** lists every session, by day, task, item or section. Tap one to open it.

**Summary**, also under **More**, prepares a page for your teacher: the pieces you worked on, tempos compared with the previous period, homework, upcoming performances with the state of each piece, and notes. Choose the period, or everything since the last lesson, then tap **Print**. You can save it as a PDF from Android's print window.

## Metronome

<img src="../../../landing-page/shots/en/metronome.webp" alt="The metronome page: dial, beat marks, tempo, Click options" width="260">

Open it from the buttons at the top of Today. This is the free metronome: it belongs to no task and logs nothing. Practice mode has the same metronome with a few differences, listed [below](#the-metronome-in-practice-mode).

You can change anything while it plays. The new setup is heard from the next beat, and a new subdivision starts from a downbeat.

### Tempo

The metronome goes from 1 to 400 BPM. There are three ways to set it:

- The slider, from 1 to 200.
- The buttons **-5**, **-1**, **+1** and **+5**, which also go past 200.
- **Tap**: tap it in time, at least twice. The tempo is the average of your latest taps, up to nine. After a pause of more than two seconds it starts measuring again, so for tempos below 30 BPM use the slider or the buttons.

### The dial and the beat marks

The hand on the dial makes one turn per beat and passes the large dot on the left when the click sounds. The smaller dots split the turn into the subdivisions of the beat. If animations are switched off on your phone the dial is hidden, and you follow the beat marks instead.

Below the dial there is one mark per beat of the bar. Its height shows the accent. Tap a mark to go from one accent to the next:

| Accent | Mark | Sound |
|---|---|---|
| **Strong** | Tall, in color | The highest and loudest click |
| **Medium** | A little shorter, gray | A little lower and softer |
| **Weak** | Short | The lowest and softest click |
| **Silent** | Dashed outline | Nothing, subdivisions included |

At first the downbeat is strong and the other beats are weak.

### Click options

<img src="../../../landing-page/shots/en/metronome-options.webp" alt="Click options: beats per bar, subdivision and click" width="260">

The **Click options** button shows the current setup and opens the choices.

**Beats/bar** can be 1, 2, 3, 4, 5, 6, 7, 8, 9 or 12. The free metronome starts with 1, where every beat is a downbeat: choose the real number before you work on accents or silent bars.

**Subdivision** says how each beat is divided:

| Choice | What you get |
|---|---|
| **Simple** | Two parts per beat |
| **Compound** | Three parts per beat, as in 6/8 or 12/8 counted in dotted quarters |
| **Sixteenths** | Four parts per beat |
| **Sextuplets** | Six parts per beat |
| **3:2** | Quarter-note triplets: a lower sound plays three even notes over every two beats |
| **2+3**, **3+2** | A bar of five, in two unequal beats |
| **2+2+3**, **3+2+2**, **2+3+2** | A bar of seven, in three unequal beats |

With the bars of five and seven, the groups decide how many beats there are, so **Beats/bar** is locked. BPM counts the beat of two parts; the beat of three lasts one and a half times as long. In 7/8, for example, BPM counts quarter notes.

Changing the beats or the subdivision puts the accents back to a strong downbeat.

**Click** decides which beats sound:

| Choice | What you hear |
|---|---|
| **Every beat** | All of them |
| **Beats 1 and 3** | Only those two. Offered with 4 beats per bar |
| **Downbeat only** | The first beat of each bar |
| **Downbeat every 2 bars**, **Downbeat every 4 bars** | One click, then you keep the time yourself |
| **No click** | No beats at all. The dial and the marks keep going |
| **Offbeats only** | Only the parts between one beat and the next. You supply the beat. It has no effect with **3:2** |

Two switches concern subdivisions:

- **Soft click on subdivisions** plays a quiet, high click on each part of the beats that sound.
- **Show subdivisions on the dial** makes the dial flash lightly on each part.

### Accent patterns, second voice and silent bars

<img src="../../../landing-page/shots/en/metronome-more.webp" alt="More options: accent patterns, second voice and silent bars" width="260">

They are at the end of **Click options**, under **More options (accents, second voice, silent bars)**.

**Accent pattern** sets the beats per bar and their accents in one tap. You can then change single beats from the marks. Patterns do not apply to bars of five and seven.

- **Backbeat (2 and 4)**: 4 beats, strong on 2 and 4.
- **Waltz**: 3 beats, strong on the first.
- **6/8**: 6 beats, strong on the first and medium on the fourth.

**Second voice** adds a lower sound every 2, 3, 4, 5 or 7 beats. It counts from the start without regard for the bar line, so in a different meter it moves against the downbeat. Every 2 beats over a bar of three, for example, it meets the downbeat again every two bars. A row of small circles under the marks shows where it is.

**Silent bars** take the sound away for whole bars, so that you can check whether you are still in time when it returns. The dial and the marks keep going: look away for a real test.

- **1 on, 1 off**, **2 on, 2 off**, **4 on, 4 off** and **3 on, 1 off** repeat a fixed cycle, starting with the bars that sound.
- The random choices do not tell you when silence is coming. The first bar always sounds.

| Random | Longest silence | Bars that sound between two silences |
|---|---|---|
| **Random, light** | 1 bar | At least 3 |
| **Random, medium** | 2 bars | At least 2 |
| **Random, strong** | 3 bars | At least 1 |

### Count-in

Every start is preceded by a count-in with its own sound, and the numbers take the place of the tempo on the screen. In **Settings**, under **Practice preferences**, **Count-in** can be **None**, **1 bar** or **2 bars**; it starts at one. With 1 beat per bar the count-in is always four beats, unless it is off.

### Presets

The free metronome opens at 80 BPM with one beat per bar each time. To keep a setup, tap the bookmark at the top, give it a name and tap **Save current**. Tap a preset to load it.

A preset holds the tempo, beats, subdivision, click, accents, second voice and silent bars. The two switches for subdivisions are not part of it and start off at every visit.

The menu beside each preset can **Rename**, **Duplicate** or **Delete** it. **Export** puts all your presets in a file you can send to a student or a colleague. **Import** adds the presets of such a file to yours. Presets are also part of the journal backup.

### Setups to try

| To practice | Set |
|---|---|
| Jazz or funk, with the click on 2 and 4 alone | **Backbeat (2 and 4)**, then tap marks 1 and 3 once to make them silent |
| A very slow tempo | **Sixteenths** and **Soft click on subdivisions** |
| 7/8 grouped 2+2+3 | **2+2+3** and **Soft click on subdivisions** |
| Three against two | **3:2** |
| Hemiola in three | **Waltz** and a second voice **Every 2 beats** |
| Not rushing | **Downbeat every 2 bars**, then **Downbeat every 4 bars** |
| An inner pulse that holds | 4 beats and **3 on, 1 off**, then **Random, medium** |

### The metronome in practice mode

- Tap the dial to tap the tempo. The button with the sliders, under the metronome, opens **Click options**.
- **Note** is an extra choice: the note value the BPM refers to, plain or dotted. It is logged with the tempo and does not change the speed of the click.
- Each section keeps its own setup. Next time it starts from the tempo, beats, subdivision, accents, second voice, silent bars and subdivision switches of its last result without study methods.
- **Click** applies only to the session you are in. The next one starts with every beat again, unless a [tempo progression](#tempo-progression) has moved the section to fewer clicks.
- **No click** stops the metronome and removes **Start** from that section. To have it back, open **Click options** and choose another click.
- In **Settings**, under **Practice preferences**, you choose whether **Show subdivisions on the dial** and **Soft click on subdivisions** are on for sections that have no choice of their own yet.

### Sound, notifications and concert A

The speaker at the top of the free metronome mutes the sound and leaves the dial running. The screen stays on while the metronome plays.

It keeps playing when you switch to another app or turn the screen off. A notification lets you start it, stop it and change the tempo by 1 BPM. To do without those buttons, switch off **Metronome controls in the notifications** in **Settings**.

**Play A** sounds a 440 Hz reference tone. The metronome stops while it plays.

## Tuner and rhythm editor

The tuner opens from the buttons at the top of Today or from the menu with three dots in practice mode, and starts listening at once. It is chromatic and shows how many cents you are flat or sharp. The button at the top right changes the concert pitch, with historical pitches from 392 to 466 Hz and room for your own. Each time you open the tuner it starts again from A = 440 Hz.

The rhythm editor is in Settings. It composes rhythm notation that you can copy and paste into any note.

## Widget and notifications

<img src="../../../landing-page/shots/en/widget.webp" alt="The widget while practicing a section" width="260">

In Settings, tap **Add the widget to the home screen**. The widget lists today's tasks and lets you practice and log them without opening the app, one section at a time, with metronome and clock. The widget asks for the same ratings as the log page: quality always, relaxation only when the [tempo progression](#tempo-progression) of the task has a minimum for it. An asterisk after the name of a rating, as in **Quality \***, means you still have to give it. Whatever is to be memorized also has **From memory**, on or off.

To record [study methods](#study-methods), tap **Methods** at the top and pick the ones you used on the section; **Back** returns to practice. If they don't all fit, **More ›** shows the next ones. Once a method is ticked, **Without methods** and **With methods** appear under the ratings: say how you played the result you are logging.

### Reminders

Switch on **Reminders** in Settings and tap **Reminder** below it. You get at most one notification a day, at the time and on the days you choose. What it says is worked out when it rings, so it never lists something you have already done.

Under **Remind me when** you decide what is worth a notification:

- **there are tasks to do** names up to five of today's open tasks. On at first.
- **nothing is planned** tells you that today is empty. On at first. It stays quiet on days off and during a pause.
- **I skip 3 planned practice days** gives the date you last practiced and the two tasks you have left out the most times in a row. Off at first. During a pause it stays quiet too. **How many in a row** changes the number.

If none of these is true, no notification comes. **Start** opens the first task, and **In an hour** brings the reminder back with the text brought up to date.

**Text of the message** replaces the first line. With **Add the days of continuity** the last line says how many days in a row you have practiced.

## Maestro AI

Maestro AI asks a language model to read a small part of your journal and suggest what to do. It is off until you switch it on. It needs an internet connection and an API key of your own from Google, OpenRouter or a server of yours that uses the same format as OpenAI. The provider may charge you for its use. You must be at least 18.

> **The AI services are not part of Virtuoso.** Other companies run them. They need the internet and nothing about them is guaranteed: a model, a price, a free quota or the service itself can change or stop at any time, without notice. The functions of Maestro AI that use it then stop working, possibly for good. The rest of the app does not depend on them.

It never changes the journal by itself. Each suggestion waits for your tap, and after a tap the message at the bottom offers **Undo**.

### Connect it

1. In Settings, under **Parts of the app**, switch on **Maestro AI: advice from an AI model, with your own API key**. The first launch offers it too. Then tap **Maestro AI** below it, or open it from **More**.
2. Under **API keys** tap the provider whose key you have, **Google (Gemini)** or **OpenRouter**, and paste it. **How to get a key** opens the page where you create one. Set a spending limit there: the app only estimates what you spend.
3. Under **Texts**, **Provider** is **Suggested** already: the app picks the model for you and shows its name and what a request costs.
4. The app lists what is sent and asks you to agree.

That is enough to begin. **Test** checks the connection with a short request.

You enter a key once, and it serves everything that provider does. It is encrypted on this device and never enters a backup, so on a new phone you paste it again. Tap the provider again to replace or remove it.

In **What it should know about you** you can write your instrument, your level, what you are working toward and how much time you have. Every request takes it into account. It stays on this device, out of backups. You can also change the name Maestro AI has on your screens.

For a server of your own fill in **Other · Address**, and **Other · API key** if the server asks for one. The address must begin with `https://`. Plain `http://` works only with the numeric address of a device on your network, such as `http://192.168.1.20:11434/v1`. The key belongs to that address: if you change the server, the port or `https`, you enter it again.

Models from Anthropic and OpenAI are used through OpenRouter. If you had connected one of those two directly, its key is deleted and you choose another provider.

### The models

For each job you choose a **Provider**: **Suggested**, or one of yours with a **Model**. Only the first job is required. The others are under **Other models: scores, quick decisions, backups**, which you can leave closed.

| Job | What it is for | If you choose nothing |
|---|---|---|
| **Texts** | advice, plans, analyses, suggestions | **Suggested** |
| **Scores** | reads the pages of a score | **Suggested**; **As for texts** if there is nothing to suggest |
| **Quick decisions** | chooses among ready answers | **None** |
| **Backup for texts** | takes over when a model for texts or scores gives an error | **Suggested**, free |
| **Backup for decisions** | takes over when the model for quick decisions does not answer | **Suggested**, free |

With **Suggested** the app picks from a ranking of its own, made by trying the models on the requests it really sends, the best for its price first. It looks only at the providers whose key you entered, and moves to another only once you agree to its terms: a link under the model says when one would do better.

**OpenRouter: paid models**, and the same for Google, is off at first for every job. While it is off, the app suggests and lists only free models. Switch it on where you accept to pay. You can always type the name of any model.

The model window lists a few models, each with its price and, for Google, its free requests a day. Below them is the date those figures were checked. You can also pick from the list your key gives access to.

When you choose a provider you have not agreed to yet, **Test** asks you. Without your agreement that job stays **To connect** and receives nothing.

The model for scores must read images. A backup gets what the first would have got, when the first gives an error or has used up its quota, and its request counts among those of the day. A suggested backup is always a free model, also where paid ones are switched on. To pay for a backup, choose its provider and model yourself. **Backup for decisions** appears once you have chosen a model for quick decisions. Either backup can be set to **None**.

### Spending

**Spending** shows the dollars of the month against **Monthly cap in dollars**, 2 at first. Virtuoso counts what OpenRouter says each request cost. For Google it works it out from its price list, and only for jobs where you switched paid models on.

When a request would take the month past 80% of the cap, the app shows its estimated cost and asks before sending it. **Send anyway** sends it, also over the cap. Nothing that costs money goes past 80% by itself.

These are estimates and can be wrong. Check what you really used and paid on your provider's pages, linked under the figures.

### Quick decisions

A model for quick decisions writes nothing: it gets a question with the possible answers and says how likely each of them is. That makes it very fast and very cheap. Google and OpenRouter offer some.

With a model chosen here:

- while you type homework, **Recognize the materials** looks for what it is about even when the words are not those of the title, such as "the Chopin ballad" for a *Ballade*. It offers materials and sections, and you tie them with a tap;
- **Tell how it went** fills in the log almost at once. What you wrote stays in the notes;
- **Propose tasks** prepares the clearest homework this way, without a written explanation;
- **Suggestions from a text** start from the right materials.

When it is not sure, or does not answer, the request goes to the model for texts. The same holds if you choose none: everything still works. Quick decisions do not count among the requests of the day, and there are 50 at most.

### How it behaves

In the settings of Maestro AI, **How it behaves** opens a page with everything you can choose. It has one folded section for each thing it does. The app enforces what it can check: a kind of advice you switch off cannot be proposed, and a list you switch off does not appear. The rest is asked of the model, which may not follow it. What belongs to lessons or performances is not there while that part of the app is off.

- **Every answer**: the **Tone** (direct at first), the **Length**, and whether to show the **Opening comment** of advice and analyses.
- **Advice for today**: whether it looks at performances, homework and skipped tasks, and what it may propose. Also how many proposals at most (5), how far a tempo may go above your best clean one (+10%), and the relaxation below which it does not ask you to go faster (2). You choose how many methods together and how many extra materials (2), what comes first, and where the session starts. With **With a warm-up**, while a technique or an exercise is open today, only one of those can be the one to begin with.
- **Lesson days**: each hour of lesson in your timetable can take 15 to 60 minutes off the day. On such a day nothing is added and no task gets longer, and it may suggest putting a task off. It starts at **No difference**.
- **Analyses of the sessions**: which lists to write and how many points each (5), what to look mostly at, and after how many sessions a tempo counts as stopped (6). That number also holds for the **“Tempo stopped” hint while you practice**, which you can switch off. **Read the lessons held**, off at first, sends the lessons logged in the days read: date, length and, if notes may be sent, their notes. Never the teacher's name.
- **Routine analysis**: with **A routine works when done at least**, the app works out the share of the planned tasks you did (a task begun counts half) and shows it above the analysis. At that share or above, no change is proposed. You also choose what may be proposed for change and what comes first.
- **Homework, questions, scores**: on how many days a homework goes when it does not say, whether to suggest new pieces without being asked (off), and how long the sections read from a score are.
- **About you**: a few questions, each answered in up to 200 characters: your goal, what you find hard, what it should not propose and so on. They go with your requests, like **What it should know about you**. Leave out names.

**Put the defaults back** restores every choice and clears the answers; the message at the bottom lets you undo it. These choices stay on this device, out of backups. After you change one, asking again gives a new answer instead of saying nothing has changed.

### What is sent

The model for quick decisions only gets the names of materials, composers, sections and methods, and the text of the homework or the one you wrote.

A request to the model for texts, for scores or for the backup of texts always holds the names of subjects, materials, sections, methods, techniques, collections, tasks, series and routines, together with tempos, ratings, minutes, dates, the date of the next lesson, and the kind and program of upcoming performances with the sections still behind. Where an analysis needs it, it says which tasks were planned, done or skipped. It also says which materials have a question to the teacher still open, without the question. What you wrote in **What it should know about you** always goes too. The text of a homework is sent when you ask for suggestions from it, and so is the text you write yourself. The pages of a score are sent when you have them read. If you choose so in [How it behaves](#how-it-behaves), the hours of lesson of a day and the lessons held go too, never with the teacher's name.

Your notes, the rest of your homework, your questions and the teacher's answers are sent only if you switch on **Also notes, homework and the teacher's answers**. Your name, your teachers' names, the name and place of a performance and your recordings are never sent. If you write someone's name in a title or a homework, it goes with that text. Up to version 0.11.3, a routine created from a performance took its name. As long as it follows the performance, only the type is sent in place of that name. If you have deleted the performance, the routine, its groups and their tasks may still have that name, and it is sent like any other title: change it in the routine and in its groups.

If you switch on [Search online](#searching-online), the words searched for go to IMSLP and Wikipedia, and to the provider's web search where you allow paid models. The model is told to search only for works, composers, performers and musical terms, with nothing about you.

This version can send more than earlier ones did, so it asks for your consent again the first time you use it.

**Withdraw consent** stops everything at once and keeps the key.

### Advice for today

<img src="../../../landing-page/shots/en/maestro-advice.webp" alt="Advice for today: what to begin with, how long to give it and a question for the teacher, each with its buttons" width="260">

On Today, tap the three stars to the right of the metronome and the tuner. The button is there as long as Maestro AI is switched on. A dot on it means there are suggestions to read. Maestro AI reads the open tasks of the day and what you did lately on them. It can suggest which one to begin with, a study method, more or fewer minutes, a tempo for today, a few minutes on something that is not planned, or a question for the teacher. The figures under each suggestion come from your journal.

When nothing is left to do and you have logged at least one session, the same button opens the **Analysis of today**: it compares the day with what was planned and with the times before. If today has neither open tasks nor sessions, it leads to the page of Maestro AI.

Under the suggestions, **What is today like?** takes a line such as "I only have 30 minutes" or "stiff hands". Tap **Ask again** and the advice follows it. It can then also suggest **Move to tomorrow** for a task.

**Add** applies a suggestion to today's task only. **No** drops it, and it does not come back for two weeks. To ask about one task, open its menu and choose **Ask Maestro AI**.

When the tempo of a task has not gone up for five sessions (the number is yours to choose) and is still below its target, practice mode tells you, with a button to ask Maestro AI about it. The app works this out by itself, so nothing is sent until you tap.

### Suggestions from a text

<img src="../../../landing-page/shots/en/maestro-text.webp" alt="The page with the text, the kinds of things it may suggest and what it may do with what is there" width="260">

Tap the three stars at the top of Study plan or Library. Write what you want to study, or paste what the teacher asked for. If the homework came in a message, share its text from the other app and choose Virtuoso: this page opens with the text in it. Virtuoso is in that list only while Maestro AI is switched on.

Tap **What it may suggest and change** to set limits. Under **What it may suggest**, tick what you want: **Materials**, **Single tasks**, **Recurring series**, **Routines** and **Performances**. All of them start ticked. Then choose **What it may do with what you have**:

| Choice | What it does |
|---|---|
| **Create and change** | Suggests new things, or changes to what is there. This is the starting choice |
| **Only create** | Leaves everything you have as it is |
| **Only change** | Makes nothing new |
| **Existing materials only** | Plans only with the materials already in your library, and does not touch them |

<img src="../../../landing-page/shots/en/maestro-changes.webp" alt="A change to a piece with the tempo before and after, and a new piece below it" width="260">

Tap **Analyze**. Each suggestion says whether it is new or a change. A change lists every field it touches, with **Before** and **After**, or **Added** and **Removed**. It never removes a section from a material.

- **Save** saves it as it is.
- **Edit** opens it in the usual editor, filled in. Nothing is saved until you save there.
- **Discard** leaves it out, together with what cannot stand without it.
- **Save all** saves everything that is left.

A task on a new piece waits until the piece is saved. If something has changed in the journal since the analysis, the suggestion says so and cannot be saved. **Analyze again** starts over with the text and the choices as they are now, and replaces the suggestions.

Once you have saved or discarded the last suggestion, the text and the answer leave the page, which is empty again. **Clear from this page** does it at once. You find it all in the [history](#the-history).

What you save from a homework counts as planned for that homework.

### Asking a question

On the **Maestro AI** page tap **Ask a question** and write it: "How is the Ballade going?", "What have I planned for tomorrow?", "What key is this nocturne in?". To answer, Maestro AI can read the sessions of a material or a performance, see what is planned on certain days and search your library. It only reads.

Below the answer are the **Pages read**, if it searched online. If you ask it to add or plan something, there are also suggestions, which you save like those [from a text](#suggestions-from-a-text). An answer without suggestions stays until you ask something else or tap **Clear from this page**. Each question stands alone: Maestro AI does not remember the one before.

### The history

**History**, on the **Maestro AI** page and below questions and texts, keeps everything you asked in a single list: questions, texts, advice, analyses and tasks from homework, with their answers and suggestions. It stays the same if you change provider, model or key. Each suggestion says whether you have used or discarded it.

From here you can use a suggestion again whenever you want, even months later:

- **Save**, or **Save again** if you had used it, applies it to the journal as it is today. Days gone by start from today, and a change touches only the fields it had changed.
- **Edit** opens it in its editor first.
- Advice about a task goes to today's task on the same material; if there is none, it creates one.
- **Propose again** puts tasks you had turned down back beside their homework.
- **Use this text again** takes your words back to the page they came from.

If something is already in the journal the suggestion says so: there is nothing to save, but **Edit** opens what is there. If it is no longer there, the suggestion cannot be used. A performance whose date has gone by has to be opened with **Edit** and given another day.

The history holds the last 500 answers of the last two years, on this device and out of backups. The bin deletes one, **Delete the history** all of them. It is also emptied when you import a backup, because its suggestions speak of the journal you had before. It does not hold the pages of scores or the sessions you told. Of an answer that comes from Google's web search it keeps the text, without the links.

### Searching online

**Search online** is off at first. You switch it on where you ask a question, on the page of the suggestions or in the settings of Maestro AI. It works for questions, suggestions from a text, tasks from homework and the reading of a score, never for automatic requests.

- It looks works up on IMSLP and Wikipedia to find the title, catalogue number, key and movements. This is free.
- If your question or text holds the link to a page, such as the syllabus of an exam, the phone opens it and Maestro AI reads it. It has to start with `https://` and be a web page: with a PDF, copy its text instead.
- Where you have switched on paid models it also searches the rest of the web. That search costs extra, at the provider's price.

Before it suggests a new piece, the model has to look it up. It can still miss it or take it for another one, so open the pages it read and check. A server of your own and the older Gemini models look nothing up, and answer with what they know.

### Reading a score

On the page of a new material, or of one you edit, **Read the score** fills it in from the pages. **Take a photo** adds one page at a time. **Photos or PDF** opens files, several at once if you like. Put the pages in order, beginning with the one that has the title; the cross under a page takes it away. On Android 8, take photos with the phone upright. Then tap **Fill in from the score**. It may take many minutes.

Maestro AI looks for the title, the composer, the catalog number, the type of material, the metronome mark if one is printed, and which techniques of the subject the piece needs. It also divides the piece into sections, each with its name, its first and last bar and its own tempo if the score gives one. It decides where to cut from what it sees on the page: movements, rehearsal marks, double bars, changes of tempo or key, themes that return.

Only empty fields are filled in. In a material that has sections already, those without bars get them, and new sections are added where bars are missing. Nothing is saved until you tap the button at the bottom.

Check the bars before you save, above all where the score prints no bar numbers: a model can miscount, and every section shows its bars beside its name. What it could not read well is written under **Read the score**.

One reading takes up to 20 pages, and of a longer PDF only the first ones. For a piece in the middle of a volume, use photos of its pages. The model must be one that can read images. The pages go to the provider without the place and date a photo carries, and the app does not keep them. Many editions are under copyright: check that you may send them.

### Session analysis

**Analysis by Maestro AI** is at the top of the **Analysis** tab of a material, and on the **Summary** page under the two figures. It reads the sessions logged on that material, or in the days of the summary, and answers with a few lines on how the work has gone, **What is going well**, **Where you are stuck** and **What to try**. Each point names the material or section it is about, with its figures from your journal. The analysis is kept, so opening it again costs no request until you tap **Ask again**.

Under each thing to try, **Turn into tasks** takes it to the [suggestions from a text](#suggestions-from-a-text), and **Ask the teacher** opens a question with those words in it. At the end there can be up to three questions for the teacher. Correct them if you like, then tap **Ask** to keep one for the lesson.

The same link is in **Prepare the lesson**, for what you studied since the last one, and in **Progress**, for the days chosen there or the last twelve weeks. On the page of a performance to come it is called **What to study first** and looks at the pieces of the program.

On the page of **Maestro AI**, **Session analysis** reads the last 30 days. Before you tap **Ask** you can change the **Days to analyze**, from 1 to 365, and choose whether to look at **Skipped tasks too**, which starts switched on: the analysis then compares what was planned with what you did. Your choices are kept for the next time.

In Study plan, under each routine, **Is this routine working?** compares the tasks planned in the last twelve weeks with the ones you did, began and skipped, and looks for what the skipped ones have in common: a day, a piece, too many minutes. If changes would help, they are under **What to try**. **Prepare the change** takes one to the [suggestions from a text](#suggestions-from-a-text): tap **Analyze**, check before and after, and save. There, **Routines** has to be ticked among the things it may suggest, and changes have to be allowed.

Days off and the days of performances do not count as skipped. A task you put off counts as skipped on its day and as planned on the new one.

Only your latest sessions are sent when there are too many for one request. Your notes go with them only if you allow it.

### Telling a session

On the page where you log a session, **Tell how it went** takes a few words, typed or dictated with the keyboard: "First theme at 76 but my hands were stiff". **Fill in the log** writes the results they mention: tempos, ratings, methods, minutes and notes. What you did not say stays as it was. Check the page, complete it and save it as usual.

### Its own page

**Maestro AI** is also in **More**, or in the sidebar on a tablet. The page has all of the above: advice for today, questions, suggestions from a text, the reading of a score, the analysis of the last days, tasks from your homework and the history. The gear at the top opens its settings. When something is wrong with the connection, the page says so under its title, and a message about the key, the model or the limits has a link to the settings below it.

### Tasks for all your homework

On **Assignments to schedule**, **Propose tasks** prepares days, minutes and tempo for every homework without a task. Change the days or the materials if you need to, then create the tasks. For a piece that is not in your library, **Not in the library? Suggestions from the text** opens the page that can add it.

### Limits and automatic requests

While it waits for an answer, the stars on the button you tapped twinkle, a light runs along its border, and the margins of the screen glow. If animations are off on your phone, the lights stay still. It waits 2 minutes: change that in **Seconds to wait for an answer**, from 30 to 600. The pages of a score may take many minutes, and there the app waits longer. If no answer comes, or the request fails, a message at the bottom says why.

**Use today** shows how many requests you have made. The limit is 10 a day, 4 of them automatic, and you can change both. An answer the app cannot use is asked for once more, which counts as a second request. When it looks something up before answering, in the journal or online, one answer may take up to 5 requests.

Two switches let Maestro AI work without a tap, while the app is open: **Prepare the advice for today by itself** and **Propose tasks by itself after a lesson**. Both are off at first, and they only prepare something for you to look at.

The answers are written by an AI model and can be wrong. For pain or injuries, talk to your teacher or a doctor.

## Settings, backups and updates

Open **More**, then **Settings**. The ones you are most likely to want:

- **Theme**, language and name. **Widget theme** is separate: the app can be dark and the widget light, or the other way round. Both start light.
- **Reminders**: see [reminders](#reminders).
- **Days off**: the holidays that do not count as skipped. See [days off](#days-off).
- **First day of week**: the day your weeks start on, in calendars, in the choice of days and in weekly totals.
- **Count-in**, **Show subdivisions on the dial**, **Soft click on subdivisions** and **Metronome controls in the notifications**: see [Metronome](#metronome).
- **Parts of the app**: hides performances, lessons or playing from memory. Their data stays. [Maestro AI](#maestro-ai) is switched on here.

**Advanced**, at the end of **Practice preferences**, holds the settings that change how things are counted:

- **Skipped-task notice**: after how many skips each dot lights up. See [skipped tasks](#skipped-tasks).
- **Grace day for continuity**: whether **Continuity** survives a single missed day.
- **Carry over uncompleted (days)**: how many past days **Unfinished** covers.
- **Late recovery (days)**: how far back you can log an unplanned session.

### Back up your journal

Your journal is on this device and there is no other copy of it, so export a backup now and then and keep the file somewhere else.

If Google backup is on, Android may keep a copy of your journal in your account and put it back when you reinstall the app. This is not guaranteed: export a backup now and then anyway.

- **Export data backup** creates a file with the whole journal. Audio recordings are not included, here or in Google's copy: [share](#share-a-recording) the ones you want to keep, one at a time.
- **Import backup** replaces everything on the device with the content of the file. Export a backup first if there is something to keep.
- **Export CSV files** produces tables for a spreadsheet.

To move to a new phone, export a backup on the old one and import it at the first launch on the new one.

### Update the app

When a new version is out, the app tells you at launch. **Download** opens the file in your browser. Install it over the app and your journal stays as it is. You can also ignore that version, switch off the check, or use **Check now** in Settings.

### Delete everything

**Delete all data** erases the journal and the recordings after you type DELETE. It cannot be undone.

### Sample data

To see the app with a full journal, tap **About** at the end of Settings, then **Load sample data…**. The sample replaces everything you have, recordings included, so the app asks twice and offers to export a backup first.

## Common questions

**Do I need an internet connection?** To check for updates and download them, and for [Maestro AI](#maestro-ai) if you switch it on. Everything else works offline.

**Does the app send my data anywhere?** No, unless you connect [Maestro AI](#maestro-ai). Then the part of the journal listed there goes to the provider you chose, and the words searched for go to the sites of [Search online](#searching-online) if you switch it on.

**I marked a task as done by mistake.** Tap its circle again and choose **Reopen**. This deletes the sessions logged for the task, so the app asks first.

**Why does the app show no tempo for a task?** The material or section has no target tempo, or it is a theory material.

**Can I hide lessons or performances?** Yes, in Settings under **Parts of the app**.

**I found a problem.** Report it on [GitHub](https://github.com/giulioleuci/virtuoso-practice-journal/issues), with the version shown under **About** in Settings.
