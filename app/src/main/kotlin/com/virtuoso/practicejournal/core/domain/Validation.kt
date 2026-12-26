package com.virtuoso.practicejournal.core.domain

/** Collects what is wrong with a value, as `path: message` lines (empty = valid). Types and enum values are already right: decoding checks them. */
class Problems {
    val found = mutableListOf<String>()
    private var path = ""
    fun check(ok: Boolean, field: String, message: String = "Invalid value") { if (!ok) found += "$path$field: $message" }
    fun <T> each(field: String, items: List<T>?, body: Problems.(T) -> Unit) = items?.forEachIndexed { i, item -> val outer = path; path = "$outer$field.$i."; body(item); path = outer }
    fun range(value: Int?, range: IntRange, field: String) = check(value == null || value in range, field, "Must be between ${range.first} and ${range.last}")
    fun positive(value: Int?, field: String) = check(value == null || value > 0, field, "Must be positive")
    fun positive(values: List<Int>?, field: String) = check(values.orEmpty().all { it > 0 }, field, "Must be positive")
    fun max(value: String?, max: Int, field: String) = check((value?.trim()?.length ?: 0) <= max, field, "At most $max characters")
    fun text(value: String, max: Int, field: String) = check(value.trim().length in 1..max, field, "Between 1 and $max characters")
}
fun problems(body: Problems.() -> Unit): List<String> = Problems().apply(body).found
/** Refuses invalid data, naming the first problem. */
fun requireValid(problems: List<String>) = require(problems.isEmpty()) { problems.first() }

private val BPM = BPM_MIN..BPM_MAX
private val RATING = 1..5
private val DAY = Regex("\\d{4}-\\d{2}-\\d{2}")
fun isDay(value: String) = DAY.matches(value) && runCatching { day(value) }.isSuccess

/** Names of study methods: present, short and different from each other, ignoring case. */
fun Problems.methods(names: List<String>?, field: String) {
    names?.forEach { text(it, 120, field) }
    check(names.orEmpty().distinctBy { it.trim().lowercase() }.size == names.orEmpty().size, field, "Names must differ")
}
private fun Problems.repetitions(rows: List<PracticeRepetition>?, planned: Boolean) {
    check(rows.orEmpty().distinctBy { it.id }.size == rows.orEmpty().size, "repetitions", "Rows must differ")
    each("repetitions", rows) { r ->
        check(r.id.isNotEmpty(), "id"); max(r.fragment, 120, "fragment"); check(if (planned) r.count > 0 else r.count >= 0, "count"); range(r.bpm, BPM, "bpm"); methods(r.modifiers, "modifiers")
        if (!planned) positive(r.targetCount, "targetCount")
    }
}
private fun Problems.click(accents: List<BeatAccent>?, dropout: Dropout?, polyBeats: Int?) {
    check(accents == null || accents.size in 1..12, "accents"); range(polyBeats, 2..12, "polyBeats")
    if (dropout is Dropout.Bars) { range(dropout.on, 1..16, "dropout.on"); range(dropout.off, 1..16, "dropout.off") }
}
private fun Problems.entry(e: Entry, minutes: Int?, planned: Boolean) {
    repetitions(e.repetitions, planned)
    e.progression?.let { positive(it.id, "progression.id"); positive(it.cycle, "progression.cycle"); range(it.minConfidence, RATING, "progression.minConfidence"); range(it.minRelaxation, RATING, "progression.minRelaxation") }
    positive(e.segmentId, "segmentId"); check(e.with == null || e.with!!.isNotEmpty(), "with"); positive(e.with, "with")
    range(e.bpm, BPM, "bpm"); range(minutes, 1..180, "minutes"); methods(e.methods, "methods")
}
/** Every section belongs to one subtask at most, grouped or not. */
private fun oneEntryPerSection(entries: List<EntryRef>) = entries.flatMap { it.members.ifEmpty { listOf(-1) } }.let { it.distinct().size == it.size } && entries.all { it.segmentId != null || it.with == null }

fun Problems.plan(plan: List<SegmentEntry>) { each("plan", plan) { entry(it, it.minutes, true) }; check(oneEntryPerSection(plan), "plan", "Each section appears once") }

fun Problems.marks(marks: List<SegmentMark>) {
    each("marks", marks) { m ->
        entry(m, m.minutes, false)
        for (key in RatingKey.entries) range(key.of(m), RATING, key.name)
        max(m.notes, 2000, "notes"); range(m.targetBpm, BPM, "targetBpm"); range(m.beatsPerBar, 1..12, "beatsPerBar"); click(m.accents, m.dropout, m.polyBeats)
    }
    check(oneEntryPerSection(marks), "marks", "Each section appears once")
    check(marks.all { it.assisted != true || !it.methods.isNullOrEmpty() }, "marks", "Assisted results need methods")
}

/** Room for the two texts of 2000 characters a session had until 0.6. */
const val SESSION_NOTES = 5000
/** Edits of stored sessions: historical marks may lack ratings. */
fun Problems.session(notes: String?, marks: List<SegmentMark>, durationMs: Long? = null, nextFocus: String? = null) {
    max(notes, SESSION_NOTES, "notes"); max(nextFocus, 2000, "nextFocus")
    check(durationMs == null || durationMs in 0..86_400_000, "durationMs", "Between 0 and 24 hours"); marks(marks)
}
/** New sessions: at least one studied entry, each with a confidence rating; mood and focus are optional, relaxation only when the progression rule uses it. */
fun Problems.newSession(notes: String?, marks: List<SegmentMark>, durationMs: Long? = null, nextFocus: String? = null) {
    session(notes, marks, durationMs, nextFocus)
    check(marks.isNotEmpty(), "marks", "At least one is needed"); check(marks.all { it.confidence != null }, "marks", "Confidence is required")
    check(marks.all { RatingKey.relaxation !in missingRatings(it) }, "marks", "Relaxation is required")
}

private fun Problems.step(step: TempoStep, field: String) =
    check(step.value.isFinite() && step.value > 0 && (step.kind == StepKind.percent || step.value % 1 == 0.0 && step.noteVal != null), field)
fun Problems.tempoRule(rule: TempoProgressionRule?) {
    if (rule == null) return
    positive(rule.successes, "successes"); range(rule.minConfidence, RATING, "minConfidence"); range(rule.minRelaxation, RATING, "minRelaxation"); step(rule.increase, "increase")
    check(rule.window == null || rule.window >= rule.successes, "window", "Window must be at least the required successes")
    rule.decrease?.let { positive(it.failures, "decrease.failures"); step(it.step, "decrease.step"); check(it.step.kind != StepKind.percent || it.step.value < 100, "decrease", "Decrease must be below 100%") }
}
fun Problems.progression(p: TempoProgression) {
    positive(p.owner.id, "owner"); positive(p.context.itemId, "context.itemId"); positive(p.context.members, "context.segmentId"); positive(p.context.techniques, "context.techniques")
    check(p.context.with == null || p.context.with.isNotEmpty(), "context.with"); range(p.tempo.bpm, BPM, "tempo.bpm"); positive(p.cycle, "cycle"); check(p.startedAt >= 0, "startedAt"); positive(p.ruleRevision, "ruleRevision")
}

fun Problems.preset(p: MetronomePreset) {
    check(p.id.length in 1..64, "id"); text(p.name, 60, "name"); range(p.bpm, BPM, "bpm"); range(p.beatsPerBar, 1..12, "beatsPerBar"); click(p.accents, p.dropout, p.polyBeats)
}

/** Longer than what can be typed: titles are also made of the names of a material and its sections, or of a homework. */
const val TASK_TITLE = 1000
const val TASK_NOTES = 2000
const val ITEM_TITLE = 140
fun Problems.task(task: Task) {
    text(task.title, TASK_TITLE, "title"); check(isDay(task.date), "date"); positive(task.subjectId, "subjectId"); positive(task.itemId, "itemId"); positive(task.collectionId, "collectionId")
    plan(task.plan); max(task.executionNotes, TASK_NOTES, "executionNotes")
    val sections = task.plan.any { it.segmentId != null }
    check(!(task.collectionId != null && (task.itemId != null || sections)) && !(sections && task.itemId == null && task.linkType != TaskLinkType.free), "linkType", "Invalid link: collection excludes item; segments require an item")
}
/** What a series repeats on each section, every section once. */
fun Problems.sectionRepetitions(entries: List<SectionRepetitions>?) {
    each("repetitions", entries) { positive(it.segmentId, "segmentId"); repetitions(it.repetitions, true); methods(it.methods, "methods") }
    check(entries.orEmpty().distinctBy { it.segmentId }.size == entries.orEmpty().size, "repetitions", "Each section appears once")
}
fun Problems.skips(s: SkipSettings) {
    check(s.skipLevels == null || s.skipLevels!!.size == 3 && s.skipLevels!!.all { it >= 1 }, "skipLevels"); range(s.skipWindow, 0..99, "skipWindow"); range(s.skipRunDays, 1..365, "skipRunDays")
}
fun Problems.pauses(all: List<Pause>?) = each("pauses", all) { check(isDay(it.from) && isDay(it.to) && it.from <= it.to, "to") }
fun Problems.group(g: StudyGroup) {
    text(g.name, 80, "name"); positive(g.repetitionCap, "repetitionCap"); check(g.combine != true || g.perSection != true, "perSection", "A group makes one task or many")
    check(g.mergeInto == null || g.combine == true && g.mergeInto.isNotBlank(), "mergeInto"); max(g.mergeInto, 80, "mergeInto")
    each("pool", g.pool) { positive(it.id, "id"); check(it.with == null || it.with.isNotEmpty(), "with"); positive(it.with, "with"); sectionRepetitions(it.repetitions); methods(it.methods, "methods") }
}

fun Problems.libraryItem(i: LibraryItem) {
    positive(i.subjectId, "subjectId"); text(i.title, ITEM_TITLE, "title"); max(i.composer, 120, "composer"); max(i.catalog, 60, "catalog"); max(i.notes, 2000, "notes"); range(i.startBpm, BPM, "startBpm"); range(i.targetBpm, BPM, "targetBpm")
    positive(i.techniqueIds, "techniqueIds"); check((i.targetBpm == null) == (i.noteVal == null), "targetBpm", "BPM and note value must be set together")
    i.technique?.let { check(it.type in it.family.types, "technique.type", "Unknown type for this family"); check(it.modifiers.orEmpty().let { m -> m.size <= 20 && m.all { name -> name.length <= 60 } }, "technique.modifiers") }
}
fun Problems.segment(s: Segment) {
    text(s.label, 140, "label"); check(s.position >= 0, "position"); max(s.notes, 2000, "notes"); range(s.targetBpm, BPM, "targetBpm"); positive(s.techniqueIds, "techniqueIds")
    check((s.targetBpm == null) == (s.noteVal == null), "targetBpm", "BPM and note value must be set together")
    check(s.barStart == null && s.barEnd == null || s.barStart != null && s.barEnd != null && s.barStart >= 0 && s.barEnd >= s.barStart, "barEnd", "Specify a complete, ordered bar range")
}
fun Problems.collection(c: Collection) {
    text(c.name, 120, "name"); max(c.composer, 120, "composer"); max(c.catalog, 60, "catalog"); max(c.edition, 120, "edition"); max(c.notes, 2000, "notes"); positive(c.defaultSubjectId, "defaultSubjectId")
}
fun Problems.collectionLink(l: CollectionItem) {
    check(l.position >= 0, "position"); max(l.reference, 120, "reference"); positive(l.pageStart, "pageStart"); positive(l.pageEnd, "pageEnd")
    check(l.pageEnd == null || l.pageStart != null && l.pageEnd >= l.pageStart, "pageEnd", "Specify an ordered page range")
}

/** Typed text without the spaces around it. */
fun LibraryItem.trimmed() = copy(title = title.trim(), composer = composer?.trim(), catalog = catalog?.trim(), notes = notes?.trim())
fun Segment.trimmed() = copy(label = label.trim(), notes = notes?.trim())
fun Collection.trimmed() = copy(name = name.trim(), composer = composer?.trim(), catalog = catalog?.trim(), edition = edition?.trim(), notes = notes?.trim())

/** A rule of the journal broken by a save; the message is the key of the text that tells it. */
class Refused(key: String) : IllegalStateException(key)
