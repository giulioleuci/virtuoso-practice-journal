package com.virtuoso.practicejournal.feature.maestro.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Clock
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
import com.virtuoso.practicejournal.core.domain.daysBetween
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
import com.virtuoso.practicejournal.feature.maestro.domain.Past
import com.virtuoso.practicejournal.feature.maestro.domain.Reach
import com.virtuoso.practicejournal.feature.maestro.domain.Suggestion
import com.virtuoso.practicejournal.feature.maestro.domain.again
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.performances.state.PerformanceModels
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.DateRange
import com.virtuoso.practicejournal.feature.planning.domain.changedTo
import com.virtuoso.practicejournal.feature.planning.domain.on
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.recurrenceSummary
import com.virtuoso.practicejournal.feature.planning.domain.ref
import com.virtuoso.practicejournal.feature.planning.state.PlanningModels
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** One thing a suggestion says: `was` is null for what is new, `now` for what is taken out. */
data class Said(val label: String, val was: String?, val now: String?)
/** A suggestion as it is drawn. `lines`: all there is to say of a new thing, only what changes of one that is there. `waits`: the materials to save before it. */
class SuggestionCard(val suggestion: Suggestion, val title: String, val lines: List<Said>, /** Why it cannot be saved as it is; null when it can. */ val trouble: String?, val waits: List<String>, /** It can be changed first. */ val editable: Boolean, /** What became of it before, in the history. */ val fate: String? = null) { val valid get() = trouble == null }

/** What is suggested from a text of the musician's or, with its id, from a `homework`: nothing is written before a tap, and each thing can be changed first in its own editor. With `past`, an answer of the history: its suggestions stay there, used or not, and are made again on the journal as it is today. */
@Stable
class ComposeModel(
    val homework: Int?, /** The text is a question, to answer first. */ val question: Boolean, val past: Long?, private val store: MaestroStore, private val desk: MaestroDesk, private val tasks: TaskRepository, private val routines: RoutineRepository, private val library: LibraryRepository, private val subjects: SubjectRepository, private val lessons: LessonRepository, private val performances: PerformanceRepository,
    private val profiles: ProfileRepository, private val libraryModels: LibraryModels, private val planning: PlanningModels, private val performanceModels: PerformanceModels, private val calendar: Calendar, private val clock: Clock, private val fateOf: (Past?, String) -> String?, private val feedback: Feedback, private val t: Texts,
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

    private val record by live { past?.let(store::past) }
    val result by live { if (past == null) desk.composed(homework, question) else record?.let { p -> p.composed?.let { c -> standing(p).let { ids -> c.copy(suggestions = c.suggestions.mapNotNull { s -> s.resolved(ids)?.let { today(it, ids) } }) } } } }
    private val left by live { result?.suggestions.orEmpty().filter { it.made in kinds } }
    /** Takes an answer off its page, where it has nothing more to give: the history has it. */
    fun clear() { val before = store.composed; feedback.undoable(t("maestro.past.cleared"), { store.composed = before.filter { it.at != result?.at } }) { store.composed = before } }
    val cards by live { left.map(::cardOf) }
    fun find(id: Int) = left.find { it.id == id }
    /** What can be saved all at once. */
    val ready by live { cards.filter { it.valid && it.fate == null }.map { it.suggestion } }

    private val drafts by live { left.mapNotNull { it.item } }
    private fun nameOf(item: Int?) = library[item]?.title ?: drafts.find { it.item.id == item }?.item?.title ?: "—"
    private fun sectionName(id: Int) = (library.sections(listOf(id)).firstOrNull() ?: drafts.flatMap { it.sections }.find { it.id == id })?.label ?: "—"
    private fun nameOf(e: StudyPoolEntry) = (library.sections(listOf(e.id)).firstOrNull()?.itemId ?: drafts.find { d -> d.sections.any { it.id == e.id } }?.item?.id).let { piece -> when (e.type) { PoolType.segment -> "${nameOf(piece)} · ${e.ref.members.joinToString(" + ", transform = ::sectionName)}"; PoolType.collection -> library.collection(e.id)?.name ?: "—"; else -> nameOf(e.id) } }

    private fun cardOf(s: Suggestion) = SuggestionCard(
        s, when (s.made) { Made.item -> (s.wasItem ?: s.item)!!.item.title; Made.task -> s.task!!.title; Made.series -> (s.wasSeries ?: s.series)!!.title; Made.routine -> (s.wasRoutine ?: s.routine)!!.let { it.name ?: subjectOf(it.subjectId).orEmpty() }; Made.event -> (s.wasEvent ?: s.event)!!.event.name },
        // One that is in the journal already goes on saying what it was.
        (if (isSame(s)) record?.composed?.suggestions?.find { it.id == s.id } ?: s else s).let(::linesOf),
        troubleOf(s), s.needs.let { needs -> drafts.filter { d -> d.item.id in needs || d.sections.any { it.id in needs } }.map { it.item.title } }, holds(s),
        fateOf(record, "${s.id}"),
    )
    private fun linesOf(s: Suggestion) = when (s.made) { Made.item -> said(s.wasItem, s.item!!); Made.task -> said(null, s.task!!.plan, s.task.executionNotes) + Said(t("common.date"), null, formatDate(s.task.date, t.lang)); Made.series -> said(s.wasSeries, s.series!!); Made.routine -> said(s.wasRoutine, s.routine!!); Made.event -> said(s.wasEvent, s.event!!) }
    private fun subjectOf(id: Int?) = subjects[id]?.name
    private fun line(label: String, was: String?, now: String?) = Said(label, was.orNull(), now.orNull()).takeIf { it.was != it.now }

    private fun said(was: ItemDraft?, now: ItemDraft): List<Said> {
        val a = was?.item; val b = now.item; val old = was?.sections.orEmpty().associateBy { it.id }
        fun Segment.words() = listOfNotNull(label, barStart?.let { t("segments.bars", "start" to it, "end" to barEnd) }, goal?.label).joinToString(" · ")
        return listOfNotNull(
            if (a == null) line(t("library.materialType"), null, t("library.kind.${b.kind}")) else line(t("common.title"), a.title, b.title), if (a == null) line(t("common.subject"), null, subjectOf(b.subjectId)) else null,
            line(t("library.labelComposer"), a?.composer, b.composer), line(t("collections.labelCatalog"), a?.catalog, b.catalog), line(t("library.targetTempo"), a?.goal?.label, b.goal?.label),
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

    // ---------- Once more, from the history ----------

    /** What the new things of an answer are in the library now: null for a section that is gone, and nothing of a material that is, which can be made again. */
    private fun standing(p: Past): Map<Int, Int?> = p.composed!!.suggestions.mapNotNull { it.item }.flatMap { d ->
        val own = if (d.item.id > 0) d.item.id else p.ids[d.item.id]
        if (library[own]?.active != true) emptyList() else { val parts = library.sectionsOf(own).map { it.id }; (if (d.item.id < 0) listOf(d.item.id to own) else emptyList()) + d.sections.filter { it.id < 0 && it.id in p.ids }.map { x -> x.id to p.ids[x.id]?.takeIf { it in parts } } }
    }.toMap()
    /** As it would be made today: a change on the record as it has become, what is new on the days still to come. One whose record is gone stays as it was. */
    private fun today(s: Suggestion, ids: Map<Int, Int?>): Suggestion {
        val day = calendar.today; fun ahead(date: String) = maxOf(date, day)
        return when (s.made) {
            Made.item -> { val was = s.wasItem ?: return s; val here = library[was.item.id]?.takeIf { it.active }?.let { ItemDraft(it, library.sectionsOf(it.id)) } ?: return s; s.copy(wasItem = here, item = again(was, s.item!!.let { d -> d.copy(sections = d.sections.map { x -> x.copy(id = ids[x.id] ?: x.id) }) }, here)) }
            Made.task -> s.copy(task = s.task!!.let { it.copy(date = ahead(it.date)) })
            Made.series -> { val was = s.wasSeries; val now = s.series!!
                if (was == null) s.copy(series = now.copy(rule = now.rule.let { r -> val late = daysBetween(r.startDate, day).coerceAtLeast(0); r.copy(startDate = ahead(r.startDate), endDate = r.endDate?.let { shiftDay(it, late) }) }))
                else { val here = tasks.series(was.id)?.takeIf { it.active } ?: return s; s.copy(wasSeries = here, series = again(was, now, here).let { x -> if (x.rule.endDate.let { it != null && it < day }) x.copy(rule = x.rule.copy(endDate = here.rule.endDate)) else x }) } }
            Made.routine -> { val was = s.wasRoutine ?: return s.copy(routine = s.routine!!.let { r ->
                // One made before keeps its groups for itself: skips and draws are counted by them.
                val own = record?.saved?.get("${s.id}")?.let { at -> { id: String -> "$id-$at" } } ?: { it }
                r.copy(startDate = ahead(r.startDate), groups = r.groups.map { it.copy(id = own(it.id)) }, matrix = r.matrix.mapValues { (_, counts) -> counts.mapKeys { own(it.key) } }) })
                 val here = routines.active(was.id) ?: return s; s.copy(wasRoutine = here, routine = again(was, s.routine!!, here)) }
            Made.event -> { val was = s.wasEvent ?: return s; val here = performances[was.event.id]?.takeIf { it.active }?.let { EventDraft(it, performances.programmeIds(it.id)) } ?: return s; val now = s.event!!
                s.copy(wasEvent = here, event = EventDraft(again(was.event, now.event, here.event), (here.programme - (was.programme - now.programme.toSet()).toSet() + (now.programme - was.programme.toSet())).distinct())) }
        }
    }
    /** Nothing would change: it is in the journal as it was suggested. */
    private fun isSame(s: Suggestion) = record != null && when (s.made) { Made.item -> s.item == s.wasItem || s.wasItem == null && standing(record!!).containsKey(s.item!!.item.id); Made.series -> s.series == s.wasSeries; Made.routine -> s.routine == s.wasRoutine; Made.event -> s.event == s.wasEvent; Made.task -> false }
    private fun troubleOf(s: Suggestion): String? = if (isSame(s)) t("maestro.past.same") else if (!holds(s)) t(if (past == null) "maestro.stale" else "maestro.past.gone")
        else if (past != null && s.event != null && s.event.event.date < calendar.today && s.event.event.date != s.wasEvent?.event?.date) t("maestro.past.day", "edit" to t("common.edit")) else null

    // ---------- Saving ----------

    /** Saves some of them as they are, all or none, and offers to take them back. The materials go first: what is planned may be on them. */
    fun save(some: List<Suggestion>): Boolean {
        val done = mutableListOf<() -> Unit>(); val back = { done.asReversed().forEach { it() } }
        return feedback.undoable(t("maestro.saved", "count" to some.size), {
            try { some.sortedBy { it.made }.forEach { asked -> find(asked.id)?.let { s -> if (troubleOf(s) != null || s.needs.isNotEmpty()) throw Refused("maestro.stale"); val (undo, ids) = write(s); done += undo; done += leave(s, ids, true) } } } catch (e: Exception) { back(); throw e }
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
    /** Off its page, `saved` or not, and noted in the history; the page is left empty with the last of them. Returns what puts it back. */
    private fun leave(s: Suggestion, ids: Map<Int, Int?>, saved: Boolean): () -> Unit {
        val at = past ?: result?.at; val before = store.composed; val gone = mutableSetOf<String>()
        store.composed = before.mapNotNull { c -> if (c.at != at) c else c.suggestions.filter { it.id != s.id }.let { all -> val left = all.mapNotNull { it.resolved(ids) }; gone += all.map { "${it.id}" } - left.map { "${it.id}" }.toSet(); if (left.isEmpty()) null else c.copy(suggestions = left) } }
        val back = store.mark(at) { p -> (if (saved) p.used("${s.id}", clock.now()) else p.copy(declined = p.declined + "${s.id}")).let { it.copy(declined = it.declined + gone, ids = it.ids + ids.mapNotNull { (id, now) -> now?.let { n -> id to n } }) } }
        return { back(); store.composed = before }
    }
    /** Left out, with whatever cannot stand without it. */
    fun discard(s: Suggestion) { feedback.undoable(t("maestro.past.cleared"), { leave(s, s.gives.associateWith { null }, false) }) { it() } }

    // ---------- Editing ----------

    /** Of a new material that is in the library already, the one that is there. */
    fun itemForm(s: Suggestion): ItemForm? = if (s.wasItem == null && isSame(s)) libraryModels.itemForm(record!!.ids.getValue(s.item!!.item.id), s.item.item.kind) else s.item!!.let { d -> libraryModels.itemForm(maxOf(d.item.id, 0), d.item.kind)?.apply { take(d.item, d.sections) } }
    fun taskForm(s: Suggestion) = s.series?.let { planning.newTask(it.on(it.rule.startDate), it.rule, homework) } ?: planning.newTask(s.task!!, null, homework)
    fun seriesForm(s: Suggestion) = planning.editSeries(s.series!!)
    fun routineForm(s: Suggestion) = planning.routine(s.routine!!.id, null, null, draft = s.routine)
    fun eventForm(s: Suggestion) = performanceModels.form(s.event!!.event.id)?.apply { take(s.event.event, s.event.programme) }
    /** It was saved in its editor: with what it became, `form`, when others wait for it. */
    fun saved(s: Suggestion, form: ItemForm? = null) { feedback.attempt { leave(s, if (form == null) emptyMap() else s.gives.associateWith { null } + ids(s.item!!.item.id, form.sections, form.savedId), true) } }
}
