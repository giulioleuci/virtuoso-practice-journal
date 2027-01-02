package com.virtuoso.practicejournal.feature.settings.data

import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.Journal
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.data.migrations.BACKUP_VERSION
import com.virtuoso.practicejournal.core.data.migrations.upToDate
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Entry
import com.virtuoso.practicejournal.core.domain.MAESTRO_NAME
import com.virtuoso.practicejournal.core.domain.OwnerKind
import com.virtuoso.practicejournal.core.domain.PITCH_RANGE
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collectionLink
import com.virtuoso.practicejournal.core.domain.dayOf
import com.virtuoso.practicejournal.core.domain.dayOfWeek
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.isDay
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.libraryItem
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.pauses
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.preset
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.domain.session
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.skips
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.domain.trimmed
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.on
import com.virtuoso.practicejournal.feature.planning.domain.ref
import com.virtuoso.practicejournal.feature.planning.domain.scheduleWindowEnd
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.settings.domain.Sample
import kotlin.math.max
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

private val SUPPORTED_VERSIONS = 4..BACKUP_VERSION
/** Clips named by a restored backup, and how many of them are on this device. */
data class ImportSummary(val recordings: Int, val available: Int)

/** The whole journal as a file, out and in: the one feature that knows every table. */
class Backup(private val journal: Journal, private val clips: ClipStore, private val clock: Clock) {
    /** Every record, as one JSON file. Recordings travel as metadata only. */
    fun export(): String = journal.db.tables.joinToString(",", """{"version":$BACKUP_VERSION,"exportedAt":${clock.now()},"data":{"profile":[${journal.profile.value?.let { json.encodeToString(it) }.orEmpty()}],""", "}}") { "\"${it.name}\":${it.export()}" }

    /** Replaces every record with the ones of a backup. The whole file is checked first: anything wrong in it throws and changes nothing. */
    fun import(text: String): ImportSummary {
        val file = json.decodeFromString<BackupFile>(text)
        require(file.version in SUPPORTED_VERSIONS) { "Unsupported backup version: ${file.version}" }
        (file.data.keys - journal.db.tables.map { it.name }.toSet() - "profile").firstOrNull()?.let { throw IllegalArgumentException("Unknown backup table: $it") }
        val rows = Rows(file, journal, clock.today())
        rows.check()
        journal.db.transaction {
            journal.db.clear()
            rows.profile?.let { journal.profile.value = it }
            rows.saves.forEach { it() }
            pruneSchedule(clock.today())
        }
        return ImportSummary(rows.recordings.size, rows.recordings.count { clips.file(it.uid).exists() })
    }
    /** Whether nothing but the subjects would be lost. */
    val isEmpty get() = journal.db.tables.all { it.name == journal.subjects.name || it.name == journal.techniques.name || it.count() == 0 }
    /** Replaces everything with an example journal, recordings included. */
    fun loadSample(sample: Sample) { import(shiftBackup(text("samples/$sample.json"), clock.today())); clips.clear() }
    /** Erases every record and recording. */
    fun wipe() { journal.db.clear(); clips.clear() }

    /** Deletes untouched routine and series rows written beyond the rolling window (data from before it existed) and stamps `materializedUntil` on every series, so the top-up at launch continues from the window. */
    private fun pruneSchedule(today: String) {
        val all = journal.tasks.rows(); val routines = journal.studyRoutines.rows(); val series = journal.series.rows()
        val starts = routines.associate { TempoOwner(OwnerKind.routine, it.id) to it.startDate } + series.associate { TempoOwner(OwnerKind.recurrence, it.id) to it.rule.startDate }
        val used = journal.sessions.ints("taskId") + journal.assignments.rows().flatMap { it.taskIds }
        val gone = all.filter { t ->
            val start = starts[t.tempoOwner]
            start != null && t.date > scheduleWindowEnd(start, today) && !t.done && t.skipped != true && t.customized != true && t.executionNotes.isNullOrEmpty() && t.id !in used
        }.map { it.id }.toSet()
        journal.tasks.deleteAll(gone.toList())
        journal.studyRoutines.putAll(routines.map { it.copy(materializedUntil = scheduleWindowEnd(it.startDate, today)) })
        journal.series.putAll(series.map { own ->
            val end = scheduleWindowEnd(own.rule.startDate, today)
            // Protected rows past the window must not move the stamp, or the gap before them would never be filled.
            own.copy(materializedUntil = all.filter { it.id !in gone && it.active && it.seriesId == own.id && it.date <= end }.maxOfOrNull { it.date } ?: end)
        })
    }
}

@Serializable private class BackupFile(val version: Int? = null, val exportedAt: Long? = null, val data: Map<String, List<JsonObject>>)

private class Rows(file: BackupFile, journal: Journal, today: String) {
    /** The records as this version has them. */
    private val data = file.data.upToDate(file.version!!, today)
    val saves = mutableListOf<() -> Unit>()
    private fun <T : Row<T>> Table<T>.parsed(clean: (T) -> T = { it }): List<T> {
        val rows = parse(data[name].orEmpty()).map(clean); val ids = rows.map { it.id }.filter { it != 0 || name != "recordings" }
        require(ids.all { it > 0 } && ids.distinct().size == ids.size) { "Missing or duplicate $name ID" }
        saves += { addAll(rows) }
        return rows
    }
    val profile = data["profile"]?.firstOrNull()?.let { json.decodeFromJsonElement<Profile>(it) }
    val subjects = journal.subjects.parsed { if (it.type.aspects.isNotEmpty() && it.layers == null) it.copy(layers = it.type.aspects) else it }
    val techniques = journal.techniques.parsed()
    val library = journal.library.parsed { it.trimmed() }
    val segments = journal.segments.parsed { it.trimmed() }
    private val sections = segments.associateBy { it.id }
    val collections = journal.collections.parsed { it.trimmed() }
    val links = journal.collectionItems.parsed()
    // Earlier versions could plan the same row twice, in tasks combining several pieces.
    val tasks = journal.tasks.parsed { t -> t.copy(plan = t.plan.distinctBy { it.key }) }
    val series = journal.series.parsed { s -> s.copy(plan = s.plan.distinctBy { it.key }) }
    /** What both plan. */
    private val planned = tasks + series.map { it.on(it.rule.startDate) }
    val sessions = journal.sessions.parsed { it.withMarks(it.marks) }
    val recordings = journal.recordings.parsed()
    val questions = journal.helpRequests.parsed()
    // Until 0.4.0 a section deleted from under a routine stayed in its pool, drawing nothing.
    val routines = journal.studyRoutines.parsed { r -> r.copy(groups = r.groups.map { g -> g.copy(pool = g.pool.filter { e -> e.type != PoolType.segment || e.ref.members.all { it in sections } }) }) }
    val progressions = journal.tempoProgressions.parsed()
    val programme = journal.performanceItems.parsed()
    // A draw may still name a material deleted since.
    val events = journal.performances.parsed { e -> e.copy(draws = e.draws?.map { d -> d.copy(from = d.from.filter { p -> programme.any { it.eventId == e.id && it.itemId == p.item } }) }) }
    val teachers = journal.recurrences.parsed()
    val lessons = journal.lessons.parsed()
    // One that was deleted leaves its number to a series made later.
    val homework = journal.assignments.parsed { a -> a.copy(seriesIds = a.seriesIds?.filter { id -> series.any { it.id == id } }) }

    fun check() {
        requireValid(problems {
            profile?.let { p -> each("metronomePresets", p.metronomePresets) { preset(it) }; each("tunerPresets", p.tunerPresets) { text(it.name, 60, "name"); range(it.hz, PITCH_RANGE, "hz") }; skips(p); check(p.maestroName.let { it == null || it.isNotBlank() && it.length <= MAESTRO_NAME && it.none(Char::isISOControl) }, "maestroName") }
            each("subjects", subjects) { text(it.name, 1000, "name"); methods(it.practiceModifiers, "practiceModifiers") }
            each("techniques", techniques) { text(it.name, 1000, "name") }
            each("library", library) { libraryItem(it) }; each("segments", segments) { segment(it) }; each("collections", collections) { collection(it) }; each("collectionItems", links) { collectionLink(it) }
            each("tasks", tasks) { task(it) }
            each("series", series) { s -> task(s.on(s.rule.startDate)); skips(s); tempoRule(s.tempoRule); positive(s.tempoRuleRevision, "tempoRuleRevision"); check(isDay(s.rule.startDate) && (s.rule.excluded.orEmpty() + s.rule.included.orEmpty() + listOfNotNull(s.rule.once, s.rule.finished)).all(::isDay), "rule"); pauses(s.rule.pauses) }
            each("sessions", sessions) { s -> check(isDay(s.date), "date"); session(null, s.marks, s.durationMs, s.nextFocus); each("snapshot", s.snapshot?.segments) { check(it.id.toIntOrNull() != null, "id"); check((it.barStart == null) == (it.barEnd == null) && (it.barStart ?: 0) >= 0 && (it.barStart ?: 0) <= (it.barEnd ?: 0), "bars") } }
            each("recordings", recordings) { r -> check(runCatching { java.util.UUID.fromString(r.uid) }.isSuccess, "uid"); check(isDay(r.date), "date"); max(r.title, 160, "title"); check(r.mimeType.startsWith("audio/"), "mimeType"); check(r.durationMs >= 0, "durationMs") }
            each("studyRoutines", routines) { r -> each("groups", r.groups) { group(it) }; check(isDay(r.startDate), "startDate"); check(r.weeksAhead >= 1, "weeksAhead"); check(r.matrix.keys.all { it.singleOrNull() in '0'..'6' }, "matrix"); check(r.exceptions.orEmpty().all { isDay(it.date) }, "exceptions"); pauses(r.pauses); skips(r); tempoRule(r.tempoRule); positive(r.tempoRuleRevision, "tempoRuleRevision") }
            each("tempoProgressions", progressions) { progression(it) }
            // Only what the app could not open: lessons outlive their teacher.
            each("recurrences", teachers) { r -> check(isDay(r.startDate), "startDate"); each("schedules", r.schedules) { check(it.dayOfWeek in 0..6, "dayOfWeek") } }; each("lessons", lessons) { check(isDay(it.date), "date") }
            each("performances", events) { e -> text(e.name, 1000, "name"); check(isDay(e.date), "date"); each("draws", e.draws) { text(it.name, 80, "name"); positive(it.count, "count") } }
        })
        checkLibrary(); checkPractice(); checkRoutines(); checkProgressions()
    }

    // Every id one record holds must name a record it can belong with.
    private fun refer(valid: Boolean, name: String) = require(valid) { "Invalid backup reference: $name" }
    private val subjectIds = subjects.map { it.id }.toSet(); private val items = library.associateBy { it.id }
    private val collectionIds = collections.map { it.id }.toSet(); private val techniqueIds = techniques.map { it.id }.toSet(); private val eventIds = events.map { it.id }.toSet()
    private fun itemOf(segmentId: Int?) = sections[segmentId]?.itemId
    // Not that it is of the same subject: a material can move to another one, and what was planned and logged stays.
    private fun checkTechniques(ids: List<Int>?) = ids?.forEach { refer(it in techniqueIds, "technique $it") }
    private fun <T> unique(rows: List<T>, name: String, key: (T) -> Any) = refer(rows.distinctBy(key).size == rows.size, "duplicate $name")

    private fun checkLibrary() {
        techniques.forEach { refer(it.subjectId in subjectIds, "technique subject") }
        for (item in library) { refer(item.subjectId in subjectIds, "material subject"); refer(item.inRepertoire != true || item.kind.performable, "repertoire material"); checkTechniques(item.techniqueIds) }
        for (s in segments) { refer(s.itemId in items, "segment material"); checkTechniques(s.techniqueIds) }
        collections.forEach { refer(it.defaultSubjectId == null || it.defaultSubjectId in subjectIds, "collection subject") }
        links.forEach { refer(it.itemId in items && it.collectionId in collectionIds, "membership") }; unique(links, "membership") { it.collectionId to it.itemId }
        programme.forEach { refer(it.itemId in items && it.eventId in eventIds, "programme material"); refer(it.segmentIds.orEmpty().all { s -> itemOf(s) == it.itemId }, "programme section") }; unique(programme, "programme item") { it.eventId to it.itemId }
        for (d in events.flatMap { it.draws.orEmpty() }) { d.from.forEach { p -> refer(p.sections.all { itemOf(it) == p.item }, "drawn section") }; unique(d.from, "drawn material") { it.item } }
        events.forEach { refer(it.subjectId == null || it.subjectId in subjectIds, "performance subject") }
    }

    private fun checkTarget(subjectId: Int?, itemId: Int?, collectionId: Int?, linkType: TaskLinkType?, entries: List<Entry>) {
        refer(subjectId == null || subjectId in subjectIds, "subject"); refer(itemId == null || itemId in items, "material")
        refer(collectionId == null || collectionId in collectionIds && itemId == null && entries.all { it.segmentId == null }, "collection target")
        refer(when (linkType) { null -> true; TaskLinkType.item -> itemId != null; TaskLinkType.collection -> collectionId != null; TaskLinkType.free -> itemId == null && collectionId == null }, "$linkType target")
        for (entry in entries) {
            for (id in entry.members) refer(id in sections && (itemId == null || itemOf(id) == itemId), "segment $id")
            refer(entry.members.map(::itemOf).distinct().size <= 1, "grouped sections of one item"); checkTechniques(entry.techniques)
        }
    }
    private fun checkPractice() {
        val taskIds = tasks.map { it.id }.toSet(); val byId = sessions.associateBy { it.id }
        planned.forEach { checkTarget(it.subjectId, it.itemId, it.collectionId, it.linkType, it.plan) }
        for (s in sessions) {
            checkTarget(s.subjectId, s.itemId, s.collectionId, s.linkType, s.marks); refer(s.marks.all { it.itemId == null || it.itemId in items }, "material of a result"); refer(s.taskId == null || s.taskId in taskIds, "session task")
            for (id in s.notStudied.orEmpty() + s.snapshot?.segments.orEmpty().map { it.id.toInt() }) refer(id in sections && (s.itemId == null || itemOf(id) == s.itemId), "session segment")
        }
        unique(recordings, "recording UID") { it.uid }
        for (r in recordings) { val s = byId[r.sessionId]; refer(s != null && (r.segmentId == null || r.segmentId in sections && (s.itemId == null || itemOf(r.segmentId) == s.itemId)), "recording"); refer(r.itemId == null || r.itemId in items, "recording material") }
        for (h in homework) h.about.orEmpty().let { about -> about.forEach { p -> refer(p.item in items && p.sections.all { itemOf(it) == p.item }, "homework material") }; unique(about, "homework material") { it.item } }
        questions.forEach { refer(it.subjectId == null || it.subjectId in subjectIds, "question subject"); refer(it.segmentId == null || it.itemId != null && itemOf(it.segmentId) == it.itemId, "question section") }
    }

    private fun checkRoutines() = routines.forEach { routine ->
        refer(routine.subjectId in subjectIds, "routine subject"); refer(routine.groups.all { it.eventId == null || it.eventId in eventIds }, "routine performance")
        for (entry in routine.groups.flatMap { it.pool }) {
            refer(when (entry.type) {
                PoolType.item -> entry.id in items
                PoolType.segment -> entry.ref.members.all { itemOf(it) == itemOf(entry.id) }
                PoolType.collection -> entry.id in collectionIds
            }, "routine ${entry.type}")
            for (r in entry.repetitions.orEmpty()) refer(if (entry.type == PoolType.segment) r.segmentId == entry.id else r.segmentId == null || entry.type == PoolType.item && itemOf(r.segmentId) == entry.id, "routine repetition section")
        }
    }

    private fun checkProgressions() {
        val seriesById = series.associateBy { it.id }; val routineById = routines.associateBy { it.id }; val byId = progressions.associateBy { it.id }
        for (p in progressions) {
            val revision = if (p.owner.kind == OwnerKind.routine) routineById[p.owner.id]?.let { it.tempoRuleRevision ?: 0 } else seriesById[p.owner.id]?.let { it.tempoRuleRevision ?: 0 }
            refer(revision != null && p.ruleRevision <= revision, "progression owner/revision"); refer(p.context.itemId in items, "progression material")
            refer(p.context.members.all { itemOf(it) == p.context.itemId }, "progression section"); checkTechniques(p.context.techniques)
            refer(p.contextKey == p.context.contextKey, "progression context key")
        }
        unique(progressions, "progression context") { it.owner to it.contextKey }
        fun checkEntries(itemId: Int?, entries: List<Entry>, task: Task? = null) = entries.forEach { entry -> entry.progression?.let { ref ->
            val state = byId[ref.id]
            refer(state != null && (task == null || task.tempoOwner == state.owner) && ref.cycle <= state.cycle && (if (entry.segmentId == null) itemId else itemOf(entry.segmentId)) == state.context.itemId && entry.key == state.context.key, "progression reference")
        } }
        planned.forEach { checkEntries(it.itemId, it.plan, it) }
        tasks.forEach { refer(it.seriesId == null || it.seriesId in seriesById, "series of a task") }; series.forEach { refer(it.tempoRule == null || it.tempoRuleRevision != null, "rule of a series") }
        sessions.forEach { checkEntries(it.itemId, it.marks) }
    }
}

/** A backup moved in time so that the day it was made becomes `today`: every day, moment and weekday-keyed rule turns with it. */
fun shiftBackup(text: String, today: String): String {
    val file = json.parseToJsonElement(text).jsonObject
    val delta = daysBetween(dayOf(file.getValue("exportedAt").jsonPrimitive.long), today)
    fun week(day: JsonElement) = JsonPrimitive((day.jsonPrimitive.int + delta).mod(7))
    fun move(value: JsonElement, name: String): JsonElement = when {
        value is JsonObject && name == "matrix" -> JsonObject(value.entries.associate { "${week(JsonPrimitive(it.key))}" to it.value })
        value is JsonObject -> JsonObject(value.mapValues { move(it.value, it.key) })
        value is JsonArray && name == "reminderDays" -> JsonArray(value.map(::week))
        value is JsonArray -> JsonArray(value.map { move(it, "") })
        name == "dayOfWeek" -> week(value)
        name.endsWith("At") && value is JsonPrimitive && !value.isString -> JsonPrimitive(value.long + delta * 86_400_000L)
        value is JsonPrimitive && value.isString && isDay(value.content) -> JsonPrimitive(shiftDay(value.content, delta))
        else -> value
    }
    return "${move(file, "")}"
}
