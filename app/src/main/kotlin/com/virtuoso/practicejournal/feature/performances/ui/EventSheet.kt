package com.virtuoso.practicejournal.feature.performances.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.paperCard
import com.virtuoso.practicejournal.core.ui.rememberSave
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.saveEvent
import com.virtuoso.practicejournal.db
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun EventSheet(event: PerformanceEvent?, onClose: () -> Unit) {
    var draft by remember { mutableStateOf(event ?: PerformanceEvent(name = "", kind = PerformanceKind.concert, date = today())) }
    var programme by remember { mutableStateOf(event?.let { db.performanceItems.rows("{eventId} = ?", it.id).map { link -> link.itemId } }.orEmpty()) }
    var search by remember { mutableStateOf("") }; val save = rememberSave()
    val pieces = live { library.active() }.filter { it.kind.performable }.filter { matchesSearch(search, it.title, it.composer) }.sortedBy { it.title.lowercase() }
    Sheet(t(if (event != null) "performances.edit" else "performances.new"), onClose, t("performances.hint"), footer = {
        SaveRow(onClose, t("common.save"), draft.name.isNotBlank() && draft.date.isNotEmpty()) { if (save { db.saveEvent(draft.copy(name = draft.name.trim()), programme) }) { toast(t(if (event != null) "toast.updated" else "toast.added")); onClose() } }
    }) {
        Small(t("common.name")) { Input(draft.name, { draft = draft.copy(name = it) }, t("common.name"), placeholder = t("performances.namePlaceholder")) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Small(t("performances.kind"), Modifier.weight(1f)) { Select(draft.kind, PerformanceKind.entries.map { it to t("performances.kind.$it") }, { draft = draft.copy(kind = it) }, t("performances.kind")) }
            Small(t("common.date"), Modifier.weight(1f)) { DateField(draft.date, { draft = draft.copy(date = it) }, t("common.date")) }
        }
        Small(t("performances.venue")) { Input(draft.venue.orEmpty(), { draft = draft.copy(venue = it.orNull()) }, t("performances.venue")) }
        Small(t("common.subject")) { SubjectSelect(live { subjects.active() }, draft.subjectId, { draft = draft.copy(subjectId = it) }, t("common.subject"), placeholder = t("tasks.pickSubject")) }
        Small("${t("performances.programme")} · ${programme.size}") {
            Input(search, { search = it }, t("library.searchTitleComposer"), placeholder = t("library.searchTitleComposer"), search = true)
            if (pieces.isEmpty()) Txt(t("common.noResults"), T.sm.muted)
            pieces.forEach { piece ->
                CheckBox(piece.id in programme, { on -> programme = if (on) programme + piece.id else programme - piece.id }, Modifier.fillMaxWidth().paperCard().padding(12.dp)) {
                    Column { Txt(piece.title, T.of(16, 20, Fonts.serif)); piece.composer?.let { Txt(it, T.xs.muted.italic) } }
                }
            }
        }
    }
}
