package com.virtuoso.practicejournal.feature.progress.domain

import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.meanOrNull
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.speed
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.topMark
import com.virtuoso.practicejournal.feature.performances.domain.Upcoming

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

/** `delta`: change of the top tempo from the previous period, in the target's note value (else the reached one's). `start` and `end`: the last tempo reached without help before the period
 *  (else the first in it), and the last in it; `quality`: the mean of the latest results of its sections. */
data class ReportRow(val key: String, val title: String, val count: Int, val top: Tempo?, val delta: Int?, val start: Tempo? = null, val end: Tempo? = null, val quality: Double? = null)
data class PieceRow(val piece: ReportRow, val composer: String?, val fragments: List<ReportRow>)

private fun List<Tempo?>.fastest() = filterNotNull().maxByOrNull { it.speed }

/** One row per material studied in `sessions`, most studied first, with one fragment per section or group of sections. */
fun pieceReport(sessions: List<Session>, previous: List<Session>, items: List<LibraryItem>, segments: List<Segment>, untitled: String): List<PieceRow> {
    val itemById = items.associateBy { it.id }; val names = segments.associate { it.id to it.label }
    fun pieceKey(s: Session, title: String) = if (s.itemId != null) "item:${s.itemId}" else if (s.taskId != null) "task:${s.taskId}" else "free:${s.subjectId}:$title"
    /** The results of each session under its material and under each section, the latest session last. */
    fun results(of: List<Session>, title: (Session) -> String) = of.sortedWith(compareBy({ it.date }, { it.createdAt })).flatMap { s ->
        val key = pieceKey(s, title(s)); listOf(key to s.marks) + s.marks.filter { it.segmentId != null }.groupBy { "$key#${it.key}" }.toList()
    }.groupBy({ it.first }, { it.second })
    fun title(s: Session) = itemById[s.itemId]?.title ?: s.snapshot?.itemTitle ?: s.snapshot?.taskTitle ?: untitled
    val before = results(previous) { it.snapshot?.itemTitle ?: it.snapshot?.taskTitle.orEmpty() }; val now = results(sessions, ::title)
    fun List<List<SegmentMark>>?.clean() = orEmpty().mapNotNull { marks -> topMark(marks.filter { it.isClean })?.tempo }
    fun row(key: String, title: String, count: Int, top: Tempo?, target: NoteVal?): ReportRow {
        val unit = target ?: top?.noteVal; val then = before[key]?.flatten()?.map { it.tempo }?.fastest(); val clean = now[key].clean()
        return ReportRow(key, title, count, top, if (top != null && then != null && unit != null) Math.round(top.inUnits(unit) - then.inUnits(unit)).toInt() else null,
            before[key].clean().lastOrNull() ?: clean.firstOrNull(), clean.lastOrNull(), now[key].orEmpty().flatten().filter { (RatingKey.confidence.of(it) ?: 0) != 0 }.associate { it.key to it.confidence!! }.values.toList().meanOrNull())
    }
    return sessions.groupBy { pieceKey(it, title(it)) }.map { (key, all) ->
        val tops = all.mapNotNull { topMark(it.marks) }
        val fragments = all.flatMap { s -> s.marks.filter { it.segmentId != null }.map { s to it } }.groupBy { it.second.key }.map { (id, rows) ->
            // A group is its own fragment, named after its sections.
            row("$key#$id", rows[0].second.members.joinToString(" + ") { names[it] ?: untitled }, rows.distinctBy { it.first.id }.size, rows.map { it.second.tempo }.fastest(), rows.firstNotNullOfOrNull { it.second.targetNoteVal })
        }
        PieceRow(row(key, title(all[0]), all.size, tops.map { it.tempo }.fastest(), tops.firstNotNullOfOrNull { it.targetNoteVal }), itemById[all[0].itemId]?.composer ?: all[0].snapshot?.itemComposer, fragments)
    }.sortedByDescending { it.piece.count }
}

/** What the teacher gets to read about a period; `homework` is null for whoever takes no lessons, `performances` are those to come. Shown on the page and printed (or saved as PDF) by the system's print service. */
class Summary(val title: String, val period: String, val who: String?, val sessions: Int, val practiced: String, val pieces: List<PieceRow>, val homework: List<String>?, val performances: List<Upcoming>, val notes: List<Pair<String, String>>, val made: String)
