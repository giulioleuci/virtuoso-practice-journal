package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.ITEM_TITLE
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.plain
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.orNull
import kotlinx.serialization.Serializable

// The pages of a score, read to fill in the material that is open: only what the app keeps of one.

/** One request, for every provider: Google takes 20 MB in all, and base64 makes a third more of each byte. */
const val MOST_PAGES = 20
private const val MOST_PICTURES = 14_000_000
/** As many of the first `pages` as one request takes. */
fun fitting(pages: List<ByteArray>): List<ByteArray> { var bytes = 0; return pages.take(MOST_PAGES).takeWhile { bytes += it.size; bytes <= MOST_PICTURES } }

/** What the editor holds already: it says which piece to look for, and which sections need only their bars. `techniques`: of the subject, by id and name. */
class ScoreFacts(val title: String, val composer: String?, val sections: List<Segment>, val techniques: List<Pair<Int, String>>)
@Serializable class ScoreRequest(val language: String, val pages: Int, val title: String? = null, val composer: String? = null, val sections: List<SectionAsk>, val techniques: List<String>)
class ScoreAsk(val text: String, val facts: ScoreFacts, val sections: Map<String, Int>)

@Serializable private class ScoreAnswer(
    val systems: List<SystemAnswer> = emptyList(), val type: String = "", val title: String = "", val composer: String = "", val catalogue: String = "", val bpm: Int = 0, val note: String = "none",
    val techniques: List<String> = emptyList(), val sections: List<PartAnswer> = emptyList(), val doubts: String = "",
)
@Serializable private class SystemAnswer(val last: Int = 0)
@Serializable private class PartAnswer(val id: String = "", val label: String = "", val from: Int = 0, val to: Int = 0, val bpm: Int = 0, val note: String = "none", val techniques: List<String> = emptyList())
private val NOTE = oneOf(NoteVal.entries.map { it.key } + "none")
/** The systems come first: a model that has written down the bars of each line of music divides them better than one that guesses. */
val SCORE_SCHEMA = schema(
    "systems" to listOfEach(schema("page" to INTEGER, "first" to INTEGER, "last" to INTEGER)), "type" to oneOf(LibraryKind.entries.map { it.name }), "title" to STRING, "composer" to STRING, "catalogue" to STRING, "bpm" to INTEGER, "note" to NOTE, "techniques" to listOfEach(STRING),
    "sections" to listOfEach(schema("id" to STRING, "label" to STRING, "from" to INTEGER, "to" to INTEGER, "bpm" to INTEGER, "note" to NOTE, "techniques" to listOfEach(STRING))), "doubts" to STRING,
)

/** What was read, for the editor to take. `parts`: each with its place among the sections that were there, null for a new one. `doubts`: what the model could not read well. */
class Score(val item: LibraryItem, val parts: List<Pair<Int?, Segment>>, val doubts: String)
private const val MOST_PARTS = 60
fun checkScore(text: String, asked: ScoreAsk): Checked<Score> {
    val a = decoded<ScoreAnswer>(text) ?: return Checked(null, listOf(NOT_JSON)); val wrong = mutableListOf<String>(); val end = a.systems.maxOfOrNull { it.last }?.takeIf { it > 0 } ?: Int.MAX_VALUE
    fun tempo(bpm: Int, note: String) = NoteVal.entries.find { it.key == note }?.takeIf { bpm in BPM_MIN..BPM_MAX }?.let { Tempo(bpm, it) }
    fun ids(names: List<String>) = named(names, asked.facts.techniques.map { it.second }).filterNotNull().map { name -> asked.facts.techniques.first { it.second == name }.first }.ifEmpty { null }
    val parts = a.sections.take(MOST_PARTS).mapNotNull { p ->
        // An unknown id is one the model made up: the section is the one of that name, or a new one.
        val given = said(p.label, ITEM_TITLE).orNull(); val old = asked.sections[p.id] ?: given?.let { name -> asked.facts.sections.indexOfFirst { plain(it.label) == plain(name) }.takeIf { it >= 0 } }
        val label = given ?: old?.let { asked.facts.sections[it].label }
        if (label == null) { wrong += "${said(p.id, 20)}: a section without a name"; return@mapNotNull null }
        // Bars that cannot be are left for the musician to write: the section still helps.
        val bars = (p.from to p.to).takeIf { (from, to) -> from in 1..to && to <= end }; val own = tempo(p.bpm, p.note)
        old to Segment(label = label, position = 0, barStart = bars?.first, barEnd = bars?.second, targetBpm = own?.bpm, noteVal = own?.noteVal, techniqueIds = ids(p.techniques))
    }.distinctBy { (old, part) -> old ?: part }
    val whole = tempo(a.bpm, a.note)
    val item = LibraryItem(subjectId = 0, kind = LibraryKind.entries.find { it.name == a.type } ?: LibraryKind.piece, title = said(a.title, ITEM_TITLE), composer = said(a.composer, 120).orNull(), catalog = said(a.catalogue, 60).orNull(), targetBpm = whole?.bpm, noteVal = whole?.noteVal, techniqueIds = ids(a.techniques), createdAt = 0)
    return if (item.title.isEmpty() && parts.isEmpty()) Checked(null, wrong + "neither a title nor a section was read") else Checked(Score(item, parts, prose(a.doubts, WHY)), wrong)
}
