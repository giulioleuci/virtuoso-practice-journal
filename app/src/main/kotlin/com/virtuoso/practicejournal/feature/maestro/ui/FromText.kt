package com.virtuoso.practicejournal.feature.maestro.ui

import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.SettingRow
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.library.ui.ItemEditor
import com.virtuoso.practicejournal.feature.maestro.domain.Composed
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_WRITTEN
import com.virtuoso.practicejournal.feature.maestro.domain.Made
import com.virtuoso.practicejournal.feature.maestro.domain.Reach
import com.virtuoso.practicejournal.feature.maestro.state.ComposeModel
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.maestro.state.Said
import com.virtuoso.practicejournal.feature.maestro.state.SuggestionCard
import com.virtuoso.practicejournal.feature.performances.ui.EventEditor
import com.virtuoso.practicejournal.feature.planning.ui.EditSeries
import com.virtuoso.practicejournal.feature.planning.ui.RoutineEditor
import com.virtuoso.practicejournal.feature.planning.ui.TaskEditor

/** The way to the suggestions from a text; not there while Maestro AI is switched off. */
@Composable
fun FromTextButton() {
    val nav = LocalNav.current; if (LocalMaestro.current.shown) IconBtn(Icons.Sparkles, t("maestro.text.title"), tint = C.mutedForeground) { nav.go(Screen.FromText()) }
}

/** The way to a question about something, its name already written; not there while Maestro AI is switched off. */
@Composable
fun AskButton(about: String) {
    val nav = LocalNav.current; val models = LocalMaestro.current; if (models.shown) Btn(t("maestro.ask"), Icons.Sparkles, look = Look.outline, label = t("maestro.askTask", "name" to models.name)) { nav.go(Screen.FromText(text = "$about: ", question = true)) }
}

/** A text, what may be made of it, and what Maestro AI suggests: each thing to save, to change first in its own editor, or to leave out. `given`: words that come from another page or another app. `question`: they are one, and its answer comes first. */
@Composable
fun FromTextScreen(homework: Int?, given: String?, question: Boolean = false) {
    val nav = LocalNav.current; val models = LocalMaestro.current; if (!models.shown) return Page { Missing(t("maestro.off"), t("nav.settings"), Screen.Settings()) }
    val model = remember(homework, question) { models.compose(homework, question) }; if (model.missing) return Page { Missing(t("maestro.text.gone"), t("nav.plan"), Screen.Plan()) }
    // What was made of an earlier text does not stand under a new one.
    val old = rememberSaveable(homework, given) { if (given != null && given != model.result?.text) model.result?.at ?: 0 else 0 }
    var text by rememberSaveable(homework, given) { mutableStateOf(given ?: model.words) }; val result = model.result?.takeIf { it.at != old }; val scope = model.scope
    // With its last suggestion an answer leaves the page, and so do the words it was about; taken back, they come back.
    var asked by rememberSaveable(homework, given) { mutableStateOf(result?.text) }
    LaunchedEffect(result?.at) { if (result == null && asked != null && text == asked) text = model.words else if (result != null && text.isBlank()) text = result.text; asked = result?.text }
    val back = { nav.back(Screen.Plan()) }; val leave = rememberPageLeave(text.isNotBlank() && text != model.words && text != result?.text && !(question && text == given), onBack = back)
    Page(narrow = true) {
        BackLink(t("common.back")) { leave(back) }; PageHeader(t(if (question) "maestro.question" else "maestro.text.title"))
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), Arrangement.spacedBy(20.dp)) {
            val words = t(if (question) "maestro.question.words" else "maestro.text.words"); Txt(t(if (question) "maestro.question.hint" else "maestro.text.hint"), T.sm.muted)
            Small(words) { Input(text, { text = it }, words, placeholder = t(if (question) "maestro.question.example" else "maestro.text.example"), multiline = true, minHeight = 112.dp, max = MOST_WRITTEN) }
            Details(t("maestro.text.options"), startOpen = !question && scope.kinds.isEmpty()) { Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(20.dp)) {
            Small(t("maestro.text.make")) { FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) { model.kinds.forEach { kind -> CheckBox(kind in scope.made, { model.allow(kind, it) }, text = t("maestro.made.$kind")) } } }
            Small(t("maestro.text.reach")) { Choices(t("maestro.text.reach"), scope.reach, Reach.entries.map { Choice(it, t("maestro.reach.$it")) }, model::reach, if (wide) 4 else 2); Txt(t("maestro.reachHint.${scope.reach}"), T.xs.muted) }
            } }
            Online(models)
            if (!question && scope.kinds.isEmpty()) Txt(t("maestro.text.pick"), T.sm.warning)
            if (!models.stand.usable) Btn(t("maestro.connect", "name" to models.name), Icons.Sparkles) { nav.go(Screen.Maestro) }
            else FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Btn(t(if (question) (if (result == null) "maestro.ask" else "maestro.askAgain") else if (result == null) "maestro.text.run" else "maestro.text.again"), Icons.Sparkles, look = if (result == null) Look.primary else Look.outline, enabled = text.isNotBlank() && !model.blocked && !model.busy, busy = model.busy) { model.ask(text) }
                TextLink(t("maestro.settings", "name" to models.name)) { nav.go(Screen.Maestro) }
                if (models.pasts.isNotEmpty()) TextLink(t("maestro.past"), Icons.History) { nav.go(Screen.MaestroPasts) }
            }
            Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(8.dp)) {
                if (model.busy) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(t(if (question) "maestro.question.working" else "maestro.text.working"), T.sm.muted, Modifier.weight(1f)); Btn(t("common.cancel"), look = Look.outline, size = Size.sm, onClick = models::cancel) }
                models.trouble?.takeIf { model.isMine(it.first) && !model.busy }?.let { (_, words) -> Txt(words, T.sm.warning) }
                // How many there are is read aloud when they come, and as each is dealt with.
                if (question && result != null) Answer(result, models)
                if (result != null && (!question || model.cards.isNotEmpty())) SectionHeader(t("maestro.text.found", "count" to model.cards.size)) { if (model.ready.size > 1) Btn(t("maestro.text.all", "count" to model.ready.size), Icons.Check, look = Look.outline, size = Size.sm) { model.save(model.ready) } }
            }
            if (result != null) Column(Modifier.fillMaxWidth()) {
                if (!question) Answer(result, models)
                Ruled(model.cards, pad = 16.dp, id = { it.suggestion.id }) { card -> SuggestionRow(card, model) }
                ReadIn(result); Txt(t("maestro.byAi"), T.xs.muted, Modifier.padding(top = 8.dp))
                if (!model.busy) TextLink(t("maestro.past.clear"), Icons.Check, Modifier.padding(top = 8.dp), onClick = model::clear)
            }
        }
    }
}

/** What was understood of the text, or answered, and by whom. */
@Composable
internal fun Answer(result: Composed, models: MaestroModels) { Txt("${models.moment(result.at)} · ${result.model}", T.xs.num.muted); if (result.reading.isNotEmpty()) Txt(result.reading, T.sm, Modifier.padding(vertical = 8.dp)) }

/** The pages it was looked up in, to open, and the searches Google asks to show as it writes them. */
@Composable
internal fun ReadIn(result: Composed) {
    val browser = LocalUriHandler.current; if (result.pages.isNotEmpty()) Column(Modifier.padding(top = 12.dp)) { Heading(t("maestro.pages"), T.sm.semibold); result.pages.forEach { page -> TextLink(page.title, Icons.Link) { browser.openUri(page.url) } } }
    if (result.searches.isNotEmpty()) key(result.at) { AndroidView({ context -> WebView(context).apply {
        setBackgroundColor(0); webViewClient = object : WebViewClient() { override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean { if (request.url.scheme == "https") browser.openUri("${request.url}"); return true } }
        loadDataWithBaseURL(null, result.searches, "text/html", "utf-8", null)
    } }, Modifier.fillMaxWidth().padding(top = 8.dp)) }
}

/** Whether works may be looked up online: in the settings, and where it makes the most difference. */
@Composable
fun Online(models: MaestroModels) { val words = t("maestro.online"); SettingRow(words, tip = t("maestro.onlineHint")) { Toggle(models.online, models::goOnline, words) } }

@Composable
internal fun SuggestionRow(card: SuggestionCard, model: ComposeModel) = Column(Modifier.fillMaxWidth().semantics { isTraversalGroup = true }, Arrangement.spacedBy(6.dp)) {
    val s = card.suggestion; val nav = LocalNav.current; val can = card.valid && card.waits.isEmpty(); val past = model.past != null; val kind = t(if (s.isChange) "maestro.change.${s.made}" else "maestro.new.${s.made}")
    Txt(kind, if (s.isChange) T.xs.semibold.warning else T.xs.semibold.muted); Txt(card.title, T.sm.semibold)
    card.lines.forEach { Line(it, s.isChange) }
    if (s.why.isNotEmpty()) Txt(s.why, T.sm.muted)
    card.fate?.let { Txt(it, T.xs.medium) }
    if (card.trouble != null) Txt(card.trouble, T.xs.warning) else if (card.waits.isNotEmpty()) Txt(t("maestro.waits", "names" to card.waits.joinToString()), T.xs.warning)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val about = "$kind, ${card.title}"; val save = t(if (card.fate != null) "maestro.past.again" else "common.save"); val edit = t("common.edit"); val no = t("form.discard")
        Btn(save, size = Size.sm, enabled = can, label = "$save: $about") { model.save(listOf(s)) }
        Btn(edit, look = Look.outline, size = Size.sm, enabled = card.editable && card.waits.isEmpty(), label = "$edit: $about") { nav.go(Screen.Suggested(model.homework, s.id, model.question, model.past)) }
        if (!past) Btn(no, look = Look.ghost, size = Size.sm, label = "$no: $about") { model.discard(s) }
    }
}
/** What a change does is said in words, never by a colour or an arrow alone. */
@Composable
private fun Line(line: Said, changes: Boolean) {
    val was = line.was; val now = line.now
    if (!changes) return Txt("${line.label}: $now", T.sm.num)
    if (was != null && now != null) Column { Txt(line.label, T.xs.muted); Txt("${t("maestro.before")}: $was", T.sm.num.muted); Txt("${t("maestro.after")}: $now", T.sm.num.medium) }
    else Column { Txt(line.label, T.xs.muted); Txt(if (now != null) "${t("maestro.added")}: $now" else "${t("maestro.removed")}: $was", T.sm.num.medium) }
}

/** A suggestion in the editor the app has for it, filled in and not saved. */
@Composable
fun SuggestedScreen(homework: Int?, id: Int, question: Boolean = false, past: Long? = null) {
    val nav = LocalNav.current; val models = LocalMaestro.current; val page = if (past != null) Screen.MaestroPast(past) else Screen.FromText(homework, question = question); val model = remember { models.compose(homework, question, past) }; val s = remember { model.find(id) }; val back = { nav.back(page) }
    val gone = @Composable { Page { Missing(t("maestro.stale"), t(if (past != null) "maestro.past" else if (question) "maestro.question" else "maestro.text.title"), page) } }
    if (!models.shown || s == null) return gone()
    when (s.made) {
        Made.item -> remember { model.itemForm(s) }?.let { form -> ItemEditor(form, { model.saved(s, form) }, back) } ?: gone()
        Made.task -> TaskEditor(remember { model.taskForm(s) }, { model.saved(s) }, back)
        Made.series -> if (!s.isChange) TaskEditor(remember { model.taskForm(s) }, { model.saved(s) }, back) else remember { model.seriesForm(s) }?.let { EditSeries(it, { model.saved(s) }, back) } ?: gone()
        Made.routine -> RoutineEditor(remember { model.routineForm(s) }, { model.saved(s) }, back)
        Made.event -> remember { model.eventForm(s) }?.let { EventEditor(it, { model.saved(s) }, back) } ?: gone()
    }
}
