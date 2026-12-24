package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.PracticeRepetition
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.ui.Align
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.Fold
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MultiPicker
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Paged
import com.virtuoso.practicejournal.core.ui.Popover
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.dashed
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.t
import java.util.UUID

/** The subject's methods, then any chosen name since removed from its list, which stays visible while chosen. */
private fun withChosen(options: List<String>, chosen: List<String>) = options + chosen.filter { name -> options.none { it.equals(name, ignoreCase = true) } }
private fun SegmentMark.using(next: List<String>) = copy(methods = next.ifEmpty { null }, assisted = assisted.takeIf { next.isNotEmpty() })
private fun <X> List<X>.toggled(x: X) = if (x in this) this - x else this + x

/** A dropdown for planning, where the list can be long and nothing is toggled mid-play. */
@Composable
fun MethodsPicker(options: List<String>, methods: List<String>?, onChange: (List<String>?) -> Unit) =
    MultiPicker(withChosen(options, methods.orEmpty()).map { it to it }, methods.orEmpty(), { onChange(it.ifEmpty { null }) }, t("methods.title"), t("methods.noneDefined"))

/** Rows of boxes, `size` to a page. */
@Composable
private fun BoxPages(names: List<String>, chosen: List<String>, size: Int, onToggle: (String) -> Unit) = Paged(names, size) { page ->
    Ruled(page) { name -> CheckBox(name in chosen, { onToggle(name) }, Modifier.fillMaxWidth().heightIn(min = 48.dp), name) }
}
/** The methods used on a section, in the session log. */
@Composable
fun MethodBoxes(options: List<String>, mark: SegmentMark, onChange: (SegmentMark) -> Unit) {
    val methods = mark.methods.orEmpty(); val all = withChosen(options, methods)
    if (all.isNotEmpty()) Fold(t("methods.title"), methods.size) { BoxPages(all, methods, 5) { onChange(mark.using(methods.toggled(it))) } }
}
@Composable
private fun Pill(on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, tall: Boolean = false, content: @Composable RowScope.() -> Unit) = Row(
    modifier.heightIn(min = if (tall) 48.dp else 32.dp).clip(R4.full).background(if (on) C.primary.alpha(0.1f) else C.card).border(1.dp, if (on) C.primary else C.border, R4.full).toggleable(on, role = Role.Checkbox) { onClick() }.padding(horizontal = 12.dp),
    Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
) { if (on) Ic(Icons.Check, 14.dp); content() }
/** Practice mode, where height is scarce: one line that scrolls sideways with the `planned` methods and those picked, ending in a button that picks more. */
@Composable
fun MethodLine(options: List<String>, planned: List<String>, mark: SegmentMark, onChange: (SegmentMark) -> Unit) {
    val methods = mark.methods.orEmpty(); val shown = (planned + methods).distinct(); val more = options - planned.toSet()
    if (shown.isEmpty() && more.isEmpty()) return
    var adding by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).label(t("methods.title")), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Txt(t("methods.title"), T.xs.medium)
        shown.forEach { name -> Pill(name in methods, { onChange(mark.using(methods.toggled(name))) }) { Txt(name, T.xs.medium.copy(color = if (name in methods) C.foreground else C.mutedForeground)) } }
        if (more.isNotEmpty()) Box {
            Row(Modifier.heightIn(min = 32.dp).clip(R4.full).dashed(C.border, 32.dp).press { adding = true }.padding(horizontal = 12.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Ic(Icons.Plus, 14.dp, C.mutedForeground); Txt(t("methods.add"), T.xs.medium.muted) }
            if (adding) Popover({ adding = false }, Align.end, width = 384.dp, pad = 4.dp, title = t("methods.title")) {
                more.forEach { name -> CheckBox(name in methods, { onChange(mark.using(methods.toggled(name))) }, Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp), name) }
            }
        }
    }
}
/** Whether the logged tempo and confidence were reached with or without the methods: no default, so readiness never grows by distraction. */
@Composable
fun AssistedChoice(mark: SegmentMark, showError: Boolean = false, compact: Boolean = false, focus: FocusRequester? = null, onChange: (SegmentMark) -> Unit) {
    if (mark.methods.isNullOrEmpty()) return
    val invalid = showError && mark.assisted == null
    val choices = @Composable { modifier: Modifier ->
        Row(modifier, Arrangement.spacedBy(8.dp)) {
            listOf(false to "methods.without", true to "methods.with").forEach { (assisted, key) ->
                val on = mark.assisted == assisted
                Pill(on, { onChange(mark.copy(assisted = assisted)) }, Modifier.weight(1f).then(if (invalid && !assisted && focus != null) Modifier.focusRequester(focus) else Modifier), !compact) { Txt(t(key), (if (compact) T.xs else T.sm).medium.copy(color = if (on) C.foreground else C.mutedForeground), lines = 1) }
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = if (compact) 0.dp else 8.dp), Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
        if (compact) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Txt(t("methods.playedShort"), T.xs.medium); choices(Modifier.weight(1f)) }
        else { Txt(t("methods.playedAs"), T.xs.medium); choices(Modifier.fillMaxWidth()) }
        if (invalid) Txt(t("methods.unanswered"), T.xs.medium.destructive)
    }
}

/** `plan`: how many to do; `log`: how many were done; `practice`: the same, counted while playing in a tab that already has a title. */
enum class RepsMode { plan, log, practice }
/** The repetitions of a section, a row per passage; a row opens to its own tempo and methods. */
@Composable
fun RepetitionsEditor(rows: List<PracticeRepetition>, modifiers: List<String>, noteVal: NoteVal?, mode: RepsMode = RepsMode.plan, onChange: (List<PracticeRepetition>) -> Unit) {
    var editing by remember { mutableStateOf<String?>(null) }; val least = if (mode == RepsMode.plan) 1 else 0
    val body = @Composable {
        Ruled(rows) { row -> key(row.id) {
            val patch = { next: PracticeRepetition -> onChange(rows.map { if (it.id == row.id) next else it }) }
            val name = row.fragment.trim().ifEmpty { t("reps.whole") }; val open = editing == row.id; val note = row.noteVal ?: noteVal ?: NoteVal.quarter
            Column(Modifier.padding(vertical = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val toggle = { editing = if (open) null else row.id }
                    Column(Modifier.weight(1f).press(onClick = toggle).expandable(open, toggle).heightIn(min = 48.dp).padding(vertical = 4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Txt(name, T.sm.medium, Modifier.weight(1f, false)); Ic(Icons.Pencil, 14.dp, C.mutedForeground, modifier = Modifier.padding(top = 2.dp)) }
                        Txt((row.modifiers + listOfNotNull(row.bpm?.let { "${note.glyph} $it BPM" })).joinToString(" · ").ifEmpty { t("reps.details") }, T.xs.muted)
                    }
                    NumberInput(row.count, { if (it != null && it >= least) patch(row.copy(count = it)) }, "${t("reps.count")} · $name", Modifier.width(68.dp), style = T.control.num.center)
                    row.targetCount?.let { Txt("/ $it", T.xs.num.muted, Modifier.label(t("reps.goal", "n" to it))) }
                    if (mode == RepsMode.practice) Btn("+1", look = Look.outline, label = "${t("reps.increment")} · $name") { patch(row.copy(count = row.count + 1)) }
                }
                if (open) Column(Modifier.padding(top = 12.dp, bottom = 8.dp), Arrangement.spacedBy(12.dp)) {
                    Labeled(t("reps.fragment"), style = T.sm, gap = 4.dp) { Input(row.fragment, { patch(row.copy(fragment = it)) }, t("reps.fragment"), placeholder = t("reps.whole"), max = 120) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Labeled(t("reps.bpm"), Modifier.weight(1f), T.sm, 4.dp) { NumberInput(row.bpm, { if (it == null) patch(row.copy(bpm = null, noteVal = null)) else if (it in BPM_MIN..BPM_MAX) patch(row.copy(bpm = it, noteVal = note)) }, t("reps.bpm"), placeholder = "—", max = 3) }
                        Labeled(t("practice.noteLabel"), Modifier.weight(1f), T.sm, 4.dp) { Select(note, NoteVal.entries.map { it to "${it.glyph} ${t("note.${it.key}")}" }, { patch(row.copy(noteVal = it)) }, t("practice.noteLabel"), enabled = row.bpm != null) }
                    }
                    Column {
                        Txt(t("reps.modifiers"), T.sm)
                        // A name chosen in another casing keeps its own spelling.
                        val names = withChosen(modifiers.map { name -> row.modifiers.find { it.equals(name, ignoreCase = true) } ?: name }, row.modifiers)
                        if (modifiers.isEmpty() && names.isEmpty()) Txt(t("reps.configure"), T.sm.muted, Modifier.padding(top = 4.dp))
                        else BoxPages(names, row.modifiers, 4) { patch(row.copy(modifiers = row.modifiers.toggled(it))) }
                    }
                    Btn({ onChange(rows.filter { it.id != row.id }) }, look = Look.ghost) { Ic(Icons.Trash, color = C.destructive); Txt(t("common.remove"), LocalTextStyle.current.destructive) }
                }
            }
        } }
        Btn(t("reps.add"), Icons.Plus, Modifier.padding(vertical = 8.dp), Look.outline) { val id = UUID.randomUUID().toString(); onChange(rows + PracticeRepetition(id, "", least)); editing = id }
    }
    if (mode == RepsMode.practice) Column { body() } else Fold(t("reps.title"), rows.sumOf { it.count }) { body() }
}
