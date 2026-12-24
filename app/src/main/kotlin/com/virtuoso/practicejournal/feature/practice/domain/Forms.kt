package com.virtuoso.practicejournal.feature.practice.domain

import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.methodsPending
import com.virtuoso.practicejournal.core.domain.missingRatings
import com.virtuoso.practicejournal.core.domain.newSession
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.session
import com.virtuoso.practicejournal.core.ui.t



/** Blocking problems of the forms, as messages ready to show, and what the forms save. */

private fun methodErrors(marks: List<SegmentMark>, t: I18n) = methodsPending(marks).let { if (it > 0) listOf(t("methods.missingSummary", "count" to it)) else emptyList() }

/** Blocking problems of a new session, the first kind found: something studied, every studied section fully rated, valid fields. */
fun newSessionErrors(notes: String, marks: List<SegmentMark>, t: I18n): List<String> {
    if (marks.isEmpty()) return listOf(t("rating.pickStudied"))
    fun missing(rating: RatingKey) = marks.count { rating in missingRatings(it) }
    missing(RatingKey.confidence).let { if (it > 0) return listOf(t("rating.missingSummary", "count" to it)) }
    missing(RatingKey.relaxation).let { if (it > 0) return listOf(t("rating.missingRelaxation", "count" to it)) }
    return methodErrors(marks, t).ifEmpty { problems { newSession(notes, marks) } }
}

/** Blocking problems of an edited session, all at once. Ratings stay optional: old sessions may lack them. */
fun editedSessionErrors(date: String, notes: String, marks: List<SegmentMark>, t: I18n): List<String> =
    listOfNotNull(t("session.dateRequired").takeIf { date.isEmpty() }, t("rating.pickStudied").takeIf { marks.isEmpty() }) + methodErrors(marks, t) + problems { session(notes, marks) }
