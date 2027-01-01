package com.virtuoso.practicejournal.feature.maestro.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Refused
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.Series
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.weekdayName
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.state.ItemForm
import com.virtuoso.practicejournal.feature.library.state.LibraryModels
import com.virtuoso.practicejournal.feature.maestro.data.MaestroStore
import com.virtuoso.practicejournal.feature.maestro.domain.EventDraft
import com.virtuoso.practicejournal.feature.maestro.domain.ItemDraft
import com.virtuoso.practicejournal.feature.maestro.domain.Made
import com.virtuoso.practicejournal.feature.maestro.domain.Reach
import com.virtuoso.practicejournal.feature.maestro.domain.Suggestion
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.performances.state.PerformanceModels
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.changedTo
import com.virtuoso.practicejournal.feature.planning.domain.on
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.ref
import com.virtuoso.practicejournal.feature.planning.domain.recurrenceSummary
import com.virtuoso.practicejournal.feature.planning.state.PlanningModels
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** One thing a suggestion says: `was` is null for what is new, `now` for what is taken out. */
data class Said(val label: String, val was: String?, val now: String?)
/** A suggestion as it is drawn. `lines`: all there is to say of a new thing, only what changes of one that is there. `waits`: the materials to save before it. */
class SuggestionCard(val suggestion: Suggestion, val title: String, val lines: List<Said>, val valid: Boolean, val waits: List<String>)

/** What is suggested from a text of the musician's or, with its id, from a `homework`: nothing is written before a tap, and each thing can be changed first in its own editor. */
@Stable
class ComposeModel(
    val homework: Int?, /** The text is a question, to answer first. */ val question: Boolean, private val store: MaestroStore, private val desk: MaestroDesk, private val tasks: TaskRepository, private val routines: RoutineRepository, private val library: LibraryRepository, private val subjects: SubjectRepository, private val lessons: LessonRepository, private val performances: PerformanceRepository,
    private val profiles: ProfileRepository, private val libraryModels: LibraryModels, private val planning: PlanningModels, private val performanceModels: PerformanceModels, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    /** The words to start from. */
    val words get() = homework?.let { lessons.assignment(it)?.text } ?: result?.text.orEmpty()
    val missing by live { homework != null && lessons.assignment(homework) == null }

    // ---------- What may be suggested ----------

    val kinds by live { Made.entries.filter { it != Made.event || profiles.shows(Feature.performances) } }
    val scope by live { desk.scope }
    fun allow(what: Made, on: Boolean) { feedback.attempt { store.scope = store.scope.copy(made = if (on) store.scope.made + what else store.scope.made - what) } }
    fun reach(reach: Reach) { feedback.attempt { store.scope = store.scope.copy(reach = reach) } }

    private val kind = if (question) Work.Kind.question else Work.Kind.compose
    val busy by live { desk.waiting?.let { it.kind == kind && it.homework == homework } == true }
    val blocked by live { desk.waiting != null || desk.pausedUntil != null || !question && desk.scope.kinds.isEmpty() }
    /** Why the last request gave nothing. */
    fun isMine(work: Work) = work.kind == kind && work.homework == homework
    fun ask(text: String) = desk.ask(Work(kind, text = text, homework = homework))

    // ---------- What was suggested ----------

    val result by live { desk.composed(homework, question) }
    private val left by live { result?.suggestions.orEmpty().filter { it.made in kinds } }
    val cards by live { left.map(::cardOf) }
    fun find(id: Int) = left.find { it.id == id }
    /** What can be saved all at once. */
    val ready by live { cards.filter { it.valid }.map { it.suggestion } }

    private val drafts by live { left.mapNotNull { it.item } }
    private fun nameOf(item: Int?) = library[item]?.title ?: drafts.find { it.item.id == item }?.item?.title ?: "—"
    private fun sectionName(id: Int) = (library.sections(listOf(id)).firstOrNull() ?: drafts.flatMap { it.sections }.find { it.id == id })?.label ?: "—"
    private fun nameOf(e: StudyPoolEntry) = (library.sections(listOf(e.id)).firstOrNull()?.itemId ?: drafts.find { d -> d.sections.any { it.id == e.id } }?.item?.id).let { piece -> when (e.type) { PoolType.segment -> "${nameOf(piece)} · ${e.ref.members.joinToString(" + ", transform = ::sectionName)}"; PoolType.collection -> library.collection(e.id)?.name ?: "—"; else -> nameOf(e.id) } }

    private fun cardOf(s: Suggestion) = SuggestionCard(
        s, when (s.made) { Made.item -> (s.wasItem ?: s.item)!!.item.title; Made.task -> s.task!!.title; Made.series -> (s.wasSeries ?: s.series)!!.title; Made.routine -> (s.wasRoutine ?: s.routine)!!.let { it.name ?: subjectOf(it.subjectId).orEmpty() }; Made.event -> (s.wasEvent ?: s.event)!!.event.name },
        when (s.made) { Made.item -> said(s.wasItem, s.item!!); Made.task -> said(null, s.task!!.plan, s.task.executionNotes) + Said(t("common.date"), null, formatDate(s.task.date, t.lang)); Made.series -> said(s.wasSeries, s.series!!); Made.routine -> said(s.wasRoutine, s.routine!!); Made.event -> said(s.wasEvent, s.event!!) },
        holds(s), s.needs.let { needs -> drafts.filter { d -> d.item.id in needs || d.sections.any { it.id in needs } }.map { it.item.title } },
    )
    private fun subjectOf(id: Int?) = subjects[id]?.name
    private fun line(label: String, was: String?, now: String?) = Said(label, was.orNull(), now.orNull()).takeIf { it.was != it.now }

    private fun said(was: ItemDraft?, now: ItemDraft): List<Said> {
        val a = was?.item; val b = now.item; val old = was?.sections.orEmpty().associateBy { it.id }
        fun Segment.words() = listOfNotNull(label, barStart?.let { t("segments.bars", "start" to it, "end" to barEnd) }, goal?.label).joinToString(" · ")
        return listOfNotNull(
            if (a == null) line(t("library.materialType"), null, t("library.kind.${b.kind}")) else line(t("common.title"), a.title, b.title), if (a == null) line(t("common.subject"), null, subjectOf(b.subjectId)) else null,
            line(t("library.labelComposer"), a?.composer, b.composer), line(t("maestro.field.catalogue"), a?.catalog, b.catalog), line(t("library.targetTempo"), a?.goal?.label, b.goal?.label),
        ) + now.sections.mapNotNull { x -> line(t("history.groupSegment"), old[x.id]?.words(), x.words()) }
    }
    private fun said(was: List<SegmentEntry>?, now: List<SegmentEntry>, notes: String?, wasNotes: String? = null): List<Said> {
        fun of(plan: List<SegmentEntry>?, what: (SegmentEntry) -> String?) = plan?.mapNotNull(what)?.distinct()?.joinToString()
        fun minutes(plan: List<SegmentEntry>?) = plan?.sumOf { it.minutes ?: 0 }?.takeIf { it > 0 }?.let { t("practice.breakMinutes", "count" to it) }
        return listOfNotNull(
            line(t("segments.label"), was?.sectionIds()?.joinToString(transform = ::sectionName), now.sectionIds().joinToString(transform = ::sectionName)), line(t("maestro.field.tempo"), of(was) { it.tempo?.label }, of(now) { it.tempo?.label }), line(t("stats.minutes"), minutes(was), minutes(now)),
            line(t("methods.title"), of(was) { it.methods?.joinToString() }, of(now) { it.methods?.joinToString() }), line(t("task.notes"), wasNotes, notes),
        )
    }
    private fun said(was: Series?, now: Series): List<Said> {
        fun TaskRecurrence.words() = listOfNotNull(calendar.week.filter { it in days.orEmpty() }.joinToString { weekdayName(it, t.lang) }.orNull(), t("tasks.fromDate", "date" to formatDate(startDate, t.lang)).takeIf { startDate > calendar.today }, recurrenceSummary(this, t.current).orNull()).joinToString(" · ")
        return listOfNotNull(if (was == null) null else line(t("common.title"), was.title, now.title), line(t("recurrence.repeat"), was?.rule?.words(), now.rule.words())) + said(was?.plan, now.plan, now.executionNotes, was?.executionNotes)
    }
    private fun said(was: StudyRoutine?, now: StudyRoutine): List<Said> {
        fun StudyRoutine.daysOf(g: StudyGroup) = calendar.week.mapNotNull { day -> matrix["$day"]?.get(g.id)?.takeIf { it > 0 }?.let { "${weekdayName(day, t.lang)} ×$it" } }.joinToString()
        fun List<StudyPoolEntry>.names() = joinToString(transform = ::nameOf)
        return listOfNotNull(if (was == null) line(t("common.subject"), null, subjectOf(now.subjectId)) else line(t("common.name"), was.name, now.name), line(t("routine.weeks"), was?.weeksAhead?.toString(), "${now.weeksAhead}")) + now.groups.flatMap { g ->
            val old = was?.groups?.find { it.id == g.id }; val before = old?.pool.orEmpty().map { it.poolKey }.toSet(); val after = g.pool.map { it.poolKey }.toSet()
            listOfNotNull(old?.let { line(t("common.name"), it.name, g.name) }, line(g.name, null, g.pool.filter { it.poolKey !in before }.names()), line(g.name, old?.pool?.filter { it.poolKey !in after }?.names(), null), line("${g.name}: ${t("routine.when")}", old?.let { was.daysOf(it) }, now.daysOf(g)))
        }
    }
    private fun said(was: EventDraft?, now: EventDraft): List<Said> {
        val a = was?.event; val b = now.event; val old = was?.programme.orEmpty(); fun List<Int>.names() = joinToString { nameOf(it) }
        return listOfNotNull(
            if (a == null) null else line(t("common.name"), a.name, b.name), line(t("performances.kind"), a?.let { t("performances.kind.${it.kind}") }, t("performances.kind.${b.kind}")), line(t("common.date"), a?.let { formatDate(it.date, t.lang) }, formatDate(b.date, t.lang)), line(t("common.subject"), subjectOf(a?.subjectId), subjectOf(b.subjectId)),
            line(t("performances.programme"), null, (now.programme - old.toSet()).names()), line(t("performances.programme"), (old - now.programme.toSet()).names(), null),
        )
    }

    /** Whether what it speaks of is still as it was read: between the answer and the tap the journal goes on. */
    private fun holds(s: Suggestion): Boolean {
        fun there(items: List<Int>, sections: List<Int>) = library[items.filter { it > 0 }].let { all -> all.size == items.count { it > 0 } && all.all { it.active } } && library.sections(sections.filter { it > 0 }).let { all -> all.size == sections.count { it > 0 } && all.all { it.active } }
        return when (s.made) {
            Made.item -> s.wasItem == null || s.wasItem.let { library[it.item.id] == it.item && library.sectionsOf(it.item.id) == it.sections }
            Made.task -> s.task!!.let { it.date >= calendar.today && there(listOfNotNull(it.itemId), it.plan.sectionIds()) }
            Made.series -> s.series!!.let { there(listOfNotNull(it.itemId), it.plan.sectionIds()) } && (s.wasSeries == null || s.wasSeries.let { was -> tasks.series(was.id)?.copy(materializedUntil = was.materializedUntil) == was })
            // The groups there already may name what is gone: only what is added is looked at.
            Made.routine -> s.routine!!.groups.flatMap { g -> g.pool - s.wasRoutine?.groups?.find { it.id == g.id }?.pool.orEmpty().toSet() }.partition { it.type == PoolType.segment }.let { (sections, items) -> there(items.filter { it.type == PoolType.item }.map { it.id }, sections.map { it.id }) } && (s.wasRoutine == null || s.wasRoutine.let { was -> routines.active(was.id)?.copy(materializedUntil = was.materializedUntil) == was })
            Made.event -> there((s.event!!.programme - s.wasEvent?.programme.orEmpty().toSet()), emptyList()) && (s.wasEvent == null || s.wasEvent.let { performances[it.event.id] == it.event && performances.programmeIds(it.event.id) == it.programme })
        }
    }

    // ---------- Saving ----------

    /** Saves some of them as they are, all or none, and offers to take them back. The materials go first: what is planned may be on them. */
    fun save(some: List<Suggestion>): Boolean {
        val before = store.composed; val done = mutableListOf<() -> Unit>(); val back = { done.asReversed().forEach { it() }; store.composed = before }
        return feedback.undoable(t("maestro.saved", "count" to some.size), {
            try { some.sortedBy { it.made }.forEach { asked -> find(asked.id)?.let { s -> if (!holds(s) || s.needs.isNotEmpty()) throw Refused("maestro.stale"); val (undo, ids) = write(s); done += undo; leave(s, ids) } } } catch (e: Exception) { back(); throw e }
        }) { back() }
    }
    /** Writes one; returns what takes it back and the ids of what was not there. */
    private fun write(s: Suggestion): Pair<() -> Unit, Map<Int, Int?>> {
        val day = calendar.today; val none = emptyMap<Int, Int?>(); val given = homework?.takeIf { lessons.assignment(it) != null }
        return when (s.made) {
            Made.item -> { val (item, sections) = s.item!!; val id = library.saveItem(item.copy(id = maxOf(item.id, 0)), sections.map { it.copy(id = maxOf(it.id, 0)) }); val was = s.wasItem; { if (was == null) library.removeItem(id) else library.saveItem(was.item, was.sections); Unit } to ids(item.id, sections, id) }
            Made.task -> { val made = lessons.createTasks(listOf(s.task!!), given); { tasks.removeTasks(made); Unit } to none }
            Made.series -> { val now = s.series!!; val was = s.wasSeries
                if (was == null) { val made = lessons.createSeries(listOf(now), given); { made.forEach { tasks.removeSeries(it) } } to none }
                else { val rule = if (now.rule == was.rule) was.rule else was.rule.changedTo(now.rule, day, profiles::isOff); fun change(to: Series, rule: TaskRecurrence) = tasks.updateSeries(was.id, DateRange(day)) { it.copy(title = to.title, executionNotes = to.executionNotes, plan = to.plan, rule = rule) }
                    change(now, rule); { change(was, was.rule) } to none } }
            Made.routine -> { val now = s.routine!!; val was = s.wasRoutine; fun change(to: StudyRoutine) = routines.updateRoutine(to.id, DateRange(shiftDay(day, 1))) { it.copy(name = to.name, groups = to.groups, matrix = to.matrix, weeksAhead = to.weeksAhead) }
                if (was == null) { val id = routines.createRoutine(now); { routines.removeRoutine(id); Unit } to none } else { change(now); { change(was); Unit } to none } }
            Made.event -> { val now = s.event!!; val was = s.wasEvent; val parts = performances.sections(now.event.id).mapValues { (_, own) -> own.map { it.id } }; val id = performances.save(now.event, now.programme, parts).id
                { if (was == null) performances.remove(id) else performances.save(was.event, was.programme, parts); Unit } to none }
        }
    }
    /** What stood for a material and its sections, with the ids they were saved with. */
    private fun ids(item: Int, sections: List<Segment>, saved: Int?): Map<Int, Int?> { val own = library.sectionsOf(saved); return (listOf(item to saved) + sections.mapIndexed { i, x -> x.id to own.getOrNull(i)?.id }).filter { it.first < 0 }.toMap() }
    private fun leave(s: Suggestion, ids: Map<Int, Int?>) { store.composed = store.composed.map { c -> if (c.homework != homework || c.question != question) c else c.copy(suggestions = c.suggestions.filter { it.id != s.id }.mapNotNull { it.resolved(ids) }) } }
    /** Left out, with whatever cannot stand without it. */
    fun discard(s: Suggestion) { val before = store.composed; feedback.undoable(t("maestro.declined"), { leave(s, s.gives.associateWith { null }) }) { store.composed = before } }

    // ---------- Editing ----------

    fun itemForm(s: Suggestion): ItemForm? = s.item!!.let { d -> libraryModels.itemForm(maxOf(d.item.id, 0), d.item.kind)?.apply { take(d.item, d.sections) } }
    fun taskForm(s: Suggestion) = s.series?.let { planning.newTask(it.on(it.rule.startDate), it.rule, homework) } ?: planning.newTask(s.task!!, null, homework)
    fun seriesForm(s: Suggestion) = planning.editSeries(s.series!!)
    fun routineForm(s: Suggestion) = planning.routine(s.routine!!.id, null, null, draft = s.routine)
    fun eventForm(s: Suggestion) = performanceModels.form(s.event!!.event.id)?.apply { take(s.event.event, s.event.programme) }
    /** It was saved in its editor: with what it became, `form`, when others wait for it. */
    fun saved(s: Suggestion, form: ItemForm? = null) { feedback.attempt { leave(s, if (form == null) emptyMap() else s.gives.associateWith { null } + ids(s.item!!.item.id, form.sections, form.savedId)) } }
}
