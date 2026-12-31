package com.virtuoso.practicejournal.feature.performances.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.FormErrors
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LazyPage
import com.virtuoso.practicejournal.core.ui.LinkRow
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.MultiPicker
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.rememberLeave
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.rows
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.library.ui.LocalLibrary
import com.virtuoso.practicejournal.feature.library.ui.MaterialsSheet
import com.virtuoso.practicejournal.feature.library.ui.SearchField
import com.virtuoso.practicejournal.feature.performances.domain.Stop
import com.virtuoso.practicejournal.feature.performances.state.DrawForm
import com.virtuoso.practicejournal.feature.performances.state.EventForm
import com.virtuoso.practicejournal.feature.planning.ui.MoveButtons

/** The editor of a concert, exam or audition, with its programme; `id` 0 is a new one. */
@Composable
fun EditEventScreen(id: Int) {
    val nav = LocalNav.current; val models = LocalPerformances.current; val form = remember { models.form(id) } ?: return Page { Missing(t("event.notFound"), t("event.back"), Screen.Performances) }
    EventEditor(form) { nav.back(Screen.Performances) }
}
/** `saved`: told before going `back`. */
@Composable
fun EventEditor(form: EventForm, saved: () -> Unit = {}, back: () -> Unit) {
    var draft by form::draft; val programme = form.programme; val pieces = form.search.items; val leave = rememberPageLeave(form.changed, onBack = back)
    var editing by remember { mutableStateOf<DrawForm?>(null) }
    LazyPage(narrow = true, bar = { Btn(t("common.cancel"), look = Look.ghost) { leave(back) }; Btn(t("common.save"), Icons.Check, enabled = form.valid) { if (form.save()) { saved(); back() } } }) {
        item {
            PageHeader(t(if (form.isNew) "performances.new" else "performances.edit"))
            FormCard { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Txt(t("performances.hint"), T.sm.muted)
                Small(t("common.name")) { Input(draft.name, { draft = draft.copy(name = it) }, t("common.name"), placeholder = t("performances.namePlaceholder")) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Small(t("performances.kind"), Modifier.weight(1f)) { Select(draft.kind, PerformanceKind.entries.map { it to t("performances.kind.$it") }, { draft = draft.copy(kind = it) }, t("performances.kind")) }
                    Small(t("common.date"), Modifier.weight(1f)) { DateField(draft.date, { draft = draft.copy(date = it) }, t("common.date")) }
                }
                Small(t("performances.venue")) { Input(draft.venue.orEmpty(), { draft = draft.copy(venue = it.orNull()) }, t("performances.venue")) }
                Small(t("common.subject")) { SubjectSelect(form.subjects, draft.subjectId, form::pickSubject, t("common.subject"), placeholder = t("tasks.pickSubject")) }
            } }
            Column(Modifier.padding(top = 32.dp, bottom = 12.dp)) {
                SectionHeader("${t("performances.programme")} · ${programme.size}")
                // Folded, or every piece ticked would push the list below down.
                Details(t("performances.order")) {
                    Txt(t("performances.orderHint"), T.sm.muted)
                    Ruled(form.stops.withIndex().toList(), Modifier.padding(vertical = 12.dp).ruleTop().ruleBottom(), id = { it.value.draw ?: it.value.itemIds }) { (i, stop) -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Txt("${i + 1}. ${stop.name}", T.sm, Modifier.weight(1f)); MoveButtons(stop.name, i, form.stops.size) { form.move(i, it) } } }
                }
                Column { form.stops.forEach { stop -> stop.draw?.let { draw -> LinkRow({ editing = form.draw(draw) }) { Txt(stop.name, T.sm.medium); Txt(stop.odds, T.xs.num.muted) } } } }
                Btn(t("draw.add"), Icons.Plus, Modifier.padding(vertical = 8.dp), Look.outline, Size.sm) { editing = form.draw(null) }
                SearchField(form.search, collections = false)
                if (pieces.isEmpty()) Txt(t("common.noResults"), T.sm.muted, Modifier.padding(top = 12.dp))
            }
        }
        rows(pieces, "piece", { it.id }) { piece -> Column {
            CheckBox(piece.id in programme, { form.include(piece, it) }, Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Column { Txt(piece.title, T.of(16, 20, Fonts.serif)); Txt(listOfNotNull(piece.composer, t("library.kind.${piece.kind}").takeIf { form.search.filter.kind == null }, form.drawsOf(piece).orNull()).joinToString(" · "), T.xs.muted) }
            }
            val sections = form.sectionsOf(piece); if (sections.isNotEmpty()) Box(Modifier.padding(bottom = 12.dp)) { SectionsPicker(sections, form.chosenOf(piece)) { form.pickSections(piece.id, it) } }
        } }
    }
    editing?.let { DrawSheet(it, draft.subjectId) { editing = null } }
}

/** Which sections of a material; none = all of it. */
@Composable
private fun SectionsPicker(sections: List<Segment>, chosen: List<Int>, onChange: (List<Int>) -> Unit) =
    MultiPicker(sections.map { it.id to it.label }, chosen, onChange, t("link.segmentsOptional"), placeholder = if (chosen.isEmpty()) t("link.wholeItem") else t("routine.sectionsCount", "on" to sections.count { it.id in chosen }, "n" to sections.size), summary = true)

/** "2 at random out of 24". */
internal val Stop.odds @Composable get() = t("draw.odds", "n" to count, "total" to from.size)

/** What is drawn by lot at each rehearsal: how many, and from which materials, of any author and collection. `subject`: the one they are looked for in at first. */
@Composable
private fun DrawSheet(form: DrawForm, subject: Int?, onClose: () -> Unit) {
    val library = LocalLibrary.current; var adding by remember { mutableStateOf(false) }; val leave = rememberLeave(form.changed)
    Sheet(t("draw.title"), { leave(onClose) }, t("draw.hint"), asks = form.changed, footer = { SaveRow({ leave(onClose) }, t("schedule.done"), form.valid) { form.save(); onClose() } }) {
        Small(t("common.name")) { Input(form.name, { form.name = it }, t("common.name"), placeholder = t("draw.namePlaceholder"), max = 80) }
        Small(t("draw.count")) { NumberInput(form.count, { form.count = it }, t("draw.count"), max = 2) }
        FormErrors(listOfNotNull(form.problem))
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
            Heading("${t("draw.from")} · ${form.total}", T.xs.medium)
            Txt(t("draw.fromHint"), T.xs.muted)
            Ruled(form.picked) { (item, sections, chosen) -> key(item.id) { Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Txt(item.title, T.sm.medium); listOfNotNull(item.composer, item.catalog).joinToString(" · ").orNull()?.let { Txt(it, T.xs.muted) } }
                    IconBtn(Icons.Close, t("common.removeItem", "label" to item.title)) { form.pick(listOf(item.id), false) }
                }
                if (sections.isNotEmpty()) SectionsPicker(sections, chosen) { form.pickSections(item.id, it) }
            } } }
            Btn(t(if (form.picked.isEmpty()) "routine.materials" else "pick.addMore"), Icons.Plus, look = Look.outline, size = Size.sm) { adding = true }
        }
        if (!form.isNew) Btn(t("draw.remove"), Icons.Trash, look = Look.outline, size = Size.sm) { form.remove(); onClose() }
    }
    if (adding) MaterialsSheet(remember { library.search(subject) }, form.picked.map { it.first.id }.toSet(), { adding = false }, form::pick)
}
