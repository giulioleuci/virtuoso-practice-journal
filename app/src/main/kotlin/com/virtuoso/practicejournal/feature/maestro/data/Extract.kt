package com.virtuoso.practicejournal.feature.maestro.data

import com.virtuoso.practicejournal.core.domain.byMaterial
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonScheduleSlot
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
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
import com.virtuoso.practicejournal.core.domain.speed
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.feature.lessons.data.LessonRepository
import com.virtuoso.practicejournal.feature.lessons.domain.homeworkMatches
import com.virtuoso.practicejournal.feature.lessons.domain.isOpenAssignment
import com.virtuoso.practicejournal.feature.lessons.domain.lessonsOn
import com.virtuoso.practicejournal.feature.lessons.domain.slotForDate
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.PieceEvidence
import com.virtuoso.practicejournal.feature.library.domain.behind
import com.virtuoso.practicejournal.feature.maestro.domain.Begin
import com.virtuoso.practicejournal.feature.maestro.domain.Behaviour
import com.virtuoso.practicejournal.feature.maestro.domain.HeldAsk
import com.virtuoso.practicejournal.feature.maestro.domain.LessonDayAsk
import com.virtuoso.practicejournal.feature.maestro.domain.Part
import com.virtuoso.practicejournal.feature.maestro.domain.WorksAsk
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
import com.virtuoso.practicejournal.feature.maestro.domain.DetailAsk
import com.virtuoso.practicejournal.feature.maestro.domain.EventDraft
import com.virtuoso.practicejournal.feature.maestro.domain.Figures
import com.virtuoso.practicejournal.feature.maestro.domain.Found
import com.virtuoso.practicejournal.feature.maestro.domain.GroupAsk
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkAsk
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkAskRow
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkFacts
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkMaterial
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkRequest
import com.virtuoso.practicejournal.feature.maestro.domain.INTEGER
import com.virtuoso.practicejournal.feature.maestro.domain.ItemDraft
import com.virtuoso.practicejournal.feature.maestro.domain.LineAsk
import com.virtuoso.practicejournal.feature.maestro.domain.LineFacts
import com.virtuoso.practicejournal.feature.maestro.domain.LineResult
import com.virtuoso.practicejournal.feature.maestro.domain.LogAsk
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.domain.LogRequest
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_WRITTEN
import com.virtuoso.practicejournal.feature.maestro.domain.Made
import com.virtuoso.practicejournal.feature.maestro.domain.MaterialAsk
import com.virtuoso.practicejournal.feature.maestro.domain.Named
import com.virtuoso.practicejournal.feature.maestro.domain.namesOfApp
import com.virtuoso.practicejournal.feature.maestro.domain.Naming
import com.virtuoso.practicejournal.feature.maestro.domain.PastAsk
import com.virtuoso.practicejournal.feature.maestro.domain.PastFacts
import com.virtuoso.practicejournal.feature.maestro.domain.PastLine
import com.virtuoso.practicejournal.feature.maestro.domain.PlanAsk
import com.virtuoso.practicejournal.feature.maestro.domain.PlanRow
import com.virtuoso.practicejournal.feature.maestro.domain.PlannedAsk
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.domain.ResultAsk
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewAsk
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewRequest
import com.virtuoso.practicejournal.feature.maestro.domain.STRING
import com.virtuoso.practicejournal.feature.maestro.domain.Scope
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreAsk
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreRequest
import com.virtuoso.practicejournal.feature.maestro.domain.SectionAsk
import com.virtuoso.practicejournal.feature.maestro.domain.SubjectAsk
import com.virtuoso.practicejournal.feature.maestro.domain.TaskAsk
import com.virtuoso.practicejournal.feature.maestro.domain.TieAsk
import com.virtuoso.practicejournal.feature.maestro.domain.Tool
import com.virtuoso.practicejournal.feature.maestro.domain.aboutOf
import com.virtuoso.practicejournal.feature.maestro.domain.asked
import com.virtuoso.practicejournal.feature.maestro.domain.day
import com.virtuoso.practicejournal.feature.maestro.domain.isShort
import com.virtuoso.practicejournal.feature.maestro.domain.number
import com.virtuoso.practicejournal.feature.maestro.domain.partsOf
import com.virtuoso.practicejournal.feature.maestro.domain.resultFor
import com.virtuoso.practicejournal.feature.maestro.domain.schema
import com.virtuoso.practicejournal.feature.maestro.domain.word
import com.virtuoso.practicejournal.feature.performances.data.PerformanceRepository
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.domain.ref
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.sessions.data.Studied
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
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
/** Of a history: how many materials, and how many results of each of their lines. */
private val PAST = listOf(1 to 40, 1 to 20, 1 to 12, 40 to 8, 30 to 5, 20 to 4, 15 to 3, 10 to 2, 5 to 2, 3 to 1, 1 to 1)
/** How many lines of a material, and names of sections left behind. */
private const val LINES = 12
private const val BEHIND = 8
/** Of what a question may look up: days of sessions, days and tasks of the plan, materials of the library. */
private const val MOST_DAYS = 365
private const val MOST_PLANNED = 31
private const val MOST_PLANS = 200
private const val MOST_FOUND = 8
/** Lessons sent with an analysis, the latest. */
private const val MOST_HELD = 12
private val WARMUPS = setOf(LibraryKind.technique, LibraryKind.exercise)
private fun LessonScheduleSlot.minutes() = runCatching { java.time.Duration.between(LocalTime.parse(startTime), LocalTime.parse(endTime)).toMinutes().toInt() }.getOrDefault(0).coerceAtLeast(0)
/** Longest name of a routine or of a group: that of a performance is cut there. */
private const val NAMED = 80

/** Reads the journal and writes what is sent, field by field: nothing leaves the device because a record happened to hold it. */
class Extract(
    private val tasks: TaskRepository, private val sessions: SessionRepository, private val library: LibraryRepository, private val subjects: SubjectRepository, private val lessons: LessonRepository,
    private val questions: QuestionRepository, private val performances: PerformanceRepository, private val routines: RoutineRepository, private val profiles: ProfileRepository, private val clock: Clock, private val lang: () -> Lang, /** What the musician says of themselves. */ private val musician: () -> String?, private val behaviour: () -> Behaviour = { Behaviour() },
) {
    private val language get() = Locale.forLanguageTag(lang().locale).getDisplayName(Locale.ENGLISH)
    /** The app's own names for what is sent, in the language of the musician. */
    fun names(): String { val t = I18n.of(lang()); return namesOfApp(language, listOf(
        "quality, the stars of a result" to t("session.confidenceLabel"), "relaxation" to t("rating.relaxation"), "clean, a result without study methods" to t("methods.without"), "methods" to t("methods.title"), "from memory" to t("memory.played"), "target, a tempo to reach" to t("library.targetTempo"),
        "materials" to t("library.materials"), "sections" to t("segments.label"), "the library" to t("nav.library"), "collections" to t("collections.title"), "tasks" to t("plan.tab.tasks"), "series" to t("plan.tab.series"), "routines" to t("plan.tab.routines"), "the groups of a routine" to t("routine.groups"),
        "sessions" to t("item.tab.sessions"), "performances" to t("nav.performances"), "the programme of a performance" to t("performances.programme"), "homework" to t("homework.addShort"), "questions for the teacher" to t("lessons.questionsForTeacher"),
    )) }
    private fun note(text: String?) = text.orNull()?.trim()?.take(NOTE)
    private fun methodsOf(subjectId: Int?) = subjects[subjectId]?.practiceModifiers.orEmpty()
    private fun subjectsOf(ids: Collection<Int>) = ids.distinct().mapNotNull(subjects::get).map { SubjectAsk(it.name, it.practiceModifiers.orEmpty(), if (taught) lessons.nextLesson(it.id, clock.today()) else null) }
    private val taught get() = profiles.shows(Feature.lessons)
    /** The keys of what has a question waiting for the teacher, by material. */
    private fun waitingOn(itemId: Int) = if (!taught) emptySet() else questions.of(itemId).filter { !it.resolved }.map { SegmentEntry(it.segmentId).key }.toSet()
    private fun PieceEvidence.neverStudied() = toDo.take(BEHIND)
    private fun PieceEvidence.weak() = lowConfidence.take(BEHIND).map { it.ifEmpty { "all of it" } }
    private fun said(event: PerformanceEvent) = "${event.kind.name} in ${daysBetween(clock.today(), event.date)} days"

    // ---------- Lessons ----------

    /** Hours of lesson on a day, as the timetable has them, all subjects added up; 0 while they change nothing. */
    private fun hours(date: String) = if (!taught || behaviour().lessonMinutes == 0) 0.0 else lessonsOn(lessons.teachers(), date).sumOf { it.second.minutes() } / 60.0
    private fun minutesOf(lesson: Lesson) = lesson.recurrenceId?.let(lessons::teacher)?.let { slotForDate(it, lesson.date) }?.minutes()?.takeIf { it > 0 }
    /** The lessons held in the days that are read, where the musician allows it; never the teacher. */
    private fun held(from: String?, to: String?, subject: Int?, notes: Boolean): List<HeldAsk> = if (!taught || !behaviour().lessonsRead) emptyList() else minOf(to ?: clock.today(), clock.today()).let { last ->
        lessons.all().filter { it.date >= from.orEmpty() && it.date <= last && (subject == null || it.subjectId == subject) }.sortedBy { it.date }.takeLast(MOST_HELD)
            .map { l -> HeldAsk(l.date, minutesOf(l), note(l.notes.joinToString(" · ") { it.text }).takeIf { notes }) }
    }

    // ---------- Advice ----------

    /** What there is to do today. */
    fun openTasks(): List<Task> = tasks.on(clock.today()).filter { !it.done && it.skipped != true }
    /** Whether anything was ever logged on what is planned today: without it there is nothing to read. */
    fun hasResults() = openTasks().any { t -> (listOfNotNull(t.itemId) + library.sections(t.plan.sectionIds()).map { it.itemId }).distinct().any { sessions.isStudied(it, library.sectionIds(it)) } }

    /** Whether anything was logged today. */
    fun hasStudied() = clock.today().let { sessions.count(it, it) > 0 }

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

    /** The question about today, or about one `task` of it; null with nothing to read. `wish`: what the musician says of the day. */
    fun advice(notes: Boolean, task: Int? = null, declined: List<String> = emptyList(), wish: String = ""): AdviceAsk? {
        val b = behaviour(); val today = clock.today(); val planned = tasks.on(today); val open = openTasks().filter { task == null || it.id == task }.ifEmpty { return null }
        val named = library.sections(planned.flatMap { it.plan.sectionIds() }).associateBy { it.id }
        fun itemOf(t: Task, e: SegmentEntry) = e.segmentId?.let { named[it]?.itemId } ?: t.itemId
        fun entriesOf(t: Task) = t.plan.ifEmpty { listOf(SegmentEntry()) }
        val pieces = library[open.flatMap { t -> entriesOf(t).mapNotNull { itemOf(t, it) } }.distinct()].associateBy { it.id }
        val linked = linkedTo(pieces.values, planned.mapNotNull { it.itemId }.toSet() + pieces.keys, today)
        val items = pieces + linked.associate { it.first.id to it.first }; val sections = library.sectionsOf(items.keys); val byItem = sections.groupBy { it.itemId }

        val about = Studied(items.keys.toList(), (sections.map { it.id } + named.keys).distinct(), true); val recent = sessions.between(shiftDay(today, -WINDOW), null, about)
        // What was not studied lately still has a last result.
        val history = (open.filter { it.itemId != null }.distinctBy { it.itemId }.flatMap { sessions.newestFor(it, library.sectionIds(it.itemId!!)) } + recent).distinctBy { it.id }.sortedWith(chronological)
        val cache = HashMap<Pair<Int, String>, List<LineResult>>()
        fun resultsOf(item: LibraryItem, e: SegmentEntry) = cache.getOrPut(item.id to e.key) { history.filter { e.segmentId != null || it.itemId == item.id || it.marks.any { m -> m.itemId == item.id } }.mapNotNull { s -> resultFor(e, s.marks)?.let { LineResult(s.date, it, it.minutes ?: minutesOf(s), notesOf(s, it.notes)) } } }

        val lines = open.associateWith { t -> entriesOf(t).mapNotNull { e -> itemOf(t, e)?.let(items::get)?.let { item -> Line(t, item, e, entryLabel(e, named.values.toList()) ?: item.title, resultsOf(item, e), today, null, named[e.segmentId], e.progression != null || tasks.hasTempoRule(t)) } } }
        if (lines.values.flatten().all { it.all.isEmpty() }) return null
        val events = if (b.performances && profiles.shows(Feature.performances)) performances.active().filter { it.date in today..shiftDay(today, AHEAD) }.sortedBy { it.date } else emptyList()
        val programmes = events.associateWith { performances.programmeIds(it.id).toSet() }
        fun eventOf(itemId: Int): PerformanceEvent? = events.find { itemId in programmes.getValue(it) }

        val whole = planned.filter { it.itemId != null && it.plan.sectionIds().isEmpty() }.mapNotNull { it.itemId }.toSet()
        val outside = sections.filter { it.itemId in pieces && it.itemId !in whole && it.id !in named }.map { s -> items.getValue(s.itemId).let { item -> val e = entryOf(s, item); Line(null, item, e, entryLabel(e, listOf(s))!!, resultsOf(item, e), today, "same piece", s) } }
            .sortedWith(compareBy({ eventOf(it.item.id) == null }, { it.figures.evidence.confidence ?: 0 }, { -(it.figures.daysSince ?: Int.MAX_VALUE) })).take(OUTSIDE)
        val beside = linked.map { (item, why) -> val e = SegmentEntry(bpm = item.targetBpm, noteVal = item.noteVal); Line(null, item, e, item.title, resultsOf(item, e), today, why) }
        val materials = Around(items.values, events.isNotEmpty(), notes, ::eventOf, b.homework)
        val lessonDay = hours(today).takeIf { it > 0 }?.let { h -> val minutes = planned.sumOf { t -> t.plan.sumOf { it.minutes ?: 0 } }
            LessonDayAsk(h, (minutes - Math.round(h * b.lessonMinutes).toInt()).coerceAtLeast(0).takeIf { minutes > 0 }) }
        val skipped = if (b.skipped) tasks.skips(today) else emptyMap(); val waiting = items.keys.associateWith(::waitingOn); val hidden = nameless()

        lateinit var last: AdviceAsk
        for (shape in shapes(notes)) {
            val some = open.take(shape.tasks); val ids = LinkedHashMap<Line, String>(); (some.flatMap { lines.getValue(it) } + outside.take(shape.outside) + beside.take(shape.linked)).forEach { ids[it] = "l${ids.size + 1}" }
            val shown = ids.keys.map { it.item }.distinctBy { it.id }; val m = shown.withIndex().associate { (i, item) -> item.id to "m${i + 1}" }; val t = some.withIndex().associate { (i, x) -> x.id to "t${i + 1}" }
            fun ask(line: Line) = line.asked(ids.getValue(line), m.getValue(line.item.id), shape, today, line.facts(waiting))
            val turned = declined.mapNotNull { gone -> val kind = ProposalKind.entries.find { gone.startsWith("$it:") } ?: return@mapNotNull null
                ids.entries.find { (l) -> aboutOf(kind, l.item.id, l.entry.key, l.task?.id) == gone }?.let { DeclinedAsk(kind.name, line = it.value) } ?: some.find { aboutOf(kind, it.itemId, SegmentEntry().key, it.id) == gone }?.let { DeclinedAsk(kind.name, task = t[it.id]) }
            }.takeLast(MOST_TASKS)
            val text = json.encodeToString(AdviceRequest(
                language, today, if (task == null) "day" else "task", musician(), wish.orNull(), subjectsOf(some.map { it.subjectId } + shown.map { it.subjectId }),
                some.map { x -> TaskAsk(t.getValue(x.id), subjects[x.subjectId]?.name.orEmpty(), hidden(x.title), skipped[x.id]?.notice?.level ?: 0, note(x.executionNotes).takeIf { shape.notes }, lines.getValue(x).map(::ask)) },
                shown.map { materials.asked(it, m.getValue(it.id), shape.notes) }, ids.keys.filter { it.task == null }.map(::ask), turned, lessonDay, b.sent,
            ))
            last = AdviceAsk(
                text, ids.entries.associate { (line, id) -> id to line.facts(waiting) }, some.associate { t.getValue(it.id) to (it.id to it.itemId) },
                some.associate { x -> x.id to x.plan.sumOf { it.minutes ?: 0 } }, (some.map { it.subjectId } + shown.map { it.subjectId }).distinct().associateWith(::methodsOf), declined.toSet(), taught, some.size < open.size, wish.isNotBlank(), b,
                if (b.begin != Begin.warmup) emptySet() else some.filter { x -> lines.getValue(x).any { it.item.kind in WARMUPS } }.map { t.getValue(it.id) }.toSet(), lessonDay != null,
            )
            if (text.length <= MOST_SENT) return last
        }
        // A single task longer than all that may be sent: nothing is asked rather than half of it.
        return null
    }
    private fun entryOf(s: Segment, item: LibraryItem) = SegmentEntry(segmentId = s.id, bpm = s.targetBpm ?: item.targetBpm, noteVal = if (s.targetBpm != null) s.noteVal else item.noteVal)
    private fun minutesOf(s: Session) = s.durationMs?.takeIf { s.marks.size == 1 }?.let { Math.round(it / 60000.0).toInt() }
    private fun notesOf(s: Session, own: String?) = listOfNotNull(own.orNull(), s.notes.orNull(), s.nextFocus.orNull()).joinToString(" · ").ifEmpty { null }
    private fun Line.facts(waiting: Map<Int, Set<String>>) = LineFacts(task?.id, item.id, item.subjectId, entry, item.kind.tempo, figures, ruled, entry.key in waiting[item.id].orEmpty())
    private fun Line.asked(id: String, material: String, shape: Shape, today: String, facts: LineFacts): LineAsk {
        val f = figures; val month = shiftDay(today, -28)
        return LineAsk(
            id, material, label, why, (entry.tempo ?: section?.goal ?: item.goal)?.takeIf { item.kind.tempo }?.asked, facts.note?.key, facts.asked, entry.minutes ?: 0, entry.methods.orEmpty(), ruled, f.daysSince, f.held, f.cleanBest?.asked,
            f.methodBest?.let { "${it.tempo!!.asked} with ${it.methods.orEmpty().joinToString()}" }, all.filter { it.date > month }.sumOf { it.minutes ?: 0 }, note(section?.notes).takeIf { shape.notes },
            f.results.takeLast(shape.results).map { it.said(shape.notes) },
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
        val parts = library.sectionsOf(related.map { it.first.id }.toSet())
        val days = sessions.between(shiftDay(today, -90), null, Studied(related.map { it.first.id }, parts.map { it.id }, true)).byMaterial(parts.associate { it.id to it.itemId }).mapValues { (_, all) -> all.maxOf { it.date } }
        return related.filter { it.first.id in days }.sortedWith(compareByDescending<Triple<LibraryItem, Set<Int>, List<Int>>> { (_, a, b) -> a.size + b.size }.thenByDescending { days[it.first.id] }).take(LINKED)
            .map { (item, a, b) -> item to "shares " + (subjects.techniqueNames(a.toList()) + b.mapNotNull { collections[it]?.name }).joinToString() }
    }

    /** What lies around the materials: homework, the teacher's answers, performances. */
    private inner class Around(items: Collection<LibraryItem>, private val onStage: Boolean, notes: Boolean, private val eventOf: (Int) -> PerformanceEvent?, withHomework: Boolean) {
        private val homework = if (!taught || !withHomework) emptyMap() else lessons.withTasks(lessons.assignments().filter { !it.about.isNullOrEmpty() }).filter { (a, tasks) -> isOpenAssignment(a, tasks) }.flatMap { (a) -> a.about!!.map { it.item to a.text } }.groupBy({ it.first }, { it.second })
        private val answers = if (!taught) emptyMap() else items.associate { item -> item.id to questions.of(item.id).filter { !it.answer.isNullOrBlank() } }
        /** How ready what is played is, by performance and material. */
        private val ready = if (!onStage) emptyMap() else items.mapNotNull { eventOf(it.id) }.distinctBy { it.id }.associate { e -> e.id to performances.readiness(e.id).associate { (item, how) -> item.id to how } }
        private fun readyFor(item: LibraryItem) = eventOf(item.id)?.let { ready[it.id]?.get(item.id) }
        fun asked(item: LibraryItem, id: String, notes: Boolean) = MaterialAsk(
            id, item.title, item.composer.orNull(), item.catalog.orNull(), item.kind.name, item.id in homework, eventOf(item.id)?.takeIf { onStage }?.let(::said), readyFor(item)?.neverStudied().orEmpty(), readyFor(item)?.weak().orEmpty(), answers[item.id].orEmpty().size,
            note(item.notes).takeIf { notes }, homework[item.id].orEmpty().mapNotNull(::note).takeIf { notes }.orEmpty(), answers[item.id].orEmpty().takeLast(3).mapNotNull { note("${it.question} — ${it.answer}") }.takeIf { notes }.orEmpty(),
        )
    }

    // ---------- The history ----------

    private class Played(val item: Int?, val session: Session, val mark: SegmentMark?) { val key = (mark ?: SegmentMark()).key; val of = item?.toString() ?: session.snapshot?.taskTitle.orEmpty() }
    /** A material with the results it has, none for one of a programme that was never studied; `how` ready it is, for a performance. */
    private class Past(val item: LibraryItem?, val rows: List<Played>, val how: PieceEvidence? = null)
    /** The names of performances never leave: their kind stands for them, numbered when there are more. Up to 0.11.3 a routine made for one, its group and the tasks of that were called like it, and kept that name once the performance had another: whatever is linked to one is taken for its name. `written`: words that leave as they are; a name in them stays, for the model to know what they speak of. */
    fun nameless(written: String = ""): (String) -> String {
        val linked = routines.all().sortedBy { !it.active }.flatMap { r -> r.groups.filter { it.eventId != null }.flatMap { g -> listOfNotNull(r.name, g.name, g.mergeInto).map { it to (performances[g.eventId]?.kind ?: PerformanceKind.concert) } } }
        val kinds = (linked + performances.active().map { it.name.take(NAMED) to it.kind }).map { (name, kind) -> name.trim().lowercase() to kind }.filter { it.first.isNotEmpty() }.distinctBy { it.first }
        val t = I18n.of(lang())
        val masks = kinds.groupBy({ it.second }, { it.first }).flatMap { (kind, names) -> names.mapIndexed { i, name -> name to t("performances.kind.$kind") + if (i == 0) "" else " ${i + 1}" } }.filter { (name) -> !written.contains(name, true) }.toMap()
        return { text -> masks[text.trim().lowercase()] ?: text }
    }
    /** What became of these tasks, the most skipped first; null without any. Days off and those of performances ask for nothing: only what was done on them counts. */
    private fun planOf(all: List<Task>, hidden: (String) -> String): PlanAsk? {
        val today = clock.today(); val onStage = performances.days(); val studied = tasks.studied(all)
        val counted = all.filter { it.done || it.id in studied || (it.skipped == true || it.date < today) && it.date !in onStage && !profiles.isOff(it.date) }.ifEmpty { return null }
        fun row(name: String, some: List<Task>) = some.filter { !it.done }.partition { it.id in studied }.let { (begun, skipped) -> PlanRow(name, some.distinctBy { it.date }.size, some.size, some.count { it.done }, begun.size, skipped.size, some.sumOf { t -> t.plan.sumOf { it.minutes ?: 0 } }) }
        return PlanAsk(row("all", counted), counted.groupBy { LocalDate.parse(it.date).dayOfWeek }.toSortedMap().map { (day, some) -> row(day.name.lowercase(), some) }, counted.groupBy { hidden(it.title) }.map { (title, some) -> row(title, some) }.sortedByDescending { it.skipped })
    }
    /** The groups of a routine, with at most `most` materials each. */
    private fun groupsOf(routine: StudyRoutine, most: Int, hidden: (String) -> String): List<GroupAsk> {
        val parts = library.sections(routine.groups.flatMap { g -> g.pool.filter { it.type == PoolType.segment }.flatMap { it.ref.members } }.distinct()).associateBy { it.id }
        fun nameOf(e: StudyPoolEntry) = when (e.type) { PoolType.item -> library[e.id]?.title; PoolType.collection -> library.collection(e.id)?.name; PoolType.segment -> e.ref.members.mapNotNull { parts[it] }.ifEmpty { null }?.let { all -> "${library[all[0].itemId]?.title} · ${all.joinToString(" + ") { it.label }}" } }
        return routine.groups.map { g -> GroupAsk(hidden(g.name), g.pool.take(most).mapNotNull(::nameOf), DayOfWeek.entries.mapNotNull { day -> routine.matrix["${day.value % 7}"]?.get(g.id)?.takeIf { it > 0 }?.let { day.name.lowercase() to it } }.toMap()) }
    }
    /** The sessions of `of`, gathered by material and by line, and what was planned where it is asked for; null without either. */
    fun history(of: ReviewOf, notes: Boolean): ReviewAsk? {
        val today = clock.today(); val event = of.event?.let { performances[it] }?.takeIf { profiles.shows(Feature.performances) }; if (of.event != null && event == null) return null
        val routine = routines.active(of.routine); if (of.routine != null && routine == null) return null
        val programme = event?.let { performances.readiness(it.id).sortedByDescending { (_, how) -> how.behind } }; val about = of.item?.let(::listOf) ?: programme?.map { it.first.id }
        // A day is compared with what came before it.
        val from = if (event != null || routine != null) shiftDay(today, -WINDOW) else of.day?.let { shiftDay(it, -WINDOW) } ?: of.days?.let { shiftDay(today, 1 - it) } ?: of.from
        val asked = if (routine == null && !of.skipped) emptyList() else tasks.between(of.day ?: from.orEmpty(), shiftDay(minOf(of.to ?: today, today), 1)).filter { (routine == null || it.studyRoutineId == routine.id) && (of.subject == null || it.subjectId == of.subject) }
        val b = behaviour(); val hidden = nameless(); val plan = planOf(asked, hidden); val own = asked.map { it.id }.toSet()
        val all = sessions.between(from, of.to, about?.let { ids -> Studied(ids, ids.flatMap(library::sectionIds), true) }).filter { (of.subject == null || it.subjectId == of.subject) && (routine == null || it.taskId in own) }
        val sections = library.sections(all.flatMap { s -> s.marks.flatMap { it.members } }.distinct()).associateBy { it.id }
        val played = all.flatMap { s -> s.marks.ifEmpty { listOf(null) }.map { m -> Played(m?.members?.firstNotNullOfOrNull { sections[it]?.itemId } ?: m?.itemId ?: s.itemId, s, m) } }.filter { about == null || it.item in about }
            .let { all -> if (of.day == null) all else all.filter { it.session.date == of.day }.map { it.of to it.key }.toSet().let { that -> all.filter { (it.of to it.key) in that } } }
        if (played.isEmpty() && plan == null) return null
        val counted = played.filter { of.day == null || it.session.date == of.day }
        val items = library[played.mapNotNull { it.item }.distinct()].associateBy { it.id }; val byItem = played.groupBy { it.item }
        val groups = programme?.map { (item, how) -> Past(item, byItem[item.id].orEmpty(), how) } ?: played.groupBy { it.of }.values.sortedByDescending { it.size }.map { Past(items[it[0].item], it) }
        fun nameOf(p: Past) = p.item?.title ?: p.rows[0].session.snapshot.let { it?.itemTitle ?: it?.taskTitle.orEmpty() }
        val waiting = groups.mapNotNull { it.item?.id }.associateWith(::waitingOn)
        val parts = if (routine != null && b.changes.isEmpty()) b.parts - Part.next else b.parts
        // Done, and half of what was begun, of what the routine planned.
        val works = plan?.all?.takeIf { routine != null && b.works > 0 && it.planned > 0 }?.let { WorksAsk((2 * it.done + it.begun) * 50 / it.planned, b.works) }
        val subject = of.subject ?: of.item?.let { library[it]?.subjectId } ?: routine?.subjectId
        // Fewer materials first when there is only one to speak of: all of the results it has.
        for ((many, results) in PAST.drop(if (groups.size == 1) 0 else 3)) for (words in listOf(notes, false).distinct()) {
            val lines = LinkedHashMap<String, PastFacts>()
            val text = json.encodeToString(ReviewRequest(language, today, musician(), event?.let(::said), of.day, taught, counted.distinctBy { it.session.id }.size, counted.distinctBy { it.session.date }.size, groups.take(many).map { p ->
                val item = p.item; val rows = p.rows; val tempo = item?.kind?.tempo != false
                PastAsk(
                    if (item == null) hidden(nameOf(p)) else item.title, subjects[item?.subjectId ?: rows[0].session.subjectId]?.name, item?.composer.orNull(), item?.kind?.name, item?.goal?.takeIf { tempo }?.asked, rows.distinctBy { it.session.id }.size, rows.sumOf { it.mark?.minutes ?: minutesOf(it.session) ?: 0 },
                    rows.firstOrNull()?.session?.date, rows.lastOrNull()?.session?.date, p.how?.neverStudied().orEmpty(), p.how?.weak().orEmpty(),
                    rows.groupBy { it.key }.values.sortedByDescending { it.size }.take(LINES).ifEmpty { listOf(emptyList()) }.map { own ->
                        val mark = own.lastOrNull()?.mark; val label = mark?.members?.mapNotNull { sections[it]?.label }?.joinToString(" + ")?.orNull(); val entry = SegmentEntry(mark?.segmentId, mark?.with); val id = "l${lines.size + 1}"
                        val f = Figures(own.map { r -> LineResult(r.session.date, r.mark ?: SegmentMark(), r.mark?.minutes ?: minutesOf(r.session), notesOf(r.session, r.mark?.notes)) }, today); val asked = entry.key in item?.let { waiting[it.id] }.orEmpty()
                        // How long ago it was will not be true any more when the analysis is read again.
                        lines[id] = PastFacts(listOfNotNull(nameOf(p), label).joinToString(" · "), item?.id, entry, f.evidence.copy(days = null), asked)
                        PastLine(id, label, own.size, f.firstClean?.asked, f.cleanBest?.asked, f.methodBest?.tempo?.asked, f.held, f.daysSince, asked, f.results.takeLast(results).map { it.said(words) })
                    },
                )
            }, plan?.let { it.copy(tasks = it.tasks.take(maxOf(many, results, LINES))) }, routine?.let { groupsOf(it, maxOf(many, results, LINES), hidden) }, works, held(from, of.to, subject, words), b.sent))
            if (text.length <= MOST_SENT) return ReviewAsk(text, lines, PastFacts("", of.item), of.subject, taught, b, parts, works)
        }
        return null
    }
    private fun LineResult.said(words: Boolean) = ResultAsk(date, mark.tempo?.asked, mark.confidence, mark.relaxation, mark.fromMemory, mark.methods.orEmpty().takeIf { !mark.isClean }.orEmpty(), minutes, note(notes).takeIf { words })

    /** The line of a task whose clean tempo has stopped below its target, by name (null for the whole), and the sessions since its best; null without one. Nothing is sent to know it. */
    fun stopped(task: Task): Pair<String?, Int>? {
        val item = library[task.itemId]?.takeIf { it.kind.tempo && !tasks.hasTempoRule(task) } ?: return null; val sections = library.sectionsOf(item.id); val today = clock.today()
        val past = sessions.between(shiftDay(today, -WINDOW), null, Studied(listOf(item.id), sections.map { it.id }, true)).sortedWith(chronological)
        return task.plan.ifEmpty { listOf(SegmentEntry()) }.filter { it.progression == null }.mapNotNull { e ->
            val section = sections.find { it.id == e.segmentId }; val goal = e.tempo ?: section?.goal ?: item.goal ?: return@mapNotNull null
            val f = Figures(past.mapNotNull { s -> resultFor(e, s.marks)?.let { LineResult(s.date, it, null) } }, today)
            if (f.held >= behaviour().stopped && f.cleanBest!!.speed < goal.speed) entryLabel(e, sections) to f.held - 1 else null
        }.maxByOrNull { it.second }
    }

    // ---------- A session told in words ----------

    fun log(text: String, facts: LogFacts): LogAsk { val ids = facts.sections.withIndex().associate { (i, s) -> "s${i + 1}" to s }
        val said = text.trim().take(MOST_WRITTEN); val title = nameless(said)(facts.title); return LogAsk(json.encodeToString(LogRequest(language, said, title, ids.map { (id, s) -> SectionAsk(id, s.second) }, facts.methods, facts.tempo)), said, LogFacts(title, facts.sections, facts.methods, facts.tempo), ids.mapValues { it.value.first }) }

    /** The question about the pages of a score. With them go the names the editor holds, and nothing else of the journal. */
    fun score(facts: ScoreFacts, pages: Int): ScoreAsk { val ids = facts.sections.indices.associateBy { "s${it + 1}" }
        return ScoreAsk(json.encodeToString(ScoreRequest(language, pages, facts.title.trim().orNull(), facts.composer.orNull(), ids.map { (id, i) -> facts.sections[i].let { s -> SectionAsk(id, s.label, s.barStart?.let { "$it-${s.barEnd}" }) } }, facts.techniques.map { it.second })), facts, ids) }

    // ---------- Quick decisions ----------

    /** Which materials these texts name, each with the subject it is of (null: any). All together when that is not too long, else one by one and, if need be, among fewer materials. */
    fun ties(texts: List<Pair<String, Int?>>): List<TieAsk> {
        val today = clock.today(); val all = subjects.active().map { it.id }; val shelf = Shelf(texts.flatMap { (_, subject) -> subject?.let(::listOf) ?: all }.distinct(), texts, emptyList(), today)
        fun ask(some: List<Pair<String, Int?>>, most: Int): TieAsk { val of = some.map { (_, subject) -> shelf.ordered.filter { subject == null || it.subjectId == subject } }
            return TieAsk(some.map { (text) -> text.trim().take(MOST_WRITTEN).let { it to partsOf(it, lang().and) } }, of.map { items -> items.take(most).withIndex().associate { (i, item) -> "m$i" to item } }, of.any { it.size > most }) }
        return ask(texts, Int.MAX_VALUE).takeIf { it.ask.isShort }?.let(::listOf) ?: texts.map { one -> FEWER.map { it.first }.distinct().firstNotNullOfOrNull { most -> ask(listOf(one), most).takeIf { it.ask.isShort } } ?: ask(listOf(one), 1) }
    }
    /** The sections of what they name; with `planning`, also when and how to practice it. */
    fun details(of: List<Naming>, planning: List<HomeworkFacts>? = null) = DetailAsk(of, library.sectionsOf(of.flatMap { it.named.items.keys }.map { it.id }.toSet()).groupBy { it.itemId }, planning?.map { methodsOf(it.subject) })
    /** The materials tied to a homework by hand, as if its words had named them. */
    fun tied(homework: Assignment): Naming? = homework.about?.takeIf { it.isNotEmpty() }?.let { about -> val parts = partsOf(homework.text, lang().and); Naming(homework.text, parts, Named(library[about.map { it.item }].filter { it.active }.associateWith { parts }, true), about) }
    /** What planning these homework needs to know of each, at most [HOMEWORK] of them. */
    fun facts(of: List<Assignment>): List<HomeworkFacts> = of.take(HOMEWORK).let { some -> val given = lessons[some.map { it.lessonId }].associateBy { it.id }; some.map { a -> given.getValue(a.lessonId).let { facts(a, it.subjectId, daysFor(it.subjectId, it.date, clock.today())) } } }
    private fun facts(a: Assignment, subject: Int, days: List<String>) = HomeworkFacts(a, subject, days.toSet(), days.filter { hours(it) > 0 }.toSet())

    // ---------- Homework ----------

    /** The materials of some subjects, the ones the `texts` name (or that are `tied` to them) first, then the last practiced. */
    private inner class Shelf(of: List<Int>, texts: List<Pair<String, Int?>>, tied: List<Int>, today: String) {
        val items = of.flatMap(library::ofSubject); val sections = library.sectionsOf(items.map { it.id }.toSet())
        val lately = sessions.between(shiftDay(today, -WINDOW), null, Studied(items.map { it.id }, sections.map { it.id }, true)).byMaterial(sections.associate { it.id to it.itemId }).filterKeys { id -> items.any { it.id == id } }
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

    /** The question about these homework, at most [HOMEWORK] of them; null without any. `named`: materials already recognized in them. */
    fun homework(of: List<Assignment>, named: Collection<Int> = emptyList()): HomeworkAsk? {
        val some = of.take(HOMEWORK).ifEmpty { return null }; val today = clock.today(); val given = lessons[some.map { it.lessonId }].associateBy { it.id }
        val taught = some.map { given.getValue(it.lessonId).subjectId }.distinct(); val shelf = Shelf(taught, some.map { it.text to given.getValue(it.lessonId).subjectId }, some.flatMap { a -> a.about.orEmpty().map { it.item } } + named, today); val sections = shelf.sections; val known = shelf.named
        val days = some.associate { a -> given.getValue(a.lessonId).let { l -> a.id to daysFor(l.subjectId, l.date, today) } }; val busy = tasks.between(today, shiftDay(today, HOMEWORK_DAYS + 1)).groupingBy { it.date }.eachCount()
        for ((many, detailed) in FEWER) {
            val shown = shelf.ordered.take(many); val m = shown.withIndex().associate { (i, item) -> item.id to "m${i + 1}" }
            val open = shelf.detailed(shown, detailed); val s = sections.filter { it.itemId in open }.withIndex().associate { (i, x) -> "s${i + 1}" to x }; val parts = s.entries.groupBy { it.value.itemId }
            val text = json.encodeToString(HomeworkRequest(
                language, today, musician(), some.mapIndexed { i, a -> val l = given.getValue(a.lessonId); HomeworkAskRow("h${i + 1}", a.text.take(HOMEWORK_TEXT), subjects[l.subjectId]!!.name, l.date, lessons.nextLesson(l.subjectId, l.date), a.about.orEmpty().mapNotNull { m[it.item] }) }, subjectsOf(taught),
                shown.map { item -> HomeworkMaterial(
                    m.getValue(item.id), subjects[item.subjectId]!!.name, item.title, item.composer.orNull(), item.catalog.orNull(), shelf.lately[item.id]?.takeIf { item.id in known }?.sortedWith(chronological)?.lastOrNull { x -> x.marks.any { it.isClean && it.tempo != null } }?.let { resultFor(SegmentEntry(), it.marks)?.tempo?.asked },
                    item.goal?.takeIf { item.id in known && item.kind.tempo }?.asked, parts[item.id].orEmpty().map { (id, x) -> SectionAsk(id, x.label, x.barStart?.let { "$it-${x.barEnd ?: it}" }) },
                ) }, (0..HOMEWORK_DAYS).map { shiftDay(today, it) }.map { DayAsk(it, busy[it] ?: 0, profiles.profile?.isOff(it) == true, hours(it).takeIf { h -> h > 0 }) },
            ))
            if (text.length <= MOST_SENT) return HomeworkAsk(text, some.withIndex().associate { (i, a) -> "h${i + 1}" to facts(a, given.getValue(a.lessonId).subjectId, days.getValue(a.id)) }, shown.associateBy { m.getValue(it.id) }, s, taught.associateWith(::methodsOf), behaviour())
        }
        return null
    }

    // ---------- From a text to the library and the plan ----------

    /** The question about words of the musician's, or about a `homework`; null when that is gone, or is too long. `named`: materials already recognized in them. A `question` is told of all that is planned, whatever may be suggested, and names also the materials left out: [journal] finds them. */
    fun compose(text: String, homework: Assignment?, scope: Scope, named: Collection<Int> = emptyList(), question: Boolean = false): ComposeAsk? {
        val lesson = homework?.let { lessons[it.lessonId] ?: return null }; val today = clock.today(); val words = text.trim().take(MOST_WRITTEN).ifEmpty { return null }; val hidden = nameless(words)
        val taught = subjects.active().filter { lesson == null || it.id == lesson.subjectId }.ifEmpty { return null }; val p = taught.withIndex().associate { (i, s) -> s.id to "p${i + 1}" }
        val running = if (question || Made.series in scope.made) tasks.series().filter { it.subjectId in p && it.collectionId == null && !tasks.isOver(it) } else emptyList(); val drawn = if (question || Made.routine in scope.made) routines.active().filter { it.subjectId in p } else emptyList()
        val events = if ((question || Made.event in scope.made) && profiles.shows(Feature.performances)) performances.active().filter { it.date >= today }.sortedBy { it.date }.map { EventDraft(it, performances.programmeIds(it.id)) } else emptyList()
        val shelf = Shelf(taught.map { it.id }, (words.split(',', ';', '\n').filter { it.isNotBlank() }.take(MOST_PIECES) + words).map { it to lesson?.subjectId }, homework?.about.orEmpty().map { it.item } + named, today); val parts = shelf.sections.groupBy { it.itemId }; val next = lesson?.let { lessons.nextLesson(it.subjectId, it.date) }?.takeIf { it > today }
        for ((many, detailed) in FEWER) {
            val shown = shelf.ordered.take(many); val known = if (question) shelf.ordered else shown; val m = known.withIndex().associate { (i, item) -> item.id to "m${i + 1}" }; val open = shelf.detailed(shown, detailed); val s = shelf.sections.filter { question || it.itemId in open }.withIndex().associate { (i, x) -> x.id to "s${i + 1}" }
            val some = running.takeLast(many); val drawing = drawn.take(many); val coming = events.take(many); val r = some.withIndex().associate { (i, x) -> "r${i + 1}" to x }; val d = drawing.withIndex().associate { (i, x) -> "d${i + 1}" to x }; val e = coming.withIndex().associate { (i, x) -> "e${i + 1}" to x }
            val g = d.flatMap { (id, x) -> x.groups.map { id to it } }.withIndex().associate { (i, x) -> "g${i + 1}" to x }
            val request = json.encodeToString(ComposeRequest(
                language, today, words, if (question) "a question of the musician" else if (homework == null) "the musician" else "homework given in a lesson", musician(), scope.kinds, lesson?.let { p[it.subjectId] }, next, taught.map { ComposeSubject(p.getValue(it.id), it.name, it.practiceModifiers.orEmpty()) },
                shown.map { item -> material(m.getValue(item.id), p.getValue(item.subjectId), item, parts[item.id].orEmpty().filter { item.id in open }, s) },
                r.map { (id, x) -> ComposeSeries(id, x.title, m[x.itemId], x.plan.sectionIds().mapNotNull(s::get), x.rule.days.orEmpty(), x.rule.everyXDays ?: 0, x.rule.endDate, x.plan.firstOrNull()?.tempo?.asked, x.plan.sumOf { it.minutes ?: 0 }, x.plan.flatMap { it.methods.orEmpty() }.distinct()) },
                d.map { (id, x) -> ComposeRoutine(id, hidden(x.name.orEmpty()), p.getValue(x.subjectId), x.weeksAhead, g.filterValues { it.first == id }.map { (own, pair) -> val group = pair.second
                    ComposeGroup(own, hidden(group.name), group.pool.mapNotNull { if (it.type == PoolType.item) m[it.id] else if (it.type == PoolType.segment) s[it.id] else null }.distinct(), (0..6).map { x.matrix["$it"]?.get(group.id) ?: 0 }) }) },
                e.map { (id, x) -> ComposeEvent(id, x.event.kind.name, x.event.date, x.programme.mapNotNull(m::get)) },
            ))
            if (request.length <= MOST_SENT) return ComposeAsk(
                request, scope, today, next?.let { shiftDay(it, -1) }, profiles::isOff, library.active(), taught.associateBy { p.getValue(it.id) }, known.associate { m.getValue(it.id) to ItemDraft(it, parts[it.id].orEmpty()) }, shelf.sections.filter { it.id in s }.associateBy { s.getValue(it.id) }, r, d, g, e, homework?.text, question, known.size - shown.size, hidden, behaviour(),
            )
        }
        return null
    }
    private fun material(id: String, subject: String, item: LibraryItem, sections: List<Segment>, ids: Map<Int, String>): ComposeMaterial { fun tempo(goal: Tempo?) = goal?.takeIf { item.kind.tempo }?.asked
        return ComposeMaterial(id, subject, item.kind.name, item.title, item.composer.orNull(), item.catalog.orNull(), tempo(item.goal), sections.map { x -> ComposeSection(ids.getValue(x.id), x.label, x.barStart?.let { "$it-${x.barEnd ?: it}" }, tempo(x.goal)) }) }

    /** What a model may look up in the journal to answer a question: the same that is sent elsewhere, with the same ids, and never more than what `notes` allows. */
    fun journal(asked: ComposeAsk, notes: Boolean): List<Tool> {
        fun found(text: String?) = Found(text ?: "Nothing there.")
        val subjectIds = asked.subjects.entries.associate { it.value.id to it.key }; val sectionIds = asked.sections.entries.associate { it.value.id to it.key }
        return listOfNotNull(
            Tool("sessions", "The practice sessions of one material (its id), of a performance to come (its id, with how ready each piece is), or of everything when both are \"\". \"days\": only the last so many, 0 for all of them.", schema("material" to STRING, "performance" to STRING, "days" to INTEGER)) { a ->
                val item = a.word("material"); val event = a.word("performance"); val days = a.number("days").takeIf { it > 0 }?.coerceAtMost(MOST_DAYS)
                if (item.isNotEmpty() && item !in asked.materials || event.isNotEmpty() && event !in asked.events) found("There is no such id.")
                else found(history(ReviewOf(asked.materials[item]?.item?.id, days = days ?: MOST_DAYS.takeIf { item.isEmpty() && event.isEmpty() }, event = asked.events[event]?.event?.id.takeIf { item.isEmpty() }), notes)?.text)
            },
            Tool("tasks", "What is planned on the days from \"from\" to \"to\" (YYYY-MM-DD, at most $MOST_PLANNED days), and whether it was done.", schema("from" to STRING, "to" to STRING)) { a ->
                val from = a.day("from") ?: clock.today(); val to = minOf(a.day("to") ?: from, shiftDay(from, MOST_PLANNED - 1)); val all = tasks.between(from, shiftDay(to, 1)).filter { it.subjectId in subjectIds }
                found(json.encodeToString(all.map { PlannedAsk(it.date, asked.hidden(it.title), subjects[it.subjectId]?.name.orEmpty(), it.plan.sumOf { e -> e.minutes ?: 0 }, it.done, it.skipped == true) }.take(MOST_PLANS)))
            },
            if (asked.left == 0) null else Tool("find_material", "Looks in the library for the materials these words name: title, composer, number. The message holds only part of it.", schema("words" to STRING)) { a ->
                val items = asked.materials.entries.associate { it.value.item.id to it.key }; val all = homeworkMatches(a.word("words"), asked.materials.values.map { it.item }, asked.sections.values.toList(), emptyList())
                found(all.map { it.item }.distinct().take(MOST_FOUND).mapNotNull { items[it] }.map { id -> asked.materials.getValue(id).let { (item, parts) -> material(id, subjectIds.getValue(item.subjectId), item, parts, sectionIds) } }.ifEmpty { null }?.let(json::encodeToString))
            },
        )
    }
}
