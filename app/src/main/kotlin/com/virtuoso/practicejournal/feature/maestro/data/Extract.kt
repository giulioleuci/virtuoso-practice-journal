package com.virtuoso.practicejournal.feature.maestro.data

import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.chronological
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.entryLabel
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.lessons.domain.homeworkMatches
import com.virtuoso.practicejournal.feature.lessons.domain.isOpenAssignment
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.maestro.domain.AdviceAsk
import com.virtuoso.practicejournal.feature.maestro.domain.AdviceRequest
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeAsk
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeEvent
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeGroup
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeMaterial
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeRequest
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeRoutine
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeSection
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeSeries
import com.virtuoso.practicejournal.feature.maestro.domain.ComposeSubject
import com.virtuoso.practicejournal.feature.maestro.domain.DayAsk
import com.virtuoso.practicejournal.feature.maestro.domain.DeclinedAsk
import com.virtuoso.practicejournal.feature.maestro.domain.EventDraft
import com.virtuoso.practicejournal.feature.maestro.domain.Figures
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkAsk
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkAskRow
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkFacts
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkMaterial
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkRequest
import com.virtuoso.practicejournal.feature.maestro.domain.ItemDraft
import com.virtuoso.practicejournal.feature.maestro.domain.LineAsk
import com.virtuoso.practicejournal.feature.maestro.domain.LineFacts
import com.virtuoso.practicejournal.feature.maestro.domain.LineResult
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_WRITTEN
import com.virtuoso.practicejournal.feature.maestro.domain.Made
import com.virtuoso.practicejournal.feature.maestro.domain.MaterialAsk
import com.virtuoso.practicejournal.feature.maestro.domain.PastAsk
import com.virtuoso.practicejournal.feature.maestro.domain.PastResult
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.domain.ResultAsk
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewRequest
import com.virtuoso.practicejournal.feature.maestro.domain.Scope
import com.virtuoso.practicejournal.feature.maestro.domain.SectionAsk
import com.virtuoso.practicejournal.feature.maestro.domain.SubjectAsk
import com.virtuoso.practicejournal.feature.maestro.domain.TaskAsk
import com.virtuoso.practicejournal.feature.maestro.domain.aboutOf
import com.virtuoso.practicejournal.feature.maestro.domain.asked
import com.virtuoso.practicejournal.feature.maestro.domain.resultFor
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.sessions.data.Studied
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import java.util.Locale

/** Longest text sent: about 8,000 tokens. */
const val MOST_SENT = 24_000
private const val WINDOW = 84
private const val AHEAD = 60
private const val RESULTS = 8
private const val OUTSIDE = 8
private const val LINKED = 4
private const val MOST_TASKS = 20
private const val NOTE = 300
private const val HOMEWORK = 8
private const val HOMEWORK_TEXT = 500
private const val HOMEWORK_DAYS = 14
/** Parts of a text looked up in the library one by one: each goes through all of it. */
private const val MOST_PIECES = 20
/** How many materials are sent, and of how many the sections, until it all fits. */
private val FEWER = listOf(150 to 40, 150 to 15, 80 to 8, 40 to 4, 15 to 0, 5 to 0)
/** Of a history: how many materials, and how many results of each. */
private val PAST = listOf(1 to 120, 40 to 30, 30 to 15, 20 to 8, 10 to 4, 5 to 2, 3 to 1, 1 to 1)

/** Reads the journal and writes what is sent, field by field: nothing leaves the device because a record happened to hold it. */
class Extract(
    private val tasks: TaskRepository, private val sessions: SessionRepository, private val library: LibraryRepository, private val subjects: SubjectRepository, private val lessons: LessonRepository,
    private val questions: QuestionRepository, private val performances: PerformanceRepository, private val routines: RoutineRepository, private val profiles: ProfileRepository, private val clock: Clock, private val lang: () -> Lang,
) {
    private val language get() = Locale.forLanguageTag(lang().locale).getDisplayName(Locale.ENGLISH)
    private fun note(text: String?) = text.orNull()?.trim()?.take(NOTE)
    private fun methodsOf(subjectId: Int?) = subjects[subjectId]?.practiceModifiers.orEmpty()
    private fun subjectsOf(ids: Collection<Int>) = ids.distinct().mapNotNull(subjects::get).map { SubjectAsk(it.name, it.practiceModifiers.orEmpty()) }

    // ---------- Advice ----------

    /** What there is to do today. */
    fun openTasks(): List<Task> = tasks.on(clock.today()).filter { !it.done && it.skipped != true }
    /** Whether anything was ever logged on what is planned today: without it there is nothing to read. */
    fun hasResults() = openTasks().any { t -> (listOfNotNull(t.itemId) + library.sections(t.plan.sectionIds()).map { it.itemId }).distinct().any { sessions.isStudied(it, library.sectionIds(it)) } }

    private class Line(val task: Task?, val item: LibraryItem, val entry: SegmentEntry, val label: String, val all: List<LineResult>, today: String, val why: String? = null, val section: Segment? = null, val ruled: Boolean = false) {
        val figures = Figures(all.takeLast(RESULTS), today)
    }
    /** How much of it all is sent: less and less until it fits. */
    private class Shape(val results: Int = RESULTS, val linked: Int = LINKED, val outside: Int = OUTSIDE, val notes: Boolean, val tasks: Int = Int.MAX_VALUE)
    private fun shapes(notes: Boolean) = sequence {
        for (n in listOf(RESULTS, 4, 2)) yield(Shape(n, notes = notes))
        for (n in LINKED - 1 downTo 0) yield(Shape(2, n, notes = notes))
        for (n in OUTSIDE - 1 downTo 0) yield(Shape(2, 0, n, notes))
        if (notes) yield(Shape(2, 0, 0, false))
        for (n in listOf(MOST_TASKS, 10, 5, 2, 1)) yield(Shape(2, 0, 0, false, n))
    }

    /** The question about today, or about one `task` of it; null with nothing to read. */
    fun advice(notes: Boolean, task: Int? = null, declined: List<String> = emptyList()): AdviceAsk? {
        val today = clock.today(); val planned = tasks.on(today); val open = openTasks().filter { task == null || it.id == task }.ifEmpty { return null }
        val named = library.sections(planned.flatMap { it.plan.sectionIds() }).associateBy { it.id }
        fun itemOf(t: Task, e: SegmentEntry) = e.segmentId?.let { named[it]?.itemId } ?: t.itemId
        fun entriesOf(t: Task) = t.plan.ifEmpty { listOf(SegmentEntry()) }
        val pieces = library[open.flatMap { t -> entriesOf(t).mapNotNull { itemOf(t, it) } }.distinct()].associateBy { it.id }
        val linked = linkedTo(pieces.values, planned.mapNotNull { it.itemId }.toSet() + pieces.keys, today)
        val items = pieces + linked.associate { it.first.id to it.first }; val sections = library.sectionsOf(items.keys); val byItem = sections.groupBy { it.itemId }

        val about = Studied(items.keys.toList(), (sections.map { it.id } + named.keys).distinct(), true); val recent = sessions.between(shiftDay(today, -WINDOW), null, about)
        // What was not studied lately still has a last result.
        val history = (open.filter { it.itemId != null }.distinctBy { it.itemId }.flatMap(sessions::newestFor) + recent).distinctBy { it.id }.sortedWith(chronological)
        val cache = HashMap<Pair<Int, String>, List<LineResult>>()
        fun resultsOf(item: LibraryItem, e: SegmentEntry) = cache.getOrPut(item.id to e.key) { history.filter { e.segmentId != null || it.itemId == item.id }.mapNotNull { s -> resultFor(e, s.marks)?.let { LineResult(s.date, it, it.minutes ?: minutesOf(s), notesOf(s, it.notes)) } } }

        val lines = open.associateWith { t -> entriesOf(t).mapNotNull { e -> itemOf(t, e)?.let(items::get)?.let { item -> Line(t, item, e, entryLabel(e, named.values.toList()) ?: item.title, resultsOf(item, e), today, null, named[e.segmentId], e.progression != null || tasks.hasTempoRule(t)) } } }
        if (lines.values.flatten().all { it.all.isEmpty() }) return null
        val events = if (profiles.shows(Feature.performances)) performances.active().filter { it.date in today..shiftDay(today, AHEAD) }.sortedBy { it.date } else emptyList()
        val programmes = events.associateWith { performances.programmeIds(it.id).toSet() }
        fun eventOf(itemId: Int): PerformanceEvent? = events.find { itemId in programmes.getValue(it) }

        val whole = planned.filter { it.itemId != null && it.plan.sectionIds().isEmpty() }.mapNotNull { it.itemId }.toSet()
        val outside = sections.filter { it.itemId in pieces && it.itemId !in whole && it.id !in named }.map { s -> items.getValue(s.itemId).let { item -> val e = entryOf(s, item); Line(null, item, e, entryLabel(e, listOf(s))!!, resultsOf(item, e), today, "same piece", s) } }
            .sortedWith(compareBy({ eventOf(it.item.id) == null }, { it.figures.evidence.confidence ?: 0 }, { -(it.figures.daysSince ?: Int.MAX_VALUE) })).take(OUTSIDE)
        val beside = linked.map { (item, why) -> val e = SegmentEntry(bpm = item.targetBpm, noteVal = item.noteVal); Line(null, item, e, item.title, resultsOf(item, e), today, why) }
        val materials = Around(items.values, events.isNotEmpty(), notes, ::eventOf, today)
        val skipped = tasks.skips(today)

        lateinit var last: AdviceAsk
        for (shape in shapes(notes)) {
            val some = open.take(shape.tasks); val ids = LinkedHashMap<Line, String>(); (some.flatMap { lines.getValue(it) } + outside.take(shape.outside) + beside.take(shape.linked)).forEach { ids[it] = "l${ids.size + 1}" }
            val shown = ids.keys.map { it.item }.distinctBy { it.id }; val m = shown.withIndex().associate { (i, item) -> item.id to "m${i + 1}" }; val t = some.withIndex().associate { (i, x) -> x.id to "t${i + 1}" }
            fun ask(line: Line) = line.asked(ids.getValue(line), m.getValue(line.item.id), shape, today)
            val turned = declined.mapNotNull { gone -> val kind = ProposalKind.entries.find { gone.startsWith("$it:") } ?: return@mapNotNull null
                ids.entries.find { (l) -> aboutOf(kind, l.item.id, l.entry.key, l.task?.id) == gone }?.let { DeclinedAsk(kind.name, line = it.value) } ?: some.find { aboutOf(kind, it.itemId, SegmentEntry().key, it.id) == gone }?.let { DeclinedAsk(kind.name, task = t[it.id]) }
            }.takeLast(MOST_TASKS)
            val text = json.encodeToString(AdviceRequest(
                language, today, if (task == null) "day" else "task", subjectsOf(some.map { it.subjectId } + shown.map { it.subjectId }),
                some.map { x -> TaskAsk(t.getValue(x.id), subjects[x.subjectId]?.name.orEmpty(), x.title, skipped[x.id]?.notice?.level ?: 0, note(x.executionNotes).takeIf { shape.notes }, lines.getValue(x).map(::ask)) },
                shown.map { materials.asked(it, m.getValue(it.id), shape.notes) }, ids.keys.filter { it.task == null }.map(::ask), turned,
            ))
            last = AdviceAsk(
                text, ids.entries.associate { (line, id) -> id to LineFacts(line.task?.id, line.item.id, line.item.subjectId, line.entry, line.item.kind.tempo, line.figures, line.ruled) }, some.associate { t.getValue(it.id) to (it.id to it.itemId) },
                some.associate { x -> x.id to x.plan.sumOf { it.minutes ?: 0 } }, (some.map { it.subjectId } + shown.map { it.subjectId }).distinct().associateWith(::methodsOf), declined.toSet(), profiles.shows(Feature.lessons), some.size < open.size,
            )
            if (text.length <= MOST_SENT) return last
        }
        // A single task longer than all that may be sent: nothing is asked rather than half of it.
        return null
    }
    private fun entryOf(s: Segment, item: LibraryItem) = SegmentEntry(segmentId = s.id, bpm = s.targetBpm ?: item.targetBpm, noteVal = if (s.targetBpm != null) s.noteVal else item.noteVal)
    private fun minutesOf(s: Session) = s.durationMs?.takeIf { s.marks.size == 1 }?.let { Math.round(it / 60000.0).toInt() }
    private fun notesOf(s: Session, own: String?) = listOfNotNull(own.orNull(), s.notes.orNull(), s.nextFocus.orNull()).joinToString(" · ").ifEmpty { null }
    private fun Line.asked(id: String, material: String, shape: Shape, today: String): LineAsk {
        val f = figures; val month = shiftDay(today, -28)
        return LineAsk(
            id, material, label, why, (entry.tempo ?: section?.goal ?: item.goal)?.takeIf { item.kind.tempo }?.asked, entry.minutes ?: 0, entry.methods.orEmpty(), ruled, f.daysSince, f.held, f.cleanBest?.asked,
            f.methodBest?.let { "${it.tempo!!.asked} with ${it.methods.orEmpty().joinToString()}" }, all.filter { it.date > month }.sumOf { it.minutes ?: 0 }, note(section?.notes).takeIf { shape.notes },
            f.results.takeLast(shape.results).map { r -> ResultAsk(r.date, r.mark.tempo?.asked, r.mark.confidence, r.mark.relaxation, r.mark.fromMemory, r.mark.methods.orEmpty().takeIf { !r.mark.isClean }.orEmpty(), r.minutes, note(r.notes).takeIf { shape.notes }) },
        )
    }
    /** Materials practiced lately that share a technique or a collection with `pieces`, each with the name of what it shares; the most related first. */
    private fun linkedTo(pieces: Collection<LibraryItem>, taken: Set<Int>, today: String): List<Pair<LibraryItem, String>> {
        val links = library.links(); val collections = library.collections().associateBy { it.id }; val ids = pieces.map { it.id }.toSet()
        fun techniques(items: Collection<LibraryItem>) = library.sectionsOf(items.map { it.id }.toSet()).groupBy { it.itemId }.let { parts -> items.associate { i -> i.id to (i.techniqueIds.orEmpty() + parts[i.id].orEmpty().flatMap { it.techniqueIds.orEmpty() }).toSet() } }
        val wanted = techniques(pieces).values.flatten().toSet(); val shelves = links.filter { it.itemId in ids }.map { it.collectionId }.toSet() intersect collections.keys
        if (wanted.isEmpty() && shelves.isEmpty()) return emptyList()
        val beside = links.filter { it.collectionId in shelves }.groupBy({ it.itemId }, { it.collectionId }); val others = library.active().filter { it.id !in taken }; val have = if (wanted.isEmpty()) emptyMap() else techniques(others)
        val related = others.map { Triple(it, have[it.id].orEmpty() intersect wanted, beside[it.id].orEmpty()) }.filter { (_, a, b) -> a.isNotEmpty() || b.isNotEmpty() }
        val days = sessions.between(shiftDay(today, -90), null, Studied(related.map { it.first.id }, emptyList(), true)).groupBy { it.itemId }.mapValues { (_, all) -> all.maxOf { it.date } }
        return related.filter { it.first.id in days }.sortedWith(compareByDescending<Triple<LibraryItem, Set<Int>, List<Int>>> { (_, a, b) -> a.size + b.size }.thenByDescending { days[it.first.id] }).take(LINKED)
            .map { (item, a, b) -> item to "shares " + (subjects.techniqueNames(a.toList()) + b.mapNotNull { collections[it]?.name }).joinToString() }
    }

    /** What lies around the materials: homework, the teacher's answers, performances. */
    private inner class Around(items: Collection<LibraryItem>, private val onStage: Boolean, notes: Boolean, private val eventOf: (Int) -> PerformanceEvent?, private val today: String) {
        private val taught = profiles.shows(Feature.lessons)
        private val homework = if (!taught) emptyMap() else lessons.withTasks(lessons.assignments().filter { !it.about.isNullOrEmpty() }).filter { (a, tasks) -> isOpenAssignment(a, tasks) }.flatMap { (a) -> a.about!!.map { it.item to a.text } }.groupBy({ it.first }, { it.second })
        private val answers = if (!taught) emptyMap() else items.associate { item -> item.id to questions.of(item.id).filter { !it.answer.isNullOrBlank() } }
        fun asked(item: LibraryItem, id: String, notes: Boolean) = MaterialAsk(
            id, item.title, item.composer.orNull(), item.catalog.orNull(), item.kind.name, item.id in homework, eventOf(item.id)?.takeIf { onStage }?.let { "${it.kind.name} in ${daysBetween(today, it.date)} days" }, answers[item.id].orEmpty().size,
            note(item.notes).takeIf { notes }, homework[item.id].orEmpty().mapNotNull(::note).takeIf { notes }.orEmpty(), answers[item.id].orEmpty().takeLast(3).mapNotNull { note("${it.question} — ${it.answer}") }.takeIf { notes }.orEmpty(),
        )
    }

    // ---------- The history ----------

    private class Played(val item: Int?, val session: Session, val mark: SegmentMark?)
    /** The sessions of `of`, gathered by material; null without any. */
    fun history(of: ReviewOf, notes: Boolean): String? {
        val all = (if (of.item != null) sessions.between(null, null, Studied(listOf(of.item), library.sectionIds(of.item), true)) else sessions.between(of.from, of.to)).filter { of.subject == null || it.subjectId == of.subject }
        val sections = library.sections(all.flatMap { s -> s.marks.flatMap { it.members } }.distinct()).associateBy { it.id }
        val played = all.flatMap { s -> s.marks.ifEmpty { listOf(null) }.map { m -> Played(m?.members?.firstNotNullOfOrNull { sections[it]?.itemId } ?: s.itemId, s, m) } }.filter { of.item == null || it.item == of.item }.ifEmpty { return null }
        val items = library[played.mapNotNull { it.item }.distinct()].associateBy { it.id }
        val groups = played.groupBy { it.item?.toString() ?: it.session.snapshot?.taskTitle.orEmpty() }.values.sortedByDescending { it.size }
        // Fewer materials first when there is only one to speak of: all of the results it has.
        for ((many, results) in PAST.drop(if (groups.size == 1) 0 else 1)) for (words in listOf(notes, false).distinct()) {
            val text = json.encodeToString(ReviewRequest(language, clock.today(), played.distinctBy { it.session.id }.size, played.distinctBy { it.session.date }.size, groups.take(many).map { rows ->
                val item = items[rows[0].item]; val s = rows[0].session
                PastAsk(
                    item?.title ?: s.snapshot?.itemTitle ?: s.snapshot?.taskTitle.orEmpty(), subjects[item?.subjectId ?: s.subjectId]?.name, item?.composer.orNull(), item?.kind?.name, item?.goal?.takeIf { item.kind.tempo }?.asked,
                    rows.distinctBy { it.session.id }.size, rows.sumOf { it.mark?.minutes ?: minutesOf(it.session) ?: 0 }, rows.first().session.date, rows.last().session.date,
                    rows.takeLast(results).map { r -> val m = r.mark; PastResult(r.session.date, m?.members?.mapNotNull { sections[it]?.label }?.joinToString(" + ")?.orNull(), m?.tempo?.asked, m?.confidence, m?.relaxation, m?.fromMemory, m?.takeIf { !it.isClean }?.methods.orEmpty(), m?.minutes ?: minutesOf(r.session), note(notesOf(r.session, m?.notes)).takeIf { words }) },
                )
            }))
            if (text.length <= MOST_SENT) return text
        }
        return null
    }

    // ---------- Homework ----------

    /** The materials of some subjects, the ones the `texts` name (or that are `tied` to them) first, then the last practiced. */
    private inner class Shelf(of: List<Int>, texts: List<Pair<String, Int?>>, tied: List<Int>, today: String) {
        val items = of.flatMap(library::ofSubject); val sections = library.sectionsOf(items.map { it.id }.toSet())
        val lately = sessions.between(shiftDay(today, -WINDOW), null, Studied(items.map { it.id }, emptyList(), true)).groupBy { it.itemId!! }
        private val recent = lately.entries.sortedByDescending { (_, all) -> all.maxOf { it.date } }.map { it.key }
        val named = (tied + texts.flatMap { (text, subject) -> homeworkMatches(text, items.filter { subject == null || it.subjectId == subject }, sections, recent).map { it.item } }).distinct()
        private val rank = (named + recent).distinct().withIndex().associate { (i, id) -> id to i }
        val ordered = items.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
        private val fresh = lately.filterValues { all -> all.any { it.date >= shiftDay(today, -AHEAD) } }.keys + named
        /** The ones whose sections are sent too. */
        fun detailed(shown: List<LibraryItem>, most: Int) = shown.filter { it.id in fresh }.take(maxOf(most, named.size)).map { it.id }.toSet()
    }

    /** Homework that no task was planned for, with its lesson, the latest first. */
    fun waiting(): List<Assignment> = if (!profiles.shows(Feature.lessons)) emptyList() else lessons.homeworkToPlan().let { all -> val given = lessons[all.map { it.lessonId }].associateBy { it.id }
        all.filter { subjects[given[it.lessonId]?.subjectId]?.active == true }.sortedByDescending { given.getValue(it.lessonId).date }
    }
    fun assignment(id: Int): Assignment? = lessons.assignment(id)?.takeIf { profiles.shows(Feature.lessons) }
    /** The days the tasks of a homework may fall on: until the day before the next lesson, days off left out. */
    private fun daysFor(subjectId: Int, given: String, today: String): List<String> = lessons.nextLesson(subjectId, given).let { next -> (0..HOMEWORK_DAYS).map { shiftDay(today, it) }.filter { (next == null || next <= today || it < next) && profiles.profile?.isOff(it) != true } }

    /** The question about these homework, at most [HOMEWORK] of them; null without any. */
    fun homework(of: List<Assignment>): HomeworkAsk? {
        val some = of.take(HOMEWORK).ifEmpty { return null }; val today = clock.today(); val given = lessons[some.map { it.lessonId }].associateBy { it.id }
        val taught = some.map { given.getValue(it.lessonId).subjectId }.distinct(); val shelf = Shelf(taught, some.map { it.text to given.getValue(it.lessonId).subjectId }, some.flatMap { a -> a.about.orEmpty().map { it.item } }, today); val sections = shelf.sections; val named = shelf.named
        val days = some.associate { a -> given.getValue(a.lessonId).let { l -> a.id to daysFor(l.subjectId, l.date, today) } }; val busy = tasks.between(today, shiftDay(today, HOMEWORK_DAYS + 1)).groupingBy { it.date }.eachCount()
        for ((many, detailed) in FEWER) {
            val shown = shelf.ordered.take(many); val m = shown.withIndex().associate { (i, item) -> item.id to "m${i + 1}" }
            val open = shelf.detailed(shown, detailed); val s = sections.filter { it.itemId in open }.withIndex().associate { (i, x) -> "s${i + 1}" to x }; val parts = s.entries.groupBy { it.value.itemId }
            val text = json.encodeToString(HomeworkRequest(
                language, today, some.mapIndexed { i, a -> val l = given.getValue(a.lessonId); HomeworkAskRow("h${i + 1}", a.text.take(HOMEWORK_TEXT), subjects[l.subjectId]!!.name, l.date, lessons.nextLesson(l.subjectId, l.date), a.about.orEmpty().mapNotNull { m[it.item] }) }, subjectsOf(taught),
                shown.map { item -> HomeworkMaterial(
                    m.getValue(item.id), subjects[item.subjectId]!!.name, item.title, item.composer.orNull(), item.catalog.orNull(), shelf.lately[item.id]?.takeIf { item.id in named }?.sortedWith(chronological)?.lastOrNull { x -> x.marks.any { it.isClean && it.tempo != null } }?.let { resultFor(SegmentEntry(), it.marks)?.tempo?.asked },
                    item.goal?.takeIf { item.id in named && item.kind.tempo }?.asked, parts[item.id].orEmpty().map { (id, x) -> SectionAsk(id, x.label, x.barStart?.let { "$it-${x.barEnd ?: it}" }) },
                ) }, (0..HOMEWORK_DAYS).map { shiftDay(today, it) }.map { DayAsk(it, busy[it] ?: 0, profiles.profile?.isOff(it) == true) },
            ))
            if (text.length <= MOST_SENT) return HomeworkAsk(text, some.withIndex().associate { (i, a) -> "h${i + 1}" to HomeworkFacts(a, given.getValue(a.lessonId).subjectId, days.getValue(a.id).toSet()) }, shown.associateBy { m.getValue(it.id) }, s, taught.associateWith(::methodsOf))
        }
        return null
    }

    // ---------- From a text to the library and the plan ----------

    /** The question about words of the musician's, or about a `homework`; null when that is gone, or is too long. */
    fun compose(text: String, homework: Assignment?, scope: Scope): ComposeAsk? {
        val lesson = homework?.let { lessons[it.lessonId] ?: return null }; val today = clock.today(); val words = text.trim().take(MOST_WRITTEN).ifEmpty { return null }
        val taught = subjects.active().filter { lesson == null || it.id == lesson.subjectId }.ifEmpty { return null }; val p = taught.withIndex().associate { (i, s) -> s.id to "p${i + 1}" }
        val running = if (Made.series in scope.made) tasks.series().filter { it.subjectId in p && it.collectionId == null && !tasks.isOver(it) } else emptyList(); val drawn = if (Made.routine in scope.made) routines.active().filter { it.subjectId in p } else emptyList()
        val events = if (Made.event in scope.made && profiles.shows(Feature.performances)) performances.active().filter { it.date >= today }.sortedBy { it.date }.map { EventDraft(it, performances.programmeIds(it.id)) } else emptyList()
        val shelf = Shelf(taught.map { it.id }, (words.split(',', ';', '\n').filter { it.isNotBlank() }.take(MOST_PIECES) + words).map { it to lesson?.subjectId }, homework?.about.orEmpty().map { it.item }, today); val parts = shelf.sections.groupBy { it.itemId }; val next = lesson?.let { lessons.nextLesson(it.subjectId, it.date) }?.takeIf { it > today }
        for ((many, detailed) in FEWER) {
            val shown = shelf.ordered.take(many); val m = shown.withIndex().associate { (i, item) -> item.id to "m${i + 1}" }; val open = shelf.detailed(shown, detailed); val s = shelf.sections.filter { it.itemId in open }.withIndex().associate { (i, x) -> x.id to "s${i + 1}" }
            val some = running.takeLast(many); val drawing = drawn.take(many); val coming = events.take(many); val r = some.withIndex().associate { (i, x) -> "r${i + 1}" to x }; val d = drawing.withIndex().associate { (i, x) -> "d${i + 1}" to x }; val e = coming.withIndex().associate { (i, x) -> "e${i + 1}" to x }
            val g = d.flatMap { (id, x) -> x.groups.map { id to it } }.withIndex().associate { (i, x) -> "g${i + 1}" to x }
            fun tempo(item: LibraryItem, goal: Tempo?) = goal?.takeIf { item.kind.tempo }?.asked
            val request = json.encodeToString(ComposeRequest(
                language, today, words, if (homework == null) "the musician" else "homework given in a lesson", scope.kinds, lesson?.let { p[it.subjectId] }, next, taught.map { ComposeSubject(p.getValue(it.id), it.name, it.practiceModifiers.orEmpty()) },
                shown.map { item -> ComposeMaterial(m.getValue(item.id), p.getValue(item.subjectId), item.kind.name, item.title, item.composer.orNull(), item.catalog.orNull(), tempo(item, item.goal), parts[item.id].orEmpty().filter { it.id in s }.map { x -> ComposeSection(s.getValue(x.id), x.label, x.barStart?.let { "$it-${x.barEnd ?: it}" }, tempo(item, x.goal)) }) },
                r.map { (id, x) -> ComposeSeries(id, x.title, m[x.itemId], x.plan.sectionIds().mapNotNull(s::get), x.rule.days.orEmpty(), x.rule.everyXDays ?: 0, x.rule.endDate, x.plan.firstOrNull()?.tempo?.asked, x.plan.sumOf { it.minutes ?: 0 }, x.plan.flatMap { it.methods.orEmpty() }.distinct()) },
                d.map { (id, x) -> ComposeRoutine(id, x.name.orEmpty(), p.getValue(x.subjectId), x.weeksAhead, g.filterValues { it.first == id }.map { (own, pair) -> val group = pair.second
                    ComposeGroup(own, group.name, group.pool.mapNotNull { if (it.type == PoolType.item) m[it.id] else if (it.type == PoolType.segment) s[it.id] else null }.distinct(), (0..6).map { x.matrix["$it"]?.get(group.id) ?: 0 }) }) },
                e.map { (id, x) -> ComposeEvent(id, x.event.kind.name, x.event.date, x.programme.mapNotNull(m::get)) },
            ))
            if (request.length <= MOST_SENT) return ComposeAsk(
                request, scope, today, next?.let { shiftDay(it, -1) }, profiles::isOff, library.active(), taught.associateBy { p.getValue(it.id) }, shown.associate { m.getValue(it.id) to ItemDraft(it, parts[it.id].orEmpty()) }, shelf.sections.filter { it.id in s }.associateBy { s.getValue(it.id) }, r, d, g, e, homework?.text,
            )
        }
        return null
    }
}
