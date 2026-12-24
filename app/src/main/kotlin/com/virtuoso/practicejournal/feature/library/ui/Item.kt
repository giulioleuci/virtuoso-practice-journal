package com.virtuoso.practicejournal.feature.library.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.session
import com.virtuoso.practicejournal.core.domain.sessionLabel
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.domain.topMark
import com.virtuoso.practicejournal.core.domain.weekKey
import com.virtuoso.practicejournal.core.domain.weekStart
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.ChartData
import com.virtuoso.practicejournal.core.ui.DataPoint
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.PlotChart
import com.virtuoso.practicejournal.core.ui.ProgressBar
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Slider
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.lastSession
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.sectionsOf
import com.virtuoso.practicejournal.data.sessionsOf
import com.virtuoso.practicejournal.feature.progress.domain.weeklySessionCounts
import com.virtuoso.practicejournal.feature.questions.ui.ItemQuestions
import kotlin.math.ceil
import kotlin.math.roundToInt

/** One material: overview, sections, sessions, analysis and questions. */
@Composable
fun ItemScreen(id: Int, first: ItemTab) = Page {
    val nav = LocalNav.current; val lang = i18n.lang; var tab by rememberSaveable { mutableStateOf(first) }; var editing by remember { mutableStateOf(false) }
    val item = live(id) { library[id] }?.takeIf { it.deletedAt == null } ?: return@Page EmptyState(t("item.notFound"), action = t("item.back"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Library) })
    val sections = live(id) { sectionsOf(id) }; val sessions = live(id) { sessionsOf(id) }; val open = live(id) { helpRequests.count("{itemId} = ? AND {resolved} = 0", id) }; val timed = item.kind.tempo
    val techniques = live { techniques.rows() }.associate { it.id to it.name }
    Row(Modifier.fillMaxWidth().ruleBottom().padding(bottom = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { TextLink(t("item.back"), Icons.ChevronLeft) { nav.up(Screen.Library) }; Btn(t("common.edit"), Icons.Pencil, look = Look.outline) { editing = true } }
    Box(Modifier.height(20.dp)); PageHeader(item.title, narrow = true)
    val counts = mapOf(ItemTab.segments to sections.size, ItemTab.sessions to sessions.size, ItemTab.questions to open)
    Tabs(tab, ItemTab.entries.map { it to t("item.tab.$it") }, { tab = it }, Modifier.label(item.title)) { of -> counts[of]?.takeIf { it > 0 }?.let { { Txt("$it", T.xs.num) } } }
    val study = @Composable { Btn(t("library.practiceThis"), Icons.ListPlus) { nav.study(item) } }
    val link = @Composable { words: String, to: ItemTab -> TextLink(t(words), style = T.of(13, 19.5, Fonts.control).medium.primary) { tab = to } }
    val rows = @Composable { list: List<Session> ->
        Column(Modifier.ruleTop()) {
            list.forEach { s ->
                Row(Modifier.fillMaxWidth().ruleBottom().press { nav.go(Screen.OneSession(s.id)) }.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
                    Txt(meanConfidence(s.marks)?.let(::decimal) ?: "—", T.of(20, 24, Fonts.serif).num.center, Modifier.width(40.dp))
                    Column(Modifier.weight(1f)) {
                        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) { Txt(formatDate(s.date, lang, DateStyle.weekdayShort), T.sm.medium); Txt(sessionLabel(s.marks), T.xs.num.muted) }
                        s.notes?.let { Txt(it, T.xs.muted, lines = 2) }
                    }
                }
            }
        }
    }
    when (tab) {
        ItemTab.overview -> {
            val main = @Composable { modifier: Modifier ->
                Column(modifier, Arrangement.spacedBy(32.dp)) {
                    Column {
                        SectionHeader(t("item.studyTitle")) { study() }
                        val played = sessions.find { s -> s.marks.any { it.bpm != null } }?.marks
                        val stats = listOfNotNull(
                            t("item.sessionsStat") to "${sessions.size}",
                            if (!timed) null else t("item.lastTempo") to (played?.let { marks -> sessionLabel(marks.map { it.copy(confidence = null) }) } ?: "—"),
                            item.targetBpm?.takeIf { timed }?.let { t("library.targetTempo") to tempoLabel(item.noteVal, it) },
                            t("item.lastSession") to (sessions.firstOrNull()?.let { formatDate(it.date, lang, DateStyle.dayMonth) } ?: "—"),
                        )
                        if (wide) FlowRow(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { stats.forEach { Stat(it.first, it.second) } } else Cells(stats, 2, gap = 12.dp) { Stat(it.first, it.second) }
                    }
                    if (timed && sessions.any { topMark(it.marks) != null }) Column { SectionHeader(t("item.tempoTrend")) { link("item.fullAnalysis", ItemTab.analysis) }; TempoTimeline(sessions, item.targetBpm, item.noteVal) }
                    Column { SectionHeader(t("item.recentSessions")) { link("item.allSessions", ItemTab.sessions) }; if (sessions.isEmpty()) EmptyState(t("item.noSessions"), t("item.noSessionsHint")) else rows(sessions.take(3)) }
                }
            }
            val context = @Composable { modifier: Modifier ->
                Column(modifier) {
                    Heading(t("item.context"), T.sm.serif.semibold, Modifier.padding(bottom = 8.dp)); Txt(t("item.collections"), T.xs.muted)
                    val collections = live(id) { collectionItems.rows("{itemId} = ?", id).mapNotNull { this.collections[it.collectionId] } }
                    if (collections.isEmpty()) Txt(t("item.noCollection"), T.sm)
                    collections.forEach { c -> TextLink(c.name, style = T.base.medium.primary) { nav.go(Screen.OneCollection(c.id)) } }
                    Txt(t("item.techniques"), T.xs.muted, Modifier.padding(top = 12.dp)); Txt(item.techniqueIds.orEmpty().mapNotNull(techniques::get).joinToString().ifEmpty { t("item.noTechniques") }, T.sm)
                    item.notes?.let { Txt(t("library.stableNotes"), T.xs.muted, Modifier.padding(top = 12.dp)); Txt(it, T.sm) }
                }
            }
            val width = LocalWindow.current.width
            if (width >= 900.dp) Row(horizontalArrangement = Arrangement.spacedBy(if (width >= 1151.dp) 32.dp else 24.dp)) { main(Modifier.weight(1f)); context(Modifier.width(if (width >= 1151.dp) 340.dp else 260.dp)) }
            else Column(verticalArrangement = Arrangement.spacedBy(24.dp)) { main(Modifier); context(Modifier) }
        }
        ItemTab.segments -> {
            SectionHeader(t("item.segmentsTitle")) { Btn(t("item.manageSegments"), Icons.Pencil, look = Look.outline) { editing = true } }
            if (sections.isEmpty()) EmptyState(t("item.noSegments"), t("item.noSegmentsHint"), action = t("item.manageSegments"), actionIcon = Icons.Pencil, onAction = { editing = true })
            else Column(Modifier.ruleTop()) {
                sections.forEach { s ->
                    Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 8.dp)) {
                            Heading(s.label, T.base.serif.medium); s.barStart?.let { Txt(t("segments.bars", "start" to it, "end" to s.barEnd), T.xs.muted) }
                            Facts((s.targetBpm ?: item.targetBpm)?.let { "${tempoLabel(if (s.targetBpm != null) s.noteVal else item.noteVal, it)} · ${t(if (s.targetBpm != null) "segments.specific" else "segments.inherited")}" }, s.notes, *s.layers.toTypedArray(), *s.techniqueIds.orEmpty().mapNotNull(techniques::get).toTypedArray())
                        }
                        IconBtn(Icons.History, "${t("item.segmentHistory")}: ${s.label}") { nav.go(Screen.Section(id, s.id)) }
                        IconBtn(Icons.ListPlus, "${t("library.practiceThis")}: ${s.label}", look = Look.outline) { nav.study(item, s.id) }
                    }
                }
            }
        }
        ItemTab.sessions -> {
            SectionHeader(t("item.pathTitle")) { study() }
            if (sessions.isEmpty()) EmptyState(t("item.noSessions"), t("item.noSessionsHint"), action = t("library.practiceThis"), actionIcon = Icons.ListPlus, onAction = { nav.study(item) }) else rows(sessions)
        }
        ItemTab.analysis -> if (sessions.isEmpty()) EmptyState(t("analysis.noData")) else {
            val medium = { key: String -> formatDate(key, lang, DateStyle.medium) }; val oldest = sessions.asReversed()
            val confidence = oldest.mapNotNull { s -> meanConfidence(s.marks)?.let { medium(s.date) to it } }; val weeks = weeklySessionCounts(sessions.map { it.date }, 12, live { profile }.weekStart)
            val charts = listOfNotNull<@Composable () -> Unit>(
                if (timed && sessions.any { s -> s.marks.any { it.bpm != null } }) ({
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.TrendingUp, color = C.primary); Heading(t("analysis.bpmTrend"), T.xl.serif.semibold) }
                    TempoTimeline(sessions, item.targetBpm, item.noteVal)
                }) else null,
                if (confidence.isNotEmpty()) ({
                    Heading(t("analysis.confidenceTrend"), T.xl.serif.semibold)
                    PlotChart(confidence.mapIndexed { i, it -> i to it.second }, confidence.lastIndex, { confidence[it].first }, Modifier.height(120.dp), domain = 0.0..5.0, refY = 5.0, color = C.key.getValue(ColorKey.plum), label = t("analysis.confidenceTrend"))
                    ChartData(confidence.map { DataPoint(it.first, it.second) }, t("analysis.confidenceTrend"))
                }) else null,
                if (weeks.size > 1) ({
                    Heading(t("analysis.sessionsPerWeek"), T.xl.serif.semibold)
                    PlotChart(weeks.mapIndexed { i, it -> i to it.count.toDouble() }, weeks.lastIndex, { formatDate(weeks[it].weekKey, lang, DateStyle.dayMonth) }, Modifier.height(120.dp), bars = true, color = C.sage, label = t("analysis.sessionsPerWeek"))
                    ChartData(weeks.map { DataPoint(medium(it.weekKey), it.count.toDouble()) }, t("analysis.sessionsPerWeek"))
                }) else null,
            )
            Cells(charts, if (LocalWindow.current.width >= 900.dp) 2 else 1, gap = 32.dp, rowGap = 24.dp) { chart -> Column(Modifier.fillMaxWidth().ruleTop().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) { chart() } }
        }
        ItemTab.questions -> ItemQuestions(id)
    }
    if (editing) ItemSheet(item.kind, item) { editing = false }
}
/** A number under its name. */
@Composable
fun Stat(name: String, value: String, modifier: Modifier = Modifier) = Column(modifier) { Txt(name, T.xs.muted); Txt(value, T.xl.num) }

/** The history of one section. */
@Composable
fun SectionScreen(itemId: Int, id: Int) = Page {
    val nav = LocalNav.current
    val item = live(itemId) { library[itemId] }?.takeIf { it.deletedAt == null }; val section = live(itemId, id) { sectionsOf(itemId).find { it.id == id } }
    if (item == null || section == null) return@Page EmptyState(t("segment.notFound"), action = t("item.back"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Library) })
    val own = section.targetBpm != null; val note = if (own) section.noteVal else item.noteVal; val bpm = section.targetBpm ?: item.targetBpm
    BackLink(t("segment.back")) { nav.up(Screen.Item(itemId, ItemTab.segments)) }
    PageHeader(section.label) { Btn(t("library.practiceThis"), Icons.ListPlus) { nav.study(item, id) } }
    bpm?.let { Txt("${t("library.targetTempo")}: ${tempoLabel(note, it)} · ${t(if (own) "segments.specific" else "segments.inherited")}", T.sm.num.muted, Modifier.padding(bottom = 24.dp)) }
    SectionHistory(itemId, id, bpm, note)
}
/** Every session that worked on one section: its tempo over time, then what each one recorded. */
@Composable
fun SectionHistory(itemId: Int, id: Int, bpm: Int?, note: NoteVal?) = Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
    val nav = LocalNav.current; val sessions = live(itemId, id) { sessionsOf(itemId).filter { s -> s.marks.any { it.covers(id) } } }
    if (sessions.any { s -> s.marks.any { it.covers(id) && it.bpm != null } }) Column { SectionHeader(t("segment.tempo")); TempoTimeline(sessions, bpm, note, id) }
    Column {
        SectionHeader(t("segment.ratings")) { Txt(t("segment.observations", "count" to sessions.size), T.xs.num.muted) }
        if (sessions.isEmpty()) EmptyState(t("segment.emptyTitle"), t("segment.emptyHint"))
        else Column(Modifier.ruleTop()) {
            sessions.forEach { s ->
                val then = s.snapshot?.segments?.find { it.id == "$id" }
                Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 14.dp)) {
                    MarkResult(s.marks.first { it.covers(id) }, { Txt(formatDate(s.date, i18n.lang, DateStyle.weekdayShort), T.sm.num.medium, Modifier.press { nav.go(Screen.OneSession(s.id)) }) }) {
                        if (then?.barStart != null) Txt("${then.label} · ${t("segments.bars", "start" to then.barStart, "end" to then.barEnd)}", T.xs.muted)
                    }
                }
            }
        }
    }
}
/** What one session recorded for a section: tempo, ratings, methods, techniques, notes. `lead` opens the first row, `after` follows it. */
@Composable
fun MarkResult(m: SegmentMark, lead: @Composable () -> Unit = {}, after: @Composable () -> Unit = {}) = Column {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        lead(); m.bpm?.let { Txt(tempoLabel(m.noteVal, it), T.sm.num.medium) }
        if (m.assisted == true) Txt(t("methods.assisted"), T.xs.medium)
        m.click?.takeIf { it != ClickLevel.all }?.let { Txt(t("click.${it.key}"), T.xs.muted) }
        listOf(RatingKey.mood, RatingKey.focus, RatingKey.relaxation).forEach { key -> key.of(m)?.let { Txt("${t("rating.$key")} $it", T.xs.num.muted) } }
        m.confidence?.let { Txt(confidenceLabel(it.toDouble()), T.xs.num.muted) }
    }
    after()
    m.targetBpm?.let { Txt("${t("library.targetTempo")}: ${tempoLabel(m.targetNoteVal, it)}", T.xs.muted) }
    if (!m.methods.isNullOrEmpty()) Txt(t("methods.used", "names" to m.methods.joinToString()), T.xs.muted)
    val names = live(m.techniques) { m.techniques.mapNotNull { techniques[it]?.takeIf { x -> x.deletedAt == null }?.name } }
    if (m.layers.isNotEmpty() || names.isNotEmpty()) FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp)) { (m.layers + names).forEach { Txt(it, T.xs.muted) } }
    m.notes?.let { Txt(it, T.xs.muted, Modifier.padding(top = 4.dp)) }
    m.confidence?.let { ProgressBar(it / 5f, Modifier.padding(top = 8.dp).widthIn(max = 320.dp).clearAndSetSemantics { }, if (it >= 4) C.primary else if (it >= 2) C.primary.alpha(0.5f) else C.mutedForeground.alpha(0.4f), 6.dp) }
}

private class TempoPoint(val session: Session, val mark: SegmentMark, val bpm: Double, val confidence: Double?)
/** The tempo reached over time, all in one note value, with a slider that reads out one session. `section`: only its results. */
@Composable
fun TempoTimeline(sessions: List<Session>, targetBpm: Int?, targetNote: NoteVal?, section: Int? = null) {
    val lang = i18n.lang; val unit = targetNote ?: NoteVal.quarter
    val points = remember(sessions, unit, section) {
        sessions.sortedWith(compareBy({ it.date }, { it.createdAt })).flatMap { s ->
            val marks = if (section == null) s.marks else s.marks.filter { it.covers(section) }
            marks.filter { it.tempo != null }.groupBy { it.noteVal }.values.map { same -> topMark(same)!!.let { TempoPoint(s, it, it.tempo!!.inUnits(unit), meanConfidence(marks)) } }
        }
    }
    if (points.isEmpty()) return Txt(t("drilldown.noBpmData"), T.sm.muted)
    var at by remember(points.size) { mutableIntStateOf(points.lastIndex) }
    val now = points[at.coerceAtMost(points.lastIndex)]; val target = if (targetBpm != null && targetNote != null) targetBpm.toDouble() else null; val medium = formatDate(now.session.date, lang, DateStyle.medium)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        targetBpm?.let { Txt("${t("library.targetTempo")}: ${tempoLabel(targetNote, it)}", T.xs.muted) }
        Txt(t("tempo.reference", "note" to t("note.${unit.key}")), T.xs.muted)
        if (points.distinctBy { it.mark.noteVal }.size > 1) Column(Modifier.heightIn(max = 256.dp).verticalScroll(rememberScrollState())) {
            Ruled(points) { p -> Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.SpaceBetween) { Txt(formatDate(p.session.date, lang, DateStyle.medium), T.sm.num); Txt(p.mark.tempo!!.label, T.sm.num) } }
        }
        val every = (points.size + 199) / 200; val top = maxOf(target ?: 0.0, points.maxOf { it.bpm })
        PlotChart(
            points.mapIndexed { i, p -> i to p.bpm }.filter { (i, _) -> i % every == 0 || i == points.lastIndex || i == at }, points.lastIndex.coerceAtLeast(1), { points.getOrNull(it)?.let { p -> formatDate(p.session.date, lang, DateStyle.dayMonth) }.orEmpty() },
            Modifier.height(160.dp).clearAndSetSemantics { }, domain = 0.0..ceil((top + 10) / 10) * 10, refY = target, refX = at, label = "",
        )
        if (points.size > 1) Slider(at, { at = it }, 0..points.lastIndex, t("drilldown.scrub"), valueText = "$medium: ${now.mark.tempo!!.label}${now.confidence?.let { " · ${confidenceLabel(it)}" }.orEmpty()}")
        Column(Modifier.fillMaxWidth().border(1.dp, C.border, R4.lg).semantics { liveRegion = LiveRegionMode.Polite }.padding(12.dp), Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Txt(medium, T.sm.medium); Txt(now.mark.tempo!!.label, T.sm.num.medium) }
            val delta = now.bpm - points[0].bpm
            Txt(listOfNotNull("${unit.glyph} = ${decimal(now.bpm)}", t("drilldown.sinceStart", "delta" to "${if (delta >= 0) "+" else ""}${decimal(delta)}"), target?.let { t("drilldown.ofTarget", "pct" to (now.bpm / it * 100).roundToInt()) }).joinToString(" · "), T.xs.num.muted)
            now.confidence?.let { Txt(confidenceLabel(it), T.xs.num) }
            now.session.notes?.let { Txt(it, T.xs.muted) } ?: Txt(t("drilldown.noNotes"), T.xs.muted.italic)
        }
    }
}
