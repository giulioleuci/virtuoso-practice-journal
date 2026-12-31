package com.virtuoso.practicejournal.feature.progress.ui

import android.content.Context
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.text.htmlEncode
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.FilterDates
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalFeedback
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Notice
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SettingRow
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.feature.library.domain.coverage
import com.virtuoso.practicejournal.feature.library.domain.left
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.ui.ReviewLink
import com.virtuoso.practicejournal.feature.progress.domain.ReportRow
import com.virtuoso.practicejournal.feature.progress.domain.Summary
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPreset

private fun change(delta: Int, i18n: I18n) = i18n("print.bpmDelta", "value" to if (delta > 0) "+$delta" else "$delta")

private const val STYLE = """body{font:11pt sans-serif;color:#39301f;margin:12mm}h1{font:22pt serif;margin:0 0 4pt}h2{font:15pt serif;margin:14pt 0 6pt}p{margin:2pt 0}
table{width:100%;border-collapse:collapse}th,td{text-align:left;vertical-align:top;padding:4pt 0;border-bottom:1px solid #d9d0c3}
.num{text-align:right;padding-left:8pt}.muted{color:#635545}.small{font-size:9pt}.sub{padding-left:12pt}"""
fun Summary.html(i18n: I18n): String {
    fun e(text: String) = text.htmlEncode()
    fun row(name: String, r: ReportRow, style: String) = "<tr class=\"$style\"><td class=\"$style\">$name</td><td class=\"num\">${r.top?.label ?: "—"}${r.delta?.let { "<div class=\"small\">${e(change(it, i18n))}</div>" }.orEmpty()}</td><td class=\"num\">${e(i18n("history.sessions", "count" to r.count))}</td></tr>"
    fun list(rows: List<String>, empty: String) = if (rows.isEmpty()) "<p class=\"muted\">${e(empty)}</p>" else rows.joinToString("", "<ul>", "</ul>") { "<li>$it</li>" }
    val table = pieces.joinToString("") { p -> row(e(p.piece.title) + p.composer?.let { " <i class=\"muted\">· ${e(it)}</i>" }.orEmpty(), p.piece, "") + p.fragments.joinToString("") { row("↳ ${e(it.title)}", it, "sub small") } }
    return "<!doctype html><html><head><meta charset=\"utf-8\"><style>$STYLE</style></head><body><h1>${e(title)}</h1><p class=\"muted\">$period</p>${who?.let { "<p class=\"muted\">${e(it)}</p>" }.orEmpty()}" +
        "<p>${e(i18n("print.sessions"))}: <b>$sessions</b> · ${e(i18n("print.practiceDays"))}: <b>$practiced</b></p><h2>${e(i18n("print.pieces"))}</h2>" +
        (if (pieces.isEmpty()) "<p class=\"muted\">${e(i18n("print.noPieces"))}</p>" else "<table><tr><th>${e(i18n("progress.item"))}</th><th class=\"num\">${e(i18n("progress.bpm"))}</th><th class=\"num\">${e(i18n("print.sessions"))}</th></tr>$table</table>") +
        homework?.let { "<h2>${e(i18n("print.assignments"))}</h2>${list(it.map(::e), i18n("print.noAssignments"))}" }.orEmpty() + (if (performances.isEmpty()) "" else "<h2>${e(i18n("performances.toCome"))}</h2>" + performances.joinToString("") { p ->
            "<p><b>${e(p.event.name)}</b> <span class=\"muted\">· ${e(formatDate(p.event.date, i18n.lang, DateStyle.medium))}</span></p>" + if (p.pieces.isEmpty()) "" else list(p.pieces.map { (piece, state) -> e(piece.title) + (listOf(state.coverage(i18n)) + state.left(i18n)).joinToString("") { "<div class=\"small muted\">${e(it)}</div>" } }, "")
        }) + (if (notes.isEmpty()) "" else "<h2>${e(i18n("print.notes"))}</h2>${list(notes.map { (day, text) -> "<span class=\"muted\">$day —</span> ${e(text)}" }, "")}") +
        "<p class=\"small muted\">${e(made)}</p></body></html>"
}
/** Hands a page to the system's print dialog, "Save as PDF" included. The caller holds the page: nothing else does while it loads. */
private fun Context.print(name: String, html: String, feedback: Feedback) = WebView(this).also { page ->
    page.webViewClient = object : WebViewClient() { override fun onPageFinished(view: WebView, url: String) { feedback.attempt { getSystemService(PrintManager::class.java).print(name, view.createPrintDocumentAdapter(name), null) } } }
    page.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
}

@Composable
fun PrintScreen(subjectId: Int?, from: String?) = Page(narrow = true) {
    val nav = LocalNav.current; val context = LocalContext.current; val models = LocalProgress.current; val kept = rememberSerializable { mutableStateOf(models.newReport(from)) }; val model = remember(subjectId) { models.report(subjectId, kept) }; val view = model.view
    if (model.isMissing) return@Page Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { Heading(t("print.title"), T.xl3.serif); Notice(t("subjects.notFound")) { TextLink(t("library.allSubjects"), style = T.sm.primary) { nav.go(Screen.Print(), replace = true) } } }
    val s = model.summary; val printing = remember { mutableListOf<WebView>() }; val i18n = i18n; val feedback = LocalFeedback.current
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Btn({ nav.back(Screen.History()) }, look = Look.ghost) { Ic(Icons.ChevronLeft, color = C.mutedForeground); Txt(t("common.back"), T.control.medium.muted) }; Btn(t("print.print"), Icons.Printer) { printing += context.print(s.title, s.html(i18n), feedback) } }
    Tabs(view.preset, SummaryPreset.entries.map { it to t("print.range.$it") }, { model.view = view.copy(preset = it) }, Modifier.label(t("print.period")))
    if (view.preset == SummaryPreset.custom) Box(Modifier.padding(bottom = 12.dp)) { FilterDates(view.from, view.to) { a, b -> model.view = view.copy(from = a.ifEmpty { view.from }, to = b.ifEmpty { view.to }) } }
    if (s.homework != null) Box(Modifier.padding(bottom = 20.dp).ruleBottom()) { SettingRow(t("print.sinceLesson")) { Toggle(view.sinceLesson, { model.view = view.copy(sinceLesson = it) }, t("print.sinceLesson")) } }
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).ruleBottom().padding(bottom = 12.dp)) { Heading(s.title, T.of(30, 37.5).serif); Txt(s.period, T.sm.num.muted, Modifier.padding(top = 6.dp)); s.who?.let { Txt(it, T.sm.muted) } }
    Row(Modifier.fillMaxWidth().padding(bottom = 24.dp).ruleTop().ruleBottom().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        val figure = @Composable { name: String, value: String, modifier: Modifier -> Column(modifier.padding(vertical = 12.dp)) { Txt(name, T.xs.medium.muted); Txt(value, T.xl2.num) } }
        figure(t("print.sessions"), "${s.sessions}", Modifier.weight(1f)); Box(Modifier.width(1.dp).fillMaxHeight().background(C.border)); figure(t("print.practiceDays"), s.practiced, Modifier.weight(1f))
    }
    if (s.sessions > 0) Box(Modifier.padding(bottom = 16.dp)) { ReviewLink(ReviewOf(subject = subjectId, from = model.period.from, to = model.period.to.takeIf { it < today() })) }
    val part = @Composable { title: String, content: @Composable ColumnScope.() -> Unit -> Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) { Heading(title, T.xl.serif, Modifier.padding(bottom = 8.dp)); content() } }
    part(t("print.pieces")) {
        if (s.pieces.isEmpty()) return@part Txt(t("print.noPieces"), T.sm.muted)
        val line = @Composable { modifier: Modifier, name: @Composable ColumnScope.() -> Unit, bpm: @Composable () -> Unit, count: @Composable () -> Unit -> Row(modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Column(Modifier.weight(0.47f), content = name); Box(Modifier.weight(0.28f), Alignment.TopEnd) { bpm() }; Box(Modifier.weight(0.25f), Alignment.TopEnd) { count() } } }
        val head = T.xs.semibold.muted; val end = head.copy(textAlign = TextAlign.End); line(Modifier.ruleBottom().padding(vertical = 8.dp), { Txt(t("progress.item"), head) }, { Txt(t("progress.bpm"), end) }, { Txt(t("print.sessions"), end) })
        val report = @Composable { modifier: Modifier, r: ReportRow, style: TextStyle, name: @Composable ColumnScope.() -> Unit -> line(modifier, { name(); r.delta?.let { Txt(change(it, i18n), T.of(11, 16.5).muted) } }, { Txt(r.top?.label ?: "—", style.num.muted) }) { Txt("${r.count}", style.num.muted, Modifier.label(t("history.sessions", "count" to r.count))) } }
        s.pieces.forEach { p ->
            report(Modifier.ruleBottom(C.border.alpha(0.6f)).padding(vertical = 6.dp), p.piece, T.sm) { Txt(p.piece.title, T.sm); p.composer?.let { Txt(it, T.sm.muted.italic) } }
            p.fragments.forEach { f -> report(Modifier.ruleBottom(C.border.alpha(0.4f)).padding(vertical = 4.dp), f, T.xs) { Txt("↳ ${f.title}", T.xs.muted) } }
        }
    }
    if (s.homework != null) part(t("print.assignments")) { if (s.homework.isEmpty()) Txt(t("print.noAssignments"), T.sm.muted) else Column(Modifier.padding(start = 4.dp), Arrangement.spacedBy(4.dp)) { s.homework.forEach { Txt("• $it", T.sm) } } }
    if (s.performances.isNotEmpty()) part(t("performances.toCome")) { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { s.performances.forEach { p -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Txt("${p.event.name} · ${formatDate(p.event.date, i18n.lang, DateStyle.medium)}", T.sm.medium)
        p.pieces.forEach { (piece, e) -> Column(Modifier.padding(start = 4.dp)) { Txt("• ${piece.title}", T.sm); (listOf(e.coverage(i18n)) + e.left(i18n)).forEach { Txt(it, T.xs.muted, Modifier.padding(start = 12.dp)) } } }
    } } } }
    if (s.notes.isNotEmpty()) part(t("print.notes")) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { s.notes.forEach { (day, text) -> Row { Txt("$day — ", T.sm.num.muted); Txt(text, T.sm) } } } }
    Txt(s.made, T.xs.muted, Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp))
}
