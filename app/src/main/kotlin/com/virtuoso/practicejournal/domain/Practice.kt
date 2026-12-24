package com.virtuoso.practicejournal.domain


// ---------- Results of a session ----------

/** Mark with the highest tempo, carrying its note value. */
fun topMark(marks: List<SegmentMark>): SegmentMark? = marks.filter { it.tempo != null }.maxByOrNull { it.tempo!!.speed }

/** Mean of one rating over the marks that have it. */
fun meanRating(marks: List<SegmentMark>, key: RatingKey): Double? = marks.mapNotNull { key.of(it)?.takeIf { v -> v != 0 } }.meanOrNull()
fun meanConfidence(marks: List<SegmentMark>) = meanRating(marks, RatingKey.confidence)
@JvmName("intMean") private fun List<Int>.meanOrNull() = if (isEmpty()) null else average()
private fun List<Double>.meanOrNull() = if (isEmpty()) null else average()

/** Ratings a new session still needs on this mark: confidence, plus relaxation when the progression rule counts it; mood and focus are optional. */
fun missingRatings(mark: SegmentMark): List<RatingKey> = listOfNotNull(
    RatingKey.confidence.takeIf { mark.confidence == null }, RatingKey.relaxation.takeIf { mark.progression?.minRelaxation != null && mark.relaxation == null },
)

/** Mean reached/target tempo over the marks that have both (1 = target reached); `goal` overrides the target stored in a mark. */
fun tempoAttainment(marks: List<SegmentMark>, goal: (SegmentMark) -> Tempo? = { null }): Double? = marks.mapNotNull { m ->
    val target = goal(m) ?: m.target
    val reached = m.tempo
    if (reached == null || target == null || target.speed <= 0) null else reached.speed.toDouble() / target.speed
}.meanOrNull()

data class SummaryRow(
    val key: String, val label: String, val tempo: Tempo, val previous: Tempo?,
    /** Share of the target tempo reached, rounded; absent without a target. */
    val targetPct: Int?,
    /** Faster than every earlier tempo of this section (and there was at least one). */
    val record: Boolean,
    val confidence: Int?,
) { val reachedTarget get() = (targetPct ?: 0) >= 100 }

/** One row per logged section that has a tempo, compared with its previous result and its history; tempos compare by normalized speed. */
fun sessionSummary(marks: List<SegmentMark>, previous: List<SegmentMark>, history: List<Session>, label: (SegmentMark) -> String): List<SummaryRow> = marks.mapNotNull { m ->
    val tempo = m.tempo ?: return@mapNotNull null
    val before = lastMarkFor(previous, m)
    val earlier = history.flatMap { it.marks }.filter { it.key == m.key }.mapNotNull { it.tempo?.speed }
    SummaryRow(m.key, label(m), tempo, before?.tempo, m.target?.let { Math.round(tempo.speed.toDouble() / it.speed * 100).toInt() },
        earlier.isNotEmpty() && tempo.speed > earlier.max(), m.confidence)
}

/** What a session is about: the task it was opened from (`taskId` set) or a free choice of subject and content. */
data class SessionTarget(
    val taskId: Int? = null, val subjectId: Int, val linkType: TaskLinkType? = null, val itemId: Int? = null, val collectionId: Int? = null, val title: String,
    val plan: List<SegmentEntry> = emptyList(),
) { val scope get() = linkType ?: if (collectionId != null) TaskLinkType.collection else if (itemId != null) TaskLinkType.item else TaskLinkType.free }
val Task.target get() = SessionTarget(id, subjectId, linkType, itemId, collectionId, title, plan)

// ---------- Statistics ----------

data class PracticeStats(
    val activeDays: Int, val sessionsPerActiveDay: Double?, val bestDay: Pair<String, Int>?,
    /** Sessions per weekday, 0 = Sunday. */
    val weekdays: List<Int>,
    /** Absent when no session in the window has a duration. */
    val minutes: Minutes?,
) { data class Minutes(val total: Double, val perDay: Double, val perActiveDay: Double, val bestDay: Pair<String, Double>) }

/** Practice statistics for sessions dated in [from, to] (inclusive day keys). */
fun practiceStats(sessions: List<Session>, from: String, to: String): PracticeStats {
    val inWindow = sessions.filter { it.date in from..to }
    val byDay = inWindow.groupBy { it.date }.toSortedMap()
    val minutes = byDay.mapNotNull { (day, list) -> list.mapNotNull { it.durationMs }.ifEmpty { null }?.let { day to it.sum() / 60000.0 } }
    val total = minutes.sumOf { it.second }
    return PracticeStats(
        byDay.size, if (byDay.isEmpty()) null else inWindow.size.toDouble() / byDay.size, byDay.map { it.key to it.value.size }.maxByOrNull { it.second },
        List(7) { day -> inWindow.count { weekday(it.date) == day } },
        if (minutes.isEmpty()) null else PracticeStats.Minutes(total, total / (daysBetween(from, to) + 1), total / minutes.size, minutes.maxBy { it.second }),
    )
}

data class Share(val key: String, val label: String, val sessions: Int)

/** Sessions ranked by group; groups past `top` fold into one `other` row (empty label: the caller names it). Sessions without a group are skipped. */
fun shareBy(sessions: List<Session>, top: Int = 8, group: (Session) -> Pair<String, String>?): List<Share> {
    val names = alphabetical()
    val ranked = sessions.mapNotNull(group).groupBy { it.first }.map { (key, all) -> Share(key, all.last().second, all.size) }.sortedWith(compareByDescending<Share> { it.sessions }.thenBy(names) { it.label })
    val rest = ranked.drop(top).sumOf { it.sessions }
    return if (rest > 0) ranked.take(top) + Share("other", "", rest) else ranked
}

data class WeeklyCount(val weekKey: String, val count: Int)

/** Sessions per week, oldest first; with `limit` only the most recent weeks. */
fun weeklySessionCounts(days: List<String>, limit: Int? = null, weekStartsOn: Int = 1): List<WeeklyCount> =
    days.groupingBy { weekKey(it, weekStartsOn) }.eachCount().toSortedMap().map { WeeklyCount(it.key, it.value) }.let { if (limit != null) it.takeLast(limit) else it }

/** Sessions of one day; -1 for a day still to come. */
data class DayCount(val key: String, val count: Int)
data class Activity(val daily: List<DayCount>, val recent: List<DayCount>, /** Monday-first columns of the heatmap. */ val weeks: List<List<DayCount?>>, val thisWeek: Int, val total: Int, val from: String, val to: String)

/** Daily session counts behind the activity charts: the last 12 weeks, or the asked range (its last 90 days at most). */
fun sessionActivity(days: List<String>, from: String?, to: String?, today: String): Activity {
    val hasRange = from != null || to != null
    val selected = days.filter { (from == null || it >= from) && (to == null || it <= to) }
    val counts = selected.groupingBy { it }.eachCount()
    val end = to ?: today; val oldest = shiftDay(end, if (hasRange) -89 else -83); val start = if (from != null && from > oldest) from else oldest
    val daily = generateSequence(start) { shiftDay(it, 1) }.takeWhile { it <= end }.map { DayCount(it, if (it > today) -1 else counts[it] ?: 0) }.toList()
    val padded = List<DayCount?>((weekday(start) + 6) % 7) { null } + daily
    return Activity(daily, if (hasRange) daily else daily.takeLast(14), padded.chunked(7), selected.count { it >= weekKey(today) && it <= today }, selected.size, start, end)
}

data class Streak(val streak: Int, val best: Int)

/** Current and best run of consecutive practice days. Without a session today, a run ending yesterday still counts. */
fun streakOf(days: Iterable<String>, today: String = today()): Streak {
    val practiced = days.toSet()
    val streak = generateSequence(if (today in practiced) today else shiftDay(today, -1)) { shiftDay(it, -1) }.takeWhile { it in practiced }.count()
    var best = 0; var run = 0; var next = ""
    for (day in practiced.sorted()) { run = if (day == next) run + 1 else 1; best = maxOf(best, run); next = shiftDay(day, 1) }
    return Streak(streak, best)
}

// ---------- Progress ----------

/** One Monday week: best verified tempo in quarter-note BPM, session-first mean ratings, distinct practice days, and the percentage of tracked results reaching their target. */
data class ProgressWeek(val weekKey: String, val bpm: Double?, val ratings: Map<RatingKey, Double?>, val activeDays: Int, val goalRate: Int?)
data class ProgressFilter(val subjectId: Int? = null, val itemId: Int? = null, val segmentId: Int? = null, val from: String? = null, val to: String? = null)

private fun marksIn(s: Session, f: ProgressFilter): List<SegmentMark>? {
    if (f.subjectId != null && s.subjectId != f.subjectId || f.itemId != null && s.itemId != f.itemId || f.from != null && s.date < f.from || f.to != null && s.date > f.to) return null
    return if (f.segmentId == null) s.marks else s.marks.filter { it.covers(f.segmentId) }.ifEmpty { null }
}

/** The target saved with the result; only legacy results with neither target field can use the current plan. */
private fun targetFor(mark: SegmentMark, plan: List<SegmentEntry>) = mark.target ?: if (mark.targetBpm == null && mark.targetNoteVal == null) plan.entryFor(mark)?.tempo else null

/** Weekly progress series, oldest first, last `weeks` weeks ending at `today`. */
fun weeklyProgress(sessions: List<Session>, tasks: List<Task>, filter: ProgressFilter, weeks: Int, today: String): List<ProgressWeek> {
    val plans = tasks.associate { it.id to it.plan }
    val byWeek = sessions.mapNotNull { s -> marksIn(s, filter)?.let { s to it } }.groupBy { weekKey(it.first.date) }
    return List(weeks) { shiftDay(weekKey(today), -7 * (weeks - 1 - it)) }.map { week ->
        val rows = byWeek[week].orEmpty()
        val tempos = rows.flatMap { (s, marks) -> marks.mapNotNull { m -> m.tempo?.takeIf { it.bpm > 0 }?.let { it to targetFor(m, plans[s.taskId].orEmpty()) } } }
        val tracked = tempos.filter { it.second != null }
        ProgressWeek(
            week, tempos.maxOfOrNull { it.first.inUnits(NoteVal.quarter) },
            // Session first, then week: a task with many sections weighs as one observation.
            RatingKey.entries.associateWith { key -> rows.mapNotNull { meanRating(it.second, key) }.meanOrNull()?.let { Math.round(it * 100) / 100.0 } },
            rows.distinctBy { it.first.date }.size, if (tracked.isEmpty()) null else Math.round(tracked.count { it.first.speed >= it.second!!.speed } * 100.0 / tracked.size).toInt(),
        )
    }
}

/** Where a task stands: mean tempo reached against its goals (1 = there) and mean ratings, each absent without results. */
data class TaskProgress(val attained: Double?, val confidence: Double?, val relaxation: Double?)

/** Latest result per subtask over the whole history of the task's material (or of the task itself, if free-form), measured against the
 *  section's goal tempo, else the material's, else the target saved with the result. */
fun taskProgress(task: Task, sessions: List<Session>, item: LibraryItem?, segments: List<Segment>): TaskProgress {
    val history = sessions.filter { if (task.itemId != null) it.itemId == task.itemId else it.taskId == task.id }
    // A whole-piece entry covers every section; a group covers each of its members.
    fun inPlan(m: SegmentMark) = task.plan.isEmpty() || task.plan.any { e -> e.members.isEmpty() || m.members.any { e.covers(it) } }
    fun latest(has: (SegmentMark) -> Boolean) = latestMarks(history, has).values.filter(::inPlan)
    return TaskProgress(
        tempoAttainment(latestMarks(history).values.filter(::inPlan)) { m -> segments.find { it.id == m.segmentId }?.goal ?: item?.goal },
        meanConfidence(latest { it.confidence != null }), meanRating(latest { it.relaxation != null }, RatingKey.relaxation),
    )
}

// ---------- Readiness ----------

data class DatedTempo(val bpm: Int, val noteVal: NoteVal?, val date: String)
data class SectionEvidence(
    /** Null for a piece tracked as a whole. */
    val segmentId: Int?, val label: String, val lastStudied: String? = null, val lastConfidence: Pair<Int, String>? = null, val lastTempo: DatedTempo? = null,
    /** Latest result reached with study methods, shown apart: it never counts as confidence, tempo or best. */
    val lastAssisted: SegmentMark? = null, val assistedOn: String? = null,
)
/** What the practice log shows about a repertoire piece: coverage, latest results and their dates. Deliberately no score. */
data class PieceEvidence(
    /** Current sections of the piece; 0 means the piece is tracked as a whole. */
    val total: Int,
    /** Current sections with at least one confidence rating. */
    val rated: Int,
    val sections: List<SectionEvidence>, val lastStudied: String?,
    /** Labels of current sections never studied. */
    val toDo: List<String>,
    /** Labels whose latest confidence is 1 or 2 ("" for a whole piece). */
    val lowConfidence: List<String>,
    /** Best complete result per note value, fastest first. */
    val best: List<DatedTempo>, val targetBpm: Int?,
)

fun pieceEvidence(targetBpm: Int?, segments: List<Segment>, sessions: List<Session>): PieceEvidence {
    val marks = sessions.sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id })).flatMap { s -> s.marks.map { s.date to it } }
    fun evidence(id: Int?, label: String) = marks.filter { id == null || it.second.covers(id) }.fold(SectionEvidence(id, label)) { row, (date, m) ->
        val played = m.bpm?.takeIf { it > 0 }
        if (!m.isClean) row.copy(lastStudied = date, lastAssisted = if (played != null) m else row.lastAssisted, assistedOn = if (played != null) date else row.assistedOn)
        else row.copy(lastStudied = date, lastConfidence = m.confidence?.let { it to date } ?: row.lastConfidence, lastTempo = played?.let { DatedTempo(it, m.noteVal, date) } ?: row.lastTempo)
    }
    val sections = if (segments.isEmpty()) listOf(evidence(null, "")) else segments.map { evidence(it.id, it.label) }
    val best = marks.filter { (_, m) -> m.isClean && m.noteVal != null && (m.bpm ?: 0) > 0 }.groupBy { it.second.noteVal }.values.map { all -> all.maxBy { it.second.bpm!! }.let { (date, m) -> DatedTempo(m.bpm!!, m.noteVal, date) } }
    return PieceEvidence(
        segments.size, if (segments.isEmpty()) 0 else sections.count { it.lastConfidence != null }, sections, sessions.maxOfOrNull { it.date },
        if (segments.isEmpty()) emptyList() else sections.filter { it.lastStudied == null }.map { it.label }, sections.filter { (it.lastConfidence?.first ?: 5) <= 2 }.map { it.label },
        best.sortedByDescending { Tempo(it.bpm, it.noteVal!!).speed }, targetBpm,
    )
}

// ---------- Homework ----------

/** Homework still to do: unplanned, or planned with at least one linked task not yet done or skipped. */
fun isOpenAssignment(a: Assignment, activeTasks: Map<Int, Task>): Boolean {
    if (a.ignored == true) return false
    val linked = a.taskIds.mapNotNull { activeTasks[it] }
    return linked.isEmpty() || linked.any { !it.done && it.skipped != true }
}

/** Homework of a teacher's past lessons still to do, oldest first. */
fun openHomework(recurrence: LessonRecurrence, assignments: List<Assignment>, lessons: List<Lesson>, tasks: List<Task>): List<Assignment> {
    val ids = lessons.filter { it.recurrenceId == recurrence.id && it.subjectId == recurrence.subjectId }.map { it.id }.toSet()
    val active = tasks.associateBy { it.id }
    return assignments.filter { it.lessonId in ids && isOpenAssignment(it, active) }.sortedBy { it.createdAt }
}

/** Questions about the material of one subject. */
fun questionsOn(subjectId: Int, requests: List<HelpRequest>, items: List<LibraryItem>): List<HelpRequest> = items.associate { it.id to it.subjectId }.let { subjects -> requests.filter { it.itemId != null && subjects[it.itemId] == subjectId } }
