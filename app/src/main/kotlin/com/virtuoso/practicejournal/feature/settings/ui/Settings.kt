package com.virtuoso.practicejournal.feature.settings.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.BuildConfig
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.ReminderFreq
import com.virtuoso.practicejournal.core.domain.ReminderPreset
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.domain.weekStart
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.CenterDialog
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.FilterDates
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.TimeField
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.ToggleRow
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.ask
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.clearToasts
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.rememberPicker
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.share
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.Sample
import com.virtuoso.practicejournal.data.clearSessionDrafts
import com.virtuoso.practicejournal.data.exportBackup
import com.virtuoso.practicejournal.data.importBackup
import com.virtuoso.practicejournal.data.json
import com.virtuoso.practicejournal.data.loadSample
import com.virtuoso.practicejournal.data.sessionsBetween
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.planning.domain.DEFAULT_SKIP_LEVELS
import com.virtuoso.practicejournal.feature.planning.ui.EditSection
import com.virtuoso.practicejournal.feature.planning.ui.RowButton
import com.virtuoso.practicejournal.feature.planning.ui.SettingRow
import com.virtuoso.practicejournal.feature.planning.ui.SkipFields
import com.virtuoso.practicejournal.feature.planning.ui.WeekdayPicker
import com.virtuoso.practicejournal.feature.practice.ui.AudioNotice
import com.virtuoso.practicejournal.feature.reminders.domain.DEFAULT_ALERT_TIME
import com.virtuoso.practicejournal.feature.reminders.domain.DEFAULT_MISSED_AFTER
import com.virtuoso.practicejournal.feature.reminders.mayNotify
import com.virtuoso.practicejournal.feature.settings.domain.practiceCsv
import com.virtuoso.practicejournal.liveLesson
import com.virtuoso.practicejournal.storage
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(section: String?) = Page {
    val profile = live { profile } ?: return@Page; val nav = LocalNav.current; val context = LocalContext.current; val save = { change: (Profile) -> Profile -> attempt { db.updateProfile(change) }; Unit }; val target = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { if (section != null) { withFrameNanos { }; target.bringIntoView() } }
    val part = @Composable { id: String, title: String, danger: Boolean, content: @Composable ColumnScope.() -> Unit -> Column(Modifier.fillMaxWidth().padding(bottom = 32.dp).then(if (id == section) Modifier.bringIntoViewRequester(target) else Modifier)) { SectionHeader(title, color = if (danger) C.destructive else Color.Unspecified); Column(Modifier.ruleBottom(), content = content) } }
    val switch = @Composable { key: String, on: Boolean, change: Profile.(Boolean) -> Profile -> SettingRow(t(key)) { Toggle(on, { v -> save { it.change(v) } }, t(key)) } }
    val number = @Composable { key: String, value: Int, range: IntRange, change: Profile.(Int) -> Profile -> SettingRow(t(key)) { NumberInput(value, { n -> if (n != null && n in range) save { it.change(n) } }, t(key), Modifier.width(80.dp), max = 2, style = T.control.num) } }
    Column(Modifier.widthIn(max = 720.dp)) {
        PageHeader(t("nav.settings"))
        part("preferences", t("settings.preferences"), false) { Preferences(profile, save, switch, number) }
        part("practice", t("profile.settings"), false) {
            RowButton(t("rhythms.open"), t("rhythms.openHint"), icon = Icons.ChevronRight) { nav.go(Screen.Rhythms) }
            number("profile.lateRecovery", profile.lateRecoveryDays, 0..14) { copy(lateRecoveryDays = it) }; number("profile.carryover", profile.carryoverDays ?: 2, 0..14) { copy(carryoverDays = it) }
            EditSection(t("skip.title"), (profile.skipLevels ?: DEFAULT_SKIP_LEVELS).joinToString(" · ")) { SkipFields(profile, inherit = false) { skip -> save { it.copy(skipLevels = skip.skipLevels, skipWindow = skip.skipWindow, skipRunDays = skip.skipRunDays) } } }
            val pick = @Composable { key: String, value: Int, options: List<Pair<Int, String>>, change: Profile.(Int) -> Profile -> SettingRow(t(key)) { Select(value, options, { v -> save { it.change(v) } }, t(key), Modifier.width(144.dp)) } }
            pick("profile.weekStartsOn", profile.weekStart, (0..6).map { it to t("weekday.$it") }) { copy(weekStartsOn = it) }; pick("profile.countIn", profile.metronomeCountIn ?: 1, (0..2).map { it to if (it == 0) t("profile.countInOff") else t("profile.countInBars", "count" to it) }) { copy(metronomeCountIn = it) }
            switch("profile.graceDay", profile.graceDay) { copy(graceDay = it) }; switch("profile.groupByPhase", profile.groupByPhase) { copy(groupByPhase = it) }; switch("profile.hideHeroQuote", profile.hideHeroQuote == true) { copy(hideHeroQuote = it) }
            switch("practice.subdivisionPulse", profile.metronomeSubdivisionPulse == true) { copy(metronomeSubdivisionPulse = it) }; switch("practice.subdivisionClicks", profile.metronomeSubdivisionClicks == true) { copy(metronomeSubdivisionClicks = it) }
            switch("profile.showSummary", profile.hideSessionSummary != true) { copy(hideSessionSummary = !it) }; switch("profile.structuredTechnique", profile.structuredTechnique == true) { copy(structuredTechnique = it) }
        }
        part("data", t("profile.data"), false) { Data() }
        var samples by remember { mutableStateOf(false) }; var wiping by remember { mutableStateOf(false) }; var about by remember { mutableStateOf(false) }
        part("advanced", t("profile.dev"), false) { RowButton(t("profile.createSampleData"), t("profile.devDesc"), icon = Icons.BookMarked) { samples = true } }
        part("danger", t("profile.wipe"), true) { RowButton(t("profile.wipe"), icon = Icons.Trash, danger = true) { wiping = true } }
        TextLink(t("profile.about"), Icons.Info, style = T.xs.muted) { about = true }
        if (samples) CenterDialog(t("profile.sampleDataChoose"), { samples = false }, footer = { Btn(t("common.cancel"), look = Look.ghost) { samples = false } }) {
            val load = { sample: Sample -> context.ask(t("profile.sampleDataWarning")) { if (attempt(t("profile.sampleFailed")) { db.loadSample(sample) }) { toast(t("toast.sampleDataCreated")); nav.go(Screen.Today()) } } }
            listOf(Sample.piano to "Full", Sample.guitar to "Guitar").forEach { (sample, name) -> Column(Modifier.fillMaxWidth().clip(R4.md).background(C.card).border(1.dp, C.border, R4.md).press { load(sample) }.padding(12.dp)) { Txt(t("profile.sampleDataSet$name"), T.sm.medium); Txt(t("profile.sampleDataSet${name}Desc"), T.xs.muted, Modifier.padding(top = 2.dp)) } }
        }
        if (wiping) WipeSheet { wiping = false }
        if (about) CenterDialog(t("app.name"), { about = false }, footer = { Btn(t("common.close"), look = Look.ghost) { about = false } }) { Txt(t("app.tagline"), T.sm.muted); Txt(t("profile.aboutDescription"), T.sm); Txt("${t("profile.version")} ${BuildConfig.VERSION_NAME}", T.xs.num.muted) }
    }
}

@Composable
private fun ColumnScope.Preferences(profile: Profile, save: ((Profile) -> Profile) -> Unit, switch: @Composable (String, Boolean, Profile.(Boolean) -> Profile) -> Unit, number: @Composable (String, Int, IntRange, Profile.(Int) -> Profile) -> Unit) {
    val context = LocalContext.current; var naming by remember { mutableStateOf(false) }; val columns = if (wide) 3 else 2; val reminding = profile.reminderEnabled != false
    RowButton(t("common.name"), profile.name.orNull() ?: t("common.unnamed")) { naming = true }
    if (naming) {
        var name by remember { mutableStateOf(profile.name.orEmpty()) }; val keep = { if (attempt { db.updateProfile { it.copy(name = name.trim()) } }) { naming = false; toast(t("toast.nameSaved")) } }
        CenterDialog(t("profile.editName"), { naming = false }, footer = { Btn(t("common.cancel"), look = Look.ghost) { naming = false }; Btn(t("common.save"), onClick = keep) }) { Input(name, { name = it }, t("common.name"), placeholder = t("onb.name.ph"), max = 100, autoFocus = true, onSubmit = keep) }
    }
    SettingRow(t("onb.lang")) { Select(i18n.lang, Lang.all.map { it to it.label }, { lang -> save { it.copy(lang = lang) } }, t("onb.lang"), Modifier.width(144.dp)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> if (granted) save { it.copy(reminderEnabled = true) } else toast(t("profile.reminderPermissionDenied")) }
    SettingRow(t("profile.reminderEnabled")) { Toggle(reminding, { on -> if (on && !context.mayNotify) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else save { it.copy(reminderEnabled = on) } }, t("profile.reminderEnabled")) }
    val time = @Composable { key: String, value: String, change: Profile.(String) -> Profile -> SettingRow(t(key)) { TimeField(value, { v -> save { it.change(v) } }, t(key), Modifier.width(128.dp)) } }
    if (reminding) EditSection(t("profile.reminder"), "${profile.reminderTime} · ${t("onb.freq.${profile.reminderFreq}")}", title = t("profile.reminderEnabled")) {
        val freq = profile.reminderFreq; val tone = profile.reminderPreset ?: ReminderPreset.gentle; val workdays = listOf(1, 2, 3, 4, 5); val days = profile.reminderDays.orEmpty()
        time("profile.reminder", profile.reminderTime) { copy(reminderTime = it) }
        Choices(t("profile.reminder"), freq, ReminderFreq.entries.map { Choice(it, t("onb.freq.$it")) }, { f -> save { it.copy(reminderFreq = f, reminderDays = when (f) { ReminderFreq.custom -> days.ifEmpty { workdays }; ReminderFreq.weekdays -> workdays; ReminderFreq.daily -> (0..6).toList() }) } }, columns)
        if (freq == ReminderFreq.custom) WeekdayPicker(days, t("onb.freq.custom")) { day, on -> save { it.copy(reminderDays = (if (on) days + day else days - day).sorted()) } }
        Column(Modifier.ruleTop().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
            Txt(t("profile.reminderMessages"), T.sm.medium); Choices(t("profile.reminderMessages"), tone, ReminderPreset.entries.map { Choice(it, t("profile.reminderPresets.$it.label")) }, { p -> save { it.copy(reminderPreset = p) } }, columns)
            if (tone == ReminderPreset.custom) {
                // Typed here first: a field bound to the saved profile alone would lose fast typing to its writes.
                var title by remember { mutableStateOf(profile.reminderCustomTitle.orEmpty()) }; var body by remember { mutableStateOf(profile.reminderCustomBody.orEmpty()) }
                Input(title, { title = it; save { p -> p.copy(reminderCustomTitle = it) } }, t("profile.reminderCustomTitle.ph"), placeholder = t("profile.reminderCustomTitle.ph")); Input(body, { body = it; save { p -> p.copy(reminderCustomBody = it) } }, t("profile.reminderCustomBody.ph"), placeholder = t("profile.reminderCustomBody.ph"))
            } else Txt(t("profile.reminderPresets.$tone.0"), T.xs.muted)
            ToggleRow(profile.reminderIncludeContext == true, { on -> save { it.copy(reminderIncludeContext = on) } }) { Txt(t("profile.reminderIncludeContext"), T.sm) }
        }
    }
    val series = profile.recurringAlertEnabled == true; val missed = profile.missedAlertEnabled == true
    EditSection(t("alerts.title"), listOfNotNull(t("alerts.recurringEnabled").takeIf { series }, t("alerts.missedEnabled").takeIf { missed }).joinToString(" · ").ifEmpty { "—" }) {
        val days = profile.recurringAlertDays.orEmpty().ifEmpty { (0..6).toList() }; switch("alerts.recurringEnabled", series) { copy(recurringAlertEnabled = it) }
        // The last day stays on: an empty list would mean every day.
        if (series) WeekdayPicker(days, t("alerts.recurringEnabled")) { day, on -> (if (on) days + day else days - day).sorted().let { next -> if (next.isNotEmpty()) save { it.copy(recurringAlertDays = next) } } }
        switch("alerts.missedEnabled", missed) { copy(missedAlertEnabled = it) }; if (missed) number("alerts.missedAfter", profile.missedAlertAfter ?: DEFAULT_MISSED_AFTER, 1..30) { copy(missedAlertAfter = it) }
        if (series || missed) time("alerts.time", profile.alertTime ?: DEFAULT_ALERT_TIME) { copy(alertTime = it) }
    }
}

@Composable
private fun ColumnScope.Data() {
    val context = LocalContext.current; var importing by remember { mutableStateOf(false) }; var from by remember { mutableStateOf("") }; var to by remember { mutableStateOf("") }
    val pick = rememberPicker(t("errors.invalidFile")) { text -> val s = db.importBackup(text); toast(if (s.recordings > 0) t("toast.importedClips", "available" to s.available, "missing" to s.recordings - s.available) else t("toast.imported")) }
    RowButton(t("profile.exportData"), icon = Icons.Download) { if (context.share("virtuoso-${today()}.json", db.exportBackup())) toast(t("toast.exported")) }
    RowButton(t("profile.import"), icon = Icons.Upload) { importing = true }
    EditSection(t("profile.exportCsv"), "${from.ifEmpty { "…" }} – ${to.ifEmpty { "…" }}") {
        FilterDates(from, to) { a, b -> from = a; to = b }; Txt(t("profile.csvHint"), T.xs.muted)
        Btn(t("profile.exportCsv"), Icons.FileSpreadsheet, look = Look.outline) {
            val (sessions, marks) = practiceCsv(db.sessionsBetween(from.orNull(), to.orNull())); if (context.share("practice-sessions-${today()}.csv", sessions) && context.share("practice-marks-${today()}.csv", marks)) toast(t("toast.csvExported"))
        }
    }
    Box(Modifier.fillMaxWidth().ruleTop().padding(vertical = 12.dp)) { AudioNotice() }
    if (importing) ConfirmDialog(t("profile.import"), t("profile.importWarning"), { importing = false }, t("profile.import"), false) { pick() }
}

@Composable
private fun WipeSheet(onClose: () -> Unit) {
    var typed by remember { mutableStateOf("") }
    Sheet(t("profile.wipe"), onClose, t("profile.wipeAudio"), { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn(t("common.cancel"), null, Modifier.weight(1f), Look.ghost, onClick = onClose)
        // Without a profile the app starts over from its first screen.
        Btn(t("common.confirm"), null, Modifier.weight(1f), Look.destructive, enabled = typed == "DELETE") { if (attempt { db.wipe() }) { storage.clearSessionDrafts(); liveLesson.clear(); clearToasts() } }
    } }) { Txt(t("profile.typeDelete"), T.sm.muted); Input(typed, { typed = it }, t("profile.typeDelete")) }
}
