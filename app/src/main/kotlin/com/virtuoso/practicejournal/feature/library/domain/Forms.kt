package com.virtuoso.practicejournal.feature.library.domain

import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.libraryItem
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.ui.t



/** Problems of a library item and its sections, each message once. */
fun libraryItemErrors(item: LibraryItem, segments: List<Segment>, t: I18n): List<String> = (problems { libraryItem(item) }.map { problem ->
    when (problem.substringBefore(':')) {
        "title" -> "errors.titleRequired"
        "subjectId" -> "errors.pickSubject"
        "targetBpm" -> if (item.targetBpm == null || item.noteVal == null) "library.error.tempoPair" else "library.error.fields"
        else -> "library.error.fields"
    }
} + listOfNotNull("segments.invalid".takeIf { segments.any { s -> problems { segment(s) }.isNotEmpty() } })).distinct().map { t(it) }

/** Whether the bars of a section make no sense: one without the other, or in the wrong order. */
fun hasBadBars(s: Segment) = problems { segment(s.copy(label = "x", targetBpm = null, noteVal = null)) }.any { it.startsWith("bar") } || (s.barStart == null) != (s.barEnd == null)
