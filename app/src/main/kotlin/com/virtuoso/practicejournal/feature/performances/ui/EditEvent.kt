package com.virtuoso.practicejournal.feature.performances.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LazyPage
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.rows
import com.virtuoso.practicejournal.core.ui.t

/** The editor of a concert, exam or audition, with its programme; `id` 0 is a new one. */
@Composable
fun EditEventScreen(id: Int) {
    val nav = LocalNav.current; val models = LocalPerformances.current; val form = remember { models.form(id) } ?: return Page { Missing(t("event.notFound"), t("event.back"), Screen.Performances) }
    var draft by form::draft; val programme = form.programme; val pieces = form.pieces; val back = { nav.back(Screen.Performances) }; val leave = rememberPageLeave(form.changed, onBack = back)
    LazyPage(narrow = true, bar = { Btn(t("common.cancel"), look = Look.ghost) { leave(back) }; Btn(t("common.save"), Icons.Check, enabled = form.valid) { if (form.save()) back() } }) {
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
                Small(t("common.subject")) { SubjectSelect(form.subjects, draft.subjectId, { draft = draft.copy(subjectId = it) }, t("common.subject"), placeholder = t("tasks.pickSubject")) }
            } }
            Column(Modifier.padding(top = 32.dp, bottom = 12.dp)) {
                SectionHeader("${t("performances.programme")} · ${programme.size}")
                FilterPanel(form.search, { form.search = it }, t("library.searchTitleComposer"), listOfNotNull(form.kind?.let { ActiveFilter(t("library.kind.$it")) { form.kind = null } }), form::clearFilters, pieces.size) {
                    FilterSelect(t("library.materialType"), form.kind, listOf(null to t("common.all")) + form.kinds.map { it to t("library.kind.$it") }) { form.kind = it }
                }
                if (pieces.isEmpty()) Txt(t("common.noResults"), T.sm.muted, Modifier.padding(top = 12.dp))
            }
        }
        rows(pieces, "piece", { it.id }) { piece ->
            CheckBox(piece.id in programme, { form.include(piece, it) }, Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Column { Txt(piece.title, T.of(16, 20, Fonts.serif)); Txt(listOfNotNull(piece.composer, t("library.kind.${piece.kind}").takeIf { form.kind == null }).joinToString(" · "), T.xs.muted) }
            }
        }
    }
}
