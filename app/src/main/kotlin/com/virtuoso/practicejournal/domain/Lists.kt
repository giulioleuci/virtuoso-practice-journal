package com.virtuoso.practicejournal.domain

/** Whether another entry already has this name, ignoring case. */
fun nameTaken(names: List<Pair<Int, String>>, name: String, ownId: Int? = null) = names.any { it.first != ownId && it.second.equals(name, ignoreCase = true) }

data class LibraryFilter(
    val subjectId: Int? = null, val kind: LibraryKind? = null, val composer: String? = null, val collectionId: Int? = null, val techniqueId: Int? = null,
    val favoritesOnly: Boolean = false, val repertoireOnly: Boolean = false,
)

/** Items passing every filter that is set. */
fun filterLibrary(items: List<LibraryItem>, f: LibraryFilter, links: List<CollectionItem> = emptyList()): List<LibraryItem> {
    val inCollection = f.collectionId?.let { id -> links.filter { it.collectionId == id }.map { it.itemId }.toSet() }
    return items.filter { i ->
        (f.subjectId == null || i.subjectId == f.subjectId) && (f.kind == null || i.kind == f.kind) && (f.composer == null || i.composer == f.composer) && (inCollection == null || i.id in inCollection) &&
            (f.techniqueId == null || f.techniqueId in i.techniqueIds.orEmpty()) && (!f.favoritesOnly || i.isFavorite == true) && (!f.repertoireOnly || i.inRepertoire == true)
    }
}

enum class LibrarySort { recent, title, titleDesc, composer }

fun sortLibrary(items: List<LibraryItem>, by: LibrarySort, locale: String, repertoireFirst: Boolean = false, favoritesFirst: Boolean = false): List<LibraryItem> {
    val names = alphabetical(locale); val title = compareBy<LibraryItem, String>(names) { it.title }
    val order = when (by) {
        LibrarySort.recent -> compareByDescending { it.createdAt }
        LibrarySort.titleDesc -> title.reversed()
        LibrarySort.composer -> compareBy<LibraryItem, String>(names) { it.composer.orEmpty() }.then(title)
        LibrarySort.title -> title
    }
    return items.sortedWith(compareByDescending<LibraryItem> { repertoireFirst && it.inRepertoire == true }.thenByDescending { favoritesFirst && it.isFavorite == true }.then(order))
}

enum class PlanStatus { all, active, done }
data class PlanFilter(val seriesOnly: Boolean = false, val upcomingOnly: Boolean = true, val status: PlanStatus = PlanStatus.all, val subjectId: Int? = null, val query: String = "")

/** Tasks of the plan page: open ones first by date, then the done ones, latest first. A series root is dated at its start, so "from today" would hide every running series. */
fun filterPlan(tasks: List<Task>, f: PlanFilter, today: String): List<Task> = tasks.filter {
    (!f.seriesOnly || it.recurrence != null) && (!f.upcomingOnly || it.recurrence != null || it.date >= today) && (f.status == PlanStatus.all || it.done == (f.status == PlanStatus.done)) &&
        (f.subjectId == null || it.subjectId == f.subjectId) && matchesSearch(f.query, it.title)
}.let { kept -> kept.filter { !it.done }.sortedBy { it.date } + kept.filter { it.done }.sortedByDescending { it.date } }

enum class DiaryOrder { routine, title, created }

fun sortDiaryTasks(tasks: List<Task>, routines: List<StudyRoutine>, order: DiaryOrder, locale: String): List<Task> {
    val byId = routines.associateBy { it.id }
    val open = compareBy<Task> { it.done }
    val by = when (order) {
        DiaryOrder.routine -> open.thenBy { it.importance ?: TaskImportance.medium }.thenBy { it.studyRoutineId == null }.thenBy { it.studyRoutineId ?: 0 }.thenBy { task -> byId[task.studyRoutineId]?.let { routineTaskOrder(task, it) } ?: Int.MAX_VALUE }
        DiaryOrder.title -> open.thenBy(natural(locale)) { it.title }
        DiaryOrder.created -> open
    }
    return tasks.sortedWith(by.thenBy { it.createdAt }.thenBy { it.id })
}

/** The day's tasks in order, with neighbours of the same subject gathered under one heading. */
fun diaryTaskGroups(tasks: List<Task>, routines: List<StudyRoutine>, order: DiaryOrder, locale: String): List<Pair<Int, List<Task>>> =
    sortDiaryTasks(tasks, routines, order, locale).fold(mutableListOf<Pair<Int, MutableList<Task>>>()) { groups, task ->
        groups.lastOrNull()?.takeIf { it.first == task.subjectId }?.second?.add(task) ?: groups.add(task.subjectId to mutableListOf(task))
        groups
    }

// ---------- History ----------

enum class HistoryGrouping { task, day, item, segment }
data class HistoryGroup(val key: String, val label: String, val sub: String?, val sessions: List<Session>, val subjectIds: List<Int>)

/** Sessions of the history page gathered under a heading. A session counts under every section it marked, as on the section's own page. */
fun groupSessions(sessions: List<Session>, by: HistoryGrouping, newestFirst: Boolean, items: Map<Int, LibraryItem>, segments: Map<Int, Segment>, collections: Map<Int, Collection>, t: I18n): List<HistoryGroup> {
    fun headings(s: Session): List<Triple<String, String, String?>> {
        val collection = collections[s.collectionId]
        // A deleted material is no longer among the active items: its snapshot keeps the name.
        val title = items[s.itemId]?.title ?: s.snapshot?.itemTitle
        val material = title ?: collection?.name
        return when (by) {
            HistoryGrouping.day -> listOf(Triple("d:${s.date}", formatDate(s.date, t.lang, DateStyle.weekdayMedium), null))
            HistoryGrouping.task -> listOf(Triple("t:${s.taskId ?: "s${s.id}"}", s.snapshot?.taskTitle ?: t("history.untitled"), material))
            HistoryGrouping.item -> listOf(if (collection != null) Triple("c:${collection.id}", collection.name, t("history.collection")) else Triple("i:${s.itemId ?: "none"}", title ?: t("history.noItem"), null))
            HistoryGrouping.segment -> s.marks.sectionIds().map { id -> Triple("s:$id", s.snapshot?.segments?.find { it.id == "$id" }?.label ?: segments[id]?.label ?: t("history.noSegment"), material) }
                .ifEmpty { listOf(Triple("s:none", t("history.noSegment"), material)) }
        }
    }
    val time = compareBy<Session>({ it.date }, { it.createdAt }).let { if (newestFirst) it.reversed() else it }
    return sessions.flatMap { s -> headings(s).map { it to s } }.groupBy { it.first.first }.map { (key, rows) ->
        // A subtitle names the material only while every session of the group shares it.
        HistoryGroup(key, rows[0].first.second, rows.map { it.first.third }.distinct().singleOrNull(), rows.map { it.second }.sortedWith(time), rows.mapNotNull { it.second.subjectId }.distinct())
        // Either way a group stands where its latest session does.
    }.sortedWith(compareBy(time) { if (newestFirst) it.sessions.first() else it.sessions.last() })
}

// ---------- Printed summary ----------

enum class SummaryPreset(val days: Int) { week(7), fortnight(14), month(30), custom(0) }
data class SummaryPeriod(val from: String, val to: String, /** Homework given at the lesson that opens the period belongs to it. */ val lessonFrom: String) {
    val days get() = daysBetween(from, to) + 1
    /** As many days right before the period, for the tempo comparison. */
    val previous get() = shiftDay(from, -days) to shiftDay(from, -1)
}

/** Days the summary covers. A custom range typed backwards is read as swapped. The last of `lessons` before the period end starts it
 *  the day after: it can only shorten the period, never widen it. */
fun summaryPeriod(preset: SummaryPreset, custom: Pair<String, String>, today: String, lessons: List<Lesson>): SummaryPeriod {
    val (from, to) = if (preset == SummaryPreset.custom) custom.toList().sorted() else listOf(shiftDay(today, 1 - preset.days), today)
    val lastLesson = lessons.map { it.date }.filter { it < minOf(to, today) && it >= from }.maxOrNull()
    return SummaryPeriod(lastLesson?.let { shiftDay(it, 1) } ?: from, to, lastLesson ?: from)
}

/** Homework of the `lessons` held in [from, to], ignored homework left out. */
fun assignmentsBetween(assignments: List<Assignment>, lessons: List<Lesson>, from: String, to: String): List<Assignment> =
    lessons.filter { it.date in from..to }.map { it.id }.toSet().let { ids -> assignments.filter { it.lessonId in ids && it.ignored != true } }

/** `delta`: change of the top tempo from the previous period, in the target's note value (else the reached one's). */
data class ReportRow(val key: String, val title: String, val count: Int, val top: Tempo?, val delta: Int?)
data class PieceRow(val piece: ReportRow, val composer: String?, val fragments: List<ReportRow>)

private fun List<Tempo?>.fastest() = filterNotNull().maxByOrNull { it.speed }

/** One row per material studied in `sessions`, most studied first, with one fragment per section or group of sections. */
fun pieceReport(sessions: List<Session>, previous: List<Session>, items: List<LibraryItem>, segments: List<Segment>, untitled: String): List<PieceRow> {
    val itemById = items.associateBy { it.id }; val names = segments.associate { it.id to it.label }
    fun pieceKey(s: Session, title: String) = if (s.itemId != null) "item:${s.itemId}" else if (s.taskId != null) "task:${s.taskId}" else "free:${s.subjectId}:$title"
    val before = previous.flatMap { s ->
        val key = pieceKey(s, s.snapshot?.itemTitle ?: s.snapshot?.taskTitle.orEmpty())
        s.marks.flatMap { m -> listOfNotNull(key, if (m.segmentId == null) null else "$key#${m.key}").map { it to m.tempo } }
    }.groupBy({ it.first }, { it.second }).mapValues { it.value.fastest() }
    fun row(key: String, title: String, count: Int, top: Tempo?, target: NoteVal?): ReportRow {
        val unit = target ?: top?.noteVal; val then = before[key]
        return ReportRow(key, title, count, top, if (top != null && then != null && unit != null) Math.round(top.inUnits(unit) - then.inUnits(unit)).toInt() else null)
    }
    fun title(s: Session) = itemById[s.itemId]?.title ?: s.snapshot?.itemTitle ?: s.snapshot?.taskTitle ?: untitled
    return sessions.groupBy { pieceKey(it, title(it)) }.map { (key, all) ->
        val tops = all.mapNotNull { topMark(it.marks) }
        val fragments = all.flatMap { s -> s.marks.filter { it.segmentId != null }.map { s to it } }.groupBy { it.second.key }.map { (id, rows) ->
            // A group is its own fragment, named after its sections.
            row("$key#$id", rows[0].second.members.joinToString(" + ") { names[it] ?: untitled }, rows.distinctBy { it.first.id }.size, rows.map { it.second.tempo }.fastest(), rows.firstNotNullOfOrNull { it.second.targetNoteVal })
        }
        PieceRow(row(key, title(all[0]), all.size, tops.map { it.tempo }.fastest(), tops.firstNotNullOfOrNull { it.targetNoteVal }), itemById[all[0].itemId]?.composer ?: all[0].snapshot?.itemComposer, fragments)
    }.sortedByDescending { it.piece.count }
}
