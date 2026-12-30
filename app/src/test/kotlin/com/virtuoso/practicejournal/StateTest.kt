package com.virtuoso.practicejournal

import androidx.compose.runtime.mutableStateOf
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LessonFrequency
import com.virtuoso.practicejournal.core.domain.LessonRecurrence
import com.virtuoso.practicejournal.core.domain.LessonScheduleSlot
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.PracticeRepetition
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TempoProgressionRef
import com.virtuoso.practicejournal.core.domain.ThemeMode
import com.virtuoso.practicejournal.core.domain.TunerPreset
import com.virtuoso.practicejournal.core.domain.meanStanding
import com.virtuoso.practicejournal.core.domain.monthGrid
import com.virtuoso.practicejournal.core.domain.monthStart
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.feature.lessons.domain.LessonAddress
import com.virtuoso.practicejournal.feature.lessons.domain.lessonAgenda
import com.virtuoso.practicejournal.feature.library.domain.LibraryFilter
import com.virtuoso.practicejournal.feature.library.domain.pieceEvidence
import com.virtuoso.practicejournal.feature.library.state.LibraryView
import com.virtuoso.practicejournal.feature.planning.domain.EndMode
import com.virtuoso.practicejournal.feature.planning.domain.PlanFilter
import com.virtuoso.practicejournal.feature.planning.domain.RecurrenceState
import com.virtuoso.practicejournal.feature.planning.domain.expandTaskRecurrence
import com.virtuoso.practicejournal.feature.planning.domain.taskProgress
import com.virtuoso.practicejournal.feature.planning.state.PlanView
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.practice.state.Recall
import com.virtuoso.practicejournal.feature.progress.state.HistoryView
import com.virtuoso.practicejournal.feature.progress.state.Period
import com.virtuoso.practicejournal.feature.today.domain.TaskAction
import com.virtuoso.practicejournal.feature.today.state.DayView
import com.virtuoso.practicejournal.feature.widget.state.WidgetTap
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

/** The state holders without a screen: what they show follows the journal, and what they are asked for reaches it. */
class StateTest {
    private val app = Bench().apply { graph.backup.import(fixture()) }
    private val graph = app.graph
    private fun day() = graph.todayModels.day(mutableStateOf(DayView()))

    @Test fun `a section lists its clips, the newest first, with the tempo reached`() {
        val session = graph.sessions.between(null, null).last { s -> s.itemId != null && s.marks.any { it.segmentId != null && it.bpm != null } }
        val mark = session.marks.first { it.segmentId != null && it.bpm != null }; val section = mark.segmentId!!
        graph.sessions.addRecording(AudioDraft("one", "audio/mp4", 1000.0, section), session); app.clock = { System.currentTimeMillis() + 60_000 }; graph.sessions.addRecording(AudioDraft("two", "audio/mp4", 1000.0, section), session)
        graph.sessions.addRecording(AudioDraft("whole", "audio/mp4", 1000.0), session)
        val item = graph.libraryModels.item(session.itemId!!)
        assertEquals(listOf("two", "one"), item.clips(section).take(2).map { it.recording.uid }, "before the older one of the journal"); assertEquals(mark.tempo, item.clips(section).first().tempo); assertTrue(item.clips().any { it.recording.uid == "whole" } && item.clips(section).none { it.recording.uid == "whole" })
    }
    @Test fun `the library says how each material studied lately is doing`() {
        val list = graph.libraryModels.list(mutableStateOf(LibraryView())); val rows = list.rows
        assertTrue(rows.any { it.standing?.attained != null }); val recent = graph.sessions.between(shiftDay(graph.clock.today(), -55), null).mapNotNull { it.itemId }.toSet()
        assertTrue(rows.all { (it.standing != null) == (it.item.id in recent) })
    }
    // ---------- What can be done with a task ----------

    private val todays get() = graph.tasks.on(app.today)
    private fun task(title: String) = todays.first { it.title.startsWith(title) }
    private fun log(task: Task, clips: List<AudioDraft> = emptyList(), marks: List<SegmentMark> = task.plan.map { SegmentMark(it.segmentId, confidence = 3) }) = graph.log.logSession(task.target, SessionInput(app.today, marks, clips = clips))
    /** Taps what the last message offers. */
    private fun undo() = graph.feedback.toasts.last().onAction()

    @Test fun `the menu of a task follows its state`() {
        val actions = graph.todayModels.actions(); fun menu(task: Task) = actions.menu(graph.tasks[task.id]!!).map { part -> part.map { it.name } }
        val open = task("Ballade — first theme"); assertEquals(listOf(listOf("details", "log"), listOf("edit", "move", "finish"), listOf("openPiece"), listOf("delete")), menu(open).map { it - "answers" })
        assertEquals(listOf("details", "log", "openSession"), menu(task("Ballade — introduction done"))[0], "one section was logged, the rest is to do")
        graph.tasks.setDone(listOf(open.id), true); assertEquals(listOf("details", "log"), menu(open)[0]); assertEquals(listOf("finish"), menu(open)[1], "a done task is not edited")
        log(open); assertEquals(listOf("details", "openSession", "logAnother"), menu(open)[0]); assertEquals(listOf("deleteSession", "delete"), menu(open).last())
        val free = task("Breathing"); assertEquals(listOf(listOf("details", "log"), listOf("edit", "move"), listOf("delete")), menu(free)); actions.ignore(free); assertTrue("unignore" in menu(free)[1]); undo(); assertEquals(listOf("edit", "move"), menu(free)[1])
        val asked = todays.first { graph.questionModels.answers(it.itemId ?: 0).value.isNotEmpty() }; assertTrue(menu(asked).any { "answers" in it })
        graph.profiles.update { it.copy(hiddenFeatures = listOf(Feature.lessons)) }; assertTrue(menu(asked).none { "answers" in it })
    }
    @Test fun `the menu of the plan leads to what a task comes from`() {
        val actions = graph.todayModels.actions(); fun menu(task: Task) = actions.menu(task, planning = true).flatten()
        val series = graph.tasks.from(app.today).first { it.seriesId != null && !it.done && it.date > app.today }
        assertTrue(TaskAction.openSeries in menu(series)); assertTrue(TaskAction.moveToday in menu(series)); assertFalse(TaskAction.log in menu(series))
        actions.moveToday(series); assertEquals(app.today, graph.tasks[series.id]!!.date); assertTrue(TaskAction.log in menu(graph.tasks[series.id]!!))
        val drawn = graph.tasks.on(app.today).first { it.studyRoutineId != null && !it.done }; assertTrue(TaskAction.openRoutine in menu(drawn)); graph.routines.removeRoutine(drawn.studyRoutineId!!); assertFalse(TaskAction.openRoutine in menu(drawn))
    }
    @Test fun `the plan shows one day with the same filters, however long ago, and remembers its view`() {
        val view = mutableStateOf(PlanFilter()); val list = graph.planningModels.list(view); val month = graph.planningModels.month(mutableStateOf<String?>(null), view); val past = shiftDay(app.today, -1)
        val all = list.found(app.today).value; assertEquals(graph.tasks.on(app.today).map { it.id }.toSet(), all.map { it.id }.toSet()); assertTrue(list.found(null).value.all { it.date >= app.today }); assertEquals(graph.tasks.on(past).size, list.found(past).value.size)
        list.filter = PlanFilter(query = "ballade", subjectId = all.first { it.title.startsWith("Ballade") }.subjectId); assertTrue(list.found(app.today).value.let { it.isNotEmpty() && it.all { task -> "Ballade" in task.title } }); assertEquals(list.found(app.today).value.size, month.byDay[app.today]!!.size)
        graph.planningModels.view = PlanView.calendar; assertEquals(PlanView.calendar, graph.planningModels.view)
        val file = java.io.File.createTempFile("storage", null); assertEquals(PlanView.list, Bench(storage = file.path).graph.planningModels.view); Bench(storage = file.path).graph.planningModels.view = PlanView.calendar; assertEquals(PlanView.calendar, Bench(storage = file.path).graph.planningModels.view); file.delete()
    }
    @Test fun `one search finds the materials and the collections of every subject`() {
        val search = graph.libraryModels.search(); assertTrue(search.offered.size == 8 && search.offered.first().id in graph.sessions.between(shiftDay(app.today, -7), null).map { it.itemId }); val other = graph.subjects.createSubject("Voice", SubjectType.instrument)
        val song = graph.library.saveItem(LibraryItem(subjectId = other, kind = LibraryKind.piece, title = "Ballade of the sea", createdAt = 0)); search.query = "ballade"; assertTrue(search.items.map { it.subjectId }.toSet().size == 2 && song in search.items.map { it.id })
        val collection = graph.library.collections().first { graph.library.linksOf(it.id).isNotEmpty() }; search.query = collection.name; assertEquals(collection.id, search.collections.first().first.id); search.filter = LibraryFilter(repertoireOnly = true); assertEquals(emptyList(), search.collections)
    }
    @Test fun `a new task takes its subject from what is picked, and a free one from the last`() {
        val other = graph.subjects.createSubject("Voice", SubjectType.instrument); val song = graph.library.saveItem(LibraryItem(subjectId = other, kind = LibraryKind.piece, title = "Song", createdAt = 0))
        val form = graph.planningModels.newTask(app.today, TaskPrefill()); assertTrue(form.task.open); form.task.pickItem(song); assertEquals(other, form.task.subjectId); assertEquals("Song", form.task.title); assertTrue(form.save())
        graph.planningModels.newTask(app.today, TaskPrefill()).task.run { pickFree("Sing"); assertEquals(other, subjectId); assertEquals("Sing", title); unpick(); assertTrue(open); assertEquals("", title) }
    }
    @Test fun `several materials make a task each on every day, with their own sections`() {
        val pieces = graph.library.active().filter { graph.library.sectionsOf(it.id).isNotEmpty() }.take(3); val section = graph.library.sectionsOf(pieces[0].id).first().id; val day = shiftDay(app.today, 40)
        val form = graph.planningModels.newTask(day, TaskPrefill(items = listOf(Picked(pieces[0].id, listOf(section)), Picked(pieces[1].id)))); form.pick(listOf(pieces[2].id, pieces[1].id), true); assertEquals(3, form.picked.size)
        form.task.importance = TaskImportance.high; form.repeats = form.repeats.copy(enabled = true, kind = RecurrenceKind.interval, everyX = 1, endMode = EndMode.count, occurrences = 4); assertEquals(12, form.count); assertTrue(form.save())
        val made = graph.tasks.on(day).filter { it.seriesId != null && it.importance == TaskImportance.high }; assertEquals(pieces.map { it.id }.toSet(), made.map { it.itemId }.toSet()); assertEquals(listOf(section), made.first { it.itemId == pieces[0].id }.plan.sectionIds())
        graph.planningModels.newTask(day, TaskPrefill(items = pieces.map { Picked(it.id) })).run { pick(listOf(pieces[0].id), false); assertEquals(pieces[1].id, task.itemId); pick(pieces.map { it.id }, false); assertTrue(task.open) }
    }
    @Test fun `a title that is already there is pointed out, whatever its accents`() {
        val piece = graph.library.saveItem(LibraryItem(subjectId = graph.subjects.active()[0].id, kind = LibraryKind.piece, title = "Études", createdAt = 0)); val form = graph.libraryModels.newMaterial(" etudes", graph.subjects.active()[0].id); assertEquals(piece, form.twin?.id); assertFalse(form.changed)
        assertTrue(form.save()); assertEquals("etudes", graph.library[form.savedId]!!.title)
    }
    @Test fun `a task moved to tomorrow comes back exactly as it was`() {
        val task = todays.first { it.studyRoutineId != null && it.customized != true }; graph.todayModels.actions().move(task)
        graph.tasks[task.id]!!.let { assertEquals(shiftDay(app.today, 1), it.date); assertEquals(true, it.customized) }; undo(); assertEquals(task, graph.tasks[task.id])
    }
    @Test fun `deleting the last session says what goes with it`() {
        val actions = graph.todayModels.actions(); fun ask(task: Task) = actions.askSession(graph.tasks[task.id]!!).let { actions.deletingSession!! }
        val open = ask(task("Ballade — introduction done")); assertEquals(graph.sessions.recordings(open.session.id).size, open.clips); assertFalse(open.reopens, "it is to do already")
        val task = task("Ballade — first theme"); log(task); log(task, listOf(AudioDraft("one", "audio/mp4", 1000.0))); assertEquals(1, ask(task).clips); assertFalse(ask(task).reopens, "the other session is enough")
        actions.deleteSession(); assertTrue(graph.tasks[task.id]!!.done); assertTrue(ask(task).reopens); actions.deleteSession(); assertFalse(graph.tasks[task.id]!!.done)
        val ticked = task("Ballade — Intro"); log(ticked, marks = listOf(SegmentMark(ticked.plan[0].segmentId, confidence = 2))); graph.tasks.setDone(listOf(ticked.id), true); assertTrue(ask(ticked).reopens, "the sessions decide, also of a task ticked by hand")
    }
    @Test fun `the detail of a task says what to study and what was reached`() {
        val actions = graph.todayModels.actions(); actions.reading = task("Ballade — Intro").id; val detail = actions.detail!!
        assertEquals(2, detail.lines.size); assertTrue(detail.lines.any { "→" in it.tempo.orEmpty() }, "${detail.lines}"); assertEquals("Piano", detail.subject); assertNotNull(detail.last)
        val theory = task("Aural drill"); actions.reading = theory.id; assertEquals(listOf(null), actions.detail!!.lines.map { it.tempo })
    }

    // ---------- Practicing at once ----------

    private fun study() = graph.practiceModels.study(mutableStateOf(null))
    private fun material(title: String) = graph.library.active().first { it.title.startsWith(title) }
    private fun section(item: LibraryItem, index: Int) = graph.library.sectionsOf(item.id)[index].id

    @Test fun `a material without sections starts at once, and leaves no trace when nothing came of it`() {
        val item = material("Nocturne in E♭"); val before = todays; val start = System.currentTimeMillis(); app.clock = { start }
        fun open() = study().apply { start(item) }
        val first = open(); val task = first.task!!; assertEquals(item.title, task.title); assertEquals(app.today, task.date); val page = graph.practiceModels.practice(task).apply { count(true) }
        app.clock = { start + 59_000 }; page.leave(); first.close(); assertNull(first.task); assertEquals(before, todays); assertTrue(page.draft.gone)
        val second = open(); graph.practiceModels.practice(second.task!!).run { count(true); app.clock = { start + 119_000 }; leave() }; second.close(); assertEquals(before.size + 1, todays.size, "a minute is practice")
        val again = open(); assertEquals(before.size + 1, todays.size, "today's task is taken up"); again.close(); assertEquals(before.size + 1, todays.size, "and never goes")
        graph.tasks.removeTasks(todays.map { it.id } - before.map { it.id }.toSet()); val third = open(); graph.practiceModels.practice(third.task!!).draft.update { it.copy(notes = "Better") }; third.close(); assertEquals(before.size + 1, todays.size, "a note is enough")
        graph.tasks.removeTasks(todays.map { it.id } - before.map { it.id }.toSet()); val fourth = open(); graph.questions.ask(item.id, "Why?"); fourth.close(); assertEquals(before.size + 1, todays.size, "and so is a question")
    }
    @Test fun `the sections offered are today's, else the last ones studied`() {
        val item = material("Ballade"); val study = study(); study.start(item); val planned = study.choice!!.planned!!; assertEquals(planned.plan.sectionIds().toSet(), study.choice!!.picked.toSet())
        study.confirm(); assertEquals(planned.id, study.task!!.id, "the same sections open it"); study.close()
        val other = todays.last { it.itemId == item.id && !it.done && it.id != planned.id }; graph.practiceModels.practice(other).draft.update { it.copy(notes = "…") }; study.start(item); assertEquals(other.id, study.choice!!.planned!!.id, "the one begun comes first")
        graph.tasks.removeTasks(todays.filter { it.itemId == item.id }.map { it.id }); graph.log.logSession(SessionTarget(subjectId = item.subjectId, itemId = item.id, title = item.title), SessionInput(app.today, listOf(SegmentMark(section(item, 1), confidence = 4))))
        study.start(item); assertNull(study.choice!!.planned); assertEquals(listOf(section(item, 1)), study.choice!!.picked); study.choice!!.pick(section(item, 1), false); assertFalse(study.choice!!.valid); study.choice!!.whole = true; assertTrue(study.choice!!.valid)
        study.confirm(); assertEquals(listOf(null), study.task!!.plan.map { it.segmentId })
        val fresh = material("24 scales"); graph.tasks.removeTasks(todays.filter { it.itemId == fresh.id }.map { it.id }); graph.sessions.ofItem(fresh.id).forEach { graph.log.deleteSession(it.id) }; study.start(fresh); assertEquals(24, study.choice!!.picked.size, "never practiced: all of them")
    }
    @Test fun `other sections change today's task, or make another`() {
        val item = material("WTC I — Prelude & Fugue in C#"); val prelude = section(item, 0); val fugue = section(item, 1); val task = todays.first { it.itemId == item.id }; graph.tasks.removeTasks(todays.filter { it.itemId == item.id && it.id != task.id }.map { it.id })
        val study = study(); fun choose(vararg sections: Int) { study.start(item); study.choice!!.run { picked.forEach { pick(it, false) }; sections.forEach { pick(it, true) } }; study.confirm() }
        choose(prelude); assertEquals(listOf<Int?>(prelude), study.change!!.changes.added); assertEquals(listOf<Int?>(fugue), study.change!!.changes.removed)
        study.makeAnother(); assertEquals(listOf(prelude), study.task!!.plan.sectionIds()); assertEquals(task, graph.tasks[task.id]); study.close(); assertEquals(1, todays.count { it.itemId == item.id })
        graph.practiceModels.practice(task).draft.update { d -> d.copy(marks = listOf(SegmentMark(fugue, confidence = 2))) }
        choose(prelude); study.changeTask(); val changed = graph.tasks[task.id]!!; assertEquals(task.id, study.task!!.id); assertEquals(setOf(prelude, fugue), changed.plan.sectionIds().toSet(), "what was rated stays"); assertEquals(true, changed.customized); assertEquals(task.title, changed.title)
        study.close(); assertNotNull(graph.tasks[task.id], "a task that was planned never goes")
        study.start(item); study.choice!!.whole = true; study.confirm(); assertNull(study.change, "ratings of a section cannot pass to the whole piece"); assertTrue(study.task!!.id != task.id)
    }
    @Test fun `a section opens the task that plans it, whatever it is linked to`() {
        val item = material("Ballade"); val coda = section(item, 3); graph.tasks.removeTasks(todays.filter { it.itemId == item.id }.map { it.id })
        val joined = graph.tasks.createTask(Task(date = app.today, subjectId = item.subjectId, linkType = TaskLinkType.free, title = "Hard spots", plan = listOf(SegmentEntry(section(item, 0)), SegmentEntry(coda)), createdAt = 0))
        val study = study(); study.start(item, coda); assertEquals(joined, study.task!!.id); assertEquals(coda, graph.practiceModels.practice(study.task!!).mark.segmentId); study.close()
        graph.tasks.removeTasks(listOf(joined)); study.start(item, coda); assertEquals(listOf(coda), study.task!!.plan.sectionIds()); graph.practiceModels.practice(study.task!!).draft.update { it.copy(notes = "…") }; study.close()
        study.start(item, section(item, 1)); assertEquals(listOf<Int?>(section(item, 1)), study.change!!.changes.added); assertTrue(study.change!!.changes.removed.isEmpty())
    }

    @Test fun `the pedal counts the passage in hand, else raises the tempo`() {
        val task = graph.todayModels.list.first { !it.done && it.plan.size < 2 }; val page = graph.practiceModels.practice(task).apply { seed() }
        page.changeRepetitions(emptyList()); val bpm = page.bpm; page.pedalStep(); assertEquals(bpm + 1, page.bpm)
        page.changeRepetitions(listOf(PracticeRepetition("a", "one", 0), PracticeRepetition("b", "two", 0)))
        page.changeRepetitions(listOf(PracticeRepetition("a", "one", 1), PracticeRepetition("b", "two", 0))); page.pedalStep()
        assertEquals(listOf(2, 0), page.mark.repetitions!!.map { it.count }); assertEquals(bpm + 1, page.bpm)
    }

    @Test fun `the day follows the journal and takes a completion back`() {
        val day = day(); val task = day.shown.first { !it.done }; val before = day.done
        day.toggle(task); assertEquals(before + 1, day.done); assertEquals(task.id, day.completed?.id)
        day.undoCompletion(); assertEquals(before, day.done); assertNull(day.completed)
        graph.tasks.setDone(listOf(task.id), true); assertEquals(before + 1, day.done, "a change made elsewhere")
    }
    @Test fun `several tasks are moved at once`() {
        val day = day(); day.select(true); day.pickAll(true); val open = day.pickedOpen.map { it.id }; assertTrue(open.isNotEmpty())
        assertTrue(day.movePicked()); assertTrue(day.picked.isEmpty()); assertTrue(day.all.none { it.id in open }); assertTrue(graph.tasks[open].all { it.date > day.today })
    }
    @Test fun `a log says what is missing, keeps its draft and saves once`() {
        val task = day().all.first { !it.done && it.plan.isNotEmpty() }; val form = graph.practiceModels.logTask(task.id)!!; val before = graph.sessions.count()
        assertFalse(form.save({}, {})); assertEquals(1, form.attempts); assertTrue(form.errors.isNotEmpty()); assertEquals(before, graph.sessions.count())
        form.rate(form.marks.map { it.copy(confidence = 4, mood = 4, focus = 4, relaxation = 4, bpm = null, noteVal = null, methods = emptyList()) }); assertEquals(emptyList(), form.errors)
        assertEquals(form.marks, graph.practiceModels.logTask(task.id)!!.marks, "the draft outlives the form")
        form.save({}, {}); form.save({}, {}); assertTrue(form.done); assertEquals(before + 1, graph.sessions.count()); assertTrue(graph.tasks[task.id]!!.done)
        assertNull(graph.practiceModels.logTask(task.id)!!.marks.first().confidence, "and goes with the save")
    }
    @Test fun `what is played from memory starts from the last answer, and is saved as it is shown`() {
        val task = graph.tasks.on(app.today).first { it.title == "Ballade — first theme (slow, voicing)" }; val before = graph.sessions.count()
        fun form() = graph.practiceModels.logTask(task.id)!!
        fun save(answer: Boolean?) = form().run { rate(marks.map { it.copy(confidence = 4, relaxation = 4, methods = null, fromMemory = answer) }); save({}, {}); graph.sessions[app.journal.sessions.ids().max()]!!.marks.single().fromMemory }
        assertEquals(true, form().run { recall.of(marks.single()) }); assertEquals(true, save(null)); assertEquals(false, save(false)); assertEquals(false, form().run { recall.of(marks.single()) }); assertEquals(false, save(null)); assertEquals(before + 3, graph.sessions.count())
        val model = graph.practiceModels.practice(task); assertEquals(false, model.recall.of(model.mark)); assertFalse(model.draft.value.hasContent, "what the app fills in is not content"); model.change(model.mark.copy(fromMemory = true)); assertTrue(model.draft.value.hasContent); model.draft.clear()
        val piece = graph.library[task.itemId]!!; assertEquals(1, graph.library.evidenceOf(piece).memory!!.known); val chart = graph.libraryModels.item(piece.id); assertEquals(4, chart.memory!!.first)
        graph.profiles.update { it.copy(hiddenFeatures = listOf(Feature.memory)) }; assertNull(form().run { recall.of(marks.single()) }); assertNull(save(null)); assertNull(chart.memory); assertFalse(graph.performanceModels.showsMemory)
    }
    @Test fun `sections to be read from the score are not asked`() {
        val task = graph.tasks.on(app.today).first { it.title == "Ballade — first theme (slow, voicing)" }; val piece = graph.library[task.itemId]!!; val form = graph.practiceModels.logTask(task.id)!!; val section = form.marks.single().segmentId
        graph.library.saveItem(piece, graph.library.sectionsOf(piece.id).map { if (it.id == section) it.copy(toMemorize = false) else it }); assertNull(form.recall.of(form.marks.single()))
        assertEquals(false, Recall(graph.library, graph.sessions, graph.profiles, { piece.id }) { listOf(SegmentMark()) }.of(SegmentMark()), "the whole piece still is")
    }
    @Test fun `a free session is renamed, and never left without a title`() {
        val form = graph.practiceModels.logFree(); form.draft.update { it.copy(title = "Sight-reading") }; form.rate(form.marks.map { it.copy(confidence = 3) }); form.save({}, {})
        val model = graph.practiceModels.session(graph.sessions.freeOn(app.today).last().id); assertTrue(model.named); model.edit(); model.change { it.copy(snapshot = it.snapshot!!.copy(taskTitle = " ")) }; assertEquals(1, model.errors.size)
        model.change { it.copy(snapshot = it.snapshot!!.copy(taskTitle = " Duets "), durationMs = 600_000) }; model.save(); assertEquals("Duets" to 600_000L, model.session!!.let { it.snapshot!!.taskTitle to it.durationMs })
    }

    @Test fun `the history grows towards its end and starts over when filtered`() {
        val history = graph.progressModels.history(mutableStateOf(HistoryView()), mutableStateOf(1)); assertEquals(graph.sessions.count(), history.count); assertTrue(history.hasMore)
        val first = history.groups; history.more(); assertEquals(first, history.groups.take(first.size)); assertTrue(history.groups[first.size].key < first.last().key); assertNotNull(history.titleOf(history.groups.flatMap { it.sessions }.last { it.taskId != null }))
        while (history.hasMore) history.more(); assertEquals(history.count, history.groups.sumOf { it.sessions.size })
        val subject = first.first().subjectIds.first(); history.view = history.view.copy(subjectId = subject); assertTrue(history.groups.size <= first.size); assertTrue(history.groups.flatMap { it.sessions }.all { it.subjectId == subject })
    }
    @Test fun `a studied piece is archived at once and can be taken back`() {
        val list = graph.libraryModels.list(mutableStateOf(LibraryView())); val piece = list.rows.map { it.item }.first { graph.library.isStudied(it.id) }
        list.delete(piece); assertTrue(list.rows.none { it.item.id == piece.id }); graph.feedback.toasts.last().onAction(); assertTrue(list.rows.any { it.item.id == piece.id })
    }
    @Test fun `a collection comes back with its archived pieces`() {
        val piece = graph.library.active().first { graph.library.isStudied(it.id) }; val id = graph.library.saveCollection(Collection(kind = CollectionKind.entries[0], name = "Kept")); graph.library.addToCollection(id, listOf(piece.id))
        graph.library.removeItem(piece.id); val list = graph.libraryModels.collections(mutableStateOf(CollectionKind.entries[0]))
        list.remove(graph.library.collection(id)!!); graph.feedback.toasts.last().onAction()
        assertTrue(list.list.found.any { it.id == id }); assertEquals(listOf(piece.id), graph.library.linksOf(id).map { it.itemId })
    }
    @Test fun `sections studied together are all studied`() {
        val (a, b) = graph.library.sections().groupBy { it.itemId }.values.first { it.size > 1 }; val item = graph.library[a.itemId]!!; val plan = listOf(SegmentEntry(a.id, listOf(b.id)))
        val task = graph.tasks.createTask(Task(date = app.today, subjectId = item.subjectId, linkType = TaskLinkType.item, itemId = item.id, title = "Both", plan = plan))
        val id = graph.log.logSession(SessionTarget(task, item.subjectId, itemId = item.id, title = "Both", plan = plan), SessionInput(app.today, listOf(SegmentMark(a.id, listOf(b.id), confidence = 4))))
        assertNull(graph.sessions[id]!!.notStudied); assertTrue(graph.tasks[task]!!.done)
    }
    @Test fun `what was being written for one journal does not end up in another`() {
        val form = graph.practiceModels.logFree(); form.draft.update { it.copy(title = "Old") }; graph.lessonModels.take(LessonAddress(subject = graph.subjects.active()[0].id, date = app.today)).follow()
        assertNotNull(graph.lessonModels.open); graph.settingsModels.import(fixture())
        assertNull(graph.lessonModels.open); assertEquals("", graph.practiceModels.logFree().draft.value.title)
    }
    @Test fun `the calendar turns with the month unless it was turned by hand`() {
        val month = graph.planningModels.month(mutableStateOf<String?>(null), mutableStateOf(PlanFilter())); val before = monthStart(app.today); assertEquals(before, month.month)
        val now = app.clock(); app.clock = { now + 32 * 86_400_000L }; graph.calendar.follow(); assertEquals(monthStart(app.today), month.month)
        month.turn(-1); assertEquals(monthStart(app.today, -1), month.month); month.back(); assertEquals(monthStart(app.today), month.month)
    }
    @Test fun `a question of a session on no material is asked at the lesson of its subject`() {
        val task = task("Breathing"); graph.log.logSession(task.target, SessionInput(app.today, listOf(SegmentMark(confidence = 3)), question = "From the diaphragm?"))
        assertTrue(graph.questionModels.open(task.subjectId).value.any { it.question == "From the diaphragm?" })
    }
    @Test fun `the week starts on the day chosen, in the calendar and in the counts`() {
        graph.settingsModels.change { it.copy(weekStartsOn = 6) }; assertEquals(listOf(6, 0, 1, 2, 3, 4, 5), graph.calendar.week)
        assertEquals(listOf(null, null, null, "2026-12-01"), monthGrid("2026-12-01", 6).take(4)); assertEquals(6, weekday(graph.progressModels.analysis(mutableStateOf(Period())).rows.last().weekKey))
    }
    @Test fun `progress from a day still to come is empty`() {
        val activity = graph.progressModels.analysis(mutableStateOf(Period(from = shiftDay(app.today, 1)))).activity
        assertEquals(0, activity.total); assertTrue(activity.recent.isNotEmpty(), "the chart needs a day to draw")
    }
    @Test fun `the theme is light until another is picked, at the first launch or later`() {
        val fresh = Bench().graph; assertFalse(fresh.appearance.dark); val first = fresh.settingsModels.onboarding(); first.paint(ThemeMode.dark); assertTrue(fresh.appearance.dark)
        first.toggle("Piano", SubjectType.instrument); first.finish("Ada"); assertEquals(ThemeMode.dark, fresh.profiles.profile!!.theme); assertTrue(fresh.appearance.dark); assertFalse(fresh.widget.view.dark, "the widget has its own")
        fresh.settingsModels.change { it.copy(theme = ThemeMode.light, widgetTheme = ThemeMode.dark) }; assertFalse(fresh.appearance.dark); assertTrue(fresh.widget.view.dark)
        val importing = Bench().graph; importing.settingsModels.onboarding().paint(ThemeMode.dark); importing.backup.import(fixture()); assertFalse(importing.appearance.dark, "an old backup is light")
    }
    @Test fun `a journal opened without a name is named in its language`() {
        val fresh = Bench().graph; val first = fresh.settingsModels.onboarding(); first.speak(Lang.find("it")!!); first.toggle("Piano", SubjectType.instrument); first.finish(" ")
        assertEquals("Musicista", fresh.profiles.profile!!.name)
    }
    @Test fun `without lessons nothing waits for one, and the one being taken is still there after`() {
        val lessons = graph.lessonModels; val at = LessonAddress(recurrence = lessons.teachers.first().id, date = day().today); graph.liveLesson.address = at; assertEquals(at, lessons.open)
        app.journal.assignments.add(Assignment(lessonId = app.journal.lessons.ids().first(), text = "Scales", createdAt = 0)); assertTrue(lessons.toPlan.isNotEmpty())
        val log = graph.practiceModels.logFree(); log.draft.update { it.copy(needHelp = true) }; val missing = log.errors
        graph.settingsModels.change { it.show(Feature.lessons, false) }; lessons.forgetMissing()
        assertNull(lessons.open); assertTrue(lessons.toPlan.isEmpty()); assertTrue(day().lessonsToday.isEmpty()); assertFalse(graph.questionModels.shown); assertTrue(log.errors.size < missing.size, "a question no longer on screen is not asked for")
        graph.settingsModels.change { it.show(Feature.lessons, true) }; assertEquals(at, lessons.open); assertTrue(lessons.toPlan.isNotEmpty())
    }
    @Test fun `a piece stands where the latest clean results of its sections leave it, and what is missing weighs nothing`() {
        val piece = graph.library.active().first { it.title.startsWith("Ballade No. 1") }; val evidence = graph.library.evidenceOf(piece)
        assertTrue(evidence.sections.any { it.lastAssisted != null }); assertEquals(evidence.sections.mapNotNull { it.lastConfidence?.first }.average(), evidence.standing.confidence)
        assertTrue(assertNotNull(evidence.standing.attained) > 0); assertEquals(Standing(null, null, null), pieceEvidence(null, emptyList(), emptyList()).standing)
        assertEquals(Standing(0.5, 3.0, null), meanStanding(listOf(Standing(0.5, 2.0, null), Standing(null, 4.0, null), Standing(null, null, null))))
        val share = graph.progressModels.analysis(mutableStateOf(Period())).share(true).value; assertTrue(share.isNotEmpty()); assertTrue(share.all { it.confidence == null || it.confidence in 1.0..5.0 }); assertTrue(share.any { it.relaxation != null })
    }
    @Test fun `the bar is complete only with every part at its target and full confidence`() {
        val parts = listOf(Segment(1, 1, "A", 0), Segment(2, 1, "B", 1, targetBpm = 120, noteVal = NoteVal.quarter)); val goal = Tempo(100, NoteVal.quarter)
        fun mark(id: Int, bpm: Int, stars: Int = 5, with: List<Int>? = null) = SegmentMark(segmentId = id, with = with, bpm = bpm, noteVal = NoteVal.quarter, confidence = stars)
        fun piece(vararg marks: SegmentMark) = pieceEvidence(100, parts, listOf(Session(id = 1, itemId = 1, date = "2026-01-01", marks = marks.toList(), createdAt = 0)), goal).standing
        assertTrue(piece(mark(1, 100), mark(2, 130)).complete); assertFalse(piece(mark(1, 100), mark(2, 120, stars = 4)).complete)
        val uneven = piece(mark(1, 150), mark(2, 110)); assertTrue(uneven.attained!! > 1); assertFalse(uneven.complete, "a mean past the target hides a section below it")
        assertFalse(piece(mark(1, 100)).complete, "a section never studied"); assertFalse(piece(mark(1, 100, with = listOf(2))).complete, "a group below the target of its second section"); assertTrue(piece(mark(1, 120, with = listOf(2))).complete)
        assertTrue(piece(mark(1, 101), mark(2, 120, stars = 1)).beyond, "past the target, confidence does not count"); assertFalse(piece(mark(1, 100), mark(2, 120)).beyond); assertFalse(piece().beyond)
        val done = Standing(1.0, 5.0, null, true); assertTrue(meanStanding(listOf(done, done)).complete); assertFalse(meanStanding(listOf(done, Standing(null, null, null))).complete); assertFalse(meanStanding(emptyList()).complete)
        val task = Task(subjectId = 1, title = "", date = "", itemId = 1, createdAt = 0); val item = LibraryItem(id = 1, subjectId = 1, title = "", kind = LibraryKind.piece, createdAt = 0, targetBpm = 100, noteVal = NoteVal.quarter)
        fun today(vararg marks: SegmentMark) = taskProgress(task, listOf(Session(id = 1, itemId = 1, date = "2026-01-01", marks = marks.toList(), createdAt = 0)), item, parts).complete
        assertTrue(today(mark(1, 100), mark(2, 120))); assertFalse(today(mark(1, 100))); assertFalse(today(mark(1, 100), mark(2, 120, stars = 4)))
    }
    @Test fun `a pitch saved for the tuner travels with the backup, and one out of reach is refused`() {
        val models = graph.metronomeModels; assertFalse(models.addPitch(" ", 438)); assertTrue(models.addPitch(" Organ ", 438)); models.addPitch("Organ", 438)
        assertEquals(listOf(TunerPreset("Organ", 438)), models.pitches)
        val file = graph.backup.export(); assertEquals(models.pitches, Bench().apply { graph.backup.import(file) }.graph.metronomeModels.pitches)
        assertTrue(runCatching { Bench().graph.backup.import(file.replace("\"hz\":438", "\"hz\":4380")) }.isFailure)
        models.deletePitch(models.pitches.single()); assertTrue(models.pitches.isEmpty()); graph.feedback.toasts.last().onAction(); assertEquals(1, models.pitches.size)
    }
    @Test fun `every coming lesson has its hour, also of a teacher seen once a month`() {
        for (frequency in LessonFrequency.entries) for (day in 0..6) {
            val teacher = LessonRecurrence(subjectId = 1, teacher = "A", startDate = "2026-10-01", schedules = listOf(LessonScheduleSlot(day, "17:00", "18:00", frequency)), color = ColorKey.terracotta, createdAt = 0)
            for (from in 0..30) { val (next, later) = lessonAgenda(listOf(teacher), shiftDay("2026-10-14", from)); assertEquals(3, (next + later).size); assertTrue((next + later).all { it.slot != null }) }
        }
    }
    @Test fun `a series without an end begins in any month`() {
        for (month in 1..12) { val start = "2026-%02d-15".format(month); assertTrue(expandTaskRecurrence(RecurrenceState(true, days = (0..6).toList(), startDate = start).build(null)!!).isNotEmpty(), start) }
        assertEquals(1, RecurrenceState(true, days = listOf(1), startDate = "2026-05-02", endMode = EndMode.date, endDate = "2026-05-01").errors(null, graph.texts.current).size)
    }
    @Test fun `a list is searched by words and by composer together`() {
        val list = graph.performanceModels.repertoire().list; assertEquals(listOf("Bach", "Beethoven", "Chopin", "Czerny"), list.composers); assertEquals(6, list.found.size)
        list.composer = "Chopin"; assertEquals(listOf("Ballade No. 1", "Nocturne in E"), list.found.map { it.title.take(13).trim() }); list.search = "noct"; assertEquals(1, list.found.size)
        list.composer = "Bach"; assertTrue(list.found.isEmpty()); list.clear(); assertEquals(6, list.found.size)
        val kind = mutableStateOf(CollectionKind.collection); val collections = graph.libraryModels.collections(kind); collections.list.composer = "Bach"; assertEquals(1, collections.list.found.size)
        collections.kind = CollectionKind.manual; assertNull(collections.list.composer); assertEquals(4, collections.list.found.size)
    }
    @Test fun `a feature switched off leaves the screens and keeps its data`() {
        val events = app.journal.performances.count(); assertTrue(events > 0); assertTrue(graph.performanceModels.showsEvents)
        graph.settingsModels.change { it.show(Feature.performances, false) }
        assertFalse(graph.performanceModels.showsEvents); assertEquals(events, app.journal.performances.count())
        val copy = Bench().apply { graph.backup.import(app.graph.backup.export()) }; assertFalse(copy.graph.profiles.shows(Feature.performances)); assertEquals(events, copy.journal.performances.count())
        graph.settingsModels.change { it.show(Feature.performances, true) }; assertTrue(graph.performanceModels.showsEvents); assertNull(assertNotNull(graph.profiles.profile).hiddenFeatures)
    }
    @Test fun `the widget asks what is played from memory, and saves what it shows`() {
        val task = graph.tasks.on(app.today).first { it.title == "Ballade — first theme (slow, voicing)" }; val widget = graph.widget; widget.act(WidgetTap.practice, task.id)
        assertEquals(true, widget.view.practice!!.memory); widget.act(WidgetTap.memory, 0); assertEquals(false, widget.view.practice!!.memory)
        widget.act(WidgetTap.confidence, 4); widget.act(WidgetTap.save, 0); assertNull(widget.view.practice); assertEquals(false, graph.sessions.ofTask(task.id).last().marks.single().fromMemory)
    }
    @Test fun `the widget ticks study methods and says whether the last run used them`() {
        val widget = graph.widget; val task = graph.todayModels.list.first { !it.done }
        graph.subjects.setPracticeModifiers(task.subjectId, listOf("Dotted rhythm"))
        widget.act(WidgetTap.practice, task.id); fun shown() = widget.view.practice!!
        val at = shown().methods.indexOfFirst { it.first == "Dotted rhythm" }; assertFalse(shown().methods[at].second); assertFalse(shown().asksMethods)
        widget.act(WidgetTap.choose, 1); assertTrue(shown().choosing)
        widget.act(WidgetTap.method, at); assertTrue(shown().methods[at].second); assertTrue(shown().asksMethods)
        widget.act(WidgetTap.methods, 1); assertEquals(true, shown().assisted)
        widget.act(WidgetTap.method, at); assertFalse(shown().asksMethods); assertNull(shown().assisted)
        widget.act(WidgetTap.choose, 0); assertFalse(shown().choosing)
    }
    @Test fun `a practice begun in the widget goes on in the app, and either one saves it`() {
        var now = System.currentTimeMillis(); app.clock = { now }; val widget = graph.widget; val before = graph.sessions.count()
        val task = graph.todayModels.list.first { !it.done && it.plan.size < 2 }; assertEquals(graph.todayModels.list.map { it.id }, widget.view.tasks.map { it.id }); assertTrue(widget.view.tasks.map { it.done }.let { it == it.sorted() })
        widget.act(WidgetTap.practice, task.id); assertTrue(widget.view.practice!!.running); val tempo = widget.view.practice!!.tempo!!.bpm; now += 60_000
        widget.act(WidgetTap.tempo, 5); widget.act(WidgetTap.confidence, 4)
        val page = graph.practiceModels.practice(task); assertEquals(tempo + 5, page.bpm); assertEquals(4, page.mark.confidence); assertEquals(60_000, page.time().practiced)
        graph.desk.show(page.player); now += 60_000; page.change(page.mark.copy(confidence = null, relaxation = null, bpm = 77)); graph.desk.close(page.player); now += 60_000
        assertFalse(widget.view.practice!!.running, "leaving the page stops the clock"); assertEquals(120_000, widget.view.practice!!.clock); assertEquals(77, widget.view.practice!!.tempo!!.bpm)
        widget.act(WidgetTap.save, 0); assertEquals(before, graph.sessions.count()); assertNotNull(widget.view.practice!!.problem); assertTrue(widget.view.practice!!.outcome)
        assertEquals(listOf(RatingKey.confidence), widget.view.practice!!.missing); widget.act(WidgetTap.confidence, 4); if (widget.view.practice!!.asksMethods) widget.act(WidgetTap.methods, 0); widget.act(WidgetTap.save, 0)
        assertNull(widget.view.practice); assertTrue(page.draft.gone); val saved = graph.sessions.ofTask(task.id).last()
        assertEquals(before + 1, graph.sessions.count()); assertEquals(listOf(77, 4, null), saved.marks.single().run { listOf(bpm, confidence, relaxation) }); assertEquals(120_000, saved.durationMs); assertTrue(widget.view.tasks.single { it.id == task.id }.done)
        page.change(page.mark.copy(confidence = 1)); assertNull(graph.practiceModels.practice(task).mark.confidence, "the page left open does not bring the draft back")
    }
    @Test fun `the widget asks for relaxation only where the tempo progression counts it`() {
        val task = graph.todayModels.list.first { !it.done && it.plan.size < 2 }; val widget = graph.widget
        graph.tasks.setPlan(task.id, task.plan.ifEmpty { listOf(SegmentEntry()) }.map { it.copy(progression = TempoProgressionRef(1, 1, 4, 3), methods = null) }, null)
        widget.act(WidgetTap.practice, task.id); widget.act(WidgetTap.confidence, 4); assertEquals(listOf(RatingKey.relaxation), widget.view.practice!!.missing)
        widget.act(WidgetTap.save, 0); assertEquals(graph.texts("rating.missingRelaxation", "count" to 1), widget.view.practice!!.problem)
    }

    @Test fun `what is saved in the app leaves the widget, which logs only the sections studied`() {
        val task = graph.todayModels.list.first { !it.done && it.plan.size > 1 }; val widget = graph.widget; widget.act(WidgetTap.practice, task.id); val count = widget.view.practice!!.count; assertTrue(count > 1)
        widget.act(WidgetTap.save, 0); assertEquals(graph.texts("rating.pickStudied"), widget.view.practice!!.problem)
        widget.act(WidgetTap.section, 1); widget.act(WidgetTap.confidence, 3); widget.act(WidgetTap.relaxation, 3); assertEquals(1, widget.view.practice!!.at); assertEquals(1, widget.view.practice!!.studied); assertNull(widget.view.practice!!.problem)
        val form = graph.practiceModels.logTask(task.id)!!; assertFalse(widget.view.practice!!.running, "the log stops the clock"); assertEquals(count, form.marks.size)
        widget.act(WidgetTap.save, 0); assertTrue(form.draft.gone); assertEquals(1, graph.sessions.ofTask(task.id).last().marks.size); assertFalse(graph.tasks[task.id]!!.done)
        widget.act(WidgetTap.practice, task.id); assertNull(widget.view.practice!!.confidence); assertEquals(0, widget.view.practice!!.at)
        val log = graph.practiceModels.logTask(task.id)!!; log.rate(log.marks.map { it.copy(confidence = 4, relaxation = 4, methods = null) }); assertEquals(emptyList(), log.errors); log.save({}, {}); assertNull(widget.view.practice); assertTrue(widget.view.tasks.single { it.id == task.id }.done)
    }
    @Test fun `the widget takes up its practice when the app was ended meanwhile`() {
        val file = java.io.File.createTempFile("storage", null); val journal = java.io.File.createTempFile("journal", null).apply { delete() }; var now = System.currentTimeMillis()
        fun app() = Bench(journal.path, storage = file.path).apply { clock = { now } }
        val first = app().apply { graph.backup.import(fixture()) }; val task = first.graph.todayModels.list.first { !it.done && it.plan.size > 1 }
        first.graph.widget.act(WidgetTap.practice, task.id); first.graph.widget.act(WidgetTap.section, 1); now += 300_000
        val second = app().graph; second.widget.restore(); val practice = second.widget.view.practice!!; assertTrue(practice.running); assertEquals(300_000, now - practice.clock); assertEquals(1, practice.at)
        second.widget.act(WidgetTap.leave, 0); assertNull(second.widget.view.practice); val third = app().graph; third.widget.restore(); assertNull(third.widget.view.practice)
        assertEquals(300_000, third.practiceModels.practice(third.tasks[task.id]!!).time().practiced, "the session is kept for later"); file.delete(); journal.delete()
    }
    @Test fun `the metronome is in one hand at a time, and its notification follows it`() {
        val desk = graph.desk; val (one, two) = graph.todayModels.list.filter { !it.done }.take(2).map { graph.practiceModels.practice(it).apply { seed() } }; assertNull(desk.notice)
        desk.show(one.player); assertEquals(one.bpm, desk.notice!!.bpm); assertTrue(one.running); assertEquals(one.name ?: one.task.title, desk.notice!!.section)
        desk.step(1); assertEquals(desk.notice!!.bpm, one.bpm); assertEquals(one.bpm, desk.metronome.settings.bpm)
        desk.hide(one.player); assertFalse(one.running); assertNotNull(desk.notice, "also while the app is hidden")
        desk.take(two.player); assertEquals(two.bpm, desk.notice!!.bpm); desk.show(one.player); assertEquals(one.bpm, desk.notice!!.bpm); desk.close(one.player); assertNull(desk.notice)
        graph.settingsModels.change { it.copy(metronomeControls = false) }; desk.show(two.player); desk.hide(two.player); assertNull(desk.notice, "silent and without controls there is nothing to show")
    }
}
