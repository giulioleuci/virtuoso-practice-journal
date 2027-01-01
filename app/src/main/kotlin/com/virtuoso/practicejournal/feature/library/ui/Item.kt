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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Session
import com.virtuoso.practicejournal.core.domain.clipFile
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.meanConfidence
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.session
import com.virtuoso.practicejournal.core.domain.sessionLabel
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Beside
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.ClipBar
import com.virtuoso.practicejournal.core.ui.DatedChart
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FirstOf
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.PlotChart
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.RatingMeters
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.ShareClip
import com.virtuoso.practicejournal.core.ui.Slider
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.WithAside
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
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
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.ui.AskButton
import com.virtuoso.practicejournal.feature.maestro.ui.ReviewLink
import com.virtuoso.practicejournal.feature.library.domain.tempoPoints
import com.virtuoso.practicejournal.feature.library.state.Clip
import com.virtuoso.practicejournal.feature.library.state.ItemModel
import com.virtuoso.practicejournal.feature.library.ui.plan
import com.virtuoso.practicejournal.feature.practice.ui.PlanOrStudy
import com.virtuoso.practicejournal.feature.practice.ui.rememberStudy
import com.virtuoso.practicejournal.feature.questions.ui.ItemQuestions
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import kotlin.math.ceil
import kotlin.math.roundToInt

/** One material: overview, sections, sessions, analysis and questions. */
@Composable
fun ItemScreen(id: Int, first: ItemTab) = Page {
    val nav = LocalNav.current; val models = LocalLibrary.current; val model = remember(id) { models.item(id) }; var picked by rememberSaveable { mutableStateOf(first) }; val study = rememberStudy()
    val item = model.item ?: return@Page Missing(t("item.notFound"), t("item.back"), Screen.Library); val edit = { nav.go(Screen.EditItem(id, item.kind)) }
    Row(Modifier.fillMaxWidth().ruleBottom().padding(bottom = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { TextLink(t("item.back"), Icons.ChevronLeft) { nav.up(Screen.Library) }; Btn(t("common.edit"), Icons.Pencil, look = Look.outline, onClick = edit) }
    Box(Modifier.height(20.dp)); PageHeader(item.title) { AskButton(item.title) }
    val tabs = if (LocalQuestions.current.shown) ItemTab.entries else ItemTab.entries - ItemTab.questions; val tab = picked.takeIf { it in tabs } ?: ItemTab.overview
    val counts = mapOf(ItemTab.segments to model.sections.size, ItemTab.sessions to model.sessions.size, ItemTab.questions to model.openQuestions)
    Tabs(tab, tabs.map { it to t("item.tab.$it") }, { picked = it }, Modifier.label(item.title)) { of -> counts[of]?.takeIf { it > 0 }?.let { { Txt("$it", T.xs.num) } } }
    when (tab) {
        ItemTab.overview -> Overview(model, item, { study(item, null) }) { picked = it }
        ItemTab.segments -> Sections(model, item, edit) { study(item, it) }
        ItemTab.sessions -> {
            SectionHeader(t("item.pathTitle")) { PlanOrStudy({ nav.plan(item) }) { study(item, null) } }
            // A material with sections lists them in the page of each.
            if (model.sections.isEmpty()) Clips(model, model.clips())
            if (model.sessions.isEmpty()) EmptyState(t("item.noSessions"), t("item.noSessionsHint"), action = t("study.now"), actionIcon = Icons.Play, onAction = { study(item, null) }) else SessionRows(model.sessions)
        }
        ItemTab.analysis -> Analysis(model, item)
        ItemTab.questions -> ItemQuestions(id)
    }
}
@Composable
private fun Overview(model: ItemModel, item: LibraryItem, onStudy: () -> Unit, show: (ItemTab) -> Unit) {
    val nav = LocalNav.current; val lang = i18n.lang; val sessions = model.sessions; val timed = item.kind.tempo
    val link = @Composable { words: String, to: ItemTab -> TextLink(t(words), style = T.of(13, 19.5, Fonts.control).medium.primary) { show(to) } }
    WithAside({
        Column {
            SectionHeader(t("item.studyTitle")) { PlanOrStudy({ nav.plan(item) }, onStudy = onStudy) }
            val stats = listOfNotNull(
                t("item.sessionsStat") to "${sessions.size}",
                if (!timed) null else t("item.lastTempo") to (model.lastPlayed?.let { marks -> sessionLabel(marks.map { it.copy(confidence = null) }, i18n.lang) } ?: "—"),
                item.targetBpm?.takeIf { timed }?.let { t("library.targetTempo") to tempoLabel(item.noteVal, it) },
                t("item.lastSession") to (sessions.firstOrNull()?.let { formatDate(it.date, lang, DateStyle.dayMonth) } ?: "—"),
            )
            if (wide) FlowRow(horizontalArrangement = Arrangement.spacedBy(40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { stats.forEach { Stat(it.first, it.second) } } else Cells(stats, 2, gap = 12.dp) { Stat(it.first, it.second) }
        }
        if (timed && model.hasTopTempo) Column { SectionHeader(t("item.tempoTrend")) { link("item.fullAnalysis", ItemTab.analysis) }; TempoTimeline(sessions, item.targetBpm, item.noteVal) }
        Column { SectionHeader(t("item.recentSessions")) { link("item.allSessions", ItemTab.sessions) }; if (sessions.isEmpty()) EmptyState(t("item.noSessions"), t("item.noSessionsHint")) else SessionRows(sessions.take(3)) }
    }) {
        Heading(t("item.context"), T.sm.serif.semibold, Modifier.padding(bottom = 8.dp)); Txt(t("item.collections"), T.xs.muted)
        if (model.collections.isEmpty()) Txt(t("item.noCollection"), T.sm)
        model.collections.forEach { c -> TextLink(c.name, style = T.base.medium.primary) { nav.go(Screen.OneCollection(c.id)) } }
        Txt(t("item.techniques"), T.xs.muted, Modifier.padding(top = 12.dp)); Txt(model.techniqueNames(item.techniqueIds).joinToString().ifEmpty { t("item.noTechniques") }, T.sm)
        item.tags?.takeIf { it.isNotEmpty() }?.let { tags -> Txt(tags.joinToString(" ") { "#$it" }, T.sm.muted, Modifier.padding(top = 12.dp)) }
        item.notes?.let { Txt(t("library.stableNotes"), T.xs.muted, Modifier.padding(top = 12.dp)); Txt(it, T.sm) }
    }
}
@Composable
private fun Sections(model: ItemModel, item: LibraryItem, onEdit: () -> Unit, onStudy: (Int) -> Unit) {
    val nav = LocalNav.current; val sections = model.sections
    SectionHeader(t("item.segmentsTitle")) { Btn(t("item.manageSegments"), Icons.Pencil, look = Look.outline, onClick = onEdit) }
    if (sections.isEmpty()) EmptyState(t("item.noSegments"), t("item.noSegmentsHint"), action = t("item.manageSegments"), actionIcon = Icons.Pencil, onAction = onEdit)
    else Column(Modifier.ruleTop()) {
        sections.forEach { s ->
            Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Heading(s.label, T.base.serif.medium); s.barStart?.let { Txt(t("segments.bars", "start" to it, "end" to s.barEnd), T.xs.muted) }
                    Facts((s.targetBpm ?: item.targetBpm)?.let { "${tempoLabel(if (s.targetBpm != null) s.noteVal else item.noteVal, it)} · ${t(if (s.targetBpm != null) "segments.specific" else "segments.inherited")}" }, s.notes, *s.layers.toTypedArray(), *model.techniqueNames(s.techniqueIds).toTypedArray())
                }
                IconBtn(Icons.History, "${t("item.segmentHistory")}: ${s.label}") { nav.go(Screen.Section(item.id, s.id)) }
                IconBtn(Icons.ListPlus, "${t("library.practiceThis")}: ${s.label}", look = Look.outline) { nav.plan(item, s.id) }
                IconBtn(Icons.Play, "${t("study.now")}: ${s.label}", look = Look.outline) { onStudy(s.id) }
            }
        }
    }
}
@Composable
private fun SessionRows(sessions: List<Session>) = Column(Modifier.ruleTop()) {
    val models = LocalLibrary.current; val nav = LocalNav.current; val lang = i18n.lang
    sessions.forEach { s ->
        Row(Modifier.fillMaxWidth().ruleBottom().press { nav.go(Screen.OneSession(s.id)) }.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
            Txt(meanConfidence(s.marks)?.let { decimal(it, i18n.lang) } ?: "—", T.of(20, 24, Fonts.serif).num.center, Modifier.width(40.dp))
            Column(Modifier.weight(1f)) {
                FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) { Txt(formatDate(s.date, lang, DateStyle.weekdayShort), T.sm.medium); Txt(sessionLabel(s.marks, lang) + if (models.showsMemory && s.marks.isNotEmpty() && s.marks.all { it.fromMemory == true }) " · ${t("memory.result")}" else "", T.xs.num.muted) }
                s.notes?.let { Txt(it, T.xs.muted, lines = 2) }
            }
        }
    }
}
/** How the tempo, the confidence and the practice itself went over time. */
@Composable
private fun Analysis(model: ItemModel, item: LibraryItem) {
    if (model.sessions.isEmpty()) return EmptyState(t("analysis.noData"))
    ReviewLink(ReviewOf(item = item.id))
    val confidence = model.confidence; val weeks = model.weeks; val title = @Composable { words: String -> Heading(words, T.xl.serif.semibold) }
    val charts = listOfNotNull<@Composable () -> Unit>(
        if (item.kind.tempo && model.hasTempo) ({ title(t("analysis.bpmTrend")); TempoTimeline(model.sessions, item.targetBpm, item.noteVal) }) else null,
        if (confidence.isNotEmpty()) ({ t("analysis.confidenceTrend").let { title(it); DatedChart(it, confidence, domain = 1.0..5.0, color = C.key.getValue(ColorKey.plum)) } }) else null,
        model.memory?.let { (total, days) -> { t("memory.chart").let { title(it); DatedChart(it, days, domain = 0.0..total.toDouble(), color = C.success) } } },
        if (weeks.size > 1) ({ t("analysis.sessionsPerWeek").let { name -> title(name); DatedChart(name, weeks.map { (week, count) -> week to count.toDouble() }, bars = true, color = C.sage) } }) else null,
    )
    Cells(charts, if (LocalWindow.current.width >= 900.dp) 2 else 1, gap = 32.dp, rowGap = 24.dp) { chart -> Column(Modifier.fillMaxWidth().ruleTop().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) { chart() } }
}
/** A number under its name. */
@Composable
fun Stat(name: String, value: String) = Column { Txt(name, T.xs.muted); Txt(value, T.xl.num) }

/** The history of one section. */
@Composable
fun SectionScreen(itemId: Int, id: Int) = Page {
    val nav = LocalNav.current; val models = LocalLibrary.current; val model = remember(itemId) { models.item(itemId) }; val item = model.item; val section = model.section(id); val study = rememberStudy()
    if (item == null || section == null) return@Page Missing(t("segment.notFound"), t("item.back"), Screen.Library)
    val own = section.targetBpm != null; val note = if (own) section.noteVal else item.noteVal; val bpm = section.targetBpm ?: item.targetBpm
    BackLink(t("segment.back")) { nav.up(Screen.Item(itemId, ItemTab.segments)) }
    PageHeader(section.label) { PlanOrStudy({ nav.plan(item, id) }) { study(item, id) } }
    bpm?.let { Txt("${t("library.targetTempo")}: ${tempoLabel(note, it)} · ${t(if (own) "segments.specific" else "segments.inherited")}", T.sm.num.muted, Modifier.padding(bottom = 24.dp)) }
    Clips(model, model.clips(id))
    SectionHistory(itemId, id, bpm, note)
}
/** What was recorded, to hear how it sounded then and now; the newest few, the others on request. */
@Composable
private fun Clips(model: ItemModel, clips: List<Clip>) = if (clips.isEmpty()) Unit else Column(Modifier.padding(bottom = 32.dp)) {
    val lang = i18n.lang
    SectionHeader(t("audio.title"))
    FirstOf(clips, 4) { page -> Ruled(page, Modifier.ruleTop()) { (r, tempo) -> key(r.uid) {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), Arrangement.spacedBy(6.dp)) {
            val name = listOfNotNull(formatDate(r.date, lang, DateStyle.medium), tempo?.label, r.title).joinToString(" · ")
            Beside(words = { Txt(name, T.sm.num.medium) }) { ShareClip(r.uid, clipFile(model.item?.title, r.title ?: r.segmentId?.let { model.section(it)?.label }, r.date), name) }; ClipBar(r.uid, name)
        }
    } } }
}
/** Every session that worked on one section: its tempo over time, then what each one recorded. */
@Composable
fun SectionHistory(itemId: Int, id: Int, bpm: Int?, note: NoteVal?) = Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
    val nav = LocalNav.current; val models = LocalLibrary.current; val sessions by remember(itemId, id) { models.sectionHistory(itemId, id) }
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
fun MarkResult(m: SegmentMark, lead: @Composable () -> Unit, after: @Composable () -> Unit = {}) = Column {
    val models = LocalLibrary.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        lead(); m.bpm?.let { Txt(tempoLabel(m.noteVal, it), T.sm.num.medium) }; if (m.fromMemory == true && models.showsMemory) Txt(t("memory.result"), T.xs.medium)
        if (m.assisted == true) Txt(t("methods.assisted"), T.xs.medium)
        m.click?.takeIf { it != ClickLevel.all }?.let { Txt(t("click.${it.key}"), T.xs.muted) }
        listOf(RatingKey.mood, RatingKey.focus).forEach { key -> key.of(m)?.let { Txt("${t("rating.$key")} $it", T.xs.num.muted) } }
        RatingMeters(m.confidence?.toDouble(), m.relaxation?.toDouble())
    }
    after()
    m.targetBpm?.let { Txt("${t("library.targetTempo")}: ${tempoLabel(m.targetNoteVal, it)}", T.xs.muted) }
    if (!m.methods.isNullOrEmpty()) Txt(t("methods.used", "names" to m.methods.joinToString()), T.xs.muted)
    val names by remember(m.techniques) { models.techniqueNames(m.techniques) }
    if (m.layers.isNotEmpty() || names.isNotEmpty()) FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp)) { (m.layers + names).forEach { Txt(it, T.xs.muted) } }
    m.notes?.let { Txt(it, T.xs.muted, Modifier.padding(top = 4.dp)) }
}

/** The tempo reached over time, all in one note value, with a slider that reads out one session. `section`: only its results. */
@Composable
fun TempoTimeline(sessions: List<Session>, targetBpm: Int?, targetNote: NoteVal?, section: Int? = null) {
    val lang = i18n.lang; val unit = targetNote ?: NoteVal.quarter; val points = remember(sessions, unit, section) { tempoPoints(sessions, unit, section) }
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
        if (points.size > 1) Slider(at, { at = it }, points.indices, t("drilldown.scrub"), valueText = "$medium: ${now.mark.tempo!!.label}${now.confidence?.let { " · ${confidenceLabel(it, i18n.lang)}" }.orEmpty()}")
        Column(Modifier.fillMaxWidth().border(1.dp, C.border, R4.lg).semantics { liveRegion = LiveRegionMode.Polite }.padding(12.dp), Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Txt(medium, T.sm.medium); Txt(now.mark.tempo!!.label, T.sm.num.medium) }
            val delta = now.bpm - points[0].bpm
            Txt(listOfNotNull("${unit.glyph} = ${decimal(now.bpm, i18n.lang)}", t("drilldown.sinceStart", "delta" to "${if (delta >= 0) "+" else ""}${decimal(delta, i18n.lang)}"), target?.let { t("drilldown.ofTarget", "pct" to (now.bpm / it * 100).roundToInt()) }).joinToString(" · "), T.xs.num.muted)
            RatingMeters(now.confidence, null)
            now.session.notes?.let { Txt(it, T.xs.muted) } ?: Txt(t("drilldown.noNotes"), T.xs.muted.italic)
        }
    }
}
