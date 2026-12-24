package com.virtuoso.practicejournal.data

import com.virtuoso.practicejournal.core.domain.Entry
import com.virtuoso.practicejournal.core.domain.OwnerKind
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
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.isDay
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.libraryItem
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.now
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.preset
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.domain.sectionRepetitions
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.domain.session
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.skips
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.domain.today
import com.virtuoso.practicejournal.core.domain.trimmed
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.planning.domain.contextKey
import com.virtuoso.practicejournal.feature.planning.domain.ref
import com.virtuoso.practicejournal.feature.planning.domain.scheduleWindowEnd
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

const val BACKUP_VERSION = 6
private val SUPPORTED_VERSIONS = 4..BACKUP_VERSION

/** Every record, as one JSON file. Recordings travel as metadata only. */
fun Db.exportBackup(): String = tables.joinToString(",", """{"version":$BACKUP_VERSION,"exportedAt":${now()},"data":{"profile":[${profile?.let { json.encodeToString(it) }.orEmpty()}],""", "}}") { "\"${it.name}\":${it.export()}" }

@Serializable private class BackupFile(val version: Int? = null, val exportedAt: Long? = null, val data: Map<String, List<JsonObject>>)

/** Clips named by a restored backup, and how many of them are on this device. */
data class ImportSummary(val recordings: Int, val available: Int)

/** Replaces every record with the ones of a backup. The whole file is checked first: anything wrong in it throws and changes nothing. */
fun Db.importBackup(text: String): ImportSummary {
    val file = json.decodeFromString<BackupFile>(text)
    require(file.version in SUPPORTED_VERSIONS) { "Unsupported backup version: ${file.version}" }
    (file.data.keys - tables.map { it.name }.toSet() - "profile").firstOrNull()?.let { throw IllegalArgumentException("Unknown backup table: $it") }
    val rows = Rows(file, this)
    rows.check()
    transaction {
        clear()
        rows.profile?.let { profile = it }
        rows.saves.forEach { it() }
        pruneSchedule(today())
    }
    return ImportSummary(rows.recordings.size, rows.recordings.count { clip(it.uid).exists() })
}

private class Rows(private val file: BackupFile, db: Db) {
    val saves = mutableListOf<() -> Unit>()
    private fun <T : Row<T>> Table<T>.parsed(clean: (T) -> T = { it }): List<T> {
        val rows = parse(file.data[name].orEmpty()).map(clean); val ids = rows.map { it.id }.filter { it != 0 || name != "recordings" }
        require(ids.all { it > 0 } && ids.distinct().size == ids.size) { "Missing or duplicate $name ID" }
        saves += { addAll(rows) }
        return rows
    }
    val profile = file.data["profile"]?.firstOrNull()?.let { json.decodeFromJsonElement<Profile>(it) }
    val subjects = db.subjects.parsed { if (it.type.aspects.isNotEmpty() && (it.layers == null || file.version == 4 && it.layers.isEmpty())) it.copy(layers = it.type.aspects) else it }
    val techniques = db.techniques.parsed()
    val library = db.library.parsed { it.trimmed() }
    val segments = db.segments.parsed { it.trimmed() }
    val collections = db.collections.parsed { it.trimmed() }
    val links = db.collectionItems.parsed()
    // Earlier versions could plan the same row twice, in tasks combining several pieces.
    val tasks = db.tasks.parsed { t -> t.copy(plan = t.plan.distinctBy { it.key }) }
    val sessions = db.sessions.parsed { it.withMarks(it.marks) }
    val recordings = db.recordings.parsed()
    val questions = db.helpRequests.parsed()
    val routines = db.studyRoutines.parsed()
    val progressions = db.tempoProgressions.parsed()
    val events = db.performances.parsed()
    val programme = db.performanceItems.parsed()
    init { for (table in listOf(db.recurrences, db.lessons, db.assignments)) table.parsed() }

    fun check() {
        requireValid(problems {
            profile?.let { p -> each("metronomePresets", p.metronomePresets) { preset(it) }; skips(p) }
            each("subjects", subjects) { text(it.name, 1000, "name"); methods(it.practiceModifiers, "practiceModifiers") }
            each("techniques", techniques) { text(it.name, 1000, "name") }
            each("library", library) { libraryItem(it) }; each("segments", segments) { segment(it) }; each("collections", collections) { collection(it) }; each("collectionItems", links) { collectionLink(it) }
            each("tasks", tasks) { t -> task(t); skips(t); sectionRepetitions(t.seriesRepetitions); tempoRule(t.tempoRule); positive(t.tempoRuleRevision, "tempoRuleRevision"); check(t.recurrence == null || isDay(t.recurrence.startDate), "recurrence") }
            each("sessions", sessions) { s -> check(isDay(s.date), "date"); session(null, s.marks, s.durationMs, s.improved, s.nextFocus); each("snapshot", s.snapshot?.segments) { check(it.id.toIntOrNull() != null, "id"); check((it.barStart == null) == (it.barEnd == null) && (it.barStart ?: 0) >= 0 && (it.barStart ?: 0) <= (it.barEnd ?: 0), "bars") } }
            each("recordings", recordings) { r -> check(runCatching { java.util.UUID.fromString(r.uid) }.isSuccess, "uid"); check(isDay(r.date), "date"); max(r.title, 160, "title"); check(r.mimeType.startsWith("audio/"), "mimeType"); check(r.durationMs >= 0, "durationMs") }
            each("studyRoutines", routines) { r -> each("groups", r.groups) { group(it) }; skips(r); tempoRule(r.tempoRule); positive(r.tempoRuleRevision, "tempoRuleRevision") }
            each("tempoProgressions", progressions) { progression(it) }
            each("performances", events) { text(it.name, 1000, "name"); check(isDay(it.date), "date") }
        })
        checkLibrary(); checkPractice(); checkRoutines(); checkProgressions()
    }

    // Every id one record holds must name a record it can belong with.
    private fun refer(valid: Boolean, name: String) = require(valid) { "Invalid backup reference: $name" }
    private val subjectIds = subjects.map { it.id }.toSet(); private val items = library.associateBy { it.id }; private val sections = segments.associateBy { it.id }
    private val collectionIds = collections.map { it.id }.toSet(); private val techniqueSubjects = techniques.associate { it.id to it.subjectId }
    private fun itemOf(segmentId: Int?) = sections[segmentId]?.itemId
    private fun checkTechniques(ids: List<Int>?, subjectId: Int?) = ids?.forEach { refer(it in techniqueSubjects && techniqueSubjects[it] == subjectId, "technique $it") }
    private fun <T> unique(rows: List<T>, name: String, key: (T) -> Any) = refer(rows.distinctBy(key).size == rows.size, "duplicate $name")

    private fun checkLibrary() {
        techniques.forEach { refer(it.subjectId in subjectIds, "technique subject") }
        for (item in library) { refer(item.subjectId in subjectIds, "material subject"); refer(item.inRepertoire != true || item.kind.performable, "repertoire material"); checkTechniques(item.techniqueIds, item.subjectId) }
        for (s in segments) { refer(s.itemId in items, "segment material"); checkTechniques(s.techniqueIds, items[s.itemId]?.subjectId) }
        collections.forEach { refer(it.defaultSubjectId == null || it.defaultSubjectId in subjectIds, "collection subject") }
        links.forEach { refer(it.itemId in items && it.collectionId in collectionIds, "membership") }; unique(links, "membership") { it.collectionId to it.itemId }
        val eventIds = events.map { it.id }.toSet()
        programme.forEach { refer(items[it.itemId]?.kind?.performable == true && it.eventId in eventIds, "programme material") }; unique(programme, "programme item") { it.eventId to it.itemId }
        events.forEach { refer(it.subjectId == null || it.subjectId in subjectIds, "performance subject") }
    }

    private fun checkTarget(subjectId: Int?, itemId: Int?, collectionId: Int?, linkType: TaskLinkType?, entries: List<Entry>) {
        refer(subjectId == null || subjectId in subjectIds, "subject"); refer(itemId == null || itemId in items, "material")
        refer(collectionId == null || collectionId in collectionIds && itemId == null && entries.all { it.segmentId == null }, "collection target")
        refer(when (linkType) { null -> true; TaskLinkType.item -> itemId != null; TaskLinkType.collection -> collectionId != null; TaskLinkType.free -> itemId == null && collectionId == null }, "$linkType target")
        for (entry in entries) {
            for (id in entry.members) refer(id in sections && if (itemId == null) items[itemOf(id)]?.subjectId == subjectId else itemOf(id) == itemId, "segment $id")
            refer(entry.members.map(::itemOf).distinct().size <= 1, "grouped sections of one item"); checkTechniques(entry.techniques, subjectId)
        }
    }
    private fun checkPractice() {
        val taskIds = tasks.map { it.id }.toSet(); val byId = sessions.associateBy { it.id }
        tasks.forEach { checkTarget(it.subjectId, it.itemId, it.collectionId, it.linkType, it.plan) }
        for (s in sessions) {
            checkTarget(s.subjectId, s.itemId, s.collectionId, s.linkType, s.marks); refer(s.taskId == null || s.taskId in taskIds, "session task")
            for (id in s.notStudied.orEmpty() + s.snapshot?.segments.orEmpty().map { it.id.toInt() }) refer(id in sections && (s.itemId == null || itemOf(id) == s.itemId), "session segment")
        }
        unique(recordings, "recording UID") { it.uid }
        for (r in recordings) { val s = byId[r.sessionId]; refer(s != null && (r.segmentId == null || r.segmentId in sections && (s.itemId == null || itemOf(r.segmentId) == s.itemId)), "recording") }
        questions.forEach { refer(it.segmentId == null || it.itemId != null && itemOf(it.segmentId) == it.itemId, "question section") }
    }

    private fun checkRoutines() = routines.forEach { routine ->
        refer(routine.subjectId in subjectIds, "routine subject")
        for (entry in routine.groups.flatMap { it.pool }) {
            refer(when (entry.type) {
                PoolType.item -> items[entry.id]?.subjectId == routine.subjectId
                PoolType.segment -> entry.ref.members.all { itemOf(it) == itemOf(entry.id) } && items[itemOf(entry.id)]?.subjectId == routine.subjectId
                PoolType.collection -> entry.id in collectionIds
            }, "routine ${entry.type}")
            for (r in entry.repetitions.orEmpty()) refer(if (entry.type == PoolType.segment) r.segmentId == entry.id else r.segmentId == null || entry.type == PoolType.item && itemOf(r.segmentId) == entry.id, "routine repetition section")
        }
    }

    private fun checkProgressions() {
        val roots = tasks.filter { it.recurrence != null && it.recurrenceTaskId == null }.associateBy { it.id }; val routineById = routines.associateBy { it.id }; val byId = progressions.associateBy { it.id }
        for (p in progressions) {
            val revision = if (p.owner.kind == OwnerKind.routine) routineById[p.owner.id]?.let { it.tempoRuleRevision ?: 0 } else roots[p.owner.id]?.let { it.tempoRuleRevision ?: 0 }
            refer(revision != null && p.ruleRevision <= revision, "progression owner/revision"); refer(p.context.itemId in items, "progression material")
            refer(p.context.members.all { itemOf(it) == p.context.itemId }, "progression section"); checkTechniques(p.context.techniques, items[p.context.itemId]?.subjectId)
            refer(p.contextKey == p.context.contextKey, "progression context key")
        }
        unique(progressions, "progression context") { it.owner to it.contextKey }
        fun checkEntries(itemId: Int?, entries: List<Entry>, task: Task? = null) = entries.forEach { entry -> entry.progression?.let { ref ->
            val state = byId[ref.id]
            refer(state != null && (task == null || task.tempoOwner == state.owner) && ref.cycle <= state.cycle && (if (entry.segmentId == null) itemId else itemOf(entry.segmentId)) == state.context.itemId && entry.key == state.context.key, "progression reference")
        } }
        for (t in tasks) {
            checkEntries(t.itemId, t.plan, t)
            refer(t.tempoRule == null || t.recurrence != null && t.recurrenceTaskId == null && t.tempoRuleRevision != null, "rule on recurrence root"); refer(t.recurrenceTaskId == null || t.recurrenceTaskId in roots, "recurrence root")
        }
        sessions.forEach { checkEntries(it.itemId, it.marks) }
    }
}

/** Deletes untouched routine and series rows written beyond the rolling window (data from before it existed) and stamps `materializedUntil` on every series, so the top-up at launch continues from the window. */
internal fun Db.pruneSchedule(today: String) {
    val all = tasks.rows(); val routines = studyRoutines.rows(); val roots = all.filter { it.recurrence != null }
    val starts = routines.associate { TempoOwner(OwnerKind.routine, it.id) to it.startDate } + roots.associate { TempoOwner(OwnerKind.recurrence, it.id) to it.recurrence!!.startDate }
    val used = sessions.ints("taskId") + assignments.rows().flatMap { it.taskIds }
    val gone = all.filter { t ->
        val start = starts[t.tempoOwner]
        start != null && t.date > scheduleWindowEnd(start, today) && t.recurrence == null && !t.done && t.skipped != true && t.customized != true && t.executionNotes.isNullOrEmpty() && t.id !in used
    }.map { it.id }.toSet()
    tasks.deleteAll(gone.toList())
    studyRoutines.putAll(routines.map { it.copy(materializedUntil = scheduleWindowEnd(it.startDate, today)) })
    tasks.putAll(roots.map { root ->
        val end = scheduleWindowEnd(root.recurrence!!.startDate, today)
        // Protected rows past the window must not move the stamp, or the gap before them would never be filled.
        root.copy(materializedUntil = all.filter { it.id !in gone && it.active && (it.id == root.id || it.recurrenceTaskId == root.id) && it.date <= end }.maxOfOrNull { it.date } ?: end)
    })
}

/** A backup moved in time so that the day it was made becomes `today`: every day, moment and weekday-keyed rule turns with it. */
fun shiftBackup(text: String, today: String = today()): String {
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

enum class Sample { piano, guitar }
/** Replaces everything with an example journal. */
fun Db.loadSample(sample: Sample) { importBackup(shiftBackup(Db::class.java.getResource("/samples/$sample.json")!!.readText())) }
