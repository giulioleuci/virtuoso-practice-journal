package com.virtuoso.practicejournal.feature.progress.domain

import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.meanOrNull
import com.virtuoso.practicejournal.core.domain.meanRating
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.speed
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.weekKey
import com.virtuoso.practicejournal.core.domain.weekday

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

/** Session first: one with many sections weighs as one observation. */
private fun meanBySession(sessions: List<List<SegmentMark>>, key: RatingKey) = sessions.mapNotNull { meanRating(it, key) }.meanOrNull()
/** `confidence` and `relaxation` are means over the sessions that have them. */
data class Share(val key: String, val label: String, val sessions: Int, val confidence: Double?, val relaxation: Double?)
private fun shareOf(key: String, label: String, sessions: List<Session>): Share {
    val marks = sessions.map { it.marks }
    return Share(key, label, sessions.size, meanBySession(marks, RatingKey.confidence), meanBySession(marks, RatingKey.relaxation))
}

/** Sessions ranked by group; groups past `top` fold into one `other` row (empty label: the caller names it). Sessions without a group are skipped. */
fun shareBy(sessions: List<Session>, locale: String, top: Int = 8, group: (Session) -> Pair<String, String>?): List<Share> {
    val names = alphabetical(locale)
    val ranked = sessions.groupBy { group(it)?.first }.mapNotNull { (key, all) -> key?.let { Triple(it, group(all.last())!!.second, all) } }.sortedWith(compareByDescending<Triple<String, String, List<Session>>> { it.third.size }.thenBy(names) { it.second })
    val rest = ranked.drop(top).flatMap { it.third }
    return ranked.take(top).map { (key, label, all) -> shareOf(key, label, all) } + if (rest.isEmpty()) emptyList() else listOf(shareOf("other", "", rest))
}

/** Sessions per week (the day it starts on, how many), oldest first; with `limit` only the most recent weeks. */
fun weeklySessionCounts(days: List<String>, limit: Int? = null, weekStartsOn: Int = 1): List<Pair<String, Int>> =
    days.groupingBy { weekKey(it, weekStartsOn) }.eachCount().toSortedMap().toList().takeLast(limit ?: Int.MAX_VALUE)

/** Sessions of one day; -1 for a day still to come. */
data class DayCount(val key: String, val count: Int)
data class Activity(val daily: List<DayCount>, val recent: List<DayCount>, /** Columns of the heatmap. */ val weeks: List<List<DayCount?>>, val thisWeek: Int, val total: Int, val from: String, val to: String)

/** Daily session counts behind the activity charts: the last 12 weeks, or the asked range (its last 90 days at most). */
fun sessionActivity(days: List<String>, from: String?, to: String?, today: String, weekStartsOn: Int = 1): Activity {
    val hasRange = from != null || to != null
    val selected = days.filter { (from == null || it >= from) && (to == null || it <= to) }
    val counts = selected.groupingBy { it }.eachCount()
    val end = to ?: maxOf(today, from.orEmpty()); val oldest = shiftDay(end, if (hasRange) -89 else -83); val start = if (from != null && from > oldest) from else oldest
    val daily = generateSequence(start) { shiftDay(it, 1) }.takeWhile { it <= end }.map { DayCount(it, if (it > today) -1 else counts[it] ?: 0) }.toList()
    val padded = List<DayCount?>((weekday(start) - weekStartsOn + 7) % 7) { null } + daily
    return Activity(daily, if (hasRange) daily else daily.takeLast(14), padded.chunked(7), selected.count { it >= weekKey(today, weekStartsOn) && it <= today }, selected.size, start, end)
}

data class Streak(val streak: Int, val best: Int)

/** Current and best run of practice days. Today is not missed until it is over. `grace`: a single day missed does not break a run, two in a row do; it is not counted either. Days `off` are never missed. */
fun streakOf(days: Iterable<String>, today: String, grace: Boolean, off: (String) -> Boolean): Streak {
    val enough = if (grace) 2 else 1
    fun reaches(from: String, to: String) = generateSequence(shiftDay(from, 1)) { shiftDay(it, 1) }.takeWhile { it < to }.filterNot(off).take(enough).count() < enough
    var best = 0; var run = 0; var last: String? = null
    for (day in days.filter { it <= today }.toSortedSet()) { run = if (last != null && reaches(last, day)) run + 1 else 1; best = maxOf(best, run); last = day }
    return Streak(if (last != null && reaches(last, today)) run else 0, best)
}

// ---------- Progress ----------

/** One week: best verified tempo in quarter-note BPM, session-first mean ratings, distinct practice days, and the percentage of tracked results reaching their target. */
data class ProgressWeek(val weekKey: String, val bpm: Double?, val ratings: Map<RatingKey, Double?>, val activeDays: Int, val goalRate: Int?) {
    val standing get() = Standing(goalRate?.div(100.0), ratings[RatingKey.confidence], ratings[RatingKey.relaxation], goalRate == 100)
}
data class ProgressFilter(val subjectId: Int? = null, val itemId: Int? = null, val segmentId: Int? = null, val from: String? = null, val to: String? = null)

private fun marksIn(s: Session, f: ProgressFilter): List<SegmentMark>? {
    if (f.subjectId != null && s.subjectId != f.subjectId || f.itemId != null && s.itemId != f.itemId || f.from != null && s.date < f.from || f.to != null && s.date > f.to) return null
    return if (f.segmentId == null) s.marks else s.marks.filter { it.covers(f.segmentId) }.ifEmpty { null }
}

/** The target saved with the result; only legacy results with neither target field can use the current plan. */
private fun targetFor(mark: SegmentMark, plan: List<SegmentEntry>) = mark.target ?: if (mark.targetBpm == null && mark.targetNoteVal == null) plan.entryFor(mark)?.tempo else null

/** Weekly progress series, oldest first, last `weeks` weeks ending at `today`. */
fun weeklyProgress(sessions: List<Session>, tasks: List<Task>, filter: ProgressFilter, weeks: Int, today: String, weekStartsOn: Int = 1): List<ProgressWeek> {
    val plans = tasks.associate { it.id to it.plan }
    val byWeek = sessions.mapNotNull { s -> marksIn(s, filter)?.let { s to it } }.groupBy { weekKey(it.first.date, weekStartsOn) }
    return List(weeks) { shiftDay(weekKey(today, weekStartsOn), -7 * (weeks - 1 - it)) }.map { week ->
        val rows = byWeek[week].orEmpty()
        val tempos = rows.flatMap { (s, marks) -> marks.mapNotNull { m -> m.tempo?.takeIf { it.bpm > 0 }?.let { it to targetFor(m, plans[s.taskId].orEmpty()) } } }
        val tracked = tempos.filter { it.second != null }
        ProgressWeek(
            week, tempos.maxOfOrNull { it.first.inUnits(NoteVal.quarter) },
            RatingKey.entries.associateWith { key -> meanBySession(rows.map { it.second }, key)?.let { Math.round(it * 100) / 100.0 } },
            rows.distinctBy { it.first.date }.size, if (tracked.isEmpty()) null else Math.round(tracked.count { it.first.speed >= it.second!!.speed } * 100.0 / tracked.size).toInt(),
        )
    }
}
