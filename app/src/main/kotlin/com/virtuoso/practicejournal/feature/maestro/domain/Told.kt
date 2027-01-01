package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.SegmentMark
import kotlinx.serialization.Serializable

// A session told in words, to fill in the log that is open.

/** What the log can take: its sections by id and name (none for a whole), the methods of its subject, whether it has a tempo. */
class LogFacts(val title: String, val sections: List<Pair<Int, String>>, val methods: List<String>, val tempo: Boolean)
@Serializable class LogRequest(val language: String, val text: String, val title: String, val sections: List<SectionAsk>, val methods: List<String>, val tempo: Boolean)
/** `said`: the words alone, as they were written. */
class LogAsk(val text: String, val said: String, val facts: LogFacts, val sections: Map<String, Int>)

@Serializable private class LogAnswer(val marks: List<MarkAnswer> = emptyList(), val minutes: Int = 0, val notes: String = "", val next: String = "")
@Serializable private class MarkAnswer(val section: String = "", val bpm: Int = 0, val note: String = "none", val minutes: Int = 0, val confidence: Int = 0, val relaxation: Int = 0, val fromMemory: String = "unsaid", val methods: List<String> = emptyList())
/** `sections`: the ids of the question. Free to write, a model puts the name of a section there, and its results are lost. */
fun logSchema(sections: Collection<String>) = schema("marks" to listOfEach(schema(
    "section" to if (sections.isEmpty()) STRING else oneOf(sections.toList()), "bpm" to INTEGER, "note" to oneOf(NoteVal.entries.map { it.key } + "none"), "minutes" to INTEGER, "confidence" to INTEGER, "relaxation" to INTEGER, "fromMemory" to oneOf(listOf("yes", "no", "unsaid")), "methods" to listOfEach(STRING),
)), "minutes" to INTEGER, "notes" to STRING, "next" to STRING)

/** What was said, and only that: every field left out is null or empty, for the musician to fill in. */
class Told(val marks: List<SegmentMark>, val minutes: Int?, val notes: String, val next: String)
private const val WORDS = 2000
fun checkTold(text: String, asked: LogAsk): Checked<Told> {
    val a = decoded<LogAnswer>(text) ?: return Checked(null, listOf(NOT_JSON)); val wrong = mutableListOf<String>()
    val marks = a.marks.mapNotNull { m ->
        val section = asked.sections[m.section]
        if (section == null && (m.section.isNotEmpty() || asked.sections.isNotEmpty())) { wrong += "${said(m.section, 20)}: unknown section"; return@mapNotNull null }
        val bpm = m.bpm.takeIf { asked.facts.tempo && it in BPM_MIN..BPM_MAX }; val methods = named(m.methods, asked.facts.methods).filterNotNull().ifEmpty { null }
        SegmentMark(section, bpm = bpm, noteVal = NoteVal.entries.find { it.key == m.note }?.takeIf { bpm != null }, minutes = m.minutes.takeIf { it in 1..180 }, confidence = m.confidence.takeIf { it in 1..5 }, relaxation = m.relaxation.takeIf { it in 1..5 },
            fromMemory = when (m.fromMemory) { "yes" -> true; "no" -> false; else -> null }, methods = methods, assisted = methods?.let { true })
    }.distinctBy { it.segmentId }
    val told = Told(marks, a.minutes.takeIf { it in 1..600 }, prose(a.notes, WORDS), prose(a.next, WORDS))
    return if (marks.isEmpty() && told.minutes == null && told.notes.isEmpty() && told.next.isEmpty()) Checked(null, wrong + "nothing of the text was written down") else Checked(told, wrong)
}
