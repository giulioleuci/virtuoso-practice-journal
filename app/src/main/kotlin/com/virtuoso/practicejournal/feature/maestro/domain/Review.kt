package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.SegmentEntry
import kotlinx.serialization.Serializable

/** What the history is read of: one material, a period (the last `days`, when they are to follow the calendar), of one subject or of all, the programme of an `event` to come, or how a `routine` is kept to. `skipped`: also what was planned, done or not. */
@Serializable data class ReviewOf(val item: Int? = null, val subject: Int? = null, val from: String? = null, val to: String? = null, val days: Int? = null, val event: Int? = null, val routine: Int? = null, val skipped: Boolean = false) {
    /** The one day it is about, when it is. */
    val day get() = from?.takeIf { it == to }
}

// ---------- What is asked ----------

/** `teacher`: there is one to ask; `day`: all of it is about that day alone; `routine`: the groups of the one it is about. */
@Serializable class ReviewRequest(val language: String, val today: String, val musician: String? = null, val performance: String? = null, val day: String? = null, val teacher: Boolean = false, val sessions: Int, val days: Int, val materials: List<PastAsk>, val plan: PlanAsk? = null, val routine: List<GroupAsk>? = null)
/** What was planned and what became of it, counted by the app: in all, by day of the week, by title. */
@Serializable data class PlanAsk(val all: PlanRow, val weekdays: List<PlanRow>, val tasks: List<PlanRow>)
/** `days`: on how many; `minutes`: as planned, of them all. */
@Serializable data class PlanRow(val name: String, val days: Int, val planned: Int, val done: Int = 0, val begun: Int = 0, val skipped: Int = 0, val minutes: Int = 0)
@Serializable class GroupAsk(val name: String, val materials: List<String>, val weekdays: Map<String, Int>)
@Serializable class PastAsk(
    val title: String, val subject: String? = null, val composer: String? = null, val kind: String? = null, val target: String? = null, val sessions: Int, val minutes: Int, val first: String? = null, val last: String? = null,
    val neverStudied: List<String> = emptyList(), val weak: List<String> = emptyList(), val lines: List<PastLine>,
)
@Serializable class PastLine(
    val id: String, val section: String? = null, val sessions: Int = 0, val firstClean: String? = null, val cleanBest: String? = null, val methodBest: String? = null, val held: Int = 0, val daysSince: Int? = null, val asked: Boolean = false, val results: List<ResultAsk> = emptyList(),
)
/** A line as it was read, by its `name` on the screen. */
class PastFacts(val name: String, val item: Int?, val entry: SegmentEntry = SegmentEntry(), val evidence: Evidence = Evidence(), val asked: Boolean = false)
/** The question with the way back from its ids. `whole`: what a point about no line is about. */
class ReviewAsk(val text: String, val lines: Map<String, PastFacts>, val whole: PastFacts, val subject: Int?, val teacher: Boolean)

// ---------- What is answered ----------

@Serializable private class ReviewAnswer(val reading: String = "", val going: List<PointAnswer> = emptyList(), val stuck: List<PointAnswer> = emptyList(), val next: List<PointAnswer> = emptyList(), val questions: List<PointAnswer> = emptyList())
@Serializable private class PointAnswer(val line: String = "", val text: String = "")
private val POINTS = listOfEach(schema("line" to STRING, "text" to STRING))
val REVIEW_SCHEMA = schema("reading" to STRING, "going" to POINTS, "stuck" to POINTS, "next" to POINTS, "questions" to POINTS)

/** One thing said of a line: the model writes the words, the app its `name` and the figures. */
@Serializable data class ReviewPoint(val text: String, val name: String = "", val item: Int? = null, val segment: Int? = null, val evidence: Evidence = Evidence())
@Serializable data class Reading(val reading: String, val going: List<ReviewPoint>, val stuck: List<ReviewPoint>, val next: List<ReviewPoint>, val questions: List<ReviewPoint>)
/** An analysis as it is kept. `sha`: of what was asked. */
@Serializable data class Review(val of: ReviewOf, val at: Long, val model: String, val said: Reading, val sha: String)

private const val LONG = 800
private const val MOST_POINTS = 4
private const val MOST_QUESTIONS = 3
/** Words alone come back, only as much of them as a page takes, and only about what was sent. */
fun checkReview(text: String, asked: ReviewAsk): Checked<Reading> {
    val a = decoded<ReviewAnswer>(text) ?: return Checked(null, listOf(NOT_JSON))
    fun points(all: List<PointAnswer>, most: Int = MOST_POINTS) = all.map { p -> (asked.lines[p.line] ?: asked.whole).let { it to ReviewPoint(prose(p.text, WHY), it.name, it.item, it.entry.segmentId, it.evidence) } }.filter { it.second.text.isNotEmpty() }.take(most)
    fun words(all: List<PointAnswer>) = points(all).map { it.second }
    // A question needs something to be about, or no lesson would ask it.
    val questions = if (asked.teacher) points(a.questions, Int.MAX_VALUE).filter { (of, p) -> !of.asked && p.text.length in 10..300 && (p.item != null || asked.subject != null) }.map { it.second }.take(MOST_QUESTIONS) else emptyList()
    val good = Reading(prose(a.reading, LONG), words(a.going), words(a.stuck), words(a.next), questions)
    return if (good.reading.isEmpty()) Checked(null, listOf("\"reading\" is empty")) else Checked(good)
}
