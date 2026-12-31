package com.virtuoso.practicejournal.feature.performances.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.meanRating
import com.virtuoso.practicejournal.core.domain.meanStanding
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.relativeDay
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.domain.topMark
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Align
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.Entry
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.LinkRow
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Popover
import com.virtuoso.practicejournal.core.ui.RadioRow
import com.virtuoso.practicejournal.core.ui.RatingMeters
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.StandingRow
import com.virtuoso.practicejournal.core.ui.StarMeter
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.feature.library.domain.PieceEvidence
import com.virtuoso.practicejournal.feature.library.domain.coverage
import com.virtuoso.practicejournal.feature.library.ui.ComposerFilter
import com.virtuoso.practicejournal.feature.library.ui.TempoTimeline
import com.virtuoso.practicejournal.feature.library.ui.plan
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.ui.ReviewLink
import com.virtuoso.practicejournal.feature.performances.state.EventModel
import com.virtuoso.practicejournal.feature.performances.state.PerformanceModels
import com.virtuoso.practicejournal.feature.practice.ui.PlanOrStudy
import com.virtuoso.practicejournal.feature.practice.ui.rememberStudy
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import kotlin.math.max

// ---------- Repertoire and performances ----------

val LocalPerformances = staticCompositionLocalOf<PerformanceModels> { error("No performances") }

/** How much of a piece is known from memory and, `inFull`, what is not yet. */
@Composable
private fun Memorized(e: PieceEvidence, inFull: Boolean = true) {
    val memory = e.memory?.takeIf { LocalPerformances.current.showsMemory } ?: return
    Txt(t("memory.count", "known" to memory.known, "total" to memory.total), T.sm.num)
    if (inFull && memory.others.isNotEmpty()) Txt(t("memory.score", "list" to memory.others.joinToString()), T.sm.muted)
}

/** The pieces kept ready to play. */
@Composable
fun RepertoireScreen() = Page {
    val nav = LocalNav.current; val models = LocalPerformances.current; val model = remember { models.repertoire() }; val found = model.list.found; val study = rememberStudy()
    BackLink(t("item.back")) { nav.up(Screen.Library) }
    PageHeader(t("repertoire.title"))
    ComposerFilter(model.list, t("library.searchTitleComposer"))
    if (model.list.isEmpty) EmptyState(t("repertoire.emptyTitle"), t("repertoire.emptyBody"), Icons.BookmarkCheck) else if (found.isEmpty()) EmptyState(t("common.noResults"))
    else Column(Modifier.ruleTop()) {
        found.forEach { item -> key(item.id) {
            val evidence by remember(item) { models.evidence(item) }
            Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) { Heading(item.title, T.of(20, 25, Fonts.serif)); item.composer?.let { Txt(it, T.sm.muted.italic) } }
                    MenuButton("${t("common.more")}: ${item.title}") { close -> MenuItem(t("repertoire.remove"), Icons.Trash, danger = true) { close(); model.remove(item) } }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { PlanOrStudy({ nav.plan(item) }, Size.sm) { study(item, null) } }
                Txt(evidence.coverage(i18n) + if (evidence.toDo.isEmpty()) "" else " · ${t("evidence.programmeToDo", "count" to evidence.toDo.size)}", T.xs.num.muted)
                StandingRow(evidence.standing); Memorized(evidence, inFull = false)
            }
        } }
    }
}

/** Concerts, exams and auditions, by date. */
@Composable
fun PerformancesScreen() = Page {
    val nav = LocalNav.current; val lang = i18n.lang; val models = LocalPerformances.current; val shows = remember { models.events() }; val found = shows.found
    var deleting by remember { mutableStateOf<PerformanceEvent?>(null) }
    PageHeader(t("nav.performances")) { Btn(t("performances.new"), Icons.Plus) { nav.go(Screen.EditEvent()) } }
    FilterPanel(
        shows.search, { shows.search = it }, t("filters.searchEvents"),
        listOfNotNull(shows.kind?.let { ActiveFilter(t("performances.kind.$it")) { shows.kind = null } }, shows.upcoming?.let { ActiveFilter(t(if (it) "filters.upcoming" else "performances.past")) { shows.upcoming = null } }), shows::clearFilters, found.size,
    ) {
        FilterSelect(t("link.filterByKind"), shows.kind, listOf(null to t("common.all")) + shows.kinds.map { it to t("performances.kind.$it") }) { shows.kind = it }
        FilterSelect(t("analytics.pdfPeriod"), shows.upcoming, listOf(null to t("common.all"), true to t("filters.upcoming"), false to t("performances.past"))) { shows.upcoming = it }
    }
    if (shows.isEmpty) EmptyState(t("performances.emptyTitle"), t("performances.emptyBody"), Icons.Flag, t("performances.new"), onAction = { nav.go(Screen.EditEvent()) }) else if (found.isEmpty()) EmptyState(t("common.noResults"))
    else Column(Modifier.ruleTop()) {
        found.forEach { event -> key(event.id) {
            val pieces by remember(event.id) { models.evidence(event) }; val left = shows.daysLeft(event)
            Entry({
                Column {
                    Heading(event.name, T.of(20, 25, Fonts.serif).semibold, Modifier.press { nav.go(Screen.Event(event.id)) })
                    Txt(listOfNotNull(t("performances.kind.${event.kind}"), formatDate(event.date, lang, DateStyle.medium), event.venue, t("performances.pieces", "count" to pieces.size)).joinToString(" · "), T.xs.muted, Modifier.padding(top = 2.dp))
                    Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp)) { Txt(if (left >= 0) relativeDay(left, i18n.lang).replaceFirstChar(Char::uppercase) else t("performances.past"), T.xs.num.muted); Txt(t("evidence.programmeToDo", "count" to pieces.sumOf { it.toDo.size }), T.xs.num) }
                    Box(Modifier.padding(top = 8.dp)) { StandingRow(meanStanding(pieces.map { it.standing })) }
                }
            }) {
                Btn(t("event.preparation"), look = Look.outline, size = Size.sm) { nav.go(Screen.Event(event.id)) }
                MenuButton("${t("common.more")}: ${event.name}") { close -> MenuItem(t("common.edit"), Icons.Pencil) { close(); nav.go(Screen.EditEvent(event.id)) }; MenuItem(t("common.delete"), Icons.Trash, danger = true) { close(); deleting = event } }
            }
        } }
    }
    deleting?.let { event -> DeleteEvent(event, { deleting = null }) }
}

/** Asks before a performance is deleted and, routine by routine, what becomes of those that follow it. */
@Composable
fun DeleteEvent(event: PerformanceEvent, onClose: () -> Unit, onDone: () -> Unit = {}) {
    val models = LocalPerformances.current; val model = remember { models.removal(event) }; val ending = model.ending
    ConfirmDialog(t("event.deleteTitle"), t("event.deleteDesc"), onClose, if (ending.isEmpty()) t("event.delete") else t("event.deleteBoth", "count" to ending.size), content = {
        model.following.forEach { r ->
            val name = model.nameOf(r); val gives = model.givesUp(r)
            Column(Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp).selectableGroup().label(name)) {
                Txt(name, T.sm.semibold)
                RadioRow(!gives, { model.giveUp(r, false) }, Modifier.fillMaxWidth()) { Column { Txt(t("event.routineGoesOn"), T.sm); if (model.restarts(r)) Txt(t("event.routineRestarts"), T.xs.muted) } }
                RadioRow(gives, { model.giveUp(r, true) }, Modifier.fillMaxWidth()) { Txt(t("event.routineGivesUp"), T.sm) }
                if (r in ending) Txt(t("event.routineEnds"), T.xs.warning, Modifier.padding(start = 28.dp).semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }) { model.remove().also { if (it) onDone() } }
}

/** One concert, exam or audition: how ready each piece of the programme is. */
@Composable
fun EventScreen(id: Int) = Page {
    val nav = LocalNav.current; val edit = { nav.go(Screen.EditEvent(id)) }; var deleting by remember { mutableStateOf(false) }
    val models = LocalPerformances.current; val model = remember(id) { models.event(id) }; val rows = model.programme; val event = model.event ?: return@Page Missing(t("event.notFound"), t("event.back"), Screen.Performances)
    BackLink(t("event.back")) { nav.up(Screen.Performances) }
    PageHeader(event.name) { Btn(t("event.editProgramme"), Icons.Pencil, look = Look.outline, onClick = edit); IconBtn(Icons.Trash, t("common.delete")) { deleting = true } }
    SectionHeader(t("event.programme")) { if (model.toCome && rows.isNotEmpty()) Btn(t("rehearsal.title"), Icons.Play) { nav.go(Screen.Rehearsal(id)) }; if (model.ahead) Btn(t("routine.create"), Icons.Plus, look = Look.outline) { nav.go(Screen.Routine(event = id)) } }; Txt(t("event.programmeHint"), T.sm.muted, Modifier.padding(bottom = 16.dp).widthIn(max = 560.dp))
    if (model.toCome && rows.isNotEmpty()) ReviewLink(ReviewOf(event = id), t("maestro.review.first"))
    if (rows.isEmpty()) EmptyState(t("event.emptyProgramme"), t("event.emptyProgrammeHint"), action = t("event.editProgramme"), actionIcon = Icons.Pencil, onAction = edit)
    else Column(Modifier.ruleTop()) {
        rows.forEach { (item, e) ->
            val words = @Composable { modifier: Modifier -> Column(modifier.press { nav.go(Screen.Readiness(id, item.id)) }) { Txt(item.title, T.of(20, 25, Fonts.serif).semibold); item.composer?.let { Txt(it, T.xs.muted.italic) }; model.sectionsOf(item).joinToString { it.label }.orNull()?.let { Txt(it, T.xs.muted, lines = 2) }; model.drawsOf(item).forEach { Txt("${it.name} · ${it.odds}", T.xs.num.muted) } } }
            val state = @Composable { modifier: Modifier ->
                Column(modifier, Arrangement.spacedBy(4.dp)) {
                    StandingRow(e.standing)
                    Txt(e.coverage(i18n), T.sm.num)
                    if (e.toDo.isNotEmpty()) Txt(t("evidence.toDo", "list" to e.toDo.joinToString()), T.sm.muted)
                    if (e.lowConfidence.isNotEmpty()) Txt(t("evidence.lowConfidence", "list" to e.lowConfidence.map { it.ifEmpty { t("evidence.whole") } }.joinToString()), T.sm.medium.destructive)
                    Memorized(e); StudiedBy(model, item, id)
                }
            }
            if (LocalWindow.current.width >= 900.dp) Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(24.dp)) { words(Modifier.weight(1.3f)); state(Modifier.weight(2f)) }
            else Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(8.dp)) { words(Modifier); state(Modifier) }
        }
    }
    if (deleting) DeleteEvent(event, { deleting = false }) { nav.up(Screen.Performances) }
}
/** The routines that study a piece of a programme; for one in none, a way into a group on the performance or into a new routine. */
@Composable
private fun StudiedBy(model: EventModel, piece: LibraryItem, event: Int) {
    val nav = LocalNav.current; val names = model.studies(piece)
    if (names.isNotEmpty()) return Txt(t("event.routines", "names" to names.joinToString()), T.sm.muted)
    if (!model.ahead) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        var open by remember { mutableStateOf(false) }; val groups = model.groupsFor(piece); val title = t("event.addToRoutine")
        Txt(t("event.noRoutine"), T.sm.muted)
        Box {
            Btn(t("common.add"), Icons.Plus, look = Look.outline, size = Size.sm, label = "$title: ${piece.title}") { when (groups.size) { 0 -> nav.go(Screen.Routine(event = event, subject = piece.subjectId)); 1 -> model.add(piece, groups[0].first, groups[0].second); else -> open = true } }
            if (open) Popover({ open = false }, Align.start, pad = 4.dp, title = title) { groups.forEach { (r, g) -> MenuItem("${model.nameOf(r)} · ${g.name}") { open = false; model.add(piece, r, g) } } }
        }
    }
}

/** What the log holds for one piece of a programme: coverage, latest ratings and tempi with their dates, sessions and questions. */
@Composable
fun ReadinessScreen(event: Int, id: Int) = Page {
    val nav = LocalNav.current; val lang = i18n.lang; val models = LocalPerformances.current; val model = remember(event, id) { models.readiness(event, id) }; val sessions = model.sessions; val questions = model.questions
    val item = model.item; val e = model.evidence; val study = rememberStudy()
    if (item == null || e == null) return@Page Missing(t("readiness.notFound"), t("event.back"), Screen.Performances)
    val short = { date: String -> formatDate(date, lang, DateStyle.dayMonth) }
    BackLink(t("readiness.back")) { nav.up(Screen.Event(event)) }
    PageHeader(t("readiness.title", "title" to item.title)) { val played = model.played.orEmpty().map { it.id }; PlanOrStudy({ nav.plan(item, *played.toIntArray()) }) { study(item, played.singleOrNull()) } }; StandingRow(e.standing); Txt(e.coverage(i18n), T.sm.num.muted, Modifier.padding(top = 8.dp)); Memorized(e); Box(Modifier.height(32.dp))
    val none = @Composable { words: String -> Txt(words, T.sm.muted, Modifier.fillMaxWidth().ruleTop().padding(vertical = 16.dp)) }
    Column(verticalArrangement = Arrangement.spacedBy(40.dp)) {
        if (item.kind.tempo) Column { SectionHeader(t("drilldown.timeline")); TempoTimeline(sessions, item.targetBpm, item.noteVal) }
        Column {
            SectionHeader(t("drilldown.masterySources"))
            if (e.total == 0) none(t("drilldown.noSegments")) else Column(Modifier.ruleTop()) {
                e.sections.forEach { s ->
                    LinkRow({ nav.go(Screen.Section(id, s.segmentId!!)) }) {
                        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(s.label, T.sm.medium, Modifier.weight(1f)); s.lastConfidence?.let { StarMeter(it.first.toDouble()) } }
                        Txt(listOfNotNull(
                            s.lastConfidence?.let { (value, date) -> t("drilldown.lastRated", "value" to value, "date" to short(date)) } ?: t(if (s.lastStudied != null) "evidence.noRating" else "evidence.never"),
                            s.lastTempo?.let { t("evidence.lastTempo", "tempo" to tempoLabel(it.noteVal, it.bpm), "date" to short(it.date)) },
                        ).joinToString(" · "), T.xs.num.muted)
                        s.lastAssisted?.let { m -> Txt((listOf(t("methods.withMethodsResult", "tempo" to tempoLabel(m.noteVal, m.bpm!!)), short(s.assistedOn!!)) + listOfNotNull(m.methods.orEmpty().joinToString().ifEmpty { null })).joinToString(" · "), T.xs.num.muted) }
                    }
                }
            }
        }
        if (item.kind.tempo) Column {
            SectionHeader(t("evidence.best"))
            Column(Modifier.ruleTop()) { e.best.map { "${tempoLabel(it.noteVal, it.bpm)} · ${formatDate(it.date, lang, DateStyle.medium)}" }.ifEmpty { listOf("—") }.forEach { Txt(it, T.sm.num, Modifier.fillMaxWidth().ruleBottom().padding(vertical = 12.dp)) } }
            item.targetBpm?.let { Txt(t("evidence.target", "tempo" to tempoLabel(item.noteVal, it)), T.xs.muted, Modifier.padding(top = 8.dp)) }
        }
        Column {
            SectionHeader(t("drilldown.sessions", "count" to sessions.size))
            if (sessions.isEmpty()) none(t("drilldown.noSessions")) else Column(Modifier.ruleTop()) {
                sessions.take(20).forEach { s ->
                    LinkRow({ nav.go(Screen.OneSession(s.id)) }) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Txt(formatDate(s.date, lang, DateStyle.medium), T.sm.num); topMark(s.marks)?.tempo?.let { Txt(it.label, T.xs.num) } }
                        meanConfidence(s.marks).let { if (it == null) Txt(t("drilldown.noConfidence"), T.xs.muted) else RatingMeters(it, meanRating(s.marks, RatingKey.relaxation), Modifier.padding(vertical = 4.dp)) }; s.notes?.let { Txt(it, T.xs.muted, lines = 2) }
                    }
                }
            }
        }
        if (LocalQuestions.current.shown) Column {
            SectionHeader(t("drilldown.helpRequests", "count" to questions.size))
            if (questions.isEmpty()) none(t("drilldown.noHelpRequests")) else Column(Modifier.ruleTop()) { questions.forEach { q -> Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) { Txt(q.question, T.sm); q.answer?.let { Txt(it, T.xs.muted) } } } }
            TextLink(t("readiness.openQuestions"), modifier = Modifier.padding(top = 12.dp)) { nav.go(Screen.Item(id, ItemTab.questions)) }
        }
    }
}
