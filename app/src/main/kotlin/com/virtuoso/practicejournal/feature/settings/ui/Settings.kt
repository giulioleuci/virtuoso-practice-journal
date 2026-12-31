package com.virtuoso.practicejournal.feature.settings.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.BuildConfig
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.ReminderFreq
import com.virtuoso.practicejournal.core.domain.ThemeMode
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.weekStart
import com.virtuoso.practicejournal.core.domain.weekdayName
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.CenterDialog
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.FilterDates
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.SettingRow
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.TimeField
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.ToggleRow
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.grown
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.paperCard
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.rememberPicker
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.share
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.week
import com.virtuoso.practicejournal.feature.maestro.ui.LocalMaestro
import com.virtuoso.practicejournal.feature.planning.domain.DEFAULT_SKIP_LEVELS
import com.virtuoso.practicejournal.feature.planning.ui.EditSection
import com.virtuoso.practicejournal.feature.planning.ui.RowButton
import com.virtuoso.practicejournal.feature.planning.ui.SkipFields
import com.virtuoso.practicejournal.feature.planning.ui.WeekdayPicker
import com.virtuoso.practicejournal.feature.practice.ui.AudioNotice
import com.virtuoso.practicejournal.feature.reminders.domain.DEFAULT_MISSED_AFTER
import com.virtuoso.practicejournal.feature.reminders.mayNotify
import com.virtuoso.practicejournal.feature.settings.domain.Sample
import com.virtuoso.practicejournal.feature.settings.state.SettingsModels
import com.virtuoso.practicejournal.feature.settings.state.UpdatesModel
import com.virtuoso.practicejournal.feature.widget.addWidget
import com.virtuoso.practicejournal.feature.widget.offersWidgets
import kotlinx.coroutines.launch

val LocalSettings = staticCompositionLocalOf<SettingsModels> { error("No settings models") }

@Composable
fun SettingsScreen(section: String?) = Page {
    val models = LocalSettings.current; val profile = models.profile ?: return@Page; val nav = LocalNav.current; val save = models::change; val target = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { if (section != null) { withFrameNanos { }; target.bringIntoView() } }
    val part = @Composable { id: String, title: String, danger: Boolean, content: @Composable ColumnScope.() -> Unit -> Column(Modifier.fillMaxWidth().padding(bottom = 32.dp).then(if (id == section) Modifier.bringIntoViewRequester(target) else Modifier)) { SectionHeader(title, color = if (danger) C.destructive else Color.Unspecified); Column(Modifier.ruleBottom(), content = content) } }
    val switch = @Composable { key: String, on: Boolean, change: Profile.(Boolean) -> Profile -> SettingRow(t(key)) { Toggle(on, { v -> save { it.change(v) } }, t(key)) } }
    val number = @Composable { key: String, value: Int, range: IntRange, change: Profile.(Int) -> Profile -> SettingRow(t(key)) { NumberInput(value, { n -> if (n != null && n in range) save { it.change(n) } }, t(key), Modifier.width(80.dp), max = 2, style = T.control.num) } }
    Column(Modifier.widthIn(max = 720.dp)) {
        PageHeader(t("nav.settings"))
        part("preferences", t("settings.preferences"), false) { Preferences(profile, save, switch, number) }
        part("practice", t("profile.settings"), false) {
            val context = LocalContext.current; if (context.offersWidgets) RowButton(t("widget.add"), about = t("widget.addHint"), icon = Icons.Plus) { context.addWidget() }
            RowButton(t("rhythms.open"), about = t("rhythms.openHint"), icon = Icons.ChevronRight) { nav.go(Screen.Rhythms) }
            EditSection(t("holidays.title"), "${Holiday.entries.count(profile::isOff)}/${Holiday.entries.size}", description = t("holidays.hint")) { Holiday.entries.forEach { holiday -> switch("holidays.$holiday", profile.isOff(holiday)) { setOff(holiday, it) } } }
            val pick = @Composable { key: String, value: Int, options: List<Pair<Int, String>>, change: Profile.(Int) -> Profile -> SettingRow(t(key)) { Select(value, options, { v -> save { it.change(v) } }, t(key), Modifier.width(144.dp.grown)) } }
            pick("profile.weekStartsOn", profile.weekStart, (0..6).map { it to t("weekday.$it") }) { copy(weekStartsOn = it) }; pick("profile.countIn", profile.metronomeCountIn ?: 1, (0..2).map { it to if (it == 0) t("profile.countInOff") else t("profile.countInBars", "count" to it) }) { copy(metronomeCountIn = it) }
            switch("profile.hideHeroQuote", profile.hideHeroQuote == true) { copy(hideHeroQuote = it) }
            switch("practice.subdivisionPulse", profile.metronomeSubdivisionPulse == true) { copy(metronomeSubdivisionPulse = it) }; switch("practice.subdivisionClicks", profile.metronomeSubdivisionClicks == true) { copy(metronomeSubdivisionClicks = it) }
            switch("profile.metronomeControls", profile.metronomeControls != false) { copy(metronomeControls = it) }
            switch("profile.showSummary", profile.hideSessionSummary != true) { copy(hideSessionSummary = !it) }
            // What changes the counts.
            Details(t("schedule.advanced"), Modifier.ruleTop().padding(vertical = 6.dp), style = T.sm.medium) {
                EditSection(t("skip.title"), (profile.skipLevels ?: DEFAULT_SKIP_LEVELS).joinToString(" · ")) { SkipFields(profile, inherit = false) { skip -> save { it.copy(skipLevels = skip.skipLevels, skipWindow = skip.skipWindow, skipRunDays = skip.skipRunDays) } } }
                switch("profile.graceDay", profile.graceDay) { copy(graceDay = it) }
                number("profile.carryover", profile.carryoverDays ?: 2, 0..14) { copy(carryoverDays = it) }; number("profile.lateRecovery", profile.lateRecoveryDays, 0..14) { copy(lateRecoveryDays = it) }
            }
        }
        part("features", t("features.title"), false) {
            Txt(t("features.hint"), T.xs.muted, Modifier.padding(vertical = 12.dp))
            Feature.entries.forEach { feature -> switch("features.$feature", profile.shows(feature)) { show(feature, it) } }
            val maestro = LocalMaestro.current; if (maestro.shown) RowButton(maestro.name, t("maestro.stand.${maestro.stand}"), icon = Icons.ChevronRight) { nav.go(Screen.Maestro) }
        }
        models.updates?.let { part("updates", t("update.section"), false) { Updates(it) } }
        part("data", t("profile.data"), false) { Data() }
        var samples by remember { mutableStateOf(false) }; var wiping by remember { mutableStateOf(false) }; var about by remember { mutableStateOf(false) }
        part("danger", t("profile.wipe"), true) { RowButton(t("profile.wipe"), icon = Icons.Trash, danger = true) { wiping = true } }
        TextLink(t("profile.about"), Icons.Info, style = T.xs.muted) { about = true }
        // Always in English, for whoever cannot read the language picked by mistake.
        if ((profile.lang.parent ?: profile.lang) != Lang.default) Btn("${Lang.default.flag}  Switch interface to English", null, Modifier.padding(top = 16.dp), Look.outline, label = "Switch interface to English") { save { it.copy(lang = Lang.default) } }
        if (samples) Samples { samples = false }
        if (wiping) WipeSheet { wiping = false }
        if (about) CenterDialog(t("app.name"), { about = false }, footer = { Btn(t("common.close"), look = Look.ghost) { about = false } }) {
            Txt(t("app.tagline"), T.sm.muted); Txt(t("profile.aboutDescription"), T.sm); Txt("${t("profile.version")} ${BuildConfig.VERSION_NAME}", T.xs.num.muted)
            TextLink(t("profile.sampleData"), style = T.xs.muted) { about = false; samples = true }
        }
    }
}

@Composable
private fun Preferences(profile: Profile, save: ((Profile) -> Profile) -> Unit, switch: @Composable (String, Boolean, Profile.(Boolean) -> Profile) -> Unit, number: @Composable (String, Int, IntRange, Profile.(Int) -> Profile) -> Unit) {
    val context = LocalContext.current; val models = LocalSettings.current; var naming by remember { mutableStateOf(false) }; val reminding = profile.reminderEnabled != false
    RowButton(t("common.name"), profile.name.orNull() ?: t("common.unnamed")) { naming = true }
    if (naming) {
        var name by remember { mutableStateOf(profile.name) }; val keep = { if (models.rename(name)) naming = false }
        CenterDialog(t("profile.editName"), { naming = false }, footer = { Btn(t("common.cancel"), look = Look.ghost) { naming = false }; Btn(t("common.save"), onClick = keep) }) { Input(name, { name = it }, t("common.name"), placeholder = t("onb.name.ph"), max = 100, autoFocus = true, onSubmit = keep) }
    }
    SettingRow(t("onb.lang")) { Select(i18n.lang, Lang.all.map { it to it.title }, { lang -> save { it.copy(lang = lang) } }, t("onb.lang"), Modifier.width(216.dp.grown)) }
    SettingRow(t("onb.theme")) { Box(Modifier.width(216.dp.grown)) { ThemeChoice(profile.theme ?: ThemeMode.light) { theme -> save { it.copy(theme = theme) } } } }
    SettingRow(t("widget.theme")) { Box(Modifier.width(216.dp.grown)) { ThemeChoice(profile.widgetTheme ?: ThemeMode.light, t("widget.theme")) { theme -> save { it.copy(widgetTheme = theme) } } } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { models.remind(true, it) }
    SettingRow(t("profile.reminderEnabled")) { Toggle(reminding, { on -> if (on && !context.mayNotify) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else models.remind(on) }, t("profile.reminderEnabled")) }
    if (reminding) EditSection(t("profile.reminder"), "${profile.reminderTime} · ${if (profile.reminderWeek.size == 7) t("onb.freq.daily") else week().filter { it in profile.reminderWeek }.map { weekdayName(it, i18n.lang) }.joinToString()}", title = t("profile.reminderEnabled")) {
        SettingRow(t("profile.reminderTime")) { TimeField(profile.reminderTime, { v -> save { it.copy(reminderTime = v) } }, t("profile.reminderTime"), Modifier.width(128.dp)) }
        DaysPicker(profile.reminderWeek, t("profile.reminderDays")) { next -> save { it.copy(reminderFreq = if (next.size == 7) ReminderFreq.daily else ReminderFreq.custom, reminderDays = next) } }
        val after = profile.missedAlertAfter ?: DEFAULT_MISSED_AFTER; val missed = profile.missedAlertEnabled == true
        Column {
            Txt(t("reminder.when"), T.sm.muted, Modifier.padding(vertical = 8.dp))
            switch("reminder.whenTasks", profile.reminderTasks != false) { copy(reminderTasks = it) }; switch("reminder.whenEmpty", profile.reminderEmptyDays != false) { copy(reminderEmptyDays = it) }
            t("reminder.whenMissed", "count" to after).let { words -> SettingRow(words) { Toggle(missed, { on -> save { it.copy(missedAlertEnabled = on) } }, words) } }
            if (missed) number("reminder.missedAfter", after, 1..30) { copy(missedAlertAfter = it) }
        }
        // Typed here first: a field bound to the saved profile alone would lose fast typing to its writes.
        var title by remember { mutableStateOf(profile.reminderCustomTitle.orEmpty()) }
        Small(t("reminder.text")) { Input(title, { title = it; save { p -> p.copy(reminderCustomTitle = it.orNull()) } }, t("reminder.text"), placeholder = t("profile.reminderBody"), max = 100); Txt(t("reminder.textHint"), T.xs.muted) }
        ToggleRow(profile.reminderIncludeContext == true, { on -> save { it.copy(reminderIncludeContext = on) } }) { Txt(t("profile.reminderIncludeContext"), T.sm) }
    }
}

/** An example journal in place of this one: which, and two questions before. */
@Composable
private fun Samples(onClose: () -> Unit) {
    val models = LocalSettings.current; val nav = LocalNav.current; val context = LocalContext.current; var chosen by remember { mutableStateOf<Sample?>(null) }; var sure by remember { mutableStateOf(false) }
    CenterDialog(t("profile.sampleDataChoose"), onClose, footer = { Btn(t("common.cancel"), look = Look.ghost, onClick = onClose) }) {
        listOf(Sample.piano to "Full", Sample.guitar to "Guitar").forEach { (sample, name) -> Column(Modifier.fillMaxWidth().paperCard().press { chosen = sample }.padding(12.dp)) { Txt(t("profile.sampleDataSet$name"), T.sm.medium); Txt(t("profile.sampleDataSet${name}Desc"), T.xs.muted, Modifier.padding(top = 2.dp)) } }
    }
    chosen?.let { sample ->
        if (!sure) ConfirmDialog(t("profile.sampleDataTitle"), t("profile.sampleDataWarning"), { chosen = null }, t("common.continue"), content = {
            if (!models.isEmpty) Btn(t("profile.backupFirst"), Icons.Download, Modifier.fillMaxWidth(), Look.outline) { models.export(context::share) }
        }) { sure = true; false }
        else ConfirmDialog(t("profile.sampleDataReplace"), t("tasks.cannotBeUndone"), { chosen = null; sure = false }, t("profile.sampleDataReplace")) { models.loadSample(sample).also { if (it) { onClose(); nav.go(Screen.Today()) } } }
    }
}

/** The last day stays on: an empty list would mean every day. */
@Composable
private fun DaysPicker(days: List<Int>, label: String, onChange: (List<Int>) -> Unit) = WeekdayPicker(days, label) { day, on -> (if (on) days + day else days - day).sorted().let { if (it.isNotEmpty()) onChange(it) } }

@Composable
private fun Updates(model: UpdatesModel) {
    val scope = rememberCoroutineScope()
    SettingRow(t("update.atLaunch")) { Toggle(model.atLaunch, { model.atLaunch = it }, t("update.atLaunch")) }
    RowButton(t("update.now"), if (model.checking) t("update.checking") else "${t("profile.version")} ${model.version}", icon = Icons.RefreshCw) { scope.launch { model.check() } }
}
@Composable
private fun Data() {
    val context = LocalContext.current; val models = LocalSettings.current; var importing by remember { mutableStateOf(false) }; var from by remember { mutableStateOf("") }; var to by remember { mutableStateOf("") }
    val pick = rememberPicker(t("errors.invalidFile"), models::import)
    RowButton(t("profile.exportData"), icon = Icons.Download) { models.export(context::share) }
    RowButton(t("profile.import"), icon = Icons.Upload) { importing = true }
    EditSection(t("profile.exportCsv"), if (from.isEmpty() && to.isEmpty()) t("common.all") else listOf(from, to).map { if (it.isEmpty()) "…" else formatDate(it, i18n.lang) }.joinToString(" – ")) {
        FilterDates(from, to) { a, b -> from = a; to = b }; Txt(t("profile.csvHint"), T.xs.muted)
        Btn(t("profile.exportCsv"), Icons.FileSpreadsheet, look = Look.outline) { models.exportCsv(from, to, context::share) }
    }
    Box(Modifier.fillMaxWidth().ruleTop().padding(vertical = 12.dp)) { AudioNotice() }
    if (importing) ConfirmDialog(t("profile.import"), t("profile.importWarning"), { importing = false }, t("profile.import"), false) { pick(); true }
}

@Composable
private fun WipeSheet(onClose: () -> Unit) {
    val models = LocalSettings.current; var typed by remember { mutableStateOf("") }
    Sheet(t("profile.wipe"), onClose, t("profile.wipeAudio"), { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn(t("common.cancel"), null, Modifier.weight(1f), Look.ghost, onClick = onClose)
        Btn(t("common.confirm"), null, Modifier.weight(1f), Look.destructive, enabled = typed == "DELETE", onClick = models::wipe)
    } }) { Txt(t("profile.typeDelete"), T.sm.muted); Input(typed, { typed = it }, t("profile.typeDelete")) }
}
@Composable
fun ThemeChoice(theme: ThemeMode, label: String = t("onb.theme"), onChange: (ThemeMode) -> Unit) = Choices(label, theme, ThemeMode.entries.map { Choice(it, t("theme.$it")) }, onChange, 2, style = T.control.medium.center)
