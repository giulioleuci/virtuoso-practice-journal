package com.virtuoso.practicejournal.feature.library.domain

import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Memory
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.speed
import com.virtuoso.practicejournal.core.domain.standingOf
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.topMark

// ---------- Readiness ----------

data class DatedTempo(val bpm: Int, val noteVal: NoteVal?, val date: String)
data class SectionEvidence(
    /** Null for a piece tracked as a whole. */
    val segmentId: Int?, val label: String, val lastStudied: String? = null, val lastConfidence: Pair<Int, String>? = null, val lastTempo: DatedTempo? = null,
    /** Latest result reached with study methods, shown apart: it never counts as confidence, tempo or best. */
    val lastAssisted: SegmentMark? = null, val assistedOn: String? = null,
)
/** What the practice log shows about a repertoire piece: coverage, latest results and their dates. Deliberately no single score. */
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
    /** Of the latest clean results of its current sections. */
    val standing: Standing,
    /** How much of it is known from memory; null when none of it is to be. */
    val memory: Memory? = null,
)

/** How much is left to work on: the sections never studied and those that sound badly; a piece without sections never studied counts as one. */
val PieceEvidence.behind get() = toDo.size + lowConfidence.size + if (lastStudied == null && toDo.isEmpty()) 1 else 0
/** How much of a piece has been rated and when it was last studied. */
fun PieceEvidence.coverage(t: I18n) = "${if (total > 0) t("evidence.rated", "rated" to rated, "total" to total) else t("evidence.whole")} · ${lastStudied?.let { t("evidence.lastStudied", "date" to formatDate(it, t.lang, DateStyle.dayMonth)) } ?: t("evidence.never")}"
/** What is left to work on, in words. */
fun PieceEvidence.left(t: I18n) = listOfNotNull(
    if (toDo.isEmpty()) null else t("evidence.toDo", "list" to toDo.joinToString()),
    if (lowConfidence.isEmpty()) null else t("evidence.lowConfidence", "list" to lowConfidence.joinToString { it.ifEmpty { t("evidence.whole") } }),
)

/** What there is in these sessions about some `sections`, without the rest. */
fun List<Session>.on(sections: List<Segment>) = mapNotNull { s -> s.marks.filter { m -> sections.any { m.covers(it.id) } }.ifEmpty { null }?.let { s.copy(marks = it) } }

fun pieceEvidence(targetBpm: Int?, segments: List<Segment>, sessions: List<Session>, goal: Tempo? = null): PieceEvidence {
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
        standingOf(segments, goal, { it.size < sections.size }) { has -> sections.mapNotNull { s -> marks.lastOrNull { (_, m) -> m.isClean && has(m) && (s.segmentId == null || m.covers(s.segmentId)) }?.second } },
    )
}

// ---------- Tempo over time ----------

/** The best tempo a session reached in one note value, `bpm` counted in the one of the timeline. */
class TempoPoint(val session: Session, val mark: SegmentMark, val bpm: Double, val confidence: Double?)
/** The tempo reached over time, all in one note value. `section`: only its results. */
fun tempoPoints(sessions: List<Session>, unit: NoteVal, section: Int?): List<TempoPoint> = sessions.sortedWith(compareBy({ it.date }, { it.createdAt })).flatMap { s ->
    val marks = if (section == null) s.marks else s.marks.filter { it.covers(section) }
    marks.filter { it.tempo != null }.groupBy { it.noteVal }.values.map { same -> topMark(same)!!.let { TempoPoint(s, it, it.tempo!!.inUnits(unit), meanConfidence(marks)) } }
}
