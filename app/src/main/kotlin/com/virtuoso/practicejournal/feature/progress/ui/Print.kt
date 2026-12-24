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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.text.htmlEncode
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.FilterDates
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Notice
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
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
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.data.Db
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.practiceDays
import com.virtuoso.practicejournal.data.sessionsBetween
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.ui.SettingRow
import com.virtuoso.practicejournal.feature.progress.domain.PieceRow
import com.virtuoso.practicejournal.feature.progress.domain.ReportRow
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPeriod
import com.virtuoso.practicejournal.feature.progress.domain.SummaryPreset
import com.virtuoso.practicejournal.feature.progress.domain.assignmentsBetween
import com.virtuoso.practicejournal.feature.progress.domain.pieceReport
import com.virtuoso.practicejournal.feature.progress.domain.summaryPeriod
import com.virtuoso.practicejournal.feature.reminders.Notice

/** What the teacher gets to read about a period: shown on the page and printed (or saved as PDF) by the system's print service. */
class Summary(val title: String, val period: String, val who: String?, val sessions: Int, val practiced: String, val pieces: List<PieceRow>, val homework: List<String>, val notes: List<Pair<String, String>>, val made: String)

private const val NOTES = 8
fun Db.summary(period: SummaryPeriod, subjectId: Int?, i18n: I18n): Summary {
    val lang = i18n.lang; fun <R> List<R>.ofSubject(subject: (R) -> Int?) = if (subjectId == null) this else filter { subject(it) == subjectId }
    val (from, to) = period; val logged = sessionsBetween(from, to).ofSubject { it.subjectId }; val before = period.previous.let { sessionsBetween(it.first, it.second) }.ofSubject { it.subjectId }
    return Summary(
        i18n("print.title"), "${formatDate(from, lang, DateStyle.medium)} – ${formatDate(to, lang, DateStyle.medium)}", listOfNotNull(profile?.name.orNull(), subjects[subjectId]?.name).joinToString(" · ").orNull(), logged.size, "${logged.distinctBy { it.date }.size} / ${period.days}",
        pieceReport(logged, before, library.active(), segments.active(), i18n("history.untitled")), assignmentsBetween(assignments.rows(), lessons.rows().ofSubject { it.subjectId }, period.lessonFrom, to).map { it.text },
        logged.filter { !it.notes.isNullOrBlank() }.take(NOTES).map { formatDate(it.date, lang, DateStyle.dayMonth) to it.notes!! }, i18n("print.generated", "date" to formatDate(today(), lang, DateStyle.medium)),
    )
}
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
        "<h2>${e(i18n("print.assignments"))}</h2>${list(homework.map(::e), i18n("print.noAssignments"))}" + (if (notes.isEmpty()) "" else "<h2>${e(i18n("print.notes"))}</h2>${list(notes.map { (day, text) -> "<span class=\"muted\">$day —</span> ${e(text)}" }, "")}") +
        "<p class=\"small muted\">${e(made)}</p></body></html>"
}
/** Hands a page to the system's print dialog, "Save as PDF" included. */
private fun Context.print(name: String, html: String) {
    val page = WebView(this)
    page.webViewClient = object : WebViewClient() { override fun onPageFinished(view: WebView, url: String) { attempt { getSystemService(PrintManager::class.java).print(name, view.createPrintDocumentAdapter(name), null) } } }
    page.loadDataWithBaseURL(null, html, "text/html", "utf-8", null)
}

@Composable
fun PrintScreen(subjectId: Int?) = Page(narrow = true) {
    val nav = LocalNav.current; val context = LocalContext.current; val today = today(); var preset by rememberSaveable { mutableStateOf(SummaryPreset.week) }; var from by rememberSaveable { mutableStateOf(shiftDay(today, -6)) }; var to by rememberSaveable { mutableStateOf(today) }; var sinceLesson by rememberSaveable { mutableStateOf(true) }
    if (subjectId != null && live(subjectId) { subjects[subjectId]?.deletedAt != null || subjects[subjectId] == null }) return@Page Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { Heading(t("print.title"), T.xl3.serif); Notice(t("subjects.notFound")) { TextLink(t("library.allSubjects"), style = T.sm.primary) { nav.go(Screen.Print(), replace = true) } } }
    val s = live(preset, from, to, sinceLesson, subjectId, today, i18n) { summary(summaryPeriod(preset, from to to, today, if (sinceLesson) lessons.rows().filter { subjectId == null || it.subjectId == subjectId } else emptyList()), subjectId, i18n) }
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Btn({ nav.back(Screen.History()) }, look = Look.ghost) { Ic(Icons.ChevronLeft, color = C.mutedForeground); Txt(t("common.back"), T.control.medium.muted) }; Btn(t("print.print"), Icons.Printer) { context.print(s.title, s.html(i18n)) } }
    Tabs(preset, SummaryPreset.entries.map { it to t("print.range.$it") }, { preset = it }, Modifier.label(t("print.period")))
    if (preset == SummaryPreset.custom) Box(Modifier.padding(bottom = 12.dp)) { FilterDates(from, to) { a, b -> if (a.isNotEmpty()) from = a; if (b.isNotEmpty()) to = b } }
    Box(Modifier.padding(bottom = 20.dp).ruleBottom()) { SettingRow(t("print.sinceLesson")) { Toggle(sinceLesson, { sinceLesson = it }, t("print.sinceLesson")) } }
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).ruleBottom().padding(bottom = 12.dp)) { Heading(s.title, T.of(30, 37.5).serif); Txt(s.period, T.sm.num.muted, Modifier.padding(top = 6.dp)); s.who?.let { Txt(it, T.sm.muted) } }
    Row(Modifier.fillMaxWidth().padding(bottom = 24.dp).ruleTop().ruleBottom().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
        val figure = @Composable { name: String, value: String, modifier: Modifier -> Column(modifier.padding(vertical = 12.dp)) { Txt(name, T.xs.medium.muted); Txt(value, T.xl2.num) } }
        figure(t("print.sessions"), "${s.sessions}", Modifier.weight(1f)); Box(Modifier.width(1.dp).fillMaxHeight().background(C.border)); figure(t("print.practiceDays"), s.practiced, Modifier.weight(1f))
    }
    val part = @Composable { title: String, content: @Composable ColumnScope.() -> Unit -> Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) { Heading(title, T.xl.serif, Modifier.padding(bottom = 8.dp)); content() } }
    part(t("print.pieces")) {
        if (s.pieces.isEmpty()) return@part Txt(t("print.noPieces"), T.sm.muted)
        val line = @Composable { modifier: Modifier, a: @Composable () -> Unit, b: @Composable ColumnScope.() -> Unit, c: @Composable () -> Unit -> Row(modifier.fillMaxWidth()) { Box(Modifier.weight(0.48f).padding(end = 8.dp)) { a() }; Column(Modifier.weight(0.24f), horizontalAlignment = Alignment.End) { b() }; Box(Modifier.weight(0.28f).padding(start = 12.dp), Alignment.TopEnd) { c() } } }
        val head = T.xs.semibold.muted; line(Modifier.ruleBottom().padding(vertical = 8.dp), { Txt(t("progress.item"), head) }, { Txt(t("progress.bpm"), head) }, { Txt(t("print.sessions"), head) })
        val report = @Composable { modifier: Modifier, r: ReportRow, style: TextStyle, name: @Composable () -> Unit -> line(modifier, name, { Txt(r.top?.label ?: "—", style.num.muted); r.delta?.let { Txt(change(it, i18n), T.of(11, 16.5, color = C.foreground.alpha(0.7f)).copy(textAlign = TextAlign.End)) } }) { Txt(t("history.sessions", "count" to r.count), style.num.muted.copy(textAlign = TextAlign.End)) } }
        s.pieces.forEach { p ->
            report(Modifier.ruleBottom(C.border.alpha(0.6f)).padding(vertical = 6.dp), p.piece, T.sm) { Column { Txt(p.piece.title, T.sm); p.composer?.let { Txt(it, T.sm.muted.italic) } } }
            p.fragments.forEach { f -> report(Modifier.ruleBottom(C.border.alpha(0.4f)).padding(start = 16.dp, top = 4.dp, bottom = 4.dp), f, T.xs) { Txt("↳ ${f.title}", T.xs.muted) } }
        }
    }
    part(t("print.assignments")) { if (s.homework.isEmpty()) Txt(t("print.noAssignments"), T.sm.muted) else Column(Modifier.padding(start = 4.dp), Arrangement.spacedBy(4.dp)) { s.homework.forEach { Txt("• $it", T.sm) } } }
    if (s.notes.isNotEmpty()) part(t("print.notes")) { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { s.notes.forEach { (day, text) -> Row { Txt("$day — ", T.sm.num.muted); Txt(text, T.sm) } } } }
    Txt(s.made, T.xs.muted, Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp))
}
