package com.virtuoso.practicejournal.feature.maestro.domain

import kotlinx.serialization.Serializable

/** What the history is read of: one material, or a period, of one subject or of all. */
@Serializable data class ReviewOf(val item: Int? = null, val subject: Int? = null, val from: String? = null, val to: String? = null)

@Serializable class ReviewRequest(val language: String, val today: String, val sessions: Int, val days: Int, val materials: List<PastAsk>)
@Serializable class PastAsk(val title: String, val subject: String? = null, val composer: String? = null, val kind: String? = null, val target: String? = null, val sessions: Int, val minutes: Int, val first: String, val last: String, val results: List<PastResult>)
@Serializable class PastResult(val date: String, val section: String? = null, val tempo: String? = null, val confidence: Int? = null, val relaxation: Int? = null, val fromMemory: Boolean? = null, val methods: List<String> = emptyList(), val minutes: Int? = null, val notes: String? = null)

@Serializable class ReviewAnswer(val reading: String = "", val going: List<String> = emptyList(), val stuck: List<String> = emptyList(), val next: List<String> = emptyList())
val REVIEW_SCHEMA = schema("reading" to STRING, "going" to listOfEach(STRING), "stuck" to listOfEach(STRING), "next" to listOfEach(STRING))

/** An analysis as it is kept. `sha`: of what was asked. */
@Serializable data class Review(val of: ReviewOf, val at: Long, val model: String, val reading: String, val going: List<String>, val stuck: List<String>, val next: List<String>, val sha: String)

private const val LONG = 600
private const val MOST_POINTS = 4
/** Words alone come back, and only as much of them as a page takes. */
fun checkReview(text: String): Checked<ReviewAnswer> {
    val a = decoded<ReviewAnswer>(text) ?: return Checked(null, listOf(NOT_JSON))
    fun points(all: List<String>) = all.map { said(it, WHY) }.filter { it.isNotEmpty() }.take(MOST_POINTS)
    val good = ReviewAnswer(said(a.reading, LONG), points(a.going), points(a.stuck), points(a.next))
    return if (good.reading.isEmpty()) Checked(null, listOf("\"reading\" is empty")) else Checked(good)
}
