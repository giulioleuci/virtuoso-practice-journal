package com.virtuoso.practicejournal.feature.practice.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.session
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.FormErrors
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.spaced
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.ui.TempoSuggestions
import com.virtuoso.practicejournal.feature.planning.ui.hasTempoOffer
import com.virtuoso.practicejournal.feature.practice.state.SessionModel

/** One logged session: what it reached, with the context of its day, and its editor. */
@Composable
fun SessionScreen(id: Int) {
    val nav = LocalNav.current; val models = LocalPractice.current; val model = remember(id) { models.session(id) }
    val session = model.session ?: return Page { EmptyState(t("sessionPage.notFound"), action = t("nav.history"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.History()) }) }
    val item = model.item; val snapshot = session.snapshot; val sections = model.sections; val edited = model.edited; var deleting by remember { mutableStateOf(false) }
    Page(bar = if (edited == null) null else ({
        Btn(t("common.cancel"), look = Look.ghost, onClick = model::cancel)
        Btn(t("common.save"), enabled = model.errors.isEmpty(), onClick = model::save)
    })) {
        BackLink(t("nav.history")) { nav.up(Screen.History()) }
        PageHeader(snapshot?.taskTitle ?: model.task?.title ?: t("session.sessionTitle"), actions = if (edited != null) null else ({
            Btn(t("common.edit"), Icons.Pencil, look = Look.outline, onClick = model::edit); IconBtn(Icons.Trash, t("session.delete")) { deleting = true }
        }))
        Txt(formatDate(session.date, i18n.lang, DateStyle.long), T.sm.num.muted, Modifier.padding(bottom = 24.dp))
        if (edited != null) FormCard(820.dp) {
            Labeled(t("common.date"), Modifier.widthIn(max = 320.dp).padding(bottom = 24.dp), T.xs.medium) { DateField(edited.date, { date -> model.change { it.copy(date = date) } }, t("common.date")) }
            EditMarks(edited.marks, { marks -> model.change { it.copy(marks = marks) } }, sections, model.options) { SegmentMark(it) }
            Labeled(t("session.notes"), Modifier.part(), T.xs.medium) { Input(edited.notes.orEmpty(), { notes -> model.change { it.copy(notes = notes) } }, t("session.notes"), placeholder = t("session.notesPlaceholder"), multiline = true, max = 2000) }
            FormErrors(model.errors, Modifier.padding(top = 24.dp))
        } else {
            val width = LocalWindow.current.width
            val results = @Composable { modifier: Modifier -> Column(modifier, Arrangement.spacedBy(40.dp)) { Results(model, session) } }
            val context = @Composable { modifier: Modifier -> Column(modifier) {
                Heading(t("sessionPage.context").uppercase(), T.xs.medium.muted.spaced, Modifier.padding(bottom = 8.dp))
                (snapshot?.itemTitle ?: item?.title)?.let { title ->
                    val by = (snapshot?.itemComposer ?: item?.composer)?.let { " · $it" }.orEmpty()
                    if (item != null && item.deletedAt == null) TextLink(title + by) { nav.go(Screen.Item(item.id)) } else Txt(title + by, T.sm.muted)
                }
                if (sections.isNotEmpty()) Txt("${t(if (sections.size > 1) "session.segmentTitle_plural" else "session.segmentTitle")}: ${sections.joinToString { it.second }}", T.sm.muted.italic, Modifier.padding(top = 8.dp))
                snapshot?.collectionName?.let { Txt("${t("session.collectionLabel")}: $it", T.sm.muted.italic) }; snapshot?.let { Txt(it.subjectName, T.xs.muted, Modifier.padding(top = 12.dp)) }
                if (model.canCarryOver) NextTask(session, model.next, Modifier.padding(top = 32.dp))
            } }
            if (width >= 900.dp) Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { results(Modifier.weight(1f)); context(Modifier.width(if (width >= 1151.dp) 340.dp else 260.dp)) }
            else Column(verticalArrangement = Arrangement.spacedBy(32.dp)) { results(Modifier); context(Modifier) }
        }
    }
    if (deleting) ConfirmDialog(t("session.delete"), t("dialog.deleteSessionDesc") + model.recordings.size.let { if (it == 0) "" else " ${t("audio.deleteSessionClips", "count" to it)}" }, { deleting = false }) { model.delete().also { if (it) nav.back(Screen.History()) } }
}

@Composable
private fun Results(model: SessionModel, session: Session) {
    val task = model.task; val sections = model.sections; val options = model.options; val names = sections.toMap(); val offered = task != null && hasTempoOffer(task, session)
    if (task?.tempoOwner != null) Details(t("tempo.title"), Modifier.ruleTop().ruleBottom().padding(vertical = 8.dp), offered, T.xl.serif.semibold) { Column(Modifier.padding(top = 16.dp)) { TempoSuggestions(task, session) } }
    Column {
        SectionHeader(t("sessionPage.measures"))
        Ruled(session.marks, Modifier.ruleTop()) { m -> Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
            m.segmentId?.let { Txt(names[it] ?: "—", T.sm.medium) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                m.bpm?.let { Txt(tempoLabel(m.noteVal, it), T.sm.num) }; if (m.assisted == true) Txt(t("methods.assisted"), T.sm.medium); m.targetBpm?.let { Txt("${t("library.targetTempo")}: ${tempoLabel(m.targetNoteVal, it)}", T.sm.num.muted) }
                RatingKey.entries.forEach { key -> key.of(m)?.let { Txt(if (key == RatingKey.confidence) "${t("session.confidenceLabel")} ${confidenceLabel(it.toDouble())}" else "${t("rating.$key")} $it", T.sm.num) } }
            }
            if (!m.methods.isNullOrEmpty()) Txt(t("methods.used", "names" to m.methods.joinToString()), T.xs.muted)
            if (!m.repetitions.isNullOrEmpty()) Ruled(m.repetitions, Modifier.label(t("reps.title"))) { row -> Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) { Txt(row.fragment.orNull() ?: t("reps.whole"), T.sm); (row.modifiers + listOfNotNull(row.bpm?.let { tempoLabel(row.noteVal ?: m.noteVal, it) })).joinToString(" · ").orNull()?.let { Txt(it, T.xs.muted) } }
                Txt("${row.count}" + row.targetCount?.let { " / $it" }.orEmpty(), T.sm.num, Modifier.label("${row.count} ${t("reps.count")}" + row.targetCount?.let { " · ${t("reps.goal", "n" to it)}" }.orEmpty()))
            } }
            (m.layers.map { l -> options.layers.find { it.first == l }?.second ?: l } + m.techniques.mapNotNull { x -> options.techniques.find { it.first == x }?.second }).joinToString(" · ").orNull()?.let { Txt(it, T.xs.muted) }
        } }
        if (!session.notStudied.isNullOrEmpty()) Txt("${t("rating.notStudied")}: ${session.notStudied.joinToString { names[it] ?: "—" }}", T.sm.muted, Modifier.padding(top = 12.dp))
    }
    listOf("session.notes" to session.notes, "reflection.improved" to session.improved, "reflection.nextFocus" to session.nextFocus).forEach { (title, text) -> if (!text.isNullOrEmpty()) Column { SectionHeader(t(title)); Txt(text, T.sm, Modifier.fillMaxWidth().ruleTop().padding(top = 16.dp)) } }
    val recorder = rememberRecorder(model::record); val clips = @Composable { list: List<Recording> -> ClipList(list, sections, model::rename, model::remove) }
    Column { SectionHeader(t("audio.title")); ClipRecorder(recorder, sections); if (model.recordings.isNotEmpty()) Column(Modifier.padding(top = 16.dp)) { clips(model.recordings) } }
    if (model.others.isNotEmpty()) Column { SectionHeader(t("audio.other")); clips(model.others) }
}

/** Offers to carry the results into the `next` task on the same material, or to plan one. */
@Composable
private fun NextTask(session: Session, next: Task?, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(12.dp)) {
    val nav = LocalNav.current; val models = LocalPractice.current
    Heading(t("nextTask.title").uppercase(), T.xs.medium.muted.spaced)
    if (next == null) {
        Txt(t("nextTask.none"), T.sm.muted)
        return@Column Btn(t("nextTask.create"), look = Look.outline, size = Size.sm) { nav.go(Screen.NewTask(prefill = TaskPrefill(session.subjectId, session.itemId, session.marks.sectionIds(), session.collectionId, session.snapshot?.taskTitle))) }
    }
    val model = remember(session, next.id) { models.carryOver(session, next) }
    Txt("${model.task.title} · ${formatDate(model.task.date, i18n.lang, DateStyle.medium)}", T.sm.medium)
    Ruled(model.rows, Modifier.ruleTop()) { (e, m) -> Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
        if (e.segmentId != null) Txt(model.nameOf(e), T.sm.medium)
        Txt("${t("nextTask.planned")}: ${e.bpm?.let { tempoLabel(e.noteVal, it) } ?: "—"} · ${t("nextTask.reached")}: ${m.bpm?.let { tempoLabel(m.noteVal, it) } ?: "—"}", T.sm.num.muted)
        if (m.bpm != null && !model.managed) CheckBox(e.segmentId in model.tempos, { model.pick(e, it) }, text = t("nextTask.useAsTarget")) else Txt(t(if (model.managed) "tempo.title" else "nextTask.noTempo"), T.xs.muted)
    } }
    CheckBox(model.extras, { model.extras = it }, text = t("nextTask.extras"))
    Btn(t("nextTask.apply"), size = Size.sm, enabled = model.canApply, onClick = model::apply)
}
