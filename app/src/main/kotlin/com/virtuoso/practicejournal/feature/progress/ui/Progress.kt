package com.virtuoso.practicejournal.feature.progress.ui

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.domain.sessionLabel
import com.virtuoso.practicejournal.core.domain.task
import com.virtuoso.practicejournal.core.domain.weekKey
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.ChartData
import com.virtuoso.practicejournal.core.ui.DataPoint
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FilterDates
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Pager
import com.virtuoso.practicejournal.core.ui.PlotChart
import com.virtuoso.practicejournal.core.ui.ProgressBar
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.RatingMeters
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.StarMeter
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TempoBar
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.expandable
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
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.share
import com.virtuoso.practicejournal.core.ui.sharePicture
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.spaced
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.progress.domain.Activity
import com.virtuoso.practicejournal.feature.progress.domain.HistoryGrouping
import com.virtuoso.practicejournal.feature.progress.domain.ProgressWeek
import com.virtuoso.practicejournal.feature.progress.state.AnalysisModel
import com.virtuoso.practicejournal.feature.progress.state.HistoryView
import com.virtuoso.practicejournal.feature.progress.state.Period
import com.virtuoso.practicejournal.feature.progress.state.ProgressModels
import com.virtuoso.practicejournal.feature.questions.ui.sectionName
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

val LocalProgress = staticCompositionLocalOf<ProgressModels> { error("No progress models") }
private val caps @Composable get() = T.xs.muted.spaced
@Composable
private fun ProgressTabs(history: Boolean) { val nav = LocalNav.current; Tabs(history, listOf(false to t("nav.analytics"), true to t("nav.history")), { nav.go(if (it) Screen.History() else Screen.Progress, replace = true) }, Modifier.label(t("nav.progress"))) }
@Composable
private fun dates(period: Period, onChange: (Period) -> Unit) = listOfNotNull(
    period.from.orNull()?.let { ActiveFilter("${t("common.from")}: ${formatDate(it, i18n.lang)}") { onChange(period.copy(from = "")) } }, period.to.orNull()?.let { ActiveFilter("${t("common.to")}: ${formatDate(it, i18n.lang)}") { onChange(period.copy(to = "")) } },
)

// ---------- Analysis ----------

/** Charts and trends of the practice, apart from the log of the sessions. */
@Composable
fun ProgressScreen() {
    val models = LocalProgress.current; val period = rememberSerializable { mutableStateOf(Period()) }; val model = remember { models.analysis(period) }; val pick = { next: Period -> model.period = next }
    val picture = rememberGraphicsLayer(); val slice = rememberGraphicsLayer(); var exporting by remember { mutableStateOf(false) }; val context = LocalContext.current; val density = LocalDensity.current
    if (exporting) LaunchedEffect(Unit) {
        // Drawn into the layer by the frame that `exporting` asked for.
        repeat(2) { withFrameNanos { } }
        model.export { name, title, lines -> context.sharePicture(name, title, lines, picture, slice, density) }
        exporting = false
    }
    Page {
        PageHeader(t("nav.progress")) { Btn(t("analytics.exportPdfShort"), if (exporting) Icons.Spinner else Icons.FileDown, look = Look.outline, enabled = !exporting, label = t("analytics.exportPdf")) { exporting = true } }
        ProgressTabs(false)
        FilterPanel(active = dates(model.period, pick), onReset = { pick(Period()) }) { FilterDates(model.period.from, model.period.to) { a, b -> pick(Period(a, b)) } }
        Column(Modifier.drawWithContent { if (exporting) picture.record { drawRect(C.background); this@drawWithContent.drawContent() }; drawContent() }) { Activity(model); Trends(model) }
    }
}

@Composable
private fun Activity(model: AnalysisModel) = Column(Modifier.fillMaxWidth().ruleTop().ruleBottom().padding(vertical = 20.dp), Arrangement.spacedBy(16.dp)) {
    val nav = LocalNav.current; val lang = i18n.lang; val ranged = model.isRanged; val a = model.activity; val stats = model.stats
    val figure = @Composable { value: String, name: String, sub: String?, modifier: Modifier -> Column(modifier) { Txt(value, T.of(24, 24).num); Txt(name.uppercase(), caps, Modifier.padding(top = 4.dp)); sub?.let { Txt(it, T.xs.muted.italic) } } }
    Row(Modifier.widthIn(max = 512.dp).height(IntrinsicSize.Min).padding(vertical = 12.dp), Arrangement.spacedBy(24.dp)) {
        figure("${a.thisWeek}", t("stats.thisWeek"), t("stats.sessions"), Modifier.weight(1f)); Box(Modifier.width(1.dp).fillMaxHeight().background(C.border)); figure("${model.total}", t(if (ranged) "stats.inRange" else "stats.allTime"), null, Modifier.weight(1f))
    }
    val figures = listOf(
        Triple(stats.sessionsPerActiveDay?.let { "%.1f".format(Locale.ROOT, it) } ?: "—", "stats.perActiveDay", null), Triple("${stats.bestDay?.second ?: "—"}", "stats.bestDay", stats.bestDay?.let { formatDate(it.first, lang, DateStyle.medium) }),
    ) + stats.minutes?.let { m -> listOf(m.total to "stats.minutes", m.perDay to "stats.minutesPerDay", m.perActiveDay to "stats.minutesPerActiveDay").map { Triple("${it.first.roundToInt()}", it.second, null) } }.orEmpty()
    Cells(figures, if (wide) 3 else 2, Modifier.widthIn(max = 512.dp), 16.dp) { (value, name, sub) -> figure(value, t(name), sub, Modifier) }

    val window = @Composable { days: Int, usual: String -> if (ranged) t("stats.daysWindow", "count" to days) else t(usual) }
    Column { Txt(window(a.recent.size, "stats.last14Days").uppercase(), caps, Modifier.padding(bottom = 4.dp)); Spark(a.recent.map { maxOf(0, it.count) }) }
    Column {
        val title = window(a.daily.size, "stats.last12Weeks"); Txt(title.uppercase(), caps, Modifier.padding(bottom = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { a.weeks.forEach { week -> Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) { week.forEach { day ->
            val count = day?.count ?: -1; Box(Modifier.fillMaxWidth().height(16.dp).background(if (count < 0) Color.Transparent else if (count == 0) C.muted else C.primary.alpha(0.25f + minOf(1f, count / 4f) * 0.65f), RoundedCornerShape(2.dp)))
        } } } }
        ChartData(a.daily.filter { it.count >= 0 }.map { day -> DataPoint(formatDate(day.key, lang, DateStyle.medium), day.count.toDouble()) { nav.go(Screen.History(day.key, day.key)) } }, title, t("stats.sessions"))
    }
    Column {
        val days = model.weekdays; val most = maxOf(1, stats.weekdays.max()); Txt(t("stats.byWeekday").uppercase(), caps, Modifier.padding(bottom = 8.dp))
        Row(Modifier.height(64.dp), Arrangement.spacedBy(8.dp), Alignment.Bottom) { days.forEach { day -> val n = stats.weekdays[day]; Box(Modifier.weight(1f).fillMaxHeight(n / most.toFloat()).heightIn(min = if (n > 0) 2.dp else 0.dp).background(C.primary.alpha(0.7f), R4.sm)) } }
        Row(Modifier.padding(top = 4.dp).clearAndSetSemantics { }, Arrangement.spacedBy(8.dp)) { days.forEach { Txt(t("weekday.$it").take(3), T.of(11, 16.5).muted.center, Modifier.weight(1f), 1) } }
        ChartData(days.map { DataPoint(t("weekday.$it"), stats.weekdays[it].toDouble()) }, t("stats.byWeekday"), t("stats.sessions"))
    }
    var byItem by rememberSaveable { mutableStateOf(false) }
    val share by remember(byItem) { model.share(byItem) }; val whole = share.sumOf { it.sessions }.toFloat()
    if (share.isNotEmpty() || byItem) Column {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Txt(t("stats.share").uppercase(), caps, Modifier.weight(1f, false))
            Row(Modifier.selectableGroup(), Arrangement.spacedBy(4.dp)) { listOf(false to "stats.bySubject", true to "stats.byItem").forEach { (item, name) -> val on = item == byItem
                Box(Modifier.heightIn(min = 44.dp).clip(R4.sm).background(if (on) C.secondary else Color.Transparent).selectable(on, role = Role.RadioButton) { byItem = item }.padding(horizontal = 12.dp), Alignment.Center) { Txt(t(name), if (on) T.xs.medium else T.xs.muted) }
            } }
        }
        Ruled(share) { row -> Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Txt(if (row.key == "other") t("stats.other") else row.label, T.sm, Modifier.weight(1f), 1); Txt("${row.sessions} · ${(row.sessions / whole * 100).roundToInt()}%", T.sm.num.muted) }
            ProgressBar(row.sessions / whole, color = C.primary.alpha(0.7f), height = 6.dp)
            RatingMeters(row.confidence, row.relaxation, Modifier.align(Alignment.End))
        } }
    }
}
@Composable
private fun Spark(counts: List<Int>) = Canvas(Modifier.fillMaxWidth().height(40.dp)) {
    val top = maxOf(1, counts.max()); val step = size.width / maxOf(1, counts.size - 1); val points = counts.mapIndexed { i, n -> Offset(i * step, size.height * (1 - 0.9f * n / top) - 2.dp.toPx() * n / top) }
    drawPoints(points, PointMode.Polygon, C.primary, 1.5.dp.toPx(), StrokeCap.Round); points.zip(counts).forEach { (at, n) -> if (n > 0) drawCircle(C.primary, 1.8.dp.toPx(), at) }
}

@Composable
private fun Trends(model: AnalysisModel) = Column(Modifier.padding(top = 16.dp), Arrangement.spacedBy(16.dp)) {
    val lang = i18n.lang; val weeks = model.weeks; val rows = model.rows; val span = @Composable { n: Int -> t("progress.weeks", "count" to n) }
    FilterPanel(active = listOfNotNull(
        model.subjectName?.let { ActiveFilter("${t("common.subject")}: $it") { model.pickSubject(null) } }, model.itemTitle?.let { ActiveFilter(it) { model.pickItem(null) } },
        model.sectionName?.let { ActiveFilter(it) { model.pickSection(null) } }, if (weeks != AnalysisModel.WEEKS) ActiveFilter(span(weeks)) { model.span(AnalysisModel.WEEKS) } else null,
    ), onReset = model::clearChoice, lead = { Txt(t("progress.subtitle"), T.sm) }) {
        FilterSelect(t("common.subject"), model.subjectId, listOf(null to t("library.allSubjects")) + model.subjects.map { it.id to it.name }, onChange = model::pickSubject)
        FilterSelect(t("progress.item"), model.itemId, listOf(null to t("progress.allItems")) + model.items.map { it.id to it.title }, onChange = model::pickItem)
        if (model.sections.isNotEmpty()) FilterSelect(t("progress.segment"), model.sectionId, listOf(null to t("progress.allSegments")) + model.sections.map { it.id to it.label }, onChange = model::pickSection)
        FilterSelect(t("analytics.pdfWeeks"), weeks, listOf(4, 12, 26).map { it to span(it) }, onChange = model::span)
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconBtn(Icons.ChevronLeft, t("progress.previousPeriod"), enabled = model.hasEarlier, onClick = model::earlier)
        Txt("${formatDate(model.start, lang, DateStyle.medium)} – ${formatDate(model.end, lang, DateStyle.medium)}", T.sm.num.muted); IconBtn(Icons.ChevronRight, t("progress.nextPeriod"), enabled = model.hasLater, onClick = model::later)
    }
    val chart = @Composable { title: String, domain: ClosedFloatingPointRange<Double>?, unit: String, bars: Boolean, mark: @Composable (Double) -> Unit, read: (ProgressWeek) -> Double? ->
        val values = rows.map(read); val latest = values.lastOrNull { it != null }
        Column(Modifier.fillMaxWidth().ruleTop().padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Txt(title.uppercase(), caps, Modifier.weight(1f)); latest?.let { mark(it) }; Txt(latest?.let { decimal(Math.round(it * 10) / 10.0) + unit } ?: "—", T.lg.num) }
            if (latest == null) Txt(t("progress.noData"), T.xs.muted.italic.center, Modifier.fillMaxWidth().padding(vertical = 24.dp))
            else PlotChart(values.mapIndexed { i, it -> i to it }, rows.lastIndex, { rows.getOrNull(it)?.weekKey?.drop(5).orEmpty() }, Modifier.height(160.dp), bars, domain, dashed = true, label = title)
            ChartData(rows.mapIndexed { i, week -> DataPoint(formatDate(week.weekKey, lang, DateStyle.medium), values[i]) }, title, if (unit.isEmpty()) title else "$title ($unit)")
        }
    }
    listOf(RatingKey.confidence, RatingKey.mood, RatingKey.focus, RatingKey.relaxation).forEach { key -> chart(t("progress.$key"), 1.0..5.0, "", false, { StarMeter(it, hearts = key == RatingKey.relaxation) }) { it.ratings[key] } }
    Txt(t("progress.contextHint"), T.xs.muted.italic)
    chart(t("progress.consistency"), 0.0..7.0, "", true, {}) { it.activeDays.toDouble() }; chart(t("progress.goals"), 0.0..100.0, "%", false, { TempoBar(rows.last { it.goalRate != null }.standing, Modifier.width(96.dp)) }) { it.goalRate?.toDouble() }
    if (model.itemId != null) chart("${t("progress.bpm")} · ${t("note.quarter")}", null, "", false, {}) { it.bpm } else Txt(t("progress.bpmHint"), T.xs.muted.italic.center, Modifier.fillMaxWidth())
}

// ---------- History ----------

/** Every session logged, gathered by day, task, material or section. */
@Composable
fun HistoryScreen(first: Screen.History) = Page {
    val nav = LocalNav.current; val lang = i18n.lang; val models = LocalProgress.current; val kept = rememberSerializable { mutableStateOf(HistoryView(Period(first.from.orEmpty(), first.to.orEmpty()))) }
    val model = remember { models.history(kept) }; val view = model.view; val by = view.by; val show = { next: HistoryView -> model.view = next }; val pick = { next: Period -> show(view.copy(period = next)) }
    PageHeader(t("nav.progress")) { Btn(t("diary.logSession"), Icons.BookPlus) { nav.go(Screen.Log()) } }; ProgressTabs(true)
    Tabs(by, listOf(HistoryGrouping.day to "history.groupDay", HistoryGrouping.task to "history.groupTask", HistoryGrouping.item to "history.groupItem", HistoryGrouping.segment to "history.groupSegment").map { it.first to t(it.second) }, { show(view.copy(by = it)) }, Modifier.fillMaxWidth(), boxed = true)
    Column(Modifier.padding(top = 16.dp)) {
        FilterPanel(active = listOfNotNull(
            view.subjectId?.let { id -> ActiveFilter("${t("common.subject")}: ${model.subject(id)?.name ?: id}") { show(view.copy(subjectId = null)) } }, view.kind?.let { ActiveFilter(t("library.kind.$it")) { show(view.copy(kind = null)) } },
        ) + dates(view.period, pick), onReset = { show(HistoryView(by = by, newestFirst = view.newestFirst)) }, results = model.count, sorting = { FilterSelect(t("link.sortBy"), view.newestFirst, listOf(true to t("history.newestFirst"), false to t("history.oldestFirst"))) { show(view.copy(newestFirst = it)) } }) {
            FilterSelect(t("common.subject"), view.subjectId, listOf(null to t("history.allSubjects")) + model.subjects.map { it.id to it.name }) { show(view.copy(subjectId = it)) }
            FilterSelect(t("link.filterByKind"), view.kind, listOf(null to t("history.allKinds")) + LibraryKind.entries.map { it to t("library.kind.$it") }) { show(view.copy(kind = it)) }
            FilterDates(view.period.from, view.period.to) { a, b -> pick(Period(a, b)) }
        }
    }
    if (model.groups.isEmpty()) EmptyState(t("history.noSessionsMatch"), icon = Icons.SearchX)
    else Ruled(model.groups, Modifier.ruleTop().ruleBottom()) { g -> key(g.key) { Column {
        var open by rememberSaveable { mutableStateOf(false) }; var all by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().press { open = !open }.expandable(open) { open = !open }.heightIn(min = 56.dp).padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { Txt(model.titleOf(g.sessions[0]).takeIf { by == HistoryGrouping.task } ?: g.label, T.of(20, 27.5).serif); g.subjectIds.forEach { id -> SubjectDot(model.subject(id)) } }
                g.sub?.let { Txt(it, T.xs.serif.muted) }
            }
            Txt(t("history.sessions", "count" to g.sessions.size), T.xs.num.muted); Ic(if (open) Icons.ChevronUp else Icons.ChevronDown)
        }
        if (open) Column(Modifier.padding(bottom = 8.dp)) {
            g.sessions.take(if (all) g.sessions.size else 6).forEach { s -> Row(Modifier.fillMaxWidth().ruleTop().press { nav.go(Screen.OneSession(s.id)) }.heightIn(min = 48.dp).padding(vertical = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                SubjectDot(model.subject(s.subjectId))
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Txt(if (by == HistoryGrouping.day) model.titleOf(s) ?: s.snapshot?.taskTitle.orEmpty() else formatDate(s.date, lang), T.sm); sessionLabel(s.marks).orNull()?.let { Txt(it, T.xs.num.muted) } }
                Ic(Icons.ChevronRight, color = C.mutedForeground)
            } }
            if (g.sessions.size > 6 && !all) Row(Modifier.fillMaxWidth().ruleTop().press { all = true }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) { Txt(t("history.more", "count" to g.sessions.size - 6), T.xs.medium.primary) }
        }
    } } }
    Pager(model.page, model.pageCount, model::turnTo)
}
