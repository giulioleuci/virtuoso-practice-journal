package com.virtuoso.practicejournal.feature.settings.domain

import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.snapshotLabel
import java.util.Locale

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
