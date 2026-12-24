package com.virtuoso.practicejournal.feature.practice.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.methodsPending
import com.virtuoso.practicejournal.core.domain.missingRatings
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.domain.withRepetitionMethods
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MultiPicker
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.RatingFields
import com.virtuoso.practicejournal.core.ui.RatingPart
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.data.studied
import com.virtuoso.practicejournal.feature.library.ui.TempoField
import com.virtuoso.practicejournal.feature.library.ui.layerOptions
import com.virtuoso.practicejournal.feature.planning.ui.AssistedChoice
import com.virtuoso.practicejournal.feature.planning.ui.EditSection
import com.virtuoso.practicejournal.feature.planning.ui.MethodBoxes
import com.virtuoso.practicejournal.feature.planning.ui.RepetitionsEditor
import com.virtuoso.practicejournal.feature.planning.ui.RepsMode
import kotlin.math.roundToInt

/** What the subject offers for a session on `item`: its aspects (in view from the start when `aspectsOpen`), techniques and study methods, and whether a tempo makes sense. */
class MarkOptions(val layers: List<Pair<String, String>>, val techniques: List<Pair<Int, String>>, val methods: List<String>, val aspectsOpen: Boolean, val tempo: Boolean)
@Composable
fun markOptions(subject: Subject?, item: LibraryItem?): MarkOptions {
    return MarkOptions(layerOptions(subject), live(subject?.id) { subject?.let { s -> techniques.active("{subjectId} = ?", s.id) }.orEmpty() }.map { it.id to it.name }, subject?.practiceModifiers.orEmpty(), subject?.type?.aspects.orEmpty().isNotEmpty(), item?.kind?.tempo ?: subject?.type?.tempo ?: true)
}

/** A row per section, or one for the whole when there are none; a section switched on starts from `seed`. */
@Composable
private fun MarkRows(marks: List<SegmentMark>, onChange: (List<SegmentMark>) -> Unit, sections: List<Pair<Int, String>>, seed: (Int) -> SegmentMark, gap: Dp, content: @Composable ColumnScope.(SegmentMark, String?, (SegmentMark) -> Unit) -> Unit) =
    Ruled(sections.ifEmpty { listOf(null) }) { section -> key(section?.first) {
        val mark = marks.find { it.segmentId == section?.first }
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp).label(section?.second), Arrangement.spacedBy(gap)) {
            if (section != null) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Heading(section.second, T.of(18, 22.5).serif.semibold, Modifier.weight(1f)); Txt(t(if (mark != null) "rating.studied" else "rating.notStudied"), T.sm)
                Toggle(mark != null, { on -> onChange(if (on) marks + seed(section.first) else marks - marks.filter { it.segmentId == section.first }.toSet()) }, "${section.second}: ${t("rating.studied")}")
            }
            if (mark != null) content(mark, section?.second) { next -> onChange(marks.map { if (it.segmentId == mark.segmentId) next else it }) }
        }
    } }
@Composable
private fun TargetLine(m: SegmentMark) { m.targetBpm?.let { Txt(targetText(it, m.targetNoteVal), T.xs.num.muted) } }
@Composable
private fun targetText(bpm: Int, note: NoteVal?) = t("diary.targetBpm", "note" to (note ?: NoteVal.quarter).glyph, "bpm" to bpm)
@Composable
private fun WorkedOn(m: SegmentMark, options: MarkOptions, patch: (SegmentMark) -> Unit) {
    MultiPicker(options.layers, m.layers, { patch(m.copy(layers = it)) }, t("session.layers")); MultiPicker(options.techniques, m.techniques, { patch(m.copy(techniques = it)) }, t("session.techniquesPracticed"))
}
@Composable
private fun Repetitions(m: SegmentMark, options: MarkOptions, patch: (SegmentMark) -> Unit) =
    RepetitionsEditor(m.repetitions.orEmpty(), options.methods, m.noteVal ?: m.targetNoteVal, RepsMode.log) { rows -> patch(m.copy(repetitions = rows.ifEmpty { null }, methods = withRepetitionMethods(m.methods, rows, options.methods))) }
/** Copies the ratings of one section to the others, with a way back. */
@Composable
private fun ApplyRatings(mark: SegmentMark, marks: List<SegmentMark>, onChange: (List<SegmentMark>) -> Unit) {
    if (marks.size < 2 || missingRatings(mark).isNotEmpty()) return
    val replaced = marks.count { m -> RatingKey.entries.any { it.of(m) != null && it.of(m) != it.of(mark) } }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Btn(t("rating.applyToOthers"), look = Look.outline, size = Size.sm) {
            onChange(marks.map { if (it === mark) it else it.copy(mood = mark.mood, focus = mark.focus, relaxation = mark.relaxation, confidence = mark.confidence) })
            toast(t("rating.applied"), action = t("common.undo")) { onChange(marks) }
        }
        if (replaced > 0) Txt(t("rating.applyReplaces", "count" to replaced), T.xs.muted)
    }
}

/** Logging: a compact card per section, with the confidence in view, the tempo in a row and all that is optional behind another. `problem` takes the focus of the first answer missing. */
@Composable
fun LogMarks(marks: List<SegmentMark>, onChange: (List<SegmentMark>) -> Unit, sections: List<Pair<Int, String>>, options: MarkOptions, showErrors: Boolean, problem: FocusRequester, seed: (Int) -> SegmentMark) = Column {
    if (sections.size > 1) Txt(t("log.partsStudied", "done" to sections.count { (id) -> marks.any { it.segmentId == id } }, "total" to sections.size), T.xs.medium.muted)
    val listed = sections.mapNotNull { (id) -> marks.find { it.segmentId == id } }.ifEmpty { marks }; val unrated = listed.find { missingRatings(it).isNotEmpty() }; val unanswered = if (unrated == null) listed.find { methodsPending(listOf(it)) > 0 } else null
    MarkRows(marks, onChange, sections, seed, 4.dp) { m, name, patch ->
        val titled = @Composable { words: String -> listOfNotNull(name, words).joinToString(" · ") }
        RatingFields(m, patch, showErrors = showErrors, compact = true, part = RatingPart.main, focus = problem.takeIf { m.segmentId == unrated?.segmentId && unrated != null })
        if (options.tempo) EditSection(t("session.bpmReached"), m.bpm?.let { listOfNotNull(tempoLabel(m.noteVal, it), m.targetBpm?.let { target -> targetText(target, m.targetNoteVal) }).joinToString(" · ") } ?: t("session.addTempo"), title = titled(t("session.bpmReached"))) {
            TargetLine(m); TempoField(m.bpm, m.noteVal, t("session.bpmReached")) { bpm, note -> patch(m.copy(bpm = bpm, noteVal = note)) }
        }
        MethodBoxes(options.methods, m, patch); AssistedChoice(m, showErrors, focus = problem.takeIf { m.segmentId == unanswered?.segmentId && unanswered != null }, onChange = patch)
        val more = listOf(RatingKey.mood, RatingKey.focus, RatingKey.relaxation).mapNotNull { key -> key.of(m)?.let { "${t("rating.$key")} $it" } } + listOfNotNull(
            m.layers.map { l -> options.layers.find { it.first == l }?.second ?: l }.joinToString().ifEmpty { null }, m.techniques.mapNotNull { x -> options.techniques.find { it.first == x }?.second }.joinToString().ifEmpty { null },
            m.repetitions?.takeIf { it.isNotEmpty() }?.let { "${t("reps.title")} ${it.size}" }, t("log.noteShort").takeIf { !m.notes.isNullOrEmpty() },
        )
        EditSection(t("log.other"), more.joinToString(" · ").ifEmpty { "—" }, title = titled(t("log.other"))) {
            RatingFields(m, patch, compact = true, part = RatingPart.extras); Repetitions(m, options, patch); WorkedOn(m, options, patch); ApplyRatings(m, marks, onChange)
        }
    }
}
/** Editing a saved session: everything on the page, nothing required. */
@Composable
fun EditMarks(marks: List<SegmentMark>, onChange: (List<SegmentMark>) -> Unit, sections: List<Pair<Int, String>>, options: MarkOptions, seed: (Int) -> SegmentMark) = MarkRows(marks, onChange, sections, seed, 20.dp) { m, _, patch ->
    RatingFields(m, patch, required = false) {
        if (options.tempo) Details(t(if (m.bpm == null && m.targetBpm == null) "session.addTempo" else "session.bpmReached"), Modifier.ruleTop(), m.bpm != null || m.targetBpm != null, T.sm.medium) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { TargetLine(m); TempoField(m.bpm, m.noteVal, t("session.bpmReached")) { bpm, note -> patch(m.copy(bpm = bpm, noteVal = note)) } }
        }
    }
    ApplyRatings(m, marks, onChange); Repetitions(m, options, patch); MethodBoxes(options.methods, m, patch); AssistedChoice(m, onChange = patch)
    Details(t("session.editWorkedOn", "layers" to m.layers.size, "techniques" to m.techniques.size), Modifier.ruleTop().padding(top = 12.dp), options.aspectsOpen, T.sm.medium.muted) { Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(16.dp)) { WorkedOn(m, options, patch) } }
}
/** Practice time in minutes; empty means "not timed", which is not zero. A time left alone keeps its exact length. */
@Composable
fun DurationField(ms: Long?, onChange: (Long?) -> Unit) = Labeled(t("session.duration"), style = T.xs.medium) {
    NumberInput(ms?.let { (it / 60000.0).roundToInt() }, { minutes -> onChange(minutes?.coerceIn(0, 600)?.let { it * 60000L }) }, t("session.duration"), Modifier.width(112.dp), style = T.control.num, max = 3); Txt(t("session.durationHint"), T.xs.muted)
}
