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
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.Recording
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.carryMarksToPlan
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.entryFor
import com.virtuoso.practicejournal.core.domain.fasterThanPlan
import com.virtuoso.practicejournal.core.domain.followUpTasks
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.loggedSections
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.notStudiedIds
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.domain.session
import com.virtuoso.practicejournal.core.domain.shiftDay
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
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TaskPrefill
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.spaced
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.data.deleteSession
import com.virtuoso.practicejournal.data.isLatest
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.recordingsOf
import com.virtuoso.practicejournal.data.tempoData
import com.virtuoso.practicejournal.data.updateSession
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.planning.domain.tempoOwner
import com.virtuoso.practicejournal.feature.planning.ui.TempoSuggestions
import com.virtuoso.practicejournal.feature.planning.ui.hasTempoOffer
import com.virtuoso.practicejournal.feature.practice.domain.editedSessionErrors

/** One logged session: what it reached, with the context of its day, and its editor. */
@Composable
fun SessionScreen(id: Int) {
    val session = live(id) { sessions[id] }; val nav = LocalNav.current
    if (session == null) return Page { EmptyState(t("sessionPage.notFound"), action = t("nav.history"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.History()) }) }
    val task = live(session.taskId) { tasks[session.taskId]?.takeIf { it.deletedAt == null } }; val item = live(session.itemId) { library[session.itemId] }; val subject = live(session.subjectId) { subjects[session.subjectId] }
    val clips = live(id) { recordings.rows("{sessionId} = ?", id, order = "{createdAt}") }; val options = markOptions(subject, item); val snapshot = session.snapshot
    val sections = loggedSections(session) { s -> listOfNotNull(s.label, s.barStart?.let { t("segments.bars", "start" to it, "end" to s.barEnd!!) }).joinToString(" · ") }
    var draft by remember { mutableStateOf<Session?>(null) }; var deleting by remember { mutableStateOf(false) }; val edited = draft
    val errors = edited?.let { editedSessionErrors(it.date, it.notes.orEmpty(), it.marks, i18n) }.orEmpty()
    Page(bar = if (edited == null) null else ({
        Btn(t("common.cancel"), look = Look.ghost) { draft = null }
        Btn(t("common.save"), enabled = errors.isEmpty()) {
            val planned = if (session.taskId == null) emptyList() else sections.map { it.first }
            if (attempt { db.updateSession(id) { it.copy(date = edited.date, notes = edited.notes?.trim()?.orNull(), marks = edited.marks, notStudied = notStudiedIds(planned, edited.marks)) } }) { toast(t("toast.sessionUpdated")); draft = null }
        }
    })) {
        BackLink(t("nav.history")) { nav.up(Screen.History()) }
        PageHeader(snapshot?.taskTitle ?: task?.title ?: t("session.sessionTitle"), actions = if (edited != null) null else ({
            Btn(t("common.edit"), Icons.Pencil, look = Look.outline) { draft = session }; IconBtn(Icons.Trash, t("session.delete")) { deleting = true }
        }))
        Txt(formatDate(session.date, i18n.lang, DateStyle.long), T.sm.num.muted, Modifier.padding(bottom = 24.dp))
        if (edited != null) FormCard(820.dp) {
            Labeled(t("common.date"), Modifier.widthIn(max = 320.dp).padding(bottom = 24.dp), T.xs.medium) { DateField(edited.date, { draft = edited.copy(date = it) }, t("common.date")) }
            EditMarks(edited.marks, { draft = draft?.copy(marks = it) }, sections, options) { SegmentMark(it) }
            Labeled(t("session.notes"), Modifier.part(), T.xs.medium) { Input(edited.notes.orEmpty(), { draft = edited.copy(notes = it) }, t("session.notes"), placeholder = t("session.notesPlaceholder"), multiline = true, max = 2000) }
            FormErrors(errors, Modifier.padding(top = 24.dp))
        } else {
            val width = LocalWindow.current.width
            val results = @Composable { modifier: Modifier -> Column(modifier, Arrangement.spacedBy(40.dp)) { Results(session, task, sections, options, clips) } }
            val context = @Composable { modifier: Modifier -> Column(modifier) {
                Heading(t("sessionPage.context").uppercase(), T.xs.medium.muted.spaced, Modifier.padding(bottom = 8.dp))
                (snapshot?.itemTitle ?: item?.title)?.let { title ->
                    val by = (snapshot?.itemComposer ?: item?.composer)?.let { " · $it" }.orEmpty()
                    if (item != null && item.deletedAt == null) TextLink(title + by) { nav.go(Screen.Item(item.id)) } else Txt(title + by, T.sm.muted)
                }
                if (sections.isNotEmpty()) Txt("${t(if (sections.size > 1) "session.segmentTitle_plural" else "session.segmentTitle")}: ${sections.joinToString { it.second }}", T.sm.muted.italic, Modifier.padding(top = 8.dp))
                snapshot?.collectionName?.let { Txt("${t("session.collectionLabel")}: $it", T.sm.muted.italic) }; snapshot?.let { Txt(it.subjectName, T.xs.muted, Modifier.padding(top = 12.dp)) }
                // Only the newest session of a material may push its results into the next task: older ones would roll the targets back.
                if (live(session) { isLatest(session) }) NextTask(session, Modifier.padding(top = 32.dp))
            } }
            if (width >= 900.dp) Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { results(Modifier.weight(1f)); context(Modifier.width(if (width >= 1151.dp) 340.dp else 260.dp)) }
            else Column(verticalArrangement = Arrangement.spacedBy(32.dp)) { results(Modifier); context(Modifier) }
        }
    }
    if (deleting) ConfirmDialog(t("session.delete"), t("dialog.deleteSessionDesc") + if (clips.isEmpty()) "" else " ${t("audio.deleteSessionClips", "count" to clips.size)}", { deleting = false }) { if (attempt { db.deleteSession(id) }) { toast(t("toast.sessionDeleted")); nav.back(Screen.History()) } }
}

@Composable
private fun Results(session: Session, task: Task?, sections: List<Pair<Int, String>>, options: MarkOptions, clips: List<Recording>) {
    val names = sections.toMap(); val offered = task != null && hasTempoOffer(task, session)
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
    val recorder = rememberRecorder { clip -> if (!attempt { db.recordings.add(clip.of(session.id, session.date)) }) db.discardClips(listOf(clip.uid)) }
    Column { SectionHeader(t("audio.title")); ClipRecorder(recorder, emptyList(), sections, titled = false) {}; if (clips.isNotEmpty()) Column(Modifier.padding(top = 16.dp)) { ClipList(clips, sections) } }
    val others = live(session.id, session.itemId) { session.itemId?.let { recordingsOf(it) }.orEmpty().filter { it.sessionId != session.id } }
    if (others.isNotEmpty()) Column { SectionHeader(t("audio.other")); ClipList(others, sections) }
}

/** Carries the results, where the musician picks them, into the next task on the same material; shown first, applied on request. */
@Composable
private fun NextTask(session: Session, modifier: Modifier) = Column(modifier, Arrangement.spacedBy(12.dp)) {
    val nav = LocalNav.current; val from = shiftDay(today(), 1)
    val next = live(session, from) { // never today's tasks
        followUpTasks(Task(id = session.taskId ?: 0, date = session.date, subjectId = session.subjectId ?: -1, title = session.snapshot?.taskTitle.orEmpty(), itemId = session.itemId, collectionId = session.collectionId, createdAt = 0), session.marks, tasks.active("{date} >= ?", from, order = "{date}")).firstOrNull()
    }
    Heading(t("nextTask.title").uppercase(), T.xs.medium.muted.spaced)
    if (next == null) {
        Txt(t("nextTask.none"), T.sm.muted)
        return@Column Btn(t("nextTask.create"), look = Look.outline, size = Size.sm) { nav.go(Screen.NewTask(prefill = TaskPrefill(session.subjectId, session.itemId, session.marks.sectionIds(), session.collectionId, session.snapshot?.taskTitle))) }
    }
    // Under a tempo progression the targets are the engine's to move.
    val managed = live(next.tempoOwner) { next.tempoOwner?.let { tempoData(it).rule?.enabled } == true }; val labels = session.snapshot?.segments.orEmpty().associate { it.id.toInt() to it.label }
    var picked by remember(next.id) { mutableStateOf(fasterThanPlan(next.plan, session.marks).toSet()) }; var extras by remember(next.id) { mutableStateOf(false) }; val tempo = if (managed) emptySet() else picked
    Txt("${next.title} · ${formatDate(next.date, i18n.lang, DateStyle.medium)}", T.sm.medium)
    Ruled(next.plan.mapNotNull { e -> session.marks.entryFor(e)?.let { e to it } }, Modifier.ruleTop()) { (e, m) -> Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
        if (e.segmentId != null) Txt(e.members.joinToString(" + ") { labels[it] ?: "—" }, T.sm.medium)
        Txt("${t("nextTask.planned")}: ${e.bpm?.let { tempoLabel(e.noteVal, it) } ?: "—"} · ${t("nextTask.reached")}: ${m.bpm?.let { tempoLabel(m.noteVal, it) } ?: "—"}", T.sm.num.muted)
        if (m.bpm != null && !managed) CheckBox(e.segmentId in tempo, { picked = if (it) picked + e.segmentId else picked - e.segmentId }, text = t("nextTask.useAsTarget")) else Txt(t(if (managed) "tempo.title" else "nextTask.noTempo"), T.xs.muted)
    } }
    CheckBox(extras, { extras = it }, text = t("nextTask.extras"))
    Btn(t("nextTask.apply"), size = Size.sm, enabled = tempo.isNotEmpty() || extras) {
        val done = attempt { db.tasks.update(next.id) { it.copy(plan = carryMarksToPlan(next.plan, session.marks, tempo, extras), customized = if (next.studyRoutineId != null) true else it.customized) } }
        if (done) toast(t("nextTask.applied"), action = t("common.undo")) { attempt { db.tasks.update(next.id) { it.copy(plan = next.plan, customized = next.customized) } } }
    }
}
