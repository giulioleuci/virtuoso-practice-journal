package com.virtuoso.practicejournal.feature.performances

import androidx.compose.runtime.mutableStateOf
import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.ProgrammeDraw
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.performances.state.Rehearsed
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPeriod
import com.virtuoso.practicejournal.feature.progress.state.Period
import com.virtuoso.practicejournal.feature.progress.ui.html
import com.virtuoso.practicejournal.feature.today.state.DayView
import com.virtuoso.practicejournal.fixture
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the rest of the app learns from the repertoire and the performances. */
@RunWith(RobolectricTestRunner::class)
class PerformancesTest {
    private val app = Bench().apply { graph.backup.import(fixture()) }; private val graph = app.graph; private val today = app.today
    private val pieces = graph.library.active().filter { it.kind == LibraryKind.piece }.take(3).map { it.id }
    private fun event(date: String, items: List<Int> = pieces, name: String = "Exam") = graph.performances.save(PerformanceEvent(name = name, kind = PerformanceKind.exam, date = date), items).id
    private fun session(date: String, item: LibraryItem?) = app.journal.sessions.add(Session(date = date, subjectId = item?.subjectId ?: graph.subjects.active().first().id, itemId = item?.id, marks = listOf(SegmentMark(null, confidence = 4)), createdAt = 0))

    @Test fun `a programme keeps the order it was given`() {
        val id = event(today); assertEquals(pieces, graph.performances.programmeIds(id)); assertTrue(app.journal.performanceItems.rows("{eventId} = ?", id).all { it.position == null })
        val form = graph.performanceModels.form(id)!!; form.move(2, 0); assertTrue(form.changed); assertTrue(form.save()); val moved = listOf(pieces[2], pieces[0], pieces[1])
        assertEquals(moved, graph.performances.programmeIds(id))
        val copy = Bench().apply { graph.backup.import(app.graph.backup.export()) }; assertEquals(moved, copy.graph.performances.programmeIds(id))
        // One added goes last, one taken away leaves the others as they were.
        graph.performances.save(graph.performances[id]!!, moved.drop(1)); assertEquals(moved.drop(1), graph.performances.programmeIds(id)); graph.performances.save(graph.performances[id]!!, moved.drop(1) + moved[0]); assertEquals(moved.drop(1) + moved[0], graph.performances.programmeIds(id))
    }

    @Test fun `the day of a performance breaks no streak and is not a day missed`() {
        val bench = Bench(); val g = bench.graph; val day = bench.today
        g.subjects.initialize(Profile(name = "A", lang = Lang.default, weekStartsOn = 1, onboarded = true, graceDay = false, countedHolidays = Holiday.entries), emptyList()); val streak = { g.todayModels.day(mutableStateOf(DayView(day))).streak.streak }
        listOf(-4, -3, -1, 0).forEach { bench.journal.sessions.add(Session(date = shiftDay(day, it), subjectId = 1, marks = emptyList(), createdAt = 0)) }; assertEquals(2, streak())
        val id = g.performances.save(PerformanceEvent(name = "Exam", kind = PerformanceKind.exam, date = shiftDay(day, -2)), emptyList()).id; assertEquals(4, streak())
        g.settingsModels.change { it.show(Feature.performances, false) }; assertEquals(4, streak(), "switching off only hides"); g.performances.remove(id, emptySet()); assertEquals(2, streak())
    }

    @Test fun `the analysis tells the repertoire from the rest`() {
        val piece = graph.library.repertoire().first(); val other = graph.library.active().first { it.inRepertoire != true }; val model = graph.progressModels.analysis(mutableStateOf(Period())); val all = model.total
        model.inRepertoire = true; val inside = model.total; val stats = model.stats; model.inRepertoire = false; val outside = model.total; assertTrue(inside > 0); assertEquals(all, inside + outside)
        session(today, piece); session(today, other); session(today, null); assertEquals(outside + 2, model.total); assertFalse(model.items.any { it.id == piece.id }); assertTrue(model.rows.isNotEmpty())
        model.inRepertoire = true; assertEquals(inside + 1, model.total); assertTrue(model.items.any { it.id == piece.id }); assertFalse(model.items.any { it.id == other.id }); assertTrue(model.stats != stats)
        graph.library.repertoire().forEach { graph.library.setInRepertoire(it.id, false) }; assertEquals(0, model.total); model.inRepertoire = false; assertEquals(all + 3, model.total)
    }

    @Test fun `the performances to come reach the lesson and the report of their subject, unless switched off`() {
        graph.performances.active().forEach { graph.performances.remove(it.id, emptySet()) }
        val teacher = graph.lessons.teachers().first(); val mine = graph.library.active().filter { it.subjectId == teacher.subjectId && it.kind.performable }.map { it.id }; val foreign = graph.library.active().first { it.subjectId != teacher.subjectId }.id
        event(shiftDay(today, -1), mine, "Gone"); event(shiftDay(today, 9), mine + foreign, "Late <b>"); event(today, listOf(mine[0]), "Soon"); event(shiftDay(today, 3), listOf(foreign), "Elsewhere")
        val lesson = graph.lessonModels.prepare(teacher.id, today)!!; assertEquals(listOf("Soon", "Late <b>"), lesson.upcoming.map { it.event.name }); assertEquals(mine, lesson.upcoming[1].pieces.map { it.first.id })
        lesson.upcoming[1].behind.map { (_, e) -> e.toDo.size + e.lowConfidence.size }.let { assertEquals(it.sortedDescending(), it) }
        val t = graph.texts.current; val period = SummaryPeriod(shiftDay(today, -6), today, shiftDay(today, -6)); fun page(subject: Int?) = graph.progress.summary(period, subject, t).html(t)
        assertTrue("Late &lt;b&gt;" in page(teacher.subjectId)); assertFalse("Elsewhere" in page(teacher.subjectId)); assertTrue("Elsewhere" in page(null)); assertFalse("Gone" in page(null))
        graph.settingsModels.change { it.show(Feature.performances, false) }; assertTrue(lesson.upcoming.isEmpty()); assertFalse(t("performances.toCome") in page(null))
    }

    @Test fun `a rehearsal leaves what is known from memory as it was, unless told`() {
        val known = { item: LibraryItem -> graph.library.evidenceOf(item).memory!!.known }; val piece = graph.library.active().first { it.kind.performable && (graph.library.evidenceOf(it).memory?.let { m -> m.known in 1..<m.total } == true) }
        val id = event(today, listOf(piece.id)); val before = known(piece); fun play(memory: Boolean?) = graph.performanceModels.rehearsal(id, mutableStateOf(Rehearsed())).run { start(); next(); val turn = played.single(); assertEquals(false, fromMemory(turn)); rate(turn, mark(turn).copy(confidence = 4, fromMemory = memory)); assertTrue(save()) }
        play(null); assertEquals(before, known(piece)); play(true); assertTrue(known(piece) > before)
    }

    @Test fun `a rehearsal logs a session for each piece rated, with the time it took`() {
        var now = System.currentTimeMillis(); app.clock = { now }; val id = event(today); val state = mutableStateOf(Rehearsed()); val model = graph.performanceModels.rehearsal(id, state); val before = graph.sessions.count()
        model.start(); assertTrue(model.isPlaying); assertEquals(pieces[0], model.current!!.item.id); assertEquals(pieces[1], model.following!!.item.id); now += 60_000; model.next()
        // The page made again goes on from where it was.
        val again = graph.performanceModels.rehearsal(id, state); assertEquals(2, again.at); now += 90_000; again.next(); assertNull(again.following); now += 30_000; again.next()
        assertTrue(again.isOver); assertEquals(180_000, again.total); assertFalse(again.canSave)
        val (first, second) = again.played; again.rate(first, again.mark(first).copy(confidence = 4)); again.rate(second, again.mark(second).copy(relaxation = 2)); assertTrue(again.save()); assertFalse(again.save())
        assertEquals(before + 1, graph.sessions.count()); val saved = graph.library.sessionsOf(first.item.id).maxBy { it.id }; assertEquals(60_000, saved.durationMs); assertEquals(4, saved.marks.single().confidence); assertNull(saved.taskId); assertEquals("${first.title} (dress rehearsal)", saved.snapshot!!.taskTitle)
        // Stopped before the end: what was not reached is not asked about.
        val short = graph.performanceModels.rehearsal(id, mutableStateOf(Rehearsed())); short.start(); short.next(stop = true); assertTrue(short.isOver); assertEquals(listOf(pieces[0]), short.played.map { it.item.id })
    }

    @Test fun `a slip of the finger in a rehearsal is taken back, and the time goes on`() {
        var now = System.currentTimeMillis(); app.clock = { now }; val model = graph.performanceModels.rehearsal(event(today), mutableStateOf(Rehearsed())); model.start(); assertNull(model.previous); model.back(); assertEquals(1, model.at)
        now += 60_000; model.next(); assertEquals(pieces[0], model.previous!!.item.id); now += 5_000; model.back(); assertEquals(1, model.at); assertEquals(65_000, model.elapsed()); now += 5_000; model.next()
        // Stopped by mistake: the piece goes on without the time spent on the outcome, and what was said of it stays.
        now += 20_000; model.next(stop = true); model.rate(model.played[1], model.mark(model.played[1]).copy(confidence = 3)); now += 40_000; model.back(); assertTrue(model.isPlaying); assertEquals(pieces[1], model.current!!.item.id); assertEquals(20_000, model.elapsed())
        now += 1_000; model.next(); model.next(); assertTrue(model.isOver); assertEquals(listOf(70_000L, 21_000L, 0L), model.played.map(model::timeOf)); assertEquals(3, model.mark(model.played[1]).confidence)
    }

    @Test fun `a rehearsal can be saved after the clock went back, ran for days or a piece left the library`() {
        var now = System.currentTimeMillis(); app.clock = { now }; val gone = graph.library.saveItem(graph.library[pieces[0]]!!.copy(id = 0, title = "Gone")); val state = mutableStateOf(Rehearsed()); val model = graph.performanceModels.rehearsal(event(today, listOf(pieces[0], gone, pieces[1])), state)
        model.start(); now -= 60_000; assertEquals(0, model.elapsed()); model.next(); graph.library.removeItem(gone); assertNull(model.current); model.next(); assertNull(model.previous); now += 3 * 86_400_000L; model.next(); assertEquals(pieces.take(2), model.played.map { it.item.id })
        // As it is kept while the app is closed.
        assertEquals(state.value, Json.decodeFromString(Json.encodeToString(state.value)))
        model.played.forEach { model.rate(it, model.mark(it).copy(confidence = 4)) }; val before = graph.sessions.count(); assertTrue(model.save()); assertEquals(before + 2, graph.sessions.count()); assertEquals(86_400_000L, graph.library.sessionsOf(pieces[1]).maxBy { it.id }.durationMs)
    }

    @Test fun `sessions logged together are all saved or none`() {
        val item = graph.library[pieces[0]]!!; val target = SessionTarget(subjectId = item.subjectId, itemId = item.id, title = item.title); val good = SessionInput(today, listOf(SegmentMark(null, confidence = 4))); val before = graph.sessions.count()
        assertFailsWith<IllegalArgumentException> { graph.log.logSessions(listOf(target to good, target to good.copy(durationMs = -1))) }; assertEquals(before, graph.sessions.count()); graph.log.logSessions(listOf(target to good, target to good)); assertEquals(before + 2, graph.sessions.count())
    }

    @Test fun `a backup with a draw that makes no sense is refused`() {
        val split = graph.library.active().first { graph.library.sectionsOf(it.id).isNotEmpty() && it.id !in pieces }; val own = graph.library.sectionsOf(split.id)[0].id; val id = event(today, pieces + split.id)
        fun import(name: String, count: Int, vararg from: Picked) { app.journal.performances.update(id) { it.copy(draws = listOf(ProgrammeDraw(name, count, from.toList()))) }; Bench().graph.backup.import(graph.backup.export()) }
        import("Studies", 1, Picked(split.id, listOf(own)), Picked(pieces[0]))
        val wrong = listOf<() -> Unit>({ import("Studies", 0, Picked(pieces[0])) }, { import("", 1, Picked(pieces[0])) }, { import("S".repeat(81), 1, Picked(pieces[0])) }, { import("Studies", 1, Picked(pieces[0]), Picked(pieces[0])) }, { import("Studies", 1, Picked(pieces[0], listOf(own))) })
        wrong.forEachIndexed { i, one -> assertFailsWith<IllegalArgumentException>("$i") { one() } }
    }

    @Test fun `only some sections of a piece can be in a programme`() {
        val split = graph.library.active().first { graph.library.sectionsOf(it.id).size > 2 && it.id !in pieces }; val own = graph.library.sectionsOf(split.id); val wanted = listOf(own[2].id, own[0].id); val id = event(today, pieces.take(1) + split.id)
        val form = graph.performanceModels.form(id)!!; assertEquals(own, form.sectionsOf(split)); form.pickSections(split.id, wanted); assertTrue(form.changed); form.pickSections(split.id, emptyList()); assertFalse(form.changed); form.pickSections(split.id, wanted); assertTrue(form.save())
        assertEquals(mapOf(split.id to listOf(own[0], own[2])), graph.performances.sections(id)); assertEquals("${split.title} · ${own[0].label}, ${own[2].label}", graph.performances.stops(id).last().name)
        val copy = Bench().apply { graph.backup.import(app.graph.backup.export()) }; assertEquals(graph.performances.sections(id), copy.graph.performances.sections(id))
        // The rehearsal goes through them one by one, in the order of the piece; how ready it is regards them alone.
        val model = graph.performanceModels.rehearsal(id, mutableStateOf(Rehearsed())); repeat(9) { model.start(); assertEquals(listOf(null, own[0], own[2]), generateSequence { model.current?.also { model.next() } }.map { it.section }.toList()) }
        fun ready() = graph.performances.readiness(id).last().second
        fun log(section: Int) = app.journal.sessions.add(Session(date = shiftDay(today, 1), subjectId = split.subjectId, itemId = split.id, marks = listOf(SegmentMark(section, confidence = 1)), createdAt = 0))
        assertEquals(listOf(own[0].id, own[2].id), ready().sections.map { it.segmentId }); val before = ready(); log(own[1].id); assertEquals(before, ready()); val page = graph.performanceModels.readiness(id, split.id); val sessions = page.sessions.size; log(own[2].id); assertTrue(own[2].label in ready().lowConfidence); assertEquals(sessions + 1, page.sessions.size)
        // Once it is drawn, the draw says which.
        graph.performanceModels.form(id)!!.run { draw(null).run { name = "Studies"; pick(listOf(split.id), true); save() }; assertTrue(sectionsOf(split).isEmpty()); assertTrue(save()) }; assertTrue(graph.performances.sections(id).isEmpty())
        // Without any of them left it is whole again.
        graph.performances.save(graph.performances[id]!!.copy(draws = null), listOf(split.id), mapOf(split.id to listOf(own[0].id))); graph.library.saveItem(split, own.drop(1)); assertTrue(graph.performances.sections(id).isEmpty()); assertEquals(split.title, graph.performances.stops(id).single().name); Bench().graph.backup.import(graph.backup.export())
        app.journal.performanceItems.rows("{eventId} = ?", id).single().let { row -> app.journal.performanceItems.update(row.id) { it.copy(itemId = pieces[0]) } }; assertFailsWith<IllegalArgumentException> { Bench().graph.backup.import(graph.backup.export()) }
    }

    @Test fun `the programme is picked among the materials of its subject, until another is asked for`() {
        val (mine, other) = graph.library.active().map { it.subjectId }.distinct(); val form = graph.performanceModels.form(0)!!; val all = form.search.items.size; fun shown() = form.search.items.map { it.subjectId }.toSet()
        assertTrue(shown().containsAll(listOf(mine, other))); form.pickSubject(mine); assertEquals(setOf(mine), shown()); form.pickSubject(other); assertEquals(setOf(other), shown()); form.search.clear(); assertEquals(all, form.search.items.size); assertEquals(other, form.draft.subjectId)
        val id = graph.performances.save(PerformanceEvent(name = "Exam", kind = PerformanceKind.exam, date = today, subjectId = mine), pieces).id; assertEquals(mine, graph.performanceModels.form(id)!!.search.filter.subjectId)
    }

    @Test fun `each rehearsal draws again what is asked only in part, whole or by the section`() {
        val split = graph.library.active().first { graph.library.sectionsOf(it.id).size > 2 && it.id !in pieces }; val keys = graph.library.sectionsOf(split.id).map { it.id }; val whole = graph.library.active().filter { it.id != split.id && it.id !in pieces }.take(3).map { it.id }
        val form = graph.performanceModels.form(event(today))!!
        // Studies of several authors, one of them a book with a section each; the scales are two sections of the same book.
        val studies = form.draw(null).apply { name = "Studies"; count = 9; pick(whole + split.id, true); pickSections(split.id, keys.take(2)); assertEquals(5, total); assertFalse(valid); assertTrue(problem != null); count = 3; assertTrue(valid); save() }
        form.draw(null).run { name = "Scales"; pick(listOf(split.id), true); pickSections(split.id, keys.drop(1)); save() }; assertEquals(5, studies.total)
        assertEquals(pieces + whole + split.id, form.programme); assertEquals(3 + 2, form.stops.size); assertTrue(form.save())
        val event = graph.performances.active().first { it.draws != null }; val rehearse = { graph.performanceModels.rehearsal(event.id, mutableStateOf(Rehearsed())).apply { start() }.let { m -> generateSequence { m.current?.also { m.next() } }.toList() to m } }
        val seen = (1..300).map { rehearse().first.also { turns ->
            assertEquals(3 + 3 + 1, turns.size); assertEquals(pieces, turns.take(3).map { it.item.id }); assertEquals(3, turns.subList(3, 6).map { it.item.id to it.section?.id }.distinct().size); assertTrue(turns.last().section!!.id in keys.drop(1))
        }.drop(3).map { it.item.id to it.section?.id } }; assertTrue(seen.distinct().size > 10); assertEquals(whole.map { it to null }.toSet() + keys.map { split.id to it }, seen.flatten().toSet())
        // A section drawn is what is rated, in a session of its own.
        val (turns, model) = rehearse(); model.rate(turns.last(), model.mark(turns.last()).copy(confidence = 4)); assertTrue(model.save()); val saved = graph.library.sessionsOf(split.id).maxBy { it.id }; assertEquals(turns.last().section!!.id, saved.marks.single().segmentId)
        val copy = Bench().apply { graph.backup.import(app.graph.backup.export()) }; assertEquals(event.draws, copy.graph.performances[event.id]!!.draws)
        // What left the programme or the library is no longer drawn.
        graph.performances.save(event, pieces + whole.drop(1)); assertEquals(listOf(whole.drop(1)), graph.performances[event.id]!!.draws!!.map { d -> d.from.map { it.item } }); assertEquals(2, graph.performances.stops(event.id).last().count)
        graph.library.removeItem(whole[1]); assertEquals(1, graph.performances.stops(event.id).last().from.size); graph.performanceModels.form(event.id)!!.run { draw(draft.draws!![0]).run { name = "Other"; count = 1; save() }; assertTrue(save()) }; assertEquals(listOf(whole[2]), graph.performances[event.id]!!.draws!![0].from.map { it.item }); Bench().graph.backup.import(graph.backup.export())
    }
}
