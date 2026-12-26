package com.virtuoso.practicejournal.feature.questions.domain

import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.LibraryItem



/** Questions about the material of one subject. */
fun questionsOn(subjectId: Int, requests: List<HelpRequest>, items: List<LibraryItem>): List<HelpRequest> = items.associate { it.id to it.subjectId }.let { subjects -> requests.filter { (if (it.itemId != null) subjects[it.itemId] else it.subjectId) == subjectId } }
