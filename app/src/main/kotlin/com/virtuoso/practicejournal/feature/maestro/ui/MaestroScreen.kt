package com.virtuoso.practicejournal.feature.maestro.ui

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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.MAESTRO_NAME
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.CenterDialog
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.ChoiceSheet
import com.virtuoso.practicejournal.core.ui.Dot
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuRow
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.SettingRow
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.Typing
import com.virtuoso.practicejournal.core.ui.grown
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_ABOUT
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_A_DAY
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.WAITS
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.maestro.state.Stand
import com.virtuoso.practicejournal.feature.maestro.state.Work
import com.virtuoso.practicejournal.feature.planning.ui.RowButton
import kotlinx.coroutines.launch

val LocalMaestro = staticCompositionLocalOf<MaestroModels> { error("No Maestro AI") }

/** Name, connection, limits, what may be sent and what is done without a tap. */
@Composable
fun MaestroScreen() = Page {
    val nav = LocalNav.current; val models = LocalMaestro.current; if (!models.shown) return@Page Missing(t("maestro.off"), t("nav.settings"), Screen.Settings())
    // What waits for the consent, asked the first time something is to be sent to an address.
    var wanted by remember { mutableStateOf<(() -> Unit)?>(null) }; val agreed = { then: () -> Unit -> if (models.consent) then() else wanted = then }
    val part = @Composable { title: String, content: @Composable () -> Unit -> Column(Modifier.fillMaxWidth().padding(bottom = 32.dp)) { SectionHeader(title); content() } }
    Column(Modifier.widthIn(max = 720.dp)) {
        BackLink(t("common.back")) { nav.back(Screen.Settings()) }; PageHeader(models.name)
        Column(Modifier.padding(bottom = 32.dp)) { Name(models); About(models) }
        part(t("maestro.connection")) { Connection(models, agreed) }
        part(t("maestro.use")) {
            val used = models.used; val limits = models.limits
            Txt(t("maestro.used", "count" to used.all, "all" to limits.all, "automatic" to used.automatic), T.sm.muted, Modifier.padding(bottom = 12.dp))
            SettingRow(t("maestro.aDay")) { NumberInput(limits.all, { n -> if (n != null && n in 1..MOST_A_DAY) models.limit(limits.all(n)) }, t("maestro.aDay"), Modifier.width(80.dp), max = 2, style = T.control.num) }
            SettingRow(t("maestro.automaticAtMost")) { NumberInput(limits.automatic, { n -> if (n != null && n in 0..limits.all) models.limit(limits.automatic(n)) }, t("maestro.automaticAtMost"), Modifier.width(80.dp), max = 2, style = T.control.num) }
        }
        part(t("maestro.sends")) {
            Txt("${t("maestro.always")}: ${t("maestro.sent.names")}; ${t("maestro.sent.figures")}; ${t("maestro.sent.homework")}; ${t("maestro.sent.about")}; ${t("maestro.sent.pages")}.", T.sm.muted, Modifier.padding(bottom = 12.dp))
            SettingRow(t("maestro.notes")) { Toggle(models.notes, models::sendNotes, t("maestro.notes")) }
            if (models.consent) RowButton(t("maestro.withdraw"), about = t("maestro.withdrawHint"), icon = Icons.Close) { models.agree(false) }
        }
        part(t("maestro.byItself")) {
            ByItself(Automation.today, t("maestro.autoToday")); ByItself(Automation.homework, t("maestro.autoHomework"))
            Txt(t("maestro.byItselfHint"), T.xs.muted, Modifier.padding(top = 8.dp))
        }
    }
    wanted?.let { then -> Consent(models, { wanted = null }) { models.agree(true); wanted = null; then() } }
}

/** One of the things done without a tap, the same wherever it is offered. */
@Composable
fun ByItself(what: Automation, words: String) { val models = LocalMaestro.current; SettingRow(words, t("maestro.cost.$what")) { Toggle(models.byItself(what), { models.setByItself(what, it) }, words) } }

@Composable
private fun Name(models: MaestroModels) {
    var naming by remember { mutableStateOf(false) }; RowButton(t("common.name"), models.name) { naming = true }
    if (naming) {
        var name by remember { mutableStateOf(models.name) }; val keep = { if (models.rename(name)) naming = false }
        CenterDialog(t("common.name"), { naming = false }, t("maestro.nameHint"), footer = { SaveRow({ naming = false }, t("common.save"), true, keep) }) { Input(name, { name = it }, t("common.name"), placeholder = t("maestro.name"), max = MAESTRO_NAME, autoFocus = true, onSubmit = keep) }
    }
}

/** What fits every answer to who asks. */
@Composable
private fun About(models: MaestroModels) {
    var telling by remember { mutableStateOf(false) }; RowButton(t("maestro.about"), models.about.ifEmpty { null }, about = t("maestro.aboutHint").takeIf { models.about.isEmpty() }) { telling = true }
    if (telling) {
        var words by remember { mutableStateOf(models.about) }; val keep = { if (models.tellAbout(words)) telling = false }
        CenterDialog(t("maestro.about"), { telling = false }, t("maestro.aboutHint"), footer = { SaveRow({ telling = false }, t("common.save"), true, keep) }) { Input(words, { words = it }, t("maestro.about"), placeholder = t("maestro.about.example"), multiline = true, minHeight = 112.dp, max = MOST_ABOUT, autoFocus = true) }
    }
}

@Composable
private fun Connection(models: MaestroModels, agreed: (() -> Unit) -> Unit) {
    val to = models.endpoint; val scope = rememberCoroutineScope(); val browser = LocalUriHandler.current; var keying by remember { mutableStateOf(false) }; var picking by remember { mutableStateOf(false) }; var addressing by remember { mutableStateOf(false) }
    Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(bottom = 12.dp), Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Dot(when (models.stand) { Stand.works -> C.success; Stand.connect, Stand.untested -> C.mutedForeground; Stand.quota, Stand.offline -> C.warning; else -> C.destructive }, size = 12.dp); Txt(models.standing, T.sm.medium)
        }
        models.trouble?.takeIf { it.first.kind == Work.Kind.test }?.let { (_, words) -> Txt(words, T.sm.muted) }
        models.lighter?.takeIf { models.stand == Stand.quota }?.let { Txt(t("maestro.lighter", "model" to it), T.xs.muted) }
    }
    SettingRow(t("maestro.provider")) { Select(to.provider, Provider.entries.map { it to it.label.ifEmpty { t("maestro.other") } }, models::choose, t("maestro.provider"), Modifier.width(216.dp.grown)) }
    if (to.provider == Provider.other) RowButton(t("maestro.address"), to.address.ifEmpty { t("maestro.none") }) { addressing = true }
    RowButton(t("maestro.key"), models.keyEnd?.let { "••••••••$it" } ?: t(if (to.keyless) "maestro.keyOptional" else "maestro.none")) { keying = true }
    RowButton(t("maestro.model"), to.model.ifEmpty { t("maestro.none") }, about = models.aboutModel(to.model)) { picking = true }
    models.aboutCatalog?.let { Txt(it, T.xs.muted) }
    val limits = models.limits
    SettingRow(t("maestro.wait"), t("maestro.waitHint")) { NumberInput(limits.wait, { n -> if (n != null && n in WAITS) models.waitFor(n) }, t("maestro.wait"), Modifier.width(80.dp), max = 3, style = T.control.num) }
    FlowRow(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        val testing = models.waiting?.kind == Work.Kind.test
        Btn(t("maestro.test"), enabled = models.hasKey && to.model.isNotEmpty() && models.waiting == null, busy = testing) { agreed(models::test) }
        if (testing) Btn(t("common.cancel"), look = Look.outline, onClick = models::cancel)
        if (models.keyEnd != null) Btn(t("maestro.removeKey"), look = Look.ghost, onClick = models::removeKey)
        to.provider.keys?.let { page -> TextLink(t("maestro.getKey"), Icons.ArrowRight) { browser.openUri(page) } }
    }
    Txt(t("maestro.keyHint"), T.xs.muted, Modifier.padding(top = 8.dp))
    if (addressing) OneLine(t("maestro.address"), t("maestro.addressHint"), to.address, "https://", Typing.address, t("maestro.badAddress"), { addressing = false }, models::setAddress)
    if (keying) OneLine(t("maestro.key"), t("maestro.keyKept"), "", "", Typing.password, t("maestro.badKey"), { keying = false }) { key -> models.saveKey(key).also { if (it && to.model.isNotEmpty()) agreed {} } }
    if (picking) Models(models, { picking = false }) { agreed { scope.launch { models.listModels() } } }
}

/** One value typed in a dialog; `save` answers false for one that cannot be. It is never saved with the page. */
@Composable
private fun OneLine(title: String, hint: String, now: String, sample: String, typing: Typing, wrong: String, onClose: () -> Unit, save: (String) -> Boolean) {
    var text by remember { mutableStateOf(now) }; var bad by remember { mutableStateOf(false) }; val keep = { if (save(text)) onClose() else bad = true }
    CenterDialog(title, onClose, hint, footer = { SaveRow(onClose, t("common.save"), text.isNotBlank(), keep) }) {
        Input(text, { text = it; bad = false }, title, placeholder = sample, typing = typing, max = 2000, invalid = if (bad) wrong else null, autoFocus = true, onSubmit = keep)
        if (bad) Txt(wrong, T.xs.copy(color = C.destructive), Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
    }
}

/** The models of the provider once read, and one typed by hand for a server without a list. */
@Composable
private fun Models(models: MaestroModels, onClose: () -> Unit, read: () -> Unit) {
    var typed by remember { mutableStateOf(models.endpoint.model) }; val found = models.models; var bad by remember { mutableStateOf(false) }; var listed by remember { mutableStateOf(false) }
    val row = @Composable { model: String -> MenuRow({ if (models.setModel(model)) onClose() }, chosen = model == models.endpoint.model, tick = true) { Column { Txt(model, T.sm); models.aboutModel(model)?.let { Txt(it, T.xs.muted) } } } }
    if (listed && !found.isNullOrEmpty()) return ChoiceSheet(t("maestro.model"), found.map { it to it }, { listed = false }) { model, _ -> row(model) }
    CenterDialog(t("maestro.model"), onClose, footer = { SaveRow(onClose, t("common.save"), typed.isNotBlank()) { if (models.setModel(typed)) onClose() else bad = true } }) {
        if (models.offered.isNotEmpty()) Column { models.offered.forEach { row(it) }; models.aboutCatalog?.let { Txt(it, T.xs.muted, Modifier.padding(8.dp, 6.dp)) } }
        Small(t("maestro.modelId")) { Input(typed, { typed = it; bad = false }, t("maestro.modelId"), typing = Typing.address, max = 200, invalid = if (bad) t("maestro.badModel") else null); if (bad) Txt(t("maestro.badModel"), T.xs.copy(color = C.destructive)) }
        if (models.hasKey) Btn(t(if (models.listing) "maestro.listing" else "maestro.list"), look = Look.outline, enabled = !models.listing) { listed = true; if (found.isNullOrEmpty()) read() }
    }
}

/** What is about to be sent, to whom and under whose terms. Nothing leaves before this. */
@Composable
private fun Consent(models: MaestroModels, onClose: () -> Unit, onAgree: () -> Unit) {
    var adult by remember { mutableStateOf(false) }; val to = models.endpoint; val host = to.host.orEmpty(); val who = to.provider.label.ifEmpty { host }
    Sheet(t("maestro.consent.title", "provider" to who), onClose, footer = { FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) {
        Btn(t("update.notNow"), look = Look.ghost, onClick = onClose); Btn(t("maestro.consent.agree"), enabled = adult, onClick = onAgree)
    } }) {
        Txt(t("maestro.consent.what", "host" to host), T.sm)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { listOf("names", "figures", "homework", "about", "pages").forEach { Txt("· ${t("maestro.sent.$it")}", T.sm) } }
        Txt(t("maestro.consent.ifAllowed"), T.sm); Txt("· ${t("maestro.sent.notes")}", T.sm)
        Txt(t("maestro.consent.never"), T.sm)
        Txt(listOfNotNull(t("maestro.consent.terms", "provider" to who), if (to.provider.freeKeys) t("maestro.consent.free") else null).joinToString(" "), T.sm.muted)
        CheckBox(adult, { adult = it }, text = t("maestro.consent.adult"))
    }
}
