package com.virtuoso.practicejournal.feature.planning

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Refused
import com.virtuoso.practicejournal.core.domain.SectionRef
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.AudioDraft
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskImportance
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.planCovered
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.planning.domain.SkipCount
import com.virtuoso.practicejournal.feature.planning.domain.SkipShape
import com.virtuoso.practicejournal.feature.planning.domain.parseRoutineFile
import com.virtuoso.practicejournal.feature.planning.domain.taskPoolKeys
import com.virtuoso.practicejournal.feature.performances.state.EventForm
import com.virtuoso.practicejournal.feature.planning.state.PoolPicker
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.today.domain.DiaryOrder
import com.virtuoso.practicejournal.feature.today.domain.sortDiaryTasks
import com.virtuoso.practicejournal.mulberry32
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A Monday. */
private const val DAY = "2026-12-21"

/** How a routine makes its tasks, on a journal of its own. */
@RunWith(RobolectricTestRunner::class)
class RoutinesTest {
    private val bench = Bench().apply { random = mulberry32(7); graph.subjects.initialize(Profile(name = "A", lang = Lang.default, weekStartsOn = 1, onboarded = true, countedHolidays = Holiday.entries), emptyList()) }.also { it.on(DAY) }
    private val graph = bench.graph
    private val subject = graph.subjects.createSubject("Piano", SubjectType.instrument)

    private fun Bench.on(day: String) { val at = LocalDate.parse(day).atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); clock = { at } }
    private fun piece(title: String, vararg sections: String) = graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = title, createdAt = 0), sections.mapIndexed { i, it -> Segment(label = it, position = i) })
    private fun whole(id: Int, vararg methods: String) = StudyPoolEntry(PoolType.item, id, methods = methods.toList().ifEmpty { null })
    private fun part(id: Int, vararg with: Int) = StudyPoolEntry(PoolType.segment, id, with.toList().ifEmpty { null })
    /** `perDay` of each group, every day. */
    private fun routine(vararg groups: StudyGroup, perDay: Int = 2, cap: Int = 9, weeks: Int = 1, change: (StudyRoutine) -> StudyRoutine = { it }) = graph.routines.createRoutine(change(StudyRoutine(
        subjectId = subject, groups = groups.toList(), matrix = (0..6).associate { "$it" to groups.associate { g -> g.id to perDay } }, weeksAhead = weeks, repetitionCap = cap, startDate = DAY,
    )))
    private fun tasks(id: Int) = bench.journal.tasks.active("{studyRoutineId} = ?", id).sortedWith(compareBy({ it.date }, { it.id }))
    private fun days(id: Int) = tasks(id).groupBy { it.date }.toSortedMap().values.map { day -> day.flatMap(::taskPoolKeys).toSet() }
    private fun sections(task: Task) = task.plan.map { it.key }

    @Test fun `what was drawn whole with its sections still counts when a routine is drawn again`() {
        for ((name, group) in mapOf("joined" to { pool: List<Int> -> StudyGroup("g", "G", pool.map { whole(it) }, combine = true) }, "methods" to { pool: List<Int> -> StudyGroup("g", "G", pool.map { whole(it, "Slowly") }) })) {
            val pool = List(4) { piece("$name $it", "A", "B") }; bench.on(DAY)
            val id = routine(group(pool), cap = 1); val first = days(id)[0]
            assertEquals(2, first.size, name); assertTrue(first.all { it.startsWith("item:") }, "$name: $first")
            bench.on(shiftDay(DAY, 1)); graph.routines.regenerate(id, shiftDay(DAY, 2)); val again = days(id)
            assertEquals(4, again.flatten().size, "$name: at most once a week"); assertEquals(4, again.flatten().toSet().size, name)

            val apart = pool.take(3).let { bench.on(DAY); routine(group(it), perDay = 1, weeks = 2) { r -> r.copy(avoidBackToBack = true) } }
            repeat(4) { graph.routines.regenerate(apart, shiftDay(DAY, 1)); days(apart).let { d -> assertTrue(d[0].none { it in d[1] }, "$name: two days in a row") } }
        }
    }
    @Test fun `only a task that would say something else remembers what it was drawn from`() {
        val a = piece("One", "A", "B"); val b = piece("Two"); val s = graph.library.sectionIds(a)
        assertTrue(tasks(routine(StudyGroup("g", "G", listOf(part(s[0]), part(s[1]))), StudyGroup("h", "H", listOf(whole(b))))).all { it.drawn == null })
    }

    @Test fun `a task for each section`() {
        val a = piece("One", "A", "B", "C", "D"); val (s1, s2, s3, s4) = graph.library.sectionIds(a)
        val id = routine(StudyGroup("g", "G", listOf(part(s1), part(s2), part(s3, s4)), perSection = true), perDay = 3)
        val day = tasks(id).filter { it.date == shiftDay(DAY, 1) }
        assertEquals(setOf(listOf("$s1"), listOf("$s2"), listOf(SectionRef(s3, listOf(s4)).key)), day.map(::sections).toSet())
        assertEquals(setOf("One"), day.map { it.title }.toSet())
        assertFailsWith<IllegalArgumentException> { routine(StudyGroup("g", "G", listOf(whole(a)), combine = true, perSection = true)) }
    }
    @Test fun `drawing again keeps the sections done or edited and brings back the others`() {
        val a = piece("One", "A", "B", "C"); val ids = graph.library.sectionIds(a)
        val id = routine(StudyGroup("g", "G", ids.map { part(it) }, perSection = true), perDay = 3); val day = shiftDay(DAY, 1)
        val (done, edited) = tasks(id).filter { it.date == day }
        bench.journal.tasks.update(done.id) { it.copy(done = true) }; bench.journal.tasks.update(edited.id) { it.copy(customized = true, executionNotes = "mine") }
        graph.routines.regenerate(id, day)
        val after = tasks(id).filter { it.date == day }
        assertEquals(ids.map { "$it" }.sorted(), after.flatMap(::sections).sorted()); assertTrue(done.id in after.map { it.id }); assertEquals("mine", after.find { it.id == edited.id }?.executionNotes)
        // Two edited copies of one piece and one day are two sections, not a duplicate.
        bench.journal.tasks.updateAll(after.map { it.id }) { it.copy(done = false, customized = true) }; graph.routines.regenerate(id, day)
        assertEquals(after.map { it.id }.toSet(), tasks(id).filter { it.date == day }.map { it.id }.toSet())
    }
    @Test fun `drawing again never erases what was studied or moved by hand`() {
        bench.on(DAY); val id = routine(StudyGroup("g", "G", listOf(whole(piece("One", "A", "B")))), perDay = 1); val (first, second, third) = tasks(id).filter { it.date > DAY }
        // Two edited copies of a piece on one day, the second studied in part.
        bench.journal.tasks.updateAll(listOf(first.id, second.id)) { it.copy(customized = true, date = first.date) }
        graph.log.logSession(SessionTarget(second.id, subject, itemId = second.itemId, title = "One", plan = second.plan), SessionInput(DAY, listOf(SegmentMark(graph.library.sectionIds(second.itemId!!)[0], confidence = 3))))
        graph.tasks.moveTasks(listOf(third.id), shiftDay(third.date, 1))
        graph.routines.regenerate(id, shiftDay(DAY, 1)); val left = tasks(id).map { it.id }
        assertTrue(second.id in left, "studied"); assertTrue(third.id in left, "moved")
        val carried = graph.tasks.carryOver(tasks(id).first { it.date == DAY }.id, shiftDay(DAY, 5)); graph.routines.regenerate(id, shiftDay(DAY, 1)); assertTrue(carried in tasks(id).map { it.id }, "carried over")
    }
    @Test fun `a group by piece and one by section in the same routine`() {
        val a = piece("One", "A", "B"); val b = piece("Two", "C", "D"); val (a1, a2) = graph.library.sectionIds(a); val (b1, b2) = graph.library.sectionIds(b)
        val id = routine(StudyGroup("g", "G", listOf(part(a1), part(a2))), StudyGroup("h", "H", listOf(part(b1), part(b2)), perSection = true)); val day = shiftDay(DAY, 1)
        val expected = setOf(setOf("$a1", "$a2"), setOf("$b1"), setOf("$b2")); fun now() = tasks(id).filter { it.date == day }.map { sections(it).toSet() }
        assertEquals(expected, now().toSet()); graph.routines.regenerate(id, day); assertEquals(expected, now().toSet()); assertEquals(3, now().size)
    }

    @Test fun `groups merged into one name make one task and keep their amounts`() {
        val (major, minor, up, down) = listOf("Major", "Minor", "Slurs up", "Slurs down").map { piece(it, "C", "D", "E", "F") }
        fun scales(id: String, item: Int, into: String, importance: TaskImportance? = null) = StudyGroup(id, id, graph.library.sectionIds(item).map { part(it) }, combine = true, mergeInto = into, importance = importance)
        val amounts = mapOf("a" to 3, "b" to 2, "c" to 1, "d" to 1); val day = shiftDay(DAY, 1)
        val id = routine(scales("a", major, "Scales"), scales("b", minor, "scales", TaskImportance.entries[0]), StudyGroup("c", "c", listOf(whole(up))), StudyGroup("d", "d", listOf(whole(down)))) { r -> r.copy(matrix = (0..6).associate { "$it" to amounts }) }
        fun check() {
            val today = tasks(id).filter { it.date == day }; assertEquals(listOf("Scales", "Slurs down", "Slurs up"), today.map { it.title }.sorted())
            val scales = today.single { it.title == "Scales" }; val drawn = scales.plan.map { it.segmentId!! }
            assertEquals(3, drawn.count { it in graph.library.sectionIds(major) }); assertEquals(2, drawn.count { it in graph.library.sectionIds(minor) }); assertEquals(TaskImportance.entries[0], scales.importance)
        }
        check(); graph.routines.regenerate(id, day); check()
        // Without the name each group is on its own again: one piece each, so a task called like it.
        graph.routines.updateRoutine(id) { r -> r.copy(groups = r.groups.map { it.copy(mergeInto = null) }) }
        assertEquals(listOf("Major", "Minor", "Slurs down", "Slurs up"), tasks(id).filter { it.date == day }.map { it.title }.sorted())
        assertFailsWith<IllegalArgumentException> { routine(StudyGroup("g", "G", listOf(whole(up)), mergeInto = "Scales")) }
    }

    @Test fun `a task on several materials stands where its sections do, and its sessions count for each material`() {
        val a = piece("One", "A"); val b = piece("Two", "B"); val (sa) = graph.library.sectionIds(a); val (sb) = graph.library.sectionIds(b)
        graph.log.logSession(SessionTarget(subjectId = subject, itemId = a, title = "One"), SessionInput(DAY, listOf(SegmentMark(sa, confidence = 2))))
        val merged = tasks(routine(StudyGroup("g", "G", listOf(part(sa)), combine = true, mergeInto = "Both"), StudyGroup("h", "H", listOf(part(sb)), combine = true, mergeInto = "Both"))).first { it.date == DAY }
        assertNull(merged.itemId); assertEquals(2.0, graph.tasks.dayProgress(DAY)[merged.id]?.confidence)
        graph.log.logSession(merged.target, SessionInput(DAY, listOf(SegmentMark(sa, confidence = 4), SegmentMark(sb, confidence = 5))))
        assertEquals(4.5, graph.tasks.dayProgress(DAY)[merged.id]?.confidence)
        // Each material has the session, with its own marks alone.
        assertEquals(listOf(listOf(sb)), graph.library.sessionsOf(b).map { s -> s.marks.map { it.segmentId } })
        assertEquals(5, graph.library.evidenceOf(graph.library[b]!!).sections.single().lastConfidence?.first)
        val alone = tasks(routine(StudyGroup("i", "I", listOf(part(sb))))).first { it.date == DAY }
        assertEquals(5.0, graph.tasks.dayProgress(DAY)[alone.id]?.confidence)
    }

    @Test fun `a material without sections studied with others keeps its results and clips`() {
        val a = piece("One", "A"); val b = piece("Two"); val (sa) = graph.library.sectionIds(a)
        val merged = tasks(routine(StudyGroup("g", "G", listOf(part(sa)), combine = true, mergeInto = "Both"), StudyGroup("h", "H", listOf(whole(b)), combine = true, mergeInto = "Both"))).first { it.date == DAY }
        fun clip(uid: String, section: Int? = null) = AudioDraft(uid, "audio/mp4", 1.0, section)
        val (onB, onA, later) = List(3) { java.util.UUID.randomUUID().toString() }
        val session = graph.log.logSession(merged.target, SessionInput(DAY, listOf(SegmentMark(sa, confidence = 3), SegmentMark(bpm = 80, noteVal = NoteVal.quarter, confidence = 5)), clips = listOf(clip(onB), clip(onA, sa))))
        graph.log.addRecording(clip(later), graph.sessions[session]!!)
        assertEquals(setOf(onB, later), graph.library.recordingsOf(b).map { it.uid }.toSet()); assertEquals(listOf(onA), graph.library.recordingsOf(a).map { it.uid })
        assertEquals(listOf(listOf(80)), graph.library.sessionsOf(b).map { s -> s.marks.map { it.bpm } })
        assertEquals(listOf(listOf(sa)), graph.library.sessionsOf(a).map { s -> s.marks.map { it.segmentId } })
        assertEquals(5.0, graph.library.evidenceOf(graph.library[b]!!).standing.confidence)
        assertEquals(4.0, graph.tasks.dayProgress(DAY)[merged.id]?.confidence)
        assertEquals(80, graph.sessions.lastMarks(null, b, emptyList()).single().bpm)
        val alone = tasks(routine(StudyGroup("i", "I", listOf(whole(b))))).first { it.date == DAY }
        assertEquals(5.0, graph.tasks.dayProgress(DAY)[alone.id]?.confidence)
        // The backup keeps it, and the material stays for the history.
        graph.backup.import(graph.backup.export()); assertTrue(graph.library.isStudied(b)); assertEquals(1, graph.library.sessionsOf(b).size); assertEquals(2, graph.library.recordingsOf(b).size)
    }

    @Test fun `in rotation everything comes round before a repeat`() {
        val pool = List(5) { piece("P$it") }; val id = routine(StudyGroup("g", "G", pool.map { whole(it) }, rotate = true), weeks = 6)
        /** Between a day with a material and the next with the same, all the others had theirs. */
        fun round() = days(id).also { all -> for (key in pool.map { "item:$it" }) all.indices.filter { key in all[it] }.zipWithNext { a, b -> assertEquals(5, all.subList(a, b + 1).flatten().toSet().size, "$key on days $a and $b of $all") } }
        val first = round(); assertEquals(5, first.take(3).flatten().toSet().size)
        bench.on(shiftDay(DAY, 9)); graph.routines.regenerate(id, shiftDay(DAY, 10)); assertEquals(first, round().take(first.size))
        bench.on(shiftDay(DAY, 20)); graph.routines.extendSchedule(); assertEquals(first, round().take(first.size))
    }
    @Test fun `a rotation takes a new material first and follows the custom order`() {
        val a = piece("One", "A", "B", "C"); val (s1, s2, s3) = graph.library.sectionIds(a); val new = piece("New")
        val id = routine(StudyGroup("g", "G", listOf(part(s3), part(s1), part(s2)), rotate = true), perDay = 1)
        assertEquals(listOf("$s1", "$s2", "$s3"), tasks(id).take(3).flatMap(::sections))
        graph.routines.updateRoutine(id) { it.copy(subtaskOrder = SubtaskOrder.custom, groups = it.groups.map { g -> g.copy(pool = g.pool + whole(new)) }) }
        // The first was given on the day before: the others by the order chosen, then round again.
        assertEquals(listOf("segment:$s1", "segment:$s3", "segment:$s2", "item:$new", "segment:$s1"), tasks(id).take(5).flatMap(::taskPoolKeys))
        graph.routines.updateRoutine(id) { it.copy(groups = it.groups.map { g -> g.copy(pool = g.pool.filter { e -> e.id != s3 || e.type != PoolType.segment }) }) }
        assertEquals(listOf("segment:$s1", "segment:$s2", "item:$new", "segment:$s1"), tasks(id).take(4).flatMap(::taskPoolKeys))
    }
    @Test fun `a rotation of more than half the group keeps to the weekly limit`() {
        val pool = List(3) { piece("P$it") }; val id = routine(StudyGroup("g", "G", pool.map { whole(it) }, rotate = true), cap = 3)
        val given = tasks(id).flatMap(::taskPoolKeys); assertEquals(pool.associate { "item:$it" to 3 }, given.groupingBy { it }.eachCount())
    }
    @Test fun `a routine all in rotation is not drawn again after a session`() {
        val g = StudyGroup("g", "G", listOf(whole(piece("One"))), rotate = true); val all = routine(g) { it.copy(adaptivity = StudyAdaptivity.balanced) }
        assertFalse(graph.routines.adaptRoutine(all, DAY))
        assertTrue(graph.routines.adaptRoutine(routine(g, StudyGroup("h", "H", listOf(whole(piece("Two"))))) { it.copy(adaptivity = StudyAdaptivity.balanced) }, DAY))
    }
    @Test fun `a shared routine and a backup carry both choices`() {
        val a = piece("One", "A", "B"); val id = routine(StudyGroup("g", "G", listOf(whole(a)), perSection = true, rotate = true), StudyGroup("h", "H", listOf(whole(a)), combine = true, mergeInto = "Both"))
        val other = graph.sharing.importRoutine(parseRoutineFile(graph.sharing.exportRoutine(id).second), subject, DAY).routineId
        assertEquals(graph.routines[id]!!.groups.map { listOf(it.combine, it.perSection, it.rotate, it.mergeInto) }, graph.routines[other]!!.groups.map { listOf(it.combine, it.perSection, it.rotate, it.mergeInto) })
        val copy = Bench().apply { graph.backup.import(bench.graph.backup.export()) }
        assertEquals(graph.routines[id]!!.groups, copy.graph.routines[id]!!.groups); assertEquals(tasks(id), copy.journal.tasks.active("{studyRoutineId} = ?", id).sortedWith(compareBy({ it.date }, { it.id })))
    }

    @Test fun `the task of a group counts every day it was skipped, whatever was drawn`() {
        fun parts(title: String) = graph.library.sectionIds(piece(title, "A", "B", "C", "D")).map { part(it) }
        val day = shiftDay(DAY, 4); fun skips(id: Int) = tasks(id).filter { it.date == day }.map { graph.tasks.skips(day)[it.id]!!.notice!! }
        val group = routine(StudyGroup("g", "Mixed", parts("One") + parts("Two"), combine = true)); val before = tasks(group).filter { it.date < day }
        // On some days one piece alone is drawn, and the task is called like it.
        assertEquals(setOf("Mixed", "One", "Two"), (before + tasks(group)).map { it.title }.toSet())
        assertEquals(listOf(4), skips(group).map { it.count })
        bench.journal.tasks.update(before.first { it.title != "Mixed" }.id) { it.copy(done = true) }
        assertEquals(before.count { it.date > before.first { t -> t.title != "Mixed" }.date }, skips(group).single().count)

        val whole = routine(StudyGroup("w", "Whole", listOf(whole(piece("Five", "A")), whole(piece("Six", "A"))), combine = true), perDay = 1)
        assertEquals(listOf(4), skips(whole).map { it.count })

        // Two groups with a task each, merged later: one skip a day, not two.
        val apart = routine(StudyGroup("a", "a", parts("Three"), combine = true), StudyGroup("b", "b", parts("Four"), combine = true))
        assertEquals(listOf(4, 4), skips(apart).map { it.count })
        bench.on(shiftDay(DAY, 3)); graph.routines.updateRoutine(apart) { r -> r.copy(groups = r.groups.map { it.copy(mergeInto = "Both") }) }
        assertEquals(listOf("Both"), tasks(apart).filter { it.date == day }.map { it.title }); assertEquals(listOf(4), skips(apart).map { it.count })
    }
    @Test fun `groups keep their count when renamed or merged, also with tasks that do not name them yet`() {
        fun parts(title: String) = graph.library.sectionIds(piece(title, "A")).map { part(it) }
        val day = shiftDay(DAY, 4); fun counts(id: Int) = graph.tasks.skips(day).let { all -> tasks(id).filter { it.date == day }.map { it.title to all[it.id]!!.notice?.count } }
        for (old in listOf(false, true)) {
            bench.on(DAY); val id = routine(StudyGroup("a", "Scales", parts("S1$old") + parts("S2$old"), combine = true), StudyGroup("b", "Arpeggios", parts("R1$old") + parts("R2$old"), combine = true))
            if (old) bench.journal.tasks.updateAll(tasks(id).map { it.id }) { it.copy(groups = null) }
            assertEquals(listOf("Scales" to 4, "Arpeggios" to 4), counts(id)); bench.on(shiftDay(DAY, 3))
            graph.routines.updateRoutine(id) { r -> r.copy(groups = r.groups.map { if (it.id == "a") it.copy(name = "Scale work") else it }) }; assertEquals(listOf("Scale work" to 4, "Arpeggios" to 4), counts(id))
            graph.routines.updateRoutine(id) { r -> r.copy(groups = r.groups.map { it.copy(mergeInto = "Technique") }) }; assertEquals(listOf("Technique" to 4), counts(id))
        }
    }
    @Test fun `a piece without sections is a part of the task of its group`() {
        val bare = piece("Bare"); val id = routine(StudyGroup("g", "Mixed", graph.library.sectionIds(piece("One", "A")).map { part(it) } + whole(bare), combine = true)); val day = shiftDay(DAY, 1)
        val (first, second) = tasks(id).let { all -> all.first { it.date == DAY } to all.first { it.date == day } }
        fun log(vararg marks: SegmentMark) = bench.journal.sessions.add(Session(taskId = first.id, date = DAY, subjectId = subject, marks = marks.toList(), createdAt = 0))
        val section = first.plan.sectionIds().single(); log(SegmentMark(section)); val sessions = bench.journal.sessions.rows("{taskId} = ?", first.id); assertFalse(planCovered(first.plan, sessions))
        graph.tasks.skips(day)[second.id]!!.let { s -> assertEquals(SkipShape.partial, s.notice!!.shape); assertEquals(null, s.of(setOf(section))); assertEquals(SkipShape.whole, s.of(graph.tasks.partsOf(second, SegmentMark()))!!.shape) }
        log(SegmentMark()); assertTrue(planCovered(first.plan, bench.journal.sessions.rows("{taskId} = ?", first.id))); assertEquals(null, graph.tasks.skips(day)[second.id]!!.notice)
    }
    @Test fun `each section with a task of its own counts its own skips`() {
        val a = piece("One", "A", "B", "C"); val day = shiftDay(DAY, 4)
        val id = routine(StudyGroup("g", "G", graph.library.sectionIds(a).map { part(it) }, perSection = true)); val skips = graph.tasks.skips(day)
        for (task in tasks(id).filter { it.date == day }) assertEquals(tasks(id).count { it.date < day && sections(it) == sections(task) }, skips[task.id]?.notice?.count ?: 0, "${sections(task)}")
        assertEquals(2, tasks(id).count { it.date == day })
    }

    @Test fun `today keeps the order of the routine, or starts from the most skipped when asked, a part counting half`() {
        val one = piece("One", "A", "B"); val id = routine(StudyGroup("g", "G", listOf(whole(one), whole(piece("Two")), whole(piece("Three")))), perDay = 3); val day = shiftDay(DAY, 2)
        fun first(title: String) = tasks(id).first { it.date == DAY && it.title == title }
        bench.journal.sessions.add(Session(taskId = first("One").id, date = DAY, subjectId = subject, marks = listOf(SegmentMark(graph.library.sectionIds(one).first())), createdAt = 0))
        bench.journal.tasks.update(first("Three").id) { it.copy(done = true) }
        bench.on(day)
        // Two: two whole days; One: a whole day and a part; Three: one whole day.
        fun titles(order: DiaryOrder) = sortDiaryTasks(graph.tasks.on(day).reversed(), graph.routines.active(), order, "en", { graph.tasks.skipCounts(day) }).map { it.title }
        assertEquals(listOf("Two", "One", "Three"), titles(DiaryOrder.skipped)); assertEquals(listOf("One", "Two", "Three"), titles(DiaryOrder.routine)); assertEquals(listOf("One", "Two", "Three"), graph.todayModels.list.map { it.title })
        // Days still to come are not skips.
        assertEquals(graph.tasks.skipCounts(day).values.map { it.halves }.max(), graph.tasks.skipCounts(shiftDay(day, 3)).values.map { it.halves }.max())
        // As much skipped: whole days come first.
        val (a, b) = graph.todayModels.list
        assertEquals(listOf(b.id, a.id), sortDiaryTasks(listOf(a, b), emptyList(), DiaryOrder.skipped, "en", { mapOf(a.id to SkipCount(partial = 2), b.id to SkipCount(whole = 1)) }).map { it.id })
    }

    @Test fun `today has the sections of a group as the editor shows them, also where they were chosen in another order`() {
        val id = routine(StudyGroup("g", "G", graph.library.sectionIds(piece("One", "A", "B", "C")).reversed().map { part(it) }, perSection = true), perDay = 3); val pool = { graph.todayModels.list.map { it.plan.sectionIds().single() } }
        val shown = graph.planningModels.routine(id, null, null).let { form -> form.studied(form.groups.single()).map { it.id } }
        assertEquals(shown, pool()); graph.routines.updateRoutine(id) { it.copy(subtaskOrder = SubtaskOrder.custom) }; assertEquals(shown.reversed(), pool())
    }

    // ---------- Performances ----------

    @Test fun `what the day of a performance left undone was not skipped`() {
        routine(StudyGroup("g", "G", listOf(whole(piece("One")))), perDay = 1); val day = shiftDay(DAY, 3); bench.on(day)
        val often = { graph.tasks.skipCounts(day).values.single().whole }; assertEquals(3, often()); val id = event(date = shiftDay(DAY, 1)); assertEquals(2, often()); graph.performances.remove(id, emptySet()); assertEquals(3, often())
    }

    /** Three weeks and a half from [DAY]. */
    private val concert = "2027-01-15"
    private fun event(vararg pieces: Int, date: String = concert, name: String = "October concert") = graph.performances.save(PerformanceEvent(name = name, kind = PerformanceKind.concert, date = date), pieces.toList()).id
    private fun on(event: Int, vararg pool: StudyPoolEntry, id: String = "g") = StudyGroup(id, id, pool.toList(), eventId = event)
    private fun change(event: Int, vararg pieces: Int, edit: (PerformanceEvent) -> PerformanceEvent = { it }) = graph.performances.save(edit(graph.performances[event]!!), pieces.toList()).routines
    private fun last(routine: Int, piece: Int) = tasks(routine).filter { "item:$piece" in taskPoolKeys(it) }.maxOf { it.date }
    private fun form(event: Int?, id: Int = 0) = graph.planningModels.routine(id, event, null)
    private fun StudyGroup.ids() = pool.map { it.id }

    @Test fun `a group stops the day before its performance and the others go on`() {
        val a = piece("One"); val b = piece("Two"); val e = event(a, date = shiftDay(DAY, 5))
        val id = routine(on(e, whole(a)), StudyGroup("h", "H", listOf(whole(b))), perDay = 1, weeks = 2)
        assertEquals(shiftDay(DAY, 4), last(id, a)); assertEquals(shiftDay(DAY, 13), last(id, b))
    }
    @Test fun `a routine follows the programme of a performance`() {
        val a = piece("One", "A", "B"); val b = piece("Two"); val c = piece("Three"); val (s1, s2) = graph.library.sectionIds(a); val e = event(a, b)
        val linked = routine(on(e, part(s1), part(s2), whole(b))); val free = routine(StudyGroup("g", "G", listOf(whole(a))))
        val edited = tasks(linked).last().also { t -> bench.journal.tasks.update(t.id) { it.copy(customized = true) } }; val before = tasks(linked)
        assertEquals(emptyList(), change(e, a, b, c) { it.copy(name = "Other", venue = "Hall") }); assertEquals(before, tasks(linked)); assertEquals(3, graph.routines[linked]!!.groups[0].pool.size)
        assertEquals(listOf(linked), change(e, b, c)); assertEquals(listOf(b), graph.routines[linked]!!.groups[0].ids()); assertEquals(listOf(a), graph.routines[free]!!.groups[0].ids())
        assertEquals(before.filter { it.date == DAY }, tasks(linked).filter { it.date == DAY }); assertTrue(edited.id in tasks(linked).map { it.id })
        assertTrue(tasks(linked).filter { it.date > DAY && it.id != edited.id }.all { it.itemId == b })
        // Without any piece left it waits, still on the performance.
        change(e, c); assertEquals(e to 0, graph.routines[linked]!!.groups[0].let { it.eventId to it.pool.size })
    }
    @Test fun `a routine follows the sections of a piece in a programme`() {
        val a = piece("One", "A", "B", "C"); val b = piece("Two"); val (s1, s2, s3) = graph.library.sectionIds(a); val e = event(a, b); fun only(vararg sections: Int) = graph.performances.save(graph.performances[e]!!, listOf(a, b), mapOf(a to sections.toList())).routines
        val linked = routine(on(e, whole(a), whole(b))); val free = routine(StudyGroup("g", "G", listOf(whole(a)))); fun pool(id: Int) = graph.routines[id]!!.groups[0].pool
        assertEquals(listOf(linked), only(s1, s2)); assertEquals(listOf(part(s1), part(s2), whole(b)), pool(linked)); assertEquals(listOf(whole(a)), pool(free)); assertEquals(emptyList(), only(s1, s2))
        assertEquals(listOf(linked), only(s2, s3)); assertEquals(listOf(part(s2), whole(b)), pool(linked)); assertEquals(emptyList(), only()); assertEquals(listOf(part(s2), whole(b)), pool(linked))
        // A new group starts with them, and so does what is picked at once from the programme or added from its page.
        only(s1, s3); listOf(linked, free).forEach { graph.routines.removeRoutine(it) }; val form = form(e); assertEquals(listOf(part(s1), part(s3), whole(b)), form.groups[0].pool); val picker = form.picker(form.groups[0].id); picker.kind = PoolPicker.PROGRAMME
        form.pick(listOf(whole(a)), true); picker.pickShown(false); assertTrue(form.groups[0].pool.isEmpty()); picker.pickShown(true); assertEquals(setOf(part(s1), part(s3), whole(b)), form.groups[0].pool.toSet())
        val id = routine(on(e, whole(b))); val model = graph.performanceModels.event(e); val (routine, group) = model.groupsFor(graph.library[a]!!).single(); assertTrue(model.add(graph.library[a]!!, routine, group)); assertEquals(listOf(whole(b), part(s1), part(s3)), pool(id))
    }
    @Test fun `the date of a performance moves both ways`() {
        val a = piece("One"); val e = event(a, date = shiftDay(DAY, 10)); val reaching = routine(on(e, whole(a)), perDay = 1, weeks = 2); val short = routine(on(e, whole(a)), perDay = 1, weeks = 1)
        assertEquals(setOf(reaching, short), change(e, a) { it.copy(date = shiftDay(DAY, 3)) }.toSet()); assertEquals(shiftDay(DAY, 2), last(reaching, a)); assertEquals(2, graph.routines[reaching]!!.weeksAhead)
        change(e, a) { it.copy(date = shiftDay(DAY, 20)) }; assertEquals(3, graph.routines[reaching]!!.weeksAhead); assertEquals(3, graph.routines[short]!!.weeksAhead)
        val ended = routine(on(e, whole(a)), perDay = 1, weeks = 1); change(e, a) { it.copy(date = shiftDay(DAY, 700)) }; assertEquals(48, graph.routines[reaching]!!.weeksAhead); assertEquals(1, graph.routines[ended]!!.weeksAhead)
    }

    @Test fun `each routine keeps or gives up the materials of a performance deleted`() {
        val a = piece("One", "A"); val b = piece("Two"); val e = event(a, date = shiftDay(DAY, 5)); val s = graph.library.sectionIds(a)[0]
        val goesOn = routine(on(e, whole(a)), perDay = 1, weeks = 2); val mixed = routine(on(e, part(s), whole(b)), perDay = 1); val free = StudyGroup("h", "H", listOf(whole(a))); val partly = routine(on(e, whole(a)), free, perDay = 1); val emptied = routine(on(e, whole(a)), perDay = 1)
        val model = graph.performanceModels.removal(graph.performances[e]!!); assertEquals(listOf(goesOn, mixed, partly, emptied), model.following.map { it.id })
        assertEquals(emptyList(), model.ending); model.following.drop(1).forEach { model.giveUp(it, true) }; assertEquals(listOf(emptied), model.ending.map { it.id })
        assertTrue(model.remove()); assertNull(graph.performances[e]); assertTrue(graph.performances.programmeIds(e).isEmpty())
        assertEquals(StudyGroup("g", "g", listOf(whole(a))), graph.routines.active(goesOn)!!.groups.single()); assertEquals(shiftDay(DAY, 13), last(goesOn, a))
        assertEquals(StudyGroup("g", "g", listOf(whole(b))), graph.routines.active(mixed)!!.groups.single())
        graph.routines.active(partly)!!.let { r -> assertEquals(listOf(free), r.groups); assertTrue(r.matrix.values.all { it.keys == setOf("h") }) }
        assertNull(graph.routines.active(emptied)); assertTrue(tasks(emptied).isEmpty()); assertNull(graph.library[a]!!.deletedAt)
        // Nor does a deleted routine name it: the backup comes back.
        Bench().graph.backup.import(graph.backup.export())
    }
    @Test fun `deleting a performance already past starts its groups again`() {
        val a = piece("One"); val e = event(a, date = shiftDay(DAY, 3)); val id = routine(on(e, whole(a)), perDay = 1, weeks = 3); assertEquals(shiftDay(DAY, 2), last(id, a))
        bench.on(shiftDay(DAY, 5)); val model = graph.performanceModels.removal(graph.performances[e]!!); assertTrue(model.restarts(model.following.single())); model.remove()
        assertEquals(shiftDay(DAY, 6), tasks(id).first { it.date > shiftDay(DAY, 2) }.date)
    }
    @Test fun `a performance and its routines change together or not at all`() {
        val a = piece("One"); val b = piece("Two"); val e = event(a, b); routine(on(e, whole(a), whole(b)), perDay = 1); routine(on(e, whole(a), whole(b)), perDay = 1)
        val before = graph.backup.export().substringAfter("data"); val draw = bench.random; var left = 8; // the second routine fails
         bench.random = { if (--left < 0) error("Out of draws") else draw() }
        assertFalse(graph.performanceModels.removal(graph.performances[e]!!).remove()); assertEquals(before, graph.backup.export().substringAfter("data"))
    }

    @Test fun `the groups of a performance start with what nothing else studies`() {
        val sections = piece("One", "A", "B"); val inside = piece("Two"); val plain = piece("Three"); val scales = piece("Scales"); val sooner = piece("Four")
        val theory = graph.library.saveItem(LibraryItem(subjectId = graph.subjects.createSubject("Harmony", SubjectType.theory), kind = LibraryKind.theory, title = "Cadences", createdAt = 0))
        val book = graph.library.saveCollection(Collection(kind = CollectionKind.collection, name = "Book", createdAt = 0, updatedAt = 0)); graph.library.addToCollection(book, listOf(inside))
        routine(StudyGroup("g", "Daily", listOf(whole(scales)))); routine(on(event(sooner, date = shiftDay(DAY, 5)), whole(sooner)))
        val e = event(sections, inside, plain, scales, sooner, theory); val form = form(e)
        assertEquals("Concert", form.name); assertEquals(subject, form.subjectId); assertEquals(StudyAdaptivity.balanced, form.adaptivity); assertEquals(4, form.weeks); assertEquals("Concert", form.groups.single().name)
        assertEquals(listOf(sections, inside, plain, sooner), form.groups[0].ids())
        val first = form.groups[0].copy(pool = listOf(part(graph.library.sectionIds(sections)[0]), StudyPoolEntry(PoolType.collection, book))); form.patch(first); form.addGroup(e)
        assertEquals(listOf(plain, sooner), form.groups[1].ids()); assertEquals("", form.groups[1].name); assertEquals(first, form.groups[0])
        form.addGroup(e); assertTrue(form.groups[2].pool.isEmpty()); assertEquals(1, form.noGroups.size); assertTrue(form.noMaterials.isEmpty()); assertEquals(listOf(e), form.followed.map { it.id })
        // An empty group on a performance is saved, one on none is not.
        form.groups.drop(1).forEach { form.patch(it.copy(name = it.id.take(5))) }; form.toggle(1, true); assertTrue(form.warnings.isEmpty()); assertTrue(form.save())
        form(null).let { it.addGroup(); assertEquals(2, it.noMaterials.size) }
    }
    @Test fun `the materials say which are in the programme and in other routines`() {
        val a = piece("One"); val b = piece("Two"); val e = event(a); routine(StudyGroup("g", "G", listOf(whole(a)))) { it.copy(name = "Daily") }; val form = form(e); val picker = form.picker(form.groups[0].id)
        assertTrue(PoolPicker.PROGRAMME in picker.kinds); picker.kind = PoolPicker.PROGRAMME; assertEquals(listOf(a), picker.shown.map { it.item?.id }); assertEquals("Daily", picker.elsewhere(picker.shown[0]))
        picker.kind = PoolPicker.ALL; assertEquals("", picker.elsewhere(picker.shown.first { it.item?.id == b })); assertFalse(PoolPicker.PROGRAMME in form(null).let { it.picker(it.groups[0].id) }.kinds)
    }
    @Test fun `the page of a performance adds what no routine studies`() {
        val a = piece("One"); val b = piece("Two"); val e = event(a, b); val model = graph.performanceModels.event(e); assertTrue(model.groupsFor(graph.library[b]!!).isEmpty())
        val id = routine(on(e, whole(a)), perDay = 1) { it.copy(name = "Exam") }; assertEquals(listOf("Exam"), model.studies(graph.library[a]!!)); assertEquals(emptyList(), model.studies(graph.library[b]!!))
        val (routine, group) = model.groupsFor(graph.library[b]!!).single(); assertTrue(model.add(graph.library[b]!!, routine, group)); assertEquals(listOf(a, b), graph.routines[id]!!.groups[0].ids()); assertEquals(e, graph.routines[id]!!.groups[0].eventId)
        val form = graph.performanceModels.form(e)!!; form.include(graph.library[piece("Three")]!!, true); form.include(graph.library[a]!!, false); assertTrue(form.save())
        graph.feedback.toasts.last().let { assertEquals("Updated · Routines updated: Exam" to "What you added does not join your routines by itself. Add it by hand: Three", it.over to it.text) }
    }
    @Test fun `what is added to a programme is told when no routine takes it in`() {
        val a = piece("One", "A", "B", "C"); val b = piece("Two"); val c = piece("Three", "D", "E"); val (s1, s2, s3) = graph.library.sectionIds(a); val e = event(a, b); val item = { id: Int -> graph.library[id]!! }
        fun told(event: Int = e, edit: EventForm.() -> Unit): String? { val form = graph.performanceModels.form(event)!!; form.edit(); assertTrue(form.save()); return graph.feedback.toasts.last().let { if (it.over == null) null else it.text.substringAfter("by hand: ") } }
        assertNull(told { pickSections(a, listOf(s1)) }, "there is no routine yet"); routine(on(e, part(s1), whole(b))); assertNull(told { draft = draft.copy(venue = "Hall"); move(1, 0) })
        // A section more of a piece that a routine studies already, and then all of them; one taken away is not told.
        assertEquals("One · B", told { pickSections(a, listOf(s1, s2)) }); assertEquals("One · C", told { pickSections(a, emptyList()) }); assertNull(told { pickSections(a, listOf(s1, s3)) })
        assertEquals("Three", told { include(item(c), true) }); assertEquals("One · B; Four; Five; …", told { pickSections(a, emptyList()); listOf("Four", "Five", "Six").forEach { include(item(piece(it)), true) } })
        // Of what is drawn only the sections it is drawn from count; those a routine has, in part or whole, are not told.
        assertNull(told { draw(null).run { name = "Studies"; pick(listOf(a), true); pickSections(a, listOf(s1)); save() } }); assertEquals("One · B", told { draw(draft.draws!![0]).run { pickSections(a, listOf(s1, s2)); save() } })
        routine(StudyGroup("g", "G", listOf(whole(a)))); assertNull(told { draw(draft.draws!![0]).run { pickSections(a, emptyList()); save() } })
        // Nothing is left to study for one of today; a new one only says how many are in no routine.
        assertNull(told(event(b, date = DAY)) { include(item(c), true) }); assertNull(told(0) { draft = draft.copy(name = "New", date = concert); include(item(c), true) }); assertEquals("Added · 1 piece is in no routine", graph.feedback.toasts.last().text)
    }
    @Test fun `performances switched off leave the routines as they are`() {
        val a = piece("One"); val e = event(a, date = shiftDay(DAY, 5)); val id = routine(on(e, whole(a)), on(e, id = "h"), perDay = 1, weeks = 2); val before = tasks(id)
        graph.settingsModels.change { it.show(Feature.performances, false) }; graph.routines.extendSchedule(); assertEquals(before, tasks(id)); val form = form(null, id)
        assertFalse(form.showsEvents); assertTrue(form.followed.isEmpty()); assertFalse(PoolPicker.PROGRAMME in form.picker("g").kinds); assertEquals(shiftDay(DAY, 4), form.until(form.groups[0])); assertTrue(form.valid)
        form.name = "Mine"; assertTrue(form.save()); assertEquals(listOf<Int?>(e, e), graph.routines[id]!!.groups.map { it.eventId }); assertEquals(before.map { it.date }, tasks(id).map { it.date })
        form(null, id).let { it.patch(it.groups[0].copy(eventId = null)); it.remove("h"); assertTrue(it.save()) }; assertEquals(shiftDay(DAY, 13), last(id, a))
    }

    @Test fun `every kind of material is in a programme, and only pieces and studies in the repertoire`() {
        val all = LibraryKind.entries.map { kind -> graph.library.saveItem(LibraryItem(subjectId = subject, kind = kind, title = "$kind", createdAt = 0)) }; val e = event(*all.toIntArray())
        val id = routine(on(e, whole(all[0]))); val copy = Bench().apply { graph.backup.import(bench.graph.backup.export()) }.graph; assertEquals(all, copy.performances.programmeIds(e)); assertEquals(e, copy.routines[id]!!.groups[0].eventId)
        all.drop(2).forEach { assertFailsWith<Refused> { graph.library.setInRepertoire(it, true) } }; all.take(2).forEach { graph.library.setInRepertoire(it, true) }
        val broken = graph.backup.export().replace("\"eventId\":$e", "\"eventId\":999").replace("\"eventId\":999,\"itemId\"", "\"eventId\":$e,\"itemId\""); assertTrue("999" in broken)
        assertEquals("Invalid backup reference: routine performance", assertFailsWith<IllegalArgumentException> { Bench().graph.backup.import(broken) }.message)
        // A theory material has no tempo to show, and is complete by confidence alone.
        graph.log.logSession(SessionTarget(subjectId = subject, itemId = all.last(), title = "theory"), SessionInput(DAY, listOf(SegmentMark(bpm = 60, noteVal = NoteVal.quarter, confidence = 5))))
        graph.library.evidenceOf(graph.library[all.last()]!!).let { assertNull(it.standing.attained); assertTrue(it.standing.complete); assertTrue(it.best.isEmpty()) }
    }
}
