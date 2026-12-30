package com.virtuoso.practicejournal.feature.settings.data

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.data.migrations.BACKUP_VERSION
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.StepKind
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.TempoContext
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.TempoStep
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.marksFromPlan
import com.virtuoso.practicejournal.feature.lessons.domain.lessonsOn
import com.virtuoso.practicejournal.feature.planning.domain.TempoChangeRequest
import com.virtuoso.practicejournal.feature.planning.domain.repeated
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.feature.settings.domain.Sample
import com.virtuoso.practicejournal.fixture
import com.virtuoso.practicejournal.graph
import java.util.zip.GZIPInputStream
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.*
import org.junit.Test

class BackupTest {
    private fun db() = Bench()
    private fun edited(at: JsonElement, path: List<JsonPrimitive>, value: JsonElement?): JsonElement {
        val key = path[0]; val rest = path.drop(1)
        return if (at is JsonArray) JsonArray(at.flatMapIndexed { i, x -> if (i != key.int) listOf(x) else if (rest.isEmpty()) listOfNotNull(value) else listOf(edited(x, rest, value)) })
        else JsonObject(at.jsonObject.mapNotNull { (k, x) -> if (k != key.content) k to x else if (rest.isEmpty()) value?.let { k to it } else k to edited(x, rest, value) }.toMap())
    }
    private fun JsonElement.fileText(version: Int = 6) = """{"version":$version,"exportedAt":1,"data":$this}"""
    private val recorded = json.parseToJsonElement(GZIPInputStream(javaClass.getResourceAsStream("/validation.json.gz")!!).bufferedReader().readText()).jsonObject
    private val base = recorded.getValue("base")

    @Test fun `a damaged backup is refused whenever the TypeScript app refused it`() {
        val db = db()
        db.graph.backup.import(base.fileText())
        val accepted = recorded.getValue("cases").jsonArray.map { it.jsonArray }.filter { !it[3].jsonPrimitive.boolean }.mapNotNull { (path, value, absent) ->
            // A missing field takes its default, a row planned twice is read once, the only profile needs no id, and a pool lets go of a section that is not there.
            if (absent.jsonPrimitive.boolean || value == JsonObject(emptyMap()) || "$path" in listOf("""["tasks",0,"plan"]""", """["profile",0,"id"]""", """["studyRoutines",0,"groups",0,"pool",1,"id"]""")) return@mapNotNull null
            try { db.graph.backup.import(edited(base, path.jsonArray.map { it.jsonPrimitive }, value).fileText()); "$path = ${"$value".take(20)}" } catch (_: Exception) { null }
        }
        // An id written by early versions; and what improved, now part of a text with more room.
        assertEquals(listOf("""["sessions",0,"improved"] = "zzzzzzzzzzzzzzzzzzz""", """["sessions",0,"improved"] = 5""", """["recordings",0,"id"] = 0"""), accepted)
        // Whatever was refused, the last good data is still there.
        assertEquals(1, db.journal.library.count())
    }
    @Test fun `every plausible value the TypeScript app accepted still is`() {
        val refused = recorded.getValue("cases").jsonArray.map { it.jsonArray }.filter { it[3].jsonPrimitive.boolean && !it[2].jsonPrimitive.boolean }.mapNotNull { (path, value) ->
            try { db().graph.backup.import(edited(base, path.jsonArray.map { it.jsonPrimitive }, value).fileText()); null } catch (e: Exception) { e.message }
        }
        // Rows are typed here: text in place of a number, unknown choices, impossible dates and names without end are refused.
        assertEquals(emptyList(), refused.filterNot { m -> listOf("Failed to parse", "does not contain element", "should be quoted", "serialized body", "could not be parsed", "Invalid value", "are required", "characters").any { it in m } })
    }

    @Test fun `older versions import and unknown ones do not`() {
        for (version in 4..BACKUP_VERSION) db().graph.backup.import(base.fileText(version))
        for (version in listOf(1, 3, BACKUP_VERSION + 1)) assertFailsWith<IllegalArgumentException> { db().graph.backup.import(base.fileText(version)) }
        for (text in listOf("", "not json", "{}", """{"version":6,"data":{"nonsense":[]}}""")) assertFailsWith<IllegalArgumentException> { db().graph.backup.import(text) }
        val theory = db().apply { graph.backup.import("""{"version":4,"data":{"subjects":[{"id":1,"name":"Harmony","type":"theory","layers":[],"createdAt":1}]}}""") }
        assertEquals(SubjectType.theory.aspects, theory.journal.subjects[1]!!.layers)
    }

    @Test fun `what a session told in two texts is one after an import, unless the file already had one`() {
        val sessions = """{"subjects":[{"id":1,"name":"Piano","type":"instrument","createdAt":1}],"sessions":[{"id":1,"date":"2026-01-01","notes":"Slow","improved":"The bridge","marks":[],"createdAt":1}]}"""
        fun notes(version: Int) = db().apply { graph.backup.import("""{"version":$version,"data":$sessions}""") }.journal.sessions[1]!!.notes
        for (version in 4..6) assertEquals("Slow\n\nThe bridge", notes(version)); assertEquals("Slow", notes(7))
        fun reminds(version: Int) = db().apply { graph.backup.import("""{"version":$version,"data":{"profile":[{"id":"me","name":"A","lang":"en","onboarded":true,"reminderEnabled":false,"missedAlertEnabled":true}]}}""") }.journal.profile.value!!.reminderEnabled
        for (version in 4..7) assertEquals(true, reminds(version)); assertEquals(false, reminds(8), "one off in the new way stays off")
    }

    @Test fun `the questions of an older backup find their subject, and none is left out`() {
        val data = """{"subjects":[{"id":1,"name":"Piano","type":"instrument","createdAt":1}],"sessions":[{"id":1,"date":"2026-01-01","subjectId":1,"marks":[],"createdAt":1}],"helpRequests":[{"id":1,"sessionId":1,"question":"A","createdAt":1},{"id":2,"question":"B","createdAt":1},{"id":3,"subjectId":1,"question":"C","createdAt":1}]}"""
        fun subjects(version: Int) = db().apply { graph.backup.import("""{"version":$version,"data":$data}""") }.journal.helpRequests.rows().map { it.question to it.subjectId }
        for (version in listOf(4, 9)) assertEquals(listOf("A" to 1, "B" to null, "C" to 1), subjects(version)); assertEquals(listOf("A" to null, "B" to null, "C" to 1), subjects(10))
    }

    @Test fun `a session on several pieces survives a backup`() {
        val db = db().apply { graph.backup.import(base.fileText()) }
        val other = db.graph.library.saveItem(LibraryItem(subjectId = 1, kind = LibraryKind.study, title = "Other", createdAt = 0), listOf(Segment(label = "B", position = 0)))
        val plan = listOf(1, db.journal.segments.ids("{itemId} = ?", other).single()).map { SegmentEntry(it) }
        db.graph.log.logSession(SessionTarget(subjectId = 1, linkType = TaskLinkType.free, title = "Both", plan = plan), SessionInput("2026-10-18", marksFromPlan(plan).map { it.copy(confidence = 4) }))
        val copy = db().apply { graph.backup.import(db.graph.backup.export()) }
        assertEquals(db.graph.backup.export().substringAfter("data"), copy.graph.backup.export().substringAfter("data"))
    }

    /** A backup the app cannot read back is lost data: whatever can be done in the app must come back from the file. */
    private fun restores(use: Bench.(subject: Int, piece: (String) -> Int) -> Unit) {
        val db = db().apply { graph.subjects.initialize(Profile(name = "A", lang = Lang.default, onboarded = true), emptyList()) }
        val subject = db.graph.subjects.createSubject("Piano", SubjectType.instrument)
        db.use(subject) { title -> db.graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = title, createdAt = 0), listOf(Segment(label = "A", position = 0), Segment(label = "B", position = 1))) }
        db().graph.backup.import(db.graph.backup.export())
    }
    private fun Bench.routine(subject: Int, combine: Boolean, vararg pool: StudyPoolEntry) =
        graph.routines.createRoutine(StudyRoutine(subjectId = subject, groups = listOf(StudyGroup("g", "Both", pool.toList(), combine = combine)), matrix = (0..6).associate { "$it" to mapOf("g" to pool.size) }, weeksAhead = 1, repetitionCap = 9, startDate = today))

    @Test fun `long homework planned as a task survives a backup`() = restores { subject, _ ->
        val lesson = graph.lessons.ensureLesson(subject, null, today)
        graph.lessons.planHomework(graph.lessons.let { it.addAssignment(lesson, "Slowly, hands apart. ".repeat(10)); it.assignments().single() }, subject, listOf(today))
    }
    @Test fun `homework planned as a series comes back with it, and without one that was deleted`() {
        val db = db().apply { graph.subjects.initialize(Profile(name = "A", lang = Lang.default, onboarded = true), emptyList()) }; val subject = db.graph.subjects.createSubject("Piano", SubjectType.instrument)
        val homework = db.graph.lessons.run { addAssignment(ensureLesson(subject, null, db.today), "Scales") }
        repeat(2) { db.graph.lessons.createSeries(listOf(Task(date = db.today, subjectId = subject, title = "Scales").repeated(TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = db.today, occurrences = 3))), homework) }
        val (kept, gone) = db.graph.tasks.series().map { it.id }; db.graph.tasks.removeSeries(gone)
        val copy = db().apply { graph.backup.import(db.graph.backup.export()) }
        assertEquals(listOf(kept), copy.journal.assignments[homework]!!.seriesIds); assertEquals(listOf(kept), copy.graph.tasks.series().map { it.id })
    }
    @Test fun `a material deleted from under a task on several pieces survives a backup`() = restores { subject, piece ->
        val a = piece("One"); val b = piece("Two")
        routine(subject, true, StudyPoolEntry(PoolType.item, a), StudyPoolEntry(PoolType.item, b))
        graph.library.removeItem(a)
    }
    @Test fun `a studied material of a task on several pieces is only hidden`() = restores { subject, piece ->
        val a = piece("One"); val sections = graph.library.sectionIds(a) + graph.library.sectionIds(piece("Two")); val plan = sections.map { SegmentEntry(it) }
        graph.log.logSession(SessionTarget(subjectId = subject, linkType = TaskLinkType.free, title = "Both", plan = plan), SessionInput(today, marksFromPlan(plan).map { it.copy(confidence = 4) }))
        graph.library.removeItem(a)
        assertEquals("A", graph.library.section(sections[0])?.label)
    }
    @Test fun `a section deleted from under a routine survives a backup`() = restores { subject, piece ->
        val a = piece("One"); val ids = graph.library.sectionIds(a)
        graph.routines.createRoutine(StudyRoutine(subjectId = subject, groups = listOf(StudyGroup("g", "G", listOf(StudyPoolEntry(PoolType.segment, ids[1])))), matrix = emptyMap(), weeksAhead = 1, repetitionCap = 9, startDate = today))
        graph.library.saveItem(graph.library[a]!!, graph.library.sectionsOf(a).take(1))
    }
    @Test fun `a material moved to another subject survives a backup`() = restores { subject, piece ->
        val a = piece("One"); routine(subject, false, StudyPoolEntry(PoolType.item, a))
        graph.library.saveItem(graph.library[a]!!.copy(subjectId = graph.subjects.createSubject("Organ", SubjectType.instrument)))
    }
    @Test fun `a section deleted out of a group whose tempo progresses survives a backup`() = restores { subject, piece ->
        val a = piece("One"); val ids = graph.library.sectionIds(a); val rule = TempoProgressionRule(true, successes = 2, minConfidence = 4, increase = TempoStep(StepKind.fixed, 4.0, NoteVal.quarter))
        val task = graph.tasks.createSeries(Task(date = today, subjectId = subject, linkType = TaskLinkType.item, itemId = a, title = "One", plan = listOf(SegmentEntry(ids[0], listOf(ids[1])))).repeated(TaskRecurrence(RecurrenceKind.interval, everyXDays = 1, startDate = today)).copy(tempoRule = rule))
        graph.tempo.acceptTempo(graph.tempo.previewTempo(TempoChangeRequest(TempoOwner(OwnerKind.recurrence, task), TempoContext(a, ids[0], listOf(ids[1])), Tempo(60, NoteVal.quarter)))!!)
        assertTrue(graph.tasks.on(today).single().plan[0].progression != null); assertTrue(graph.tasks.series(task)!!.plan[0].progression != null)
        graph.library.saveItem(graph.library[a]!!, graph.library.sectionsOf(a).take(1))
    }

    @Test fun `lessons and routines the app could not open are refused`() {
        val db = db().apply { graph.backup.import(fixture()) }; val file = json.parseToJsonElement(db.graph.backup.export()).jsonObject.getValue("data"); val before = db.graph.backup.export().substringAfter("data")
        fun path(vararg at: Any) = at.map { if (it is Int) JsonPrimitive(it) else JsonPrimitive("$it") }
        val day = JsonPrimitive("someday")
        for ((at, value) in listOf(
            path("recurrences", 0, "schedules", 0, "dayOfWeek") to JsonPrimitive(9), path("recurrences", 0, "startDate") to day, path("lessons", 0, "date") to day,
            path("studyRoutines", 0, "startDate") to day, path("studyRoutines", 0, "weeksAhead") to JsonPrimitive(0), path("studyRoutines", 0, "matrix") to buildJsonObject { putJsonObject("Monday") { put("g", 1) } },
        )) assertFailsWith<IllegalArgumentException>("$at") { db.graph.backup.import(edited(file, at, value).fileText()) }
        assertEquals(before, db.graph.backup.export().substringAfter("data"))
    }
    @Test fun `the example journals load on today`() {
        for (sample in Sample.entries) db().apply { graph.backup.loadSample(sample) }.let { db ->
            assertTrue(db.journal.library.count() > 10 && db.journal.subjects.count() > 0)
            if (sample == Sample.piano) assertTrue(db.journal.tasks.active("{date} = ?", db.today).isNotEmpty() && db.journal.sessions.texts("date").last() <= db.today)
        }
    }

    @Test fun `the README journal opens on a day without lessons`() {
        val db = db().apply { graph.backup.import(fixture()) }
        assertEquals(emptyList(), lessonsOn(db.journal.recurrences.rows(), db.today))
        assertTrue(db.journal.tasks.active("{date} = ?", db.today).size > 5)
    }
}
