package com.virtuoso.practicejournal.domain

import java.util.Locale

/** "♩ = 96" */
fun tempoLabel(noteVal: NoteVal?, bpm: Int) = "${noteVal?.glyph ?: "?"} = $bpm"
val Tempo.label get() = tempoLabel(noteVal, bpm)

/** "4" or "3.5". */
fun decimal(value: Double): String = if (value % 1 == 0.0) value.toLong().toString() else "%.1f".format(Locale.ROOT, value)
/** "★ 4" or "★ 3.5" for a mean confidence. */
fun confidenceLabel(confidence: Double) = "★ ${decimal(confidence)}"

/** Target tempo of a task plan, when it has one. */
fun planTempoLabel(plan: List<SegmentEntry>): String? = firstTempo(plan)?.let { tempoLabel(it.noteVal, it.bpm!!) }

/** One-line result of a session: top tempo per note value and mean confidence, e.g. "♩ = 96 · ★ 4". */
fun sessionLabel(marks: List<SegmentMark>): String {
    val played = marks.filter { it.bpm != null }
    val tops = played.filter { it.noteVal != null }.groupBy { it.noteVal }.mapNotNull { (_, same) -> topMark(same)?.tempo?.label }
    return (tops + played.filter { it.noteVal == null }.map { tempoLabel(null, it.bpm!!) } + listOfNotNull(meanConfidence(marks)?.let(::confidenceLabel))).joinToString(" · ")
}

/** "Simple · 2", "2+3 · 5" (groups · subdivisions per bar); short gives "Simple", "2+3" for tight triggers. */
fun meterLabel(meter: Meter, t: I18n, short: Boolean = false): String = when {
    meter == Meter.quarterTriplet -> if (short) meter.key else t("meter.quarterTriplet")
    else -> (if (meter.irregular) meter.key else t("meter.${meter.key}")) + if (short) "" else " · ${meter.groups.sum()}"
}

/** "D major scale", "Perfect cadence in B♭ minor": the title generated from a structured technique. */
fun techniqueTitle(spec: TechniqueSpec, t: I18n): String = t(
    "technique.title.${spec.family}", "tonic" to t("pitch.${spec.tonic.key}"), "type" to t("technique.${spec.family}.${spec.type}"),
    "mode" to t(if (spec.minor == true) "technique.minorMode" else "technique.major"),
)

/** "m:ss", or "h:mm:ss" from one hour. */
fun formatClock(ms: Long): String = (ms / 1000).let { s -> if (s >= 3600) "%d:%02d:%02d".format(Locale.ROOT, s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(Locale.ROOT, s / 60, s % 60) }

/** "Today", "Yesterday" or "N days ago" for a day key. */
fun daysAgoLabel(key: String, t: I18n): String = when (val diff = daysBetween(key, today())) {
    0 -> t("common.today"); 1 -> t("session.lastSessionYesterday"); else -> t("session.lastSessionDaysAgo", "count" to diff)
}

/** The work aspects of a subject; theory subjects without their own keep the original ones. */
fun layersOf(subject: Subject?): List<String> = subject?.layers ?: if (subject?.type == SubjectType.theory) THEORY_LAYERS else emptyList()
/** Only built-in theory keys are translated; custom names are stored as written. */
fun layerLabel(subject: Subject?, layer: String, t: I18n) = if (subject?.type == SubjectType.theory && layer in THEORY_LAYERS) t("library.mastery.$layer") else layer

private val FORMULA = Regex("^[=+\\-@\\t\\r]")
/** One CSV field: text is guarded against spreadsheet formulas, lists become JSON, missing values stay empty. */
fun csvCell(value: Any?): String {
    val text = when (value) {
        null -> return ""
        is List<*> -> value.joinToString(",", "[", "]") { if (it is String) kotlinx.serialization.json.JsonPrimitive(it).toString() else it.toString() }
        is String -> if (FORMULA.containsMatchIn(value)) "'$value" else value
        else -> value.toString()
    }
    return if (text.any { it in "\",\r\n" }) "\"${text.replace("\"", "\"\"")}\"" else text
}
/** UTF-8 with BOM and CRLF, so spreadsheets open accents correctly. */
private fun <R> csv(rows: List<R>, vararg columns: Pair<String, (R) -> Any?>) =
    "\uFEFF" + (listOf(columns.joinToString(",") { it.first }) + rows.map { row -> columns.joinToString(",") { csvCell(it.second(row)) } }).joinToString("\r\n") + "\r\n"

/** `sessioni.csv` (one row per session) and `risultati.csv` (one row per studied section) for sessions dated in [from, to]. */
fun practiceCsv(sessions: List<Session>, from: String? = null, to: String? = null): Pair<String, String> {
    val picked = sessions.filter { (from == null || it.date >= from) && (to == null || it.date <= to) }.sortedWith(compareBy({ it.date }, { it.id }))
    fun Pair<Session, SegmentMark>.bars() = first.snapshot?.segments?.find { it.id == second.segmentId?.toString() }
    return csv(
        picked, "session_id" to { it.id }, "task_id" to { it.taskId }, "date" to { it.date }, "subject_id" to { it.subjectId }, "subject" to { it.snapshot?.subjectName },
        "content_type" to { it.linkType?.name }, "item_id" to { it.itemId }, "collection_id" to { it.collectionId }, "title" to { it.snapshot?.taskTitle },
        "item_title" to { it.snapshot?.itemTitle }, "collection" to { it.snapshot?.collectionName }, "not_studied_segment_ids" to { it.notStudied }, "notes" to { it.notes },
        "duration_min" to { s -> s.durationMs?.let { Math.round(it / 60000.0) } }, "improved" to { it.improved }, "next_focus" to { it.nextFocus },
    ) to csv(
        picked.flatMap { s -> s.marks.map { s to it } }, "session_id" to { it.first.id }, "scope" to { if (it.second.segmentId == null) "whole" else "segment" }, "segment_id" to { it.second.segmentId },
        "segment_label" to { snapshotLabel(it.second, it.first.snapshot?.segments) }, "bpm" to { it.second.bpm }, "note_value" to { if (it.second.bpm != null) it.second.noteVal?.key else null },
        "confidence" to { it.second.confidence }, "mood" to { it.second.mood }, "focus" to { it.second.focus }, "relaxation" to { it.second.relaxation }, "layers" to { it.second.layers },
        "technique_ids" to { it.second.techniques }, "methods" to { it.second.methods }, "assisted" to { if (it.second.assisted == true) "true" else null },
        "bar_start" to { it.bars()?.barStart }, "bar_end" to { it.bars()?.barEnd }, "target_bpm" to { it.second.targetBpm }, "target_note_value" to { it.second.targetNoteVal?.key },
    )
}
