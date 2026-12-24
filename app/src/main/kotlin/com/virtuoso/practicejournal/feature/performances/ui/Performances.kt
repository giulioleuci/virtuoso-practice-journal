package com.virtuoso.practicejournal.feature.performances.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.target
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.domain.topMark
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.EmptyState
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
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.undoable
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.Db
import com.virtuoso.practicejournal.data.evidenceOf
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.removeEvent
import com.virtuoso.practicejournal.data.sessionsOf
import com.virtuoso.practicejournal.data.setInRepertoire
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.library.domain.PieceEvidence
import com.virtuoso.practicejournal.feature.library.ui.TempoTimeline
import com.virtuoso.practicejournal.feature.library.ui.study
import kotlin.math.max
import kotlin.math.min

// ---------- Repertoire and performances ----------

/** How much of a piece has been rated and when it was last studied. */
fun coverage(e: PieceEvidence) = "${if (e.total > 0) t("evidence.rated", "rated" to e.rated, "total" to e.total) else t("evidence.whole")} · ${e.lastStudied?.let { t("evidence.lastStudied", "date" to formatDate(it, i18n.lang, DateStyle.dayMonth)) } ?: t("evidence.never")}"
private fun Db.programme(event: Int) = performanceItems.rows("{eventId} = ?", event).mapNotNull { library[it.itemId]?.takeIf { item -> item.deletedAt == null } }

@Composable
fun RepertoireScreen(performances: Boolean) = Page {
    val nav = LocalNav.current; val names = alphabetical(i18n.lang.locale); val lang = i18n.lang; val today = today()
    var events by rememberSaveable { mutableStateOf(performances) }; var search by remember(events) { mutableStateOf("") }
    var composer by remember { mutableStateOf<String?>(null) }; var kind by remember { mutableStateOf<PerformanceKind?>(null) }; var upcoming by remember { mutableStateOf<Boolean?>(null) }
    var creating by remember { mutableStateOf(false) }; var editing by remember { mutableStateOf<PerformanceEvent?>(null) }; var deleting by remember { mutableStateOf<PerformanceEvent?>(null) }
    BackLink(t("item.back")) { nav.up(Screen.Library) }
    PageHeader(t("repertoire.title")) { if (events) Btn(t("performances.new"), Icons.Plus) { creating = true } }
    Tabs(events, listOf(false to t("repertoire.tab"), true to t("performances.tab")), { events = it }, Modifier.label(t("repertoire.title")))
    if (!events) {
        val all = live { library.active("{inRepertoire} = 1") }.filter { it.kind.performable }
        val found = all.filter { (composer == null || it.composer == composer) && matchesSearch(search, it.title, it.composer, it.catalog) }.sortedWith(compareBy(names) { it.title })
        FilterPanel(search, { search = it }, t("library.searchTitleComposer"), listOfNotNull(composer?.let { ActiveFilter("${t("collection.author")}: $it") { composer = null } }), { search = ""; composer = null }, found.size) {
            FilterSelect(t("collection.author"), composer, listOf(null to t("collection.allAuthors")) + all.mapNotNull { it.composer }.distinct().sortedWith(names).map { it to it }) { composer = it }
        }
        if (all.isEmpty()) EmptyState(t("repertoire.emptyTitle"), t("repertoire.emptyBody"), Icons.BookmarkCheck) else if (found.isEmpty()) EmptyState(t("common.noResults"))
        else Column(Modifier.ruleTop()) {
            found.forEach { item -> key(item.id) {
                val evidence = live(item) { evidenceOf(item) }
                Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) { Heading(item.title, T.of(20, 25, Fonts.serif)); item.composer?.let { Txt(it, T.sm.muted.italic) } }
                        MenuButton("${t("common.more")}: ${item.title}") { close -> MenuItem(t("repertoire.remove"), Icons.Trash, danger = true) { close(); undoable(t("repertoire.removed"), { db.setInRepertoire(item.id, false) }) { db.setInRepertoire(item.id, true) } } }
                    }
                    Btn(t("library.practiceThis"), Icons.ListPlus, look = Look.outline, size = Size.sm) { nav.study(item) }
                    Txt(coverage(evidence) + if (evidence.toDo.isEmpty()) "" else " · ${t("evidence.programmeToDo", "count" to evidence.toDo.size)}", T.xs.num.muted)
                }
            } }
        }
    } else {
        val all = live { this.performances.active() }
        val found = all.filter { (kind == null || it.kind == kind) && (upcoming == null || (it.date >= today) == upcoming) && matchesSearch(search, it.name, it.venue) }.sortedBy { it.date }
        FilterPanel(
            search, { search = it }, t("filters.searchEvents"),
            listOfNotNull(kind?.let { ActiveFilter(t("performances.kind.$it")) { kind = null } }, upcoming?.let { ActiveFilter(t(if (it) "filters.upcoming" else "performances.past")) { upcoming = null } }), { search = ""; kind = null; upcoming = null }, found.size,
        ) {
            FilterSelect(t("link.filterByKind"), kind, listOf(null to t("common.all")) + all.map { it.kind }.distinct().map { it to t("performances.kind.$it") }) { kind = it }
            FilterSelect(t("analytics.pdfPeriod"), upcoming, listOf(null to t("common.all"), true to t("filters.upcoming"), false to t("performances.past"))) { upcoming = it }
        }
        if (all.isEmpty()) EmptyState(t("performances.emptyTitle"), t("performances.emptyBody"), Icons.Flag, t("performances.new"), onAction = { creating = true }) else if (found.isEmpty()) EmptyState(t("common.noResults"))
        else Column(Modifier.ruleTop()) {
            found.forEach { event -> key(event.id) {
                val pieces = live(event.id) { programme(event.id).map { evidenceOf(it) } }; val left = daysBetween(today, event.date)
                val words = @Composable { modifier: Modifier ->
                    Column(modifier) {
                        Heading(event.name, T.of(20, 25, Fonts.serif).semibold, Modifier.press { nav.go(Screen.Event(event.id)) })
                        Txt(listOfNotNull(t("performances.kind.${event.kind}"), formatDate(event.date, lang, DateStyle.medium), event.venue, t("performances.pieces", "count" to pieces.size)).joinToString(" · "), T.xs.muted, Modifier.padding(top = 2.dp))
                        Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp)) { Txt(if (left >= 0) t("performances.daysLeft", "days" to left) else t("performances.past"), T.xs.num.muted); Txt(t("evidence.programmeToDo", "count" to pieces.sumOf { it.toDo.size }), T.xs.num) }
                    }
                }
                val actions = @Composable {
                    Btn(t("event.preparation"), look = Look.outline, size = Size.sm) { nav.go(Screen.Event(event.id)) }
                    MenuButton("${t("common.more")}: ${event.name}") { close -> MenuItem(t("common.edit"), Icons.Pencil) { close(); editing = event }; MenuItem(t("common.delete"), Icons.Trash, danger = true) { close(); deleting = event } }
                }
                if (wide) Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) { words(Modifier.weight(1f)); actions() }
                else Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(8.dp)) { words(Modifier); Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) { actions() } }
            } }
        }
    }
    if (creating) EventSheet(null) { creating = false }
    editing?.let { EventSheet(it) { editing = null } }
    deleting?.let { event -> ConfirmDialog(t("event.deleteTitle"), t("event.deleteDesc"), { deleting = null }) { db.removeEvent(event.id); toast(t("toast.deleted")) } }
}

/** One concert, exam or audition: how ready each piece of the programme is. */
@Composable
fun EventScreen(id: Int) = Page {
    val nav = LocalNav.current; var editing by remember { mutableStateOf(false) }; var deleting by remember { mutableStateOf(false) }
    val event = live(id) { performances[id] } ?: return@Page EmptyState(t("event.notFound"), action = t("event.back"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Repertoire(true)) })
    val rows = live(id) { programme(id).map { it to evidenceOf(it) } }.sortedByDescending { (_, e) -> e.toDo.size + e.lowConfidence.size }
    BackLink(t("event.back")) { nav.up(Screen.Repertoire(true)) }
    PageHeader(event.name) { Btn(t("event.editProgramme"), Icons.Pencil, look = Look.outline) { editing = true }; IconBtn(Icons.Trash, t("common.delete")) { deleting = true } }
    SectionHeader(t("event.programme")); Txt(t("event.programmeHint"), T.sm.muted, Modifier.padding(bottom = 16.dp).widthIn(max = 560.dp))
    if (rows.isEmpty()) EmptyState(t("event.emptyProgramme"), t("event.emptyProgrammeHint"), action = t("event.editProgramme"), actionIcon = Icons.Pencil, onAction = { editing = true })
    else Column(Modifier.ruleTop()) {
        rows.forEach { (item, e) ->
            val words = @Composable { modifier: Modifier -> Column(modifier.press { nav.go(Screen.Readiness(id, item.id)) }) { Txt(item.title, T.of(20, 25, Fonts.serif).semibold); item.composer?.let { Txt(it, T.xs.muted.italic) } } }
            val state = @Composable { modifier: Modifier ->
                Column(modifier, Arrangement.spacedBy(4.dp)) {
                    Txt(coverage(e), T.sm.num)
                    if (e.toDo.isNotEmpty()) Txt(t("evidence.toDo", "list" to e.toDo.joinToString()), T.sm.muted)
                    if (e.lowConfidence.isNotEmpty()) Txt(t("evidence.lowConfidence", "list" to e.lowConfidence.joinToString { it.ifEmpty { t("evidence.whole") } }), T.sm.medium.destructive)
                }
            }
            if (LocalWindow.current.width >= 900.dp) Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(24.dp)) { words(Modifier.weight(1.3f)); state(Modifier.weight(2f)) }
            else Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(8.dp)) { words(Modifier); state(Modifier) }
        }
    }
    if (editing) EventSheet(event) { editing = false }
    if (deleting) ConfirmDialog(t("event.deleteTitle"), t("event.deleteDesc"), { deleting = false }) { db.removeEvent(id); toast(t("toast.deleted")); nav.up(Screen.Repertoire(true)) }
}

/** What the log holds for one piece of a programme: coverage, latest ratings and tempi with their dates, sessions and questions. */
@Composable
fun ReadinessScreen(event: Int, id: Int) = Page {
    val nav = LocalNav.current; val lang = i18n.lang
    val item = live(event, id) { library[id]?.takeIf { it.deletedAt == null && performances[event] != null && performanceItems.count("{eventId} = ? AND {itemId} = ?", event, id) > 0 } }
        ?: return@Page EmptyState(t("readiness.notFound"), action = t("event.back"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Repertoire(true)) })
    val e = live(item) { evidenceOf(item) }; val sessions = live(id) { sessionsOf(id) }; val questions = live(id) { helpRequests.rows("{itemId} = ?", id) }
    val short = { date: String -> formatDate(date, lang, DateStyle.dayMonth) }
    BackLink(t("readiness.back")) { nav.up(Screen.Event(event)) }
    PageHeader(t("readiness.title", "title" to item.title)); Txt(coverage(e), T.sm.num.muted, Modifier.padding(bottom = 32.dp))
    val none = @Composable { words: String -> Txt(words, T.sm.muted, Modifier.fillMaxWidth().ruleTop().padding(vertical = 16.dp)) }
    Column(verticalArrangement = Arrangement.spacedBy(40.dp)) {
        Column { SectionHeader(t("drilldown.timeline")); TempoTimeline(sessions, item.targetBpm, item.noteVal) }
        Column {
            SectionHeader(t("drilldown.masterySources"))
            if (e.total == 0) none(t("drilldown.noSegments")) else Column(Modifier.ruleTop()) {
                e.sections.forEach { s ->
                    LinkRow({ nav.go(Screen.Section(id, s.segmentId!!)) }) {
                        Txt(s.label, T.sm.medium)
                        Txt(listOfNotNull(
                            s.lastConfidence?.let { (value, date) -> t("drilldown.lastRated", "value" to value, "date" to short(date)) } ?: t(if (s.lastStudied != null) "evidence.noRating" else "evidence.never"),
                            s.lastTempo?.let { t("evidence.lastTempo", "tempo" to tempoLabel(it.noteVal, it.bpm), "date" to short(it.date)) },
                        ).joinToString(" · "), T.xs.num.muted)
                        s.lastAssisted?.let { m -> Txt((listOf(t("methods.withMethodsResult", "tempo" to tempoLabel(m.noteVal, m.bpm!!)), short(s.assistedOn!!)) + listOfNotNull(m.methods.orEmpty().joinToString().ifEmpty { null })).joinToString(" · "), T.xs.num.muted) }
                    }
                }
            }
        }
        Column {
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
                        Txt(meanConfidence(s.marks)?.let(::confidenceLabel) ?: t("drilldown.noConfidence"), T.xs.muted); s.notes?.let { Txt(it, T.xs.muted, lines = 2) }
                    }
                }
            }
        }
        Column {
            SectionHeader(t("drilldown.helpRequests", "count" to questions.size))
            if (questions.isEmpty()) none(t("drilldown.noHelpRequests")) else Column(Modifier.ruleTop()) { questions.forEach { q -> Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) { Txt(q.question, T.sm); q.answer?.let { Txt(it, T.xs.muted) } } } }
            TextLink(t("readiness.openQuestions"), modifier = Modifier.padding(top = 12.dp)) { nav.go(Screen.Item(id, ItemTab.questions)) }
        }
    }
}
