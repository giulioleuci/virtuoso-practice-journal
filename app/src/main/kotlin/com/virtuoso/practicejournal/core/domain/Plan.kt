package com.virtuoso.practicejournal.core.domain

import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Every section a subtask covers: its own and the ones studied together with it. */
val EntryRef.members: List<Int> get() = segmentId?.let { listOf(it) + with.orEmpty() }.orEmpty()

/** A subtask's identity across plans and sessions: the set of sections it covers. */
val EntryRef.key: String get() = members.sorted().joinToString("+").ifEmpty { "whole" }

/** Whether a result covers `segmentId`, alone or within a group. */
fun EntryRef.covers(segmentId: Int) = segmentId in members

fun List<EntryRef>.sectionIds() = flatMap { it.members }
fun <E : EntryRef> List<E>.entryFor(ref: EntryRef): E? = ref.key.let { key -> find { it.key == key } }

/** Sections in library order, for ordering and labelling subtasks. */
private fun byPosition(sections: List<Segment>, ids: List<Int>) = ids.mapNotNull { id -> sections.find { it.id == id } }.sortedBy { it.position }

/** "A + B (1-32)": the grouped sections' labels in library order and the bar span they cover. */
fun entryLabel(e: EntryRef, sections: List<Segment>): String? {
    val parts = byPosition(sections, e.members).ifEmpty { return null }
    val bars = if (parts.all { it.barStart != null && it.barEnd != null }) " (${parts.minOf { it.barStart!! }}-${parts.maxOf { it.barEnd!! }})" else ""
    return parts.joinToString(" + ") { it.label } + bars
}

/** A logged subtask's name from the sections stored with its session: "A + B" for a group. */
fun snapshotLabel(e: EntryRef, segments: List<SnapshotSegment>?): String? =
    e.members.mapNotNull { id -> segments?.find { it.id == id.toString() }?.label?.ifEmpty { null } }.joinToString(" + ").ifEmpty { null }

/** A section as it was when studied: "First theme · Bars 1–16". */
fun SnapshotSegment.named(t: I18n) = listOfNotNull(label, barStart?.let { t("segments.bars", "start" to it, "end" to barEnd) }).joinToString(" · ")

/** Order of a task's subtasks: its own choice, else the order of the piece. */
val Task.scheduledOrder get() = subtaskOrder ?: SubtaskOrder.library
val Series.scheduledOrder get() = subtaskOrder ?: SubtaskOrder.library

/** Subtasks sorted by `order`; "furthest" puts the largest gap to the target first (never played counts as furthest), ties in library order. */
fun <E : EntryRef> orderSubtasks(entries: List<E>, order: SubtaskOrder?, sections: List<Segment>, locale: String, latest: List<SegmentMark> = emptyList()): List<E> {
    if (order == null || order == SubtaskOrder.custom || entries.size < 2 || sections.isEmpty()) return entries
    fun first(e: E) = byPosition(sections, e.members).firstOrNull()
    if (order == SubtaskOrder.alphabetical) return entries.sortedWith(compareBy(natural(locale)) { first(it)?.label.orEmpty() })
    val library = entries.sortedBy { first(it)?.position ?: Int.MAX_VALUE }
    if (order == SubtaskOrder.library) return library
    return library.sortedByDescending { e -> lastMarkFor(latest, e)?.let { tempoShortfall(it) ?: 0.0 } ?: 1.0 }
}

/** For a subtask with no result of its own: for each section it covers (every section, for the whole piece) the latest result
 *  covering it alone or in a smaller group, given `results` oldest first. */
fun <T> partResults(e: EntryRef, results: List<T>, ref: (T) -> EntryRef): List<T> {
    val own = e.members
    val inside = results.filter { r -> ref(r).members.let { m -> m.isNotEmpty() && (own.isEmpty() || own.containsAll(m)) } }
    return own.ifEmpty { inside.flatMap { ref(it).members } }.mapNotNull { id -> inside.lastOrNull { ref(it).covers(id) } }.distinct()
}

/** One result for `e` from its sections' results: the slowest tempo reached and the lowest confidence. */
fun inheritMark(e: EntryRef, parts: List<SegmentMark>): SegmentMark =
    slowest(parts).copy(segmentId = e.segmentId, with = e.with, confidence = parts.mapNotNull { it.confidence }.minOrNull(), repetitions = null, progression = null, notes = null, methods = null, assisted = null)

/** A subtask's latest result; sections merged into it, or the whole piece, not yet studied as such inherit from their sections. */
fun lastMarkFor(results: List<SegmentMark>, e: EntryRef): SegmentMark? {
    val latest = results.filter { it.isClean }
    return latest.entryFor(e) ?: partResults(e, latest) { it }.ifEmpty { null }?.let { inheritMark(e, it) }
}

/** A merge offer's identity: its subtasks in score order. A turned-down offer also covers every shorter run inside it. */
fun mergeKey(entries: List<EntryRef>) = entries.joinToString("|") { it.key }

/** The longest run (earliest on ties) of two or more subtasks next to each other in the score whose latest results all hold their
 *  planned target at `minConfidence` or more and that was not turned down: the merge to offer, in score order. */
fun mergeCandidate(plan: List<SegmentEntry>, sections: List<Segment>, latest: List<SegmentMark>, minConfidence: Int, dismissed: List<String> = emptyList()): List<SegmentEntry>? {
    val score = sections.sortedBy { it.position }.map { it.id }
    fun span(e: SegmentEntry) = e.members.map { score.indexOf(it) }.sorted()
    // Sections merged by hand and not yet studied together count with their sections' slowest tempo and lowest confidence.
    fun ready(e: SegmentEntry) = lastMarkFor(latest, e)?.let { (it.confidence ?: 0) >= minConfidence && tempoShortfall(it, e.tempo) == 0.0 } == true
    val placed = plan.filter { it.segmentId != null && -1 !in span(it) }.sortedBy { span(it).first() }
    val runs = buildList {
        for (i in placed.indices) {
            var j = i + 1
            while (j < placed.size && span(placed[j - 1]).last() + 1 == span(placed[j]).first() && ready(placed[j - 1]) && ready(placed[j])) add(placed.subList(i, ++j))
        }
    }
    return runs.sortedByDescending { it.size }.find { run -> dismissed.none { "|${mergeKey(run)}|" in "|$it|" } }
}

private fun <T> union(a: List<T>?, b: List<T>?) = (a.orEmpty() + b.orEmpty()).distinct()

/** One subtask studying `a` and `b` together at the slower of their planned tempos; per-section repetitions and progressions start over. */
fun mergeEntries(a: SegmentEntry, b: SegmentEntry) = slowest(listOf(a, b)).let { slow ->
    SegmentEntry(
        segmentId = a.segmentId, with = (a.members + b.members).drop(1), bpm = slow.bpm, noteVal = slow.noteVal, click = a.click,
        layers = union(a.layers, b.layers), techniques = union(a.techniques, b.techniques), methods = union(a.methods, b.methods).ifEmpty { null },
    )
}

/** A grouped subtask back into one subtask per section, each keeping the group's targets. */
fun splitEntry(e: SegmentEntry) = e.members.map { e.copy(segmentId = it, with = null, repetitions = null, progression = null) }

/** Marks a session would leave for a plan (a plan with no sections gives one whole-task mark), prefilled with the plan targets. */
fun marksFromPlan(plan: List<SegmentEntry>): List<SegmentMark> = plan.distinctBy { it.key }.ifEmpty { listOf(SegmentEntry()) }.map { e ->
    SegmentMark(e.segmentId, e.with, e.bpm, e.noteVal, e.click, e.minutes, e.layers, e.techniques, e.methods,
        e.repetitions?.map { it.copy(targetCount = it.count, count = 0) }, e.progression, targetBpm = e.bpm, targetNoteVal = e.noteVal)
}

/** A saved draft's marks against the task's plan now: kept while each still names one of its subtasks (some may be left out),
 *  else rebuilt from the plan, keeping the marks it still holds, so sections merged or studied whole stop asking one by one. */
fun alignMarks(plan: List<SegmentEntry>, marks: List<SegmentMark>, fresh: List<SegmentMark> = marksFromPlan(plan)): List<SegmentMark> =
    if (marks.all { fresh.entryFor(it) != null }) marks else fresh.map { marks.entryFor(it) ?: it }

/** Plan entries updated from `marks` only where the user picked it (`tempo`: section ids, null for the whole task); a missing reached tempo keeps the planned one. Ratings never carry. */
fun carryMarksToPlan(plan: List<SegmentEntry>, marks: List<SegmentMark>, tempo: Set<Int?>, extras: Boolean): List<SegmentEntry> = plan.map { e ->
    val m = marks.entryFor(e) ?: return@map e
    val moved = if (e.segmentId in tempo && m.bpm != null) e.copy(bpm = m.bpm, noteVal = m.noteVal ?: e.noteVal) else e
    if (extras) moved.copy(layers = m.layers, techniques = m.techniques) else moved
}

/** Sections where a tempo was reached that differs from the plan: the default proposal of "update next task". */
fun tempoProposal(plan: List<SegmentEntry>, marks: List<SegmentMark>): List<Int?> = plan.filter { e ->
    marks.entryFor(e)?.let { m -> m.bpm != null && m.isClean && (m.bpm != e.bpm || (m.noteVal ?: e.noteVal) != e.noteVal) } == true
}.map { it.segmentId }

/** Of those, the real progress: a faster tempo than planned. A slower or unplanned one is left to the musician. */
fun fasterThanPlan(plan: List<SegmentEntry>, marks: List<SegmentMark>): List<Int?> = tempoProposal(plan, marks).filter { id ->
    val e = plan.find { it.segmentId == id }
    val goal = e?.tempo; val reached = e?.let { marks.entryFor(it) }?.tempo
    goal != null && reached != null && reached isFasterThan goal
}

/** Current marks restarted from a previous result's tempo, layers and techniques; ratings are never copied. */
fun restartFrom(marks: List<SegmentMark>, previous: List<SegmentMark>) = marks.map { m ->
    previous.entryFor(m)?.let { m.copy(bpm = it.bpm, noteVal = it.noteVal, layers = it.layers, techniques = it.techniques) } ?: m
}

/** Entry seeded from the tempo, aspects and techniques stored on a library item. */
private fun seedEntry(item: LibraryItem?) = SegmentEntry(bpm = item?.targetBpm, noteVal = item?.noteVal, techniques = item?.techniqueIds.orEmpty())

/** Plan for a link selection: keeps entries already edited for sections still selected, seeds the new ones.
 *  A group survives while every one of its sections stays selected. */
fun syncPlan(plan: List<SegmentEntry>, segments: List<Segment>, item: LibraryItem? = null): List<SegmentEntry> {
    if (segments.isEmpty()) return listOf(plan.entryFor(SectionRef()) ?: seedEntry(item))
    val selected = segments.map { it.id }.toSet()
    val groups = plan.filter { !it.with.isNullOrEmpty() && selected.containsAll(it.members) }
    val grouped = groups.sectionIds().toSet()
    return segments.mapNotNull { s ->
        groups.find { it.segmentId == s.id } ?: if (s.id in grouped) null else plan.entryFor(SectionRef(s.id)) ?: run {
            val own = s.goal != null
            SegmentEntry(segmentId = s.id, bpm = if (own) s.targetBpm else item?.targetBpm, noteVal = if (own) s.noteVal else item?.noteVal, layers = s.layers, techniques = s.techniqueIds.orEmpty())
        }
    }
}

/** First entry with a target tempo, for one-line task summaries. */
fun firstTempo(plan: List<SegmentEntry>) = plan.find { it.bpm != null && it.bpm != 0 }

/** Open tasks after `task` aimed at the same target and sharing a section with `marks`, earliest first. */
fun followUpTasks(task: Task, marks: List<SegmentMark>, tasks: List<Task>): List<Task> {
    fun sameTarget(c: Task) = when {
        task.itemId != null -> c.itemId == task.itemId
        task.collectionId != null -> c.collectionId == task.collectionId
        else -> c.subjectId == task.subjectId && c.title == task.title
    }
    return tasks.filter { c -> c.id != task.id && !c.done && c.skipped != true && c.date > task.date && sameTarget(c) && c.plan.any { marks.entryFor(it) != null } }.sortedBy { it.date }
}

internal val chronological = compareBy<Session>({ it.date }, { it.createdAt })

/** The sessions of each material. One on several materials names none: it counts for each, with only the marks on its sections (`itemOf`: the material of each section). */
fun List<Session>.byMaterial(itemOf: Map<Int, Int>): Map<Int, List<Session>> = flatMap { s ->
    if (s.itemId != null) listOf(s) else s.marks.groupBy { it.itemId ?: itemOf[it.segmentId] }.mapNotNull { (item, marks) -> item?.let { s.copy(itemId = it, marks = marks) } }
}.groupBy { it.itemId!! }

/** Newest clean mark with a tempo per subtask (keyed by `key`) over `sessions`, oldest first; a newer result reached with study methods never hides an older clean one. */
fun latestMarks(sessions: List<Session>, has: (SegmentMark) -> Boolean = { it.bpm != null && it.isClean }): Map<String, SegmentMark> {
    val latest = linkedMapOf<String, SegmentMark>()
    for (s in sessions.sortedWith(chronological)) for (m in s.marks) if (has(m)) { latest.remove(m.key); latest[m.key] = m }
    return latest
}

/** Marks from `plan` starting from each section's last reached tempo, while the target stays the plan's; sections under a tempo progression keep the engine's tempo. */
fun marksFromHistory(plan: List<SegmentEntry>, latest: Map<String, SegmentMark>): List<SegmentMark> {
    val start = planFromHistory(plan, latest)
    return marksFromPlan(plan).mapIndexed { i, m -> start.getOrNull(i)?.let { m.copy(bpm = it.bpm, noteVal = it.noteVal) } ?: m }
}
fun planFromHistory(plan: List<SegmentEntry>, latest: Map<String, SegmentMark>) = plan.map { e ->
    val m = if (e.progression != null || e.segmentId == null) null else lastMarkFor(latest.values.toList(), e)
    m?.let { e.copy(bpm = it.bpm, noteVal = it.noteVal ?: e.noteVal) } ?: e
}

/** Planned sections that none of `sessions` has a result for. */
fun remainingSegmentIds(plan: List<SegmentEntry>, sessions: List<Session>): List<Int> = sessions.flatMap { it.marks.sectionIds() }.toSet().let { studied -> plan.sectionIds().filter { it !in studied } }

/** A task is done once its sessions cover every planned section, and the piece without sections a group may put beside them; a task without sections needs one studied entry. */
fun planCovered(plan: List<SegmentEntry>, sessions: List<Session>) =
    if (plan.sectionIds().isNotEmpty()) remainingSegmentIds(plan, sessions).isEmpty() && (plan.all { it.segmentId != null } || sessions.any { s -> s.marks.any { it.segmentId == null } }) else sessions.any { it.marks.isNotEmpty() }

/** `methods` plus the modifiers of `repetitions` that are among the subject's `options`: a method used in a repetition is used on the section. */
fun withRepetitionMethods(methods: List<String>?, repetitions: List<PracticeRepetition>, options: List<String> = emptyList()): List<String>? =
    union(methods, repetitions.flatMap { it.modifiers }.mapNotNull { m -> options.find { it.lowercase() == m.lowercase() } }).ifEmpty { null }

/** The mark with these methods ticked; with none, there is no "with or without" to answer. */
fun SegmentMark.using(next: List<String>) = copy(methods = next.ifEmpty { null }, assisted = assisted.takeIf { next.isNotEmpty() })

/** Marks with study methods whose "played with or without methods" answer is still missing: it has no default, so readiness never grows by distraction. */
fun methodsPending(marks: List<SegmentMark>) = marks.count { !it.methods.isNullOrEmpty() && it.assisted == null }

/** The results of one session that speak for `e`: its own, else those of the sections merged into it, else the groups holding its sections. */
fun marksFor(e: EntryRef, marks: List<SegmentMark>): List<SegmentMark> =
    marks.entryFor(e)?.let { listOf(it) } ?: partResults(e, marks) { it }.ifEmpty { marks.filter { m -> e.members.any { m.covers(it) } } }

/** The last three sessions that studied `e`, newest first, each with the results that speak for it. */
fun recentRuns(sessions: List<Session>, e: EntryRef): List<Pair<Session, List<SegmentMark>>> =
    sessions.sortedWith(compareByDescending<Session> { it.date }.thenByDescending { it.id }).asSequence().map { it to marksFor(e, it.marks) }.filter { it.second.isNotEmpty() }.take(3).toList()

/** Study methods planned for a subtask on `methods`' behalf. */
data class MethodHint(override val segmentId: Int?, override val with: List<Int>?, val methods: List<String>) : EntryRef

/** Entries with the hinted methods added to the subtasks they belong to. */
fun withHintedMethods(entries: List<SegmentEntry>, hints: List<MethodHint>) = entries.map { e -> hints.entryFor(e)?.let { e.copy(methods = union(e.methods, it.methods)) } ?: e }
@JvmName("marksWithHintedMethods")
fun withHintedMethods(marks: List<SegmentMark>, hints: List<MethodHint>) = marks.map { m -> hints.entryFor(m)?.let { m.copy(methods = union(m.methods, it.methods)) } ?: m }

/** The methods added on the fly the last time `e` was studied (used, not planned that day) that its plan still lacks. `runs` newest first, each the plan of its day and
 *  the results: a subtask merged since reads the runs of its sections. */
fun addedMethods(e: SegmentEntry, runs: List<Pair<List<SegmentEntry>, List<SegmentMark>>>): List<String> {
    val (plan, marks) = runs.firstNotNullOfOrNull { (plan, all) -> marksFor(e, all).ifEmpty { null }?.let { plan to it } } ?: return emptyList()
    return marks.flatMap { m -> m.methods.orEmpty().filter { it !in plan.entryFor(m)?.methods.orEmpty() } }.distinct().filter { it !in e.methods.orEmpty() }
}

/** Tempo of a section with neither history nor target. */
const val DEFAULT_BPM = 60
/** Half of a slow target can be slower than anyone starts at. */
private const val MIN_START_BPM = 30

/** Marks practice opens with: tempos come later from history (`startingMark`); planned methods are offered, not ticked, so the ones used are the ones the musician picks. */
fun blankMarks(plan: List<SegmentEntry>) = marksFromPlan(plan).map { it.copy(bpm = null, noteVal = null, methods = null) }

/** Practice marks in the chosen order. Those saved before sections were merged or the piece went whole follow the plan as it is now. */
fun arrangeMarks(plan: List<SegmentEntry>, saved: List<SegmentMark>, order: SubtaskOrder, sections: List<Segment>, locale: String, latest: List<SegmentMark> = emptyList()): List<SegmentMark> {
    val blank = blankMarks(plan)
    val marks = if (saved.isEmpty()) blank else alignMarks(plan, saved, blank)
    if (order != SubtaskOrder.custom) return orderSubtasks(marks, order, sections, locale, latest)
    val rank = plan.withIndex().associate { (index, e) -> e.segmentId to index }
    return marks.sortedBy { rank[it.segmentId] ?: rank.size }
}

/** Where a section starts: its last reached tempo and note value, else half the target, else 60 ♩. A tempo already set stays.
 *  The section resumes with its last meter, but only the planned click level applies: practicing without click is a per-session choice. */
fun startingMark(m: SegmentMark, latest: List<SegmentMark>): SegmentMark {
    if (m.bpm != null) return m
    val prev = lastMarkFor(latest, m)
    return m.copy(
        beatsPerBar = m.beatsPerBar ?: prev?.beatsPerBar, meter = m.meter ?: prev?.meter, accents = m.accents ?: prev?.accents, dropout = m.dropout ?: prev?.dropout, polyBeats = m.polyBeats ?: prev?.polyBeats,
        subdivisionPulse = m.subdivisionPulse ?: prev?.subdivisionPulse, subdivisionClicks = m.subdivisionClicks ?: prev?.subdivisionClicks,
        bpm = prev?.bpm ?: m.targetBpm?.let { max(MIN_START_BPM, (it / 2.0).roundToInt()) } ?: DEFAULT_BPM,
        noteVal = prev?.takeIf { it.bpm != null }?.noteVal ?: m.targetNoteVal ?: NoteVal.quarter,
    )
}

/** Whether nothing newer was logged on the same material (or task, without one). Only then may its results reach the next task: an older one would roll targets back. */
fun isNewestOfMaterial(session: Session, sessions: List<Session>) = sessions.none { o ->
    o.id != session.id && (if (session.itemId != null) o.itemId == session.itemId else session.taskId != null && o.taskId == session.taskId) && chronological.compare(o, session) > 0
}

/** The sections stored with a session, one row each. A group practiced as one keeps one row, under its first section, named after all of them. */
fun loggedSections(session: Session, label: (SnapshotSegment) -> String): List<Pair<Int, String>> {
    val sections = session.snapshot?.segments.orEmpty().map { it.id.toInt() to label(it) }
    val names = sections.toMap(); val grouped = session.marks.flatMap { it.with.orEmpty() }.toSet()
    return sections.filter { it.first !in grouped }.map { (id, own) ->
        id to (session.marks.find { it.segmentId == id && !it.with.isNullOrEmpty() }?.members?.joinToString(" + ") { names[it] ?: "—" } ?: own)
    }
}

/** Planned sections `marks` leave out; null when none, or when nothing was planned (a free session). */
fun notStudiedIds(planned: List<Int>, marks: List<SegmentMark>): List<Int>? = planned.filter { id -> marks.none { it.covers(id) } }.ifEmpty { null }

// ---------- Editing a plan ----------

/** The tempo, aspects, techniques and methods of `from` on every section; each keeps its own repetitions. */
fun List<SegmentEntry>.allLike(from: SegmentEntry) = map { from.copy(segmentId = it.segmentId, with = it.with, repetitions = it.repetitions) }
fun List<SegmentEntry>.replacing(e: SegmentEntry) = map { if (it.key == e.key) e else it }
/** `b` studied together with `a`, in the place of `a`. */
fun List<SegmentEntry>.joining(a: SegmentEntry, b: SegmentEntry) = mapNotNull { if (it.key == a.key) mergeEntries(a, b) else if (it.key == b.key) null else it }
fun List<SegmentEntry>.splitting(e: SegmentEntry) = flatMap { if (it.key == e.key) splitEntry(e) else listOf(it) }

/** A material to study, or some of its sections. */
@Serializable
data class Picked(@SerialName("itemId") val item: Int, @SerialName("segmentIds") val sections: List<Int> = emptyList())
/** What a new task starts from: `items` make a task each, a `title` alone a free one, `notes` go in the execution notes. `assignment`: the homework it is planned for. */
@Serializable
data class TaskPrefill(val subject: Int? = null, val items: List<Picked> = emptyList(), val collection: Int? = null, val title: String? = null, val notes: String? = null, val assignment: Int? = null) {
    constructor(item: LibraryItem, sections: List<Int> = emptyList()) : this(item.subjectId, listOf(Picked(item.id, sections)))
}
