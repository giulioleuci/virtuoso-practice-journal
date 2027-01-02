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
import androidx.compose.runtime.key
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
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.Details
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
import com.virtuoso.practicejournal.core.ui.Tip
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.Typing
import com.virtuoso.practicejournal.core.ui.grown
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.CAPS
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Job
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_ABOUT
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_A_DAY
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_QUICK
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.SUGGESTED
import com.virtuoso.practicejournal.feature.maestro.domain.WAITS
import com.virtuoso.practicejournal.feature.maestro.state.Connecting
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.maestro.state.Stand
import com.virtuoso.practicejournal.feature.planning.ui.RowButton
import kotlinx.coroutines.launch

val LocalMaestro = staticCompositionLocalOf<MaestroModels> { error("No Maestro AI") }

/** Name, connections, limits, what may be sent and what is done without a tap. */
@Composable
fun MaestroScreen() = Page {
    val nav = LocalNav.current; val models = LocalMaestro.current; if (!models.shown) return@Page Missing(t("maestro.off"), t("nav.settings"), Screen.Settings())
    // What waits for the consent, asked the first time something is to be sent to an address, and for which job.
    var wanted by remember { mutableStateOf<Pair<Endpoint, () -> Unit>?>(null) }; val agreed = { to: Connecting -> { then: () -> Unit -> if (to.consent) then() else wanted = to.endpoint to then } }
    val part = @Composable { title: String, tip: String?, content: @Composable () -> Unit -> Column(Modifier.fillMaxWidth().padding(bottom = 32.dp)) { SectionHeader(title) { tip?.let { Tip(title, it) } }; content() } }
    Column(Modifier.widthIn(max = 720.dp)) {
        BackLink(t("common.back")) { nav.back(Screen.Settings()) }; PageHeader(t("maestro.settings", "name" to models.name))
        Txt(t("maestro.external"), T.sm.muted, Modifier.padding(bottom = 24.dp))
        Column(Modifier.padding(bottom = 32.dp)) { Name(models); About(models); RowButton(t("maestro.how"), about = t("maestro.how.hint"), icon = Icons.ChevronRight) { nav.go(Screen.MaestroBehaviour) } }
        part(t("maestro.keys"), t("maestro.keyHint")) {
            // Once a key is in, the first job of that provider asks for the agreement: one that writes before one that only decides.
            Provider.entries.forEach { of -> Key(models, of) { models.ways.map { it.better ?: it.endpoint }.filter { it.provider == of && it.model.isNotEmpty() }.minByOrNull { it.decides }?.let { if (!models.consented(it)) wanted = it to {} } } }
        }
        val job = @Composable { way: Connecting -> part(t("maestro.job.${way.job}"), t("maestro.job.${way.job}.hint")) { Connection(models, way, agreed(way)) { wanted = it to {} } } }
        job(models.main)
        // Nobody has to choose these: they stay folded unless one of them asks for something.
        val others = models.ways.filter { it.job != Job.main && (it.job != Job.quickSpare || models.quick.provider != null) }
        Details(t("maestro.jobs"), Modifier.padding(bottom = 32.dp), startOpen = others.any { it.provider != null && it.stand in AILING }) { Column(Modifier.padding(top = 16.dp)) { others.forEach { job(it) } } }
        part(t("maestro.money"), null) { Money(models) }
        part(t("maestro.use"), null) {
            val used = models.used; val limits = models.limits
            Txt(listOfNotNull(t("maestro.used", "count" to used.all, "all" to limits.all, "automatic" to used.automatic), if (models.recognizes) t("maestro.quick.used", "count" to used.quick, "all" to MOST_QUICK) else null).joinToString("\n"), T.sm.muted, Modifier.padding(bottom = 12.dp))
            SettingRow(t("maestro.aDay")) { NumberInput(limits.all, { n -> if (n != null && n in 1..MOST_A_DAY) models.limit(limits.all(n)) }, t("maestro.aDay"), Modifier.width(80.dp), max = 2, style = T.control.num) }
            SettingRow(t("maestro.automaticAtMost")) { NumberInput(limits.automatic, { n -> if (n != null && n in 0..limits.all) models.limit(limits.automatic(n)) }, t("maestro.automaticAtMost"), Modifier.width(80.dp), max = 2, style = T.control.num) }
            SettingRow(t("maestro.wait"), tip = t("maestro.waitHint")) { NumberInput(limits.wait, { n -> if (n != null && n in WAITS) models.waitFor(n) }, t("maestro.wait"), Modifier.width(80.dp), max = 3, style = T.control.num) }
        }
        part(t("maestro.sends"), SENDS.map { "· ${t("maestro.sent.$it")}" }.joinToString("\n")) {
            SettingRow(t("maestro.notes")) { Toggle(models.notes, models::sendNotes, t("maestro.notes")) }
            Online(models)
            if (models.agreed) RowButton(t("maestro.withdraw"), about = t("maestro.withdrawHint"), icon = Icons.Close, onClick = models::withdraw)
        }
        part(t("maestro.byItself"), t("maestro.byItselfHint")) { ByItself(Automation.today, t("maestro.autoToday")); ByItself(Automation.homework, t("maestro.autoHomework")) }
    }
    wanted?.let { (to, then) -> Consent(to, { wanted = null }) { models.agree(to); wanted = null; then() } }
}
/** How a model stands when there is something to do about it. */
private val AILING = setOf(Stand.key, Stand.quota, Stand.offline, Stand.refused)
/** What may always be sent to the model that writes, and to the one that only decides. */
private val SENDS = listOf("names", "figures", "homework", "about", "lessons", "pages")
private val DECIDED = listOf("names", "homework")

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
    var telling by remember { mutableStateOf(false) }; RowButton(t("maestro.about"), models.about.ifEmpty { null }, tip = t("maestro.aboutHint")) { telling = true }
    if (telling) AboutDialog(models) { telling = false }
}
@Composable
internal fun AboutDialog(models: MaestroModels, close: () -> Unit) {
    var words by remember { mutableStateOf(models.about) }; val keep = { if (models.tellAbout(words)) close() }
    CenterDialog(t("maestro.about"), close, t("maestro.aboutHint"), footer = { SaveRow(close, t("common.save"), true, keep) }) { Input(words, { words = it }, t("maestro.about"), placeholder = t("maestro.about.example"), multiline = true, minHeight = 112.dp, max = MOST_ABOUT, autoFocus = true) }
}

/** A provider's key, typed once for all the jobs it does; the server of one's own has its address too. */
@Composable
private fun Key(models: MaestroModels, of: Provider, saved: () -> Unit) {
    val browser = LocalUriHandler.current; var keying by remember { mutableStateOf(false) }; var addressing by remember { mutableStateOf(false) }
    val name = of.label.ifEmpty { t("maestro.other") }; val own = of == Provider.other; val end = models.keyEnd(of)
    if (own) RowButton("$name · ${t("maestro.address")}", models.address.ifEmpty { t("maestro.none") }) { addressing = true }
    RowButton("$name · ${t("maestro.key")}", end?.let { "••••••••$it" } ?: t(if (own) "maestro.keyOptional" else "maestro.none")) { keying = true }
    if (addressing) OneLine(t("maestro.address"), t("maestro.addressHint"), models.address, "https://", Typing.address, t("maestro.badAddress"), { addressing = false }, models::setAddress)
    if (keying) OneLine("$name · ${t("maestro.key")}", t("maestro.keyKept"), "", "", Typing.password, t("maestro.badKey"), { keying = false }, { key -> models.saveKey(of, key).also { if (it) saved() } }) {
        of.keys?.let { page -> TextLink(t("maestro.getKey"), Icons.ArrowRight) { browser.openUri(page) } }
        if (end != null) Btn(t("maestro.removeKey"), look = Look.ghost) { models.removeKey(of); keying = false }
    }
}

/** One job and its model: only the one that writes cannot be without. */
@Composable
private fun Connection(models: MaestroModels, way: Connecting, agreed: (() -> Unit) -> Unit, ask: (Endpoint) -> Unit) {
    val to = way.endpoint; val scope = rememberCoroutineScope(); var picking by remember { mutableStateOf(false) }; val name = t("maestro.job.${way.job}")
    // The texts cannot be done without: they say how they stand also before there is anything to suggest.
    if (way.provider != null || way.job == Job.main) Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }.padding(bottom = 12.dp), Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Dot(when (way.stand) { Stand.works -> C.success; Stand.connect, Stand.untested -> C.mutedForeground; Stand.quota, Stand.offline -> C.warning; else -> C.destructive }, size = 12.dp); Txt(way.standing, T.sm.medium)
        }
        models.trouble?.takeIf { way.tested(it.first) }?.let { (_, words) -> Txt(words, T.sm.muted) }
        way.lighter?.takeIf { way.stand == Stand.quota }?.let { Txt(t("maestro.lighter", "model" to it), T.xs.muted) }
    }
    val none = if (way.job == Job.main) emptyList() else listOf(NONE to t("maestro.job.${way.job}.none"))
    val options = none + (SUGGESTED to t("maestro.suggested")) + way.providers.map { it.name to it.label.ifEmpty { t("maestro.other") } }
    SettingRow(t("maestro.provider")) { Select(if (way.suggested) SUGGESTED else way.provider?.name ?: NONE, options, { picked -> if (picked == SUGGESTED) way.suggest() else way.choose(Provider.entries.find { it.name == picked }) }, "${t("maestro.provider")}: $name", Modifier.width(216.dp.grown)) }
    way.payable.forEach { of -> val words = t("maestro.paid", "provider" to of.label); SettingRow(words, tip = t("maestro.paid.hint")) { Toggle(way.paid(of), { way.allowPaid(of, it) }, "$words: $name") } }
    if (way.suggested) {
        Txt(way.provider?.let { t("maestro.suggested.now", "model" to "${it.label} · ${to.model}") } ?: t("maestro.suggested.none"), T.sm, Modifier.padding(top = 8.dp))
        way.better?.let { TextLink(t("maestro.suggested.better", "model" to "${it.provider.label} · ${it.model}"), Icons.ArrowRight) { ask(it) } }
    } else if (way.provider != null) RowButton(t("maestro.model"), to.model.ifEmpty { t("maestro.none") }, about = way.aboutModel(to.model)) { picking = true }
    if (way.provider == null) return
    way.cost?.takeIf { to.model.isNotEmpty() }?.let { Txt(it, T.xs.muted, Modifier.padding(top = 4.dp)) }
    FlowRow(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Btn(t("maestro.test"), look = if (way.stand == Stand.works) Look.outline else Look.primary, enabled = way.hasKey && to.model.isNotEmpty() && models.waiting == null, busy = way.busy, label = "${t("maestro.test")}: $name") { agreed(way::test) }
        if (way.busy) Btn(t("common.cancel"), look = Look.outline, onClick = models::cancel)
    }
    Picking(way, picking, { picking = false }) { agreed { scope.launch { way.listModels() } } }
}

/** One value typed in a dialog; `save` answers false for one that cannot be. It is never saved with the page. */
@Composable
private fun OneLine(title: String, hint: String, now: String, sample: String, typing: Typing, wrong: String, onClose: () -> Unit, save: (String) -> Boolean, more: @Composable () -> Unit = {}) {
    var text by remember { mutableStateOf(now) }; var bad by remember { mutableStateOf(false) }; val keep = { if (save(text)) onClose() else bad = true }
    CenterDialog(title, onClose, hint, footer = { SaveRow(onClose, t("common.save"), text.isNotBlank(), keep) }) {
        Input(text, { text = it; bad = false }, title, placeholder = sample, typing = typing, max = 2000, invalid = if (bad) wrong else null, autoFocus = true, onSubmit = keep)
        if (bad) Txt(wrong, T.xs.copy(color = C.destructive), Modifier.semantics { liveRegion = LiveRegionMode.Assertive })
        more()
    }
}

/** The models of the provider once read, and one typed by hand for a server without a list. */
@Composable
private fun Picking(models: Connecting, open: Boolean, onClose: () -> Unit, read: () -> Unit) {
    if (!open) return
    var typed by remember { mutableStateOf(models.endpoint.model) }; val found = models.models; var bad by remember { mutableStateOf(false) }; var listed by remember { mutableStateOf(false) }
    val row = @Composable { model: String -> MenuRow({ if (models.setModel(model)) onClose() }, chosen = model == models.endpoint.model, tick = true) { Column { Txt(model, T.sm); models.aboutModel(model)?.let { Txt(it, T.xs.muted) } } } }
    if (listed && !found.isNullOrEmpty()) return ChoiceSheet(t("maestro.model"), found.map { it to it }, { listed = false }) { model, _ -> row(model) }
    CenterDialog(t("maestro.model"), onClose, footer = { SaveRow(onClose, t("common.save"), typed.isNotBlank()) { if (models.setModel(typed)) onClose() else bad = true } }) {
        if (models.offered.isNotEmpty()) Column { models.offered.forEach { row(it) }; models.aboutCatalog?.let { Txt(it, T.xs.muted, Modifier.padding(8.dp, 6.dp)) } }
        Small(t("maestro.modelId")) { Input(typed, { typed = it; bad = false }, t("maestro.modelId"), typing = Typing.address, max = 200, invalid = if (bad) t("maestro.badModel") else null); if (bad) Txt(t("maestro.badModel"), T.xs.copy(color = C.destructive)) }
        if (models.hasKey) Btn(t(if (models.listing) "maestro.listing" else "maestro.list"), look = Look.outline, enabled = !models.listing) { listed = true; if (found.isNullOrEmpty()) read() }
    }
}

/** What was spent this month, the most to spend, and where the real figures are. */
@Composable
private fun Money(models: MaestroModels) {
    val browser = LocalUriHandler.current
    Txt(models.spentWords, T.sm.medium.copy(color = if (models.nearCap) C.destructive else C.foreground), Modifier.padding(bottom = 4.dp))
    SettingRow(t("maestro.cap")) { NumberInput(models.cap, { n -> if (n != null && n in CAPS) models.limitSpend(n) }, t("maestro.cap"), Modifier.width(96.dp), max = 4, style = T.control.num) }
    Txt(t("maestro.estimates"), T.sm.muted, Modifier.padding(top = 8.dp))
    models.usagePages.forEach { of -> TextLink(t("maestro.usagePage", "provider" to of.label), Icons.ArrowRight) { browser.openUri(of.usage.orEmpty()) } }
}

/** A request that costs enough to be worth a question. Drawn by the shell: it may be asked from any page. */
@Composable
fun CostlyDialog() {
    val models = LocalMaestro.current; val costly = models.costly ?: return
    key(costly) { ConfirmDialog(t("maestro.confirm.title"), models.words(costly), { costly.answer(false) }, t("maestro.confirm.go"), destructive = false) { costly.answer(true); true } }
}
private const val NONE = "none"

/** What is about to be sent, to whom and under whose terms. Nothing leaves before this. */
@Composable
private fun Consent(to: Endpoint, onClose: () -> Unit, onAgree: () -> Unit) {
    var adult by remember { mutableStateOf(false) }; val host = to.host.orEmpty(); val who = to.provider.label.ifEmpty { host }
    Sheet(t("maestro.consent.title", "provider" to who), onClose, footer = { FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) {
        Btn(t("update.notNow"), look = Look.ghost, onClick = onClose); Btn(t("maestro.consent.agree"), enabled = adult, onClick = onAgree)
    } }) {
        Txt(t("maestro.consent.what", "host" to host), T.sm)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { (if (to.decides) DECIDED else SENDS).forEach { Txt("· ${t("maestro.sent.$it")}", T.sm) } }
        if (!to.decides) { Txt(t("maestro.consent.ifAllowed"), T.sm); Txt("· ${t("maestro.sent.notes")}", T.sm); Txt("· ${t("maestro.sent.online")}", T.sm) }
        Txt(t("maestro.consent.never"), T.sm)
        Txt(t("maestro.external"), T.sm.medium)
        Txt(listOfNotNull(t("maestro.consent.terms", "provider" to who), if (to.provider.freeKeys) t("maestro.consent.free") else null).joinToString(" "), T.sm.muted)
        CheckBox(adult, { adult = it }, text = t("maestro.consent.adult"))
    }
}
