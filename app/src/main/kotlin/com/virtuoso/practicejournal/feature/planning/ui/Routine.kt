package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.SectionRepetitions
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.WEEK
import com.virtuoso.practicejournal.core.domain.WORKDAYS
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collection as valid
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.moved
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.core.domain.weekdayName
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.DoneBtn
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.MoveButtons
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Overlay
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.SettingRow
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.rememberListState
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.rows
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.core.ui.week
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.planning.domain.MAX_WEEKS
import com.virtuoso.practicejournal.feature.planning.domain.TaskPer
import com.virtuoso.practicejournal.feature.planning.domain.contains
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.joining
import com.virtuoso.practicejournal.feature.planning.domain.per
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.replacing
import com.virtuoso.practicejournal.feature.planning.domain.splitting
import com.virtuoso.practicejournal.feature.planning.domain.with
import com.virtuoso.practicejournal.feature.planning.state.PoolPicker
import com.virtuoso.practicejournal.feature.planning.state.RoutineForm

private const val MAX_PER_DAY = 10

@Composable
fun RoutineScreen(id: Int, event: Int?, subject: Int?, copy: Int?) {
    val nav = LocalNav.current; val models = LocalPlanning.current; val form = remember { models.routine(id, event, subject, copy) }
    RoutineEditor(form) { nav.up(if (event == null) Screen.Plan(PlanTab.routines) else Screen.Event(event)) }
}
/** `saved`: told before going `back`. */
@Composable
fun RoutineEditor(d: RoutineForm, saved: () -> Unit = {}, back: () -> Unit) {
    if (d.missing) return Page { PageHeader(t("routine.editTitle")); Missing(t("tasks.noTasks"), t("nav.plan"), Screen.Plan(PlanTab.routines)) }
    val lang = i18n.lang
    var tried by remember { mutableIntStateOf(0) }; val rows = remember { List(4) { FocusRequester() } }; var evening by remember { mutableStateOf(false) }
    val submit: () -> Unit = {
        if (!d.valid) tried += 1 else if (d.save()) { saved(); back() }
    }
    LaunchedEffect(tried) { if (tried > 0) rows[if (d.noGroups.isNotEmpty()) 0 else if (d.noMaterials.isNotEmpty()) 1 else if (d.noDays.isNotEmpty() || d.isNew) 2 else 3].requestFocus() }
    val leave = rememberPageLeave(d.changed, onBack = back); var newSubject by remember { mutableStateOf<Int?>(null) }; var picking by remember { mutableStateOf(false) }
    Page(bar = { Btn(t("common.cancel"), look = Look.ghost) { leave(back) }; Btn(t(if (d.isNew) "routine.create" else "routine.save"), Icons.Check, onClick = submit) }) {
        PageHeader(t(if (d.isNew) "routine.newTitle" else "routine.editTitle"))
        FormCard {
            Cells(listOf(0, 1), if (wide) 2 else 1, gap = 16.dp) {
                if (it == 0) Small(t("studyRoutine.name")) { Input(d.name, { v -> d.name = v }, t("studyRoutine.name"), placeholder = d.suggestedName, max = 80, onSubmit = submit) }
                else Small(t("common.subject")) {
                    SubjectSelect(d.subjects, d.subjectId, { picked -> if (d.groups.any { g -> g.pool.isNotEmpty() }) newSubject = picked else d.changeSubject(picked!!) }, t("common.subject"))
                }
            }
            fun List<String>.hint() = joinToString(" · ").orNull()
            Column(Modifier.padding(top = 24.dp).ruleBottom()) {
                EditSection(t("routine.groups"), d.groups.joinToString { d.nameOf(it) }.ifEmpty { "—" }, d.noGroups.hint(), Modifier.focusRequester(rows[0])) { GroupsEditor(d) }
                RowButton(t("routine.materials"), t("routine.previewPool", "count" to d.groups.flatMap { it.pool }.distinctBy { it.poolKey }.size), d.noMaterials.hint(), Modifier.focusRequester(rows[1])) { picking = true }
                val amounts = if (d.days.isEmpty()) "—" else "${week().filter { it in d.days }.joinToString { weekdayName(it, lang) }} · ${if (d.uneven.isEmpty()) t("routine.perDayFixed", "n" to d.total(d.days[0])) else t("routine.irregularWeek")}"
                EditSection(t("routine.when"), amounts, d.noDays.hint() ?: t("routine.warningsTitle").takeIf { d.warnings.isNotEmpty() }, Modifier.focusRequester(rows[2])) { WhenEditor(d) { evening = true } }
                EditSection(t("schedule.advanced"), listOfNotNull(t("routine.optionsSummary", "weeks" to d.weeks, "cap" to d.cap), t(d.adaptivity.words), t("tempo.title").takeIf { d.rules.tempo?.enabled == true }).joinToString(" · "), title = t("routine.options")) { OptionsEditor(d) }
                if (!d.isNew) ScopeSection(d.scope, today(), Modifier.focusRequester(rows[3])) { d.scope = it }
            }
            Txt(t("routine.previewMax", "n" to d.most, "weeks" to d.weeks), T.sm.num, Modifier.padding(top = 16.dp)); Txt(t("routine.previewNote"), T.xs.muted, Modifier.padding(top = 4.dp))
            if (tried > 0 && !d.valid) Txt(t("routine.errorsTitle"), T.sm.warning, Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
    if (picking) MaterialsEditor(d) { picking = false }
    newSubject?.let { picked -> ConfirmDialog(t("routine.changeSubject"), t("routine.subjectChangeWarning"), { newSubject = null }, t("routine.changeSubject")) { d.changeSubject(picked); true } }
    if (evening) ConfirmDialog(t("routine.uniformize"), t("routine.uniformizeDesc", "day" to t("weekday.${d.days[0]}")), { evening = false }, t("common.confirm"), false, {
        d.uneven.forEach { Txt("${t("weekday.$it")}: ${d.total(it)} → ${d.total(d.days[0])}", T.sm.num) }
    }) { d.even(); true }
}
private val StudyAdaptivity.words get() = "studyRoutine.adaptivity${name.replaceFirstChar(Char::uppercase)}"

/** The groups, in the order "today" presents them. */
@Composable
private fun GroupsEditor(d: RoutineForm) {
    val lang = i18n.lang
    Txt(t("routine.orderHint"), T.xs.muted)
    if (d.groups.isEmpty()) Txt(t("routine.groupsHint"), T.xs.muted)
    Ruled(d.groups.withIndex().toList(), Modifier.ruleTop().ruleBottom(), id = { it.value.id }) { (i, g) ->
        Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
            t("routine.groupName", "n" to i + 1).let { Input(g.name, { typed -> d.patch(g.copy(name = typed)) }, it, placeholder = it, max = 80) }
            Txt(t("routine.groupCount", "count" to g.pool.size), T.xs.num.muted)
            ImportanceSelect(g.importance, "${t("importance.label")}: ${g.name}") { d.patch(g.copy(importance = it)) }
            val events = if (d.showsEvents) d.choices(g) else emptyList(); val until = d.until(g)
            if (events.isNotEmpty()) Small(t("routine.follow")) { Select(g.eventId, listOf(null to t("routine.followNone")) + events.map { it.id to it.name }, { d.patch(g.copy(eventId = it)) }, "${t("routine.follow")}: ${g.name}") }
            if (until != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                Txt(t("routine.until", "date" to formatDate(until, lang, DateStyle.medium)), T.xs.num.muted); if (!d.showsEvents) Btn(t("routine.removeLimit"), look = Look.ghost, size = Size.sm) { d.patch(g.copy(eventId = null)) }
            }
            Small(t("routine.per")) { Choices("${t("routine.per")}: ${g.name}", g.per, TaskPer.entries.map { Choice(it, t("routine.per.$it")) }, { d.patch(g.per(it)) }, 3) }
            if (g.per == TaskPer.group) Small(t("routine.mergeInto")) {
                Input(g.mergeInto.orEmpty(), { typed -> d.patch(g.copy(mergeInto = typed.takeIf { it.isNotBlank() })) }, "${t("routine.mergeInto")}: ${g.name}", placeholder = g.name, max = 80)
                val others = d.merges(g)
                if (others.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    others.forEach { name -> Btn({ d.patch(g.copy(mergeInto = name)) }, look = Look.outline, size = Size.sm, label = "${t("routine.mergeInto")}: $name") { Txt(name) } }
                }
                Txt(t("routine.mergeIntoHint"), T.xs.muted)
            }
            Small(t("routine.chosen")) { Choices("${t("routine.chosen")}: ${g.name}", g.rotate == true, listOf(Choice(false, t("routine.byDraw")), Choice(true, t("routine.inRotation"))), { d.patch(g.copy(rotate = it.takeIf { on -> on })) }, 2) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                MoveButtons(g.name, i, d.groups.size, Look.outline) { d.move(i, it) }
                Btn(t("routine.clearGroup"), look = Look.ghost, enabled = g.pool.isNotEmpty()) { d.patch(g.copy(pool = emptyList())) }
                Btn({ d.remove(g.id) }, look = Look.ghost) { Ic(Icons.Trash, color = C.destructive); Txt(t("studyRoutine.removeGroup"), LocalTextStyle.current.destructive) }
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn(t("routine.addGroup"), Icons.Plus, look = Look.outline) { d.addGroup() }
        d.followed.forEach { Btn(t("routine.addGroupFrom", "name" to it.name), Icons.Plus, look = Look.outline) { d.addGroup(it.id) } }
    }
}

/** The study days, how many of each group per day, and the days that result. */
@Composable
private fun WhenEditor(d: RoutineForm, onEven: () -> Unit) {
    val lang = i18n.lang; var at by rememberSaveable { mutableIntStateOf(1) }; var single by rememberSaveable { mutableStateOf<String?>(null) }; val today = today(); val only = d.groups.singleOrNull()
    @Composable fun stepper(g: StudyGroup, label: String, value: Int, least: Int, set: (Int) -> Unit) = Stepper(value, least..MAX_PER_DAY, label, t("routine.lessOne", "group" to g.name), t("routine.moreOne", "group" to g.name), set)
    @Composable fun amounts(day: String, count: (String) -> Int, set: (String, Int) -> Unit) = d.groups.forEach { g ->
        Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(d.nameOf(g), T.sm, Modifier.weight(1f)); stepper(g, "${g.name} $day", count(g.id), 0) { set(g.id, it) } }
    }
    WeekdayPicker(d.days, t("routine.studyDays"), d::toggle)
    Btn(t("quick.repeat.weekdays"), look = Look.outline, size = Size.sm) { WEEK.forEach { d.toggle(it, it in WORKDAYS) } }
    Txt(t("routine.dayHint"), T.xs.muted)
    val perDay = d.perDay
    if (perDay != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) { Txt(t("routine.perDay"), T.sm.medium); stepper(only!!, t("routine.perDay"), perDay, 1, d::setPerDay) }
    else if (d.days.isNotEmpty()) {
        if (d.uneven.isEmpty()) Txt(t("routine.perDayFixed", "n" to d.total(d.days[0])), T.sm.num) else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Txt(t("routine.irregularWeek"), T.sm.muted); Column { week().filter { it in d.days }.forEach { Txt("${t("weekday.$it")}: ${d.total(it)}", T.sm.num) } }
            Btn(t("routine.uniformize"), look = Look.outline, size = Size.sm, onClick = onEven)
        }
    }
    Column(Modifier.ruleTop().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
        Heading(t("routine.customizeWeek"), T.xl.serif.semibold)
        Cells(week(), 7, Modifier.selectableGroup().label(t("routine.dayTabs")), 2.dp) { day ->
            val on = day == at; val ink = if (on) C.primary else C.mutedForeground
            Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).ruleBottom(if (on) C.primary else C.border, if (on) 2.dp else 1.dp).selectable(on, role = Role.Tab) { at = day }.padding(vertical = 6.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Txt(weekdayName(day, lang), T.xs.copy(color = ink), shrink = true); Txt(d.total(day).takeIf { it > 0 }?.toString().orEmpty(), T.xs.num.copy(color = ink))
            }
        }
        amounts(t("weekday.$at"), { d.count(at, it) }) { g, n -> d.set(at, g, n) }
        if (d.total(at) == 0) Txt(t("routine.dayRest", "day" to t("weekday.$at")), T.xs.muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Btn(t("routine.copyWeekdays"), Icons.Copy, look = Look.outline, size = Size.sm) { d.copyDay(at, WORKDAYS) }
            Btn(t("routine.copyAll"), look = Look.outline, size = Size.sm) { d.copyDay(at, WEEK) }; Btn(t("routine.rest"), look = Look.outline, size = Size.sm) { d.toggle(at, false) }
        }
    }
    if (d.warnings.isNotEmpty()) Column(Modifier.label(t("routine.warningsTitle")), Arrangement.spacedBy(4.dp)) {
        d.warnings.forEach { w -> Txt(w.day?.let { t("routine.warnDayExceedsPool", "day" to t("weekday.$it"), "group" to w.groupName) } ?: t("routine.warnCapTooLow", "group" to w.groupName), T.xs.warning) }
    }
    if (d.days.isNotEmpty()) {
        val totals = d.totals; val own = d.ownDays
        MonthPreview(totals.filterValues { it > 0 }.keys, maxOf(d.start, today), own.filter { totals[it] == 0 }.toSet(), own, { it in totals && it >= today }) { single = it }
        Txt(t("routine.singleDayHint"), T.xs.muted)
    }
    HolidaysToggle(d.skipHolidays) { d.skipHolidays = it }
    single?.let { date ->
        val day = formatDate(date, lang, DateStyle.weekdayLong).replaceFirstChar(Char::uppercase)
        Sheet(day, { single = null }, t("routine.singleDay"), { DoneBtn { single = null } }) {
            amounts(day, { d.count(date, it) }) { g, n -> d.set(date, g, n) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(t("routine.excludeDay"), look = Look.outline, enabled = d.totals[date] != 0) { d.exclude(date) }
                Btn(t("routine.likeWeek"), look = Look.outline, enabled = date in d.ownDays) { d.likeWeek(date) }
            }
        }
    }
}

/** When and how long the routine generates, how it picks, the tempo rule and the skipped-task notice. */
@Composable
private fun OptionsEditor(d: RoutineForm) {
    @Composable fun number(label: String, value: Int, range: IntRange, set: (Int) -> Unit) = SettingRow(label) { NumberInput(value, { it?.let { n -> set(n.coerceIn(range)) } }, label, Modifier.width(160.dp), max = 2, style = T.control.num) }
    Column(Modifier.ruleBottom()) {
        SettingRow(t("studyRoutine.startDate")) { DateField(d.start, { if (it.isNotEmpty()) d.start = it }, t("studyRoutine.startDate"), Modifier.width(160.dp)) }
        number(t("routine.weeks"), d.weeks, 1..MAX_WEEKS) { d.weeks = it }
        number(t("studyRoutine.repetitionCap"), d.cap, 1..20) { d.cap = it }
        SettingRow(t("studyRoutine.adaptivity"), t("${d.adaptivity.words}Desc")) { Select(d.adaptivity, StudyAdaptivity.entries.map { it to t(it.words) }, { d.adaptivity = it }, t("studyRoutine.adaptivity"), Modifier.width(160.dp)) }
        SettingRow(t("studyRoutine.avoidBackToBack"), t("studyRoutine.avoidBackToBackDesc")) { Toggle(d.apart, { d.apart = it }, t("studyRoutine.avoidBackToBack")) }
    }
    RuleFields(d.rules)
}

// ---------- Materials ----------

private enum class PoolTab(val key: String) { pick("routine.tabPick"), order("routine.tabOrder"), reps("reps.routine") }

/** Which materials feed each group, in what order, and how often each is repeated. It fills the screen, over the page that holds the routine. */
@Composable
private fun MaterialsEditor(d: RoutineForm, onClose: () -> Unit) = Overlay(onClose, solid = true) {
    val group = d.filling; val title = t("routine.materials"); var tab by rememberSaveable { mutableStateOf(PoolTab.pick) }
    val picker = group?.let { remember(it.id) { d.picker(it.id) } }; val asked = picker?.run { listOf(search, kind, collection, selectedOnly) }
    val list = when { group == null -> null; tab == PoolTab.pick -> pool(d, picker!!); tab == PoolTab.order -> poolOrder(d, group); else -> poolRepetitions(d, group) }
    Column(Modifier.align(Alignment.TopCenter).safeDrawingPadding().widthIn(max = 768.dp).fillMaxSize().padding(horizontal = if (wide) 28.dp else 14.dp).semantics { paneTitle = title }) {
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Heading(title, T.xl2.semibold.serif, Modifier.weight(1f)); IconBtn(Icons.Close, t("common.close"), onClick = onClose) }
        LazyColumn(Modifier.weight(1f), rememberListState(group?.id, tab, asked), PaddingValues(bottom = 16.dp)) {
            item { Column(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(16.dp)) {
                if (group == null) return@Column Txt(t("routine.groupsHint"), T.xs.muted)
                if (d.groups.size > 1) Choices(t("routine.assignTo"), group.id, d.groups.map { Choice(it.id, "${d.nameOf(it)}  ${it.pool.size}") }, { d.fill(it) }, 2)
                Tabs(tab, PoolTab.entries.map { it to t(it.key) }, { tab = it }, boxed = true)
            } }
            list?.invoke(this)
        }
        Btn(t("schedule.done"), null, Modifier.fillMaxWidth().padding(vertical = 8.dp), onClick = onClose)
    }
}

@Composable
private fun pool(d: RoutineForm, picker: PoolPicker): LazyListScope.() -> Unit {
    val group = picker.group; val kind = picker.kind; val shown = picker.shown; var open by remember(picker) { mutableStateOf<Int?>(null) }; var chosenSections by remember(picker) { mutableStateOf(false) }
    return {
    item { Column(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
        picker.collection?.let { c ->
            Column(Modifier.ruleBottom().padding(bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
                Btn(t("filters.backToCollections"), look = Look.ghost) { picker.leave(); open = null }
                val entry = StudyPoolEntry(PoolType.collection, c.id); CheckBox(entry in group, { d.pick(listOf(entry), it) }, text = c.name, style = T.sm.medium); Txt(t("filters.collectionSelectionHint"), T.xs.muted)
            }
        }
        @Composable fun name(kind: String) = when (kind) { PoolPicker.ALL -> t("routine.kindAll"); PoolPicker.PROGRAMME -> t("routine.programmeOf", "name" to picker.event?.name); PoolPicker.REPERTOIRE -> t("repertoire.title"); PoolPicker.COLLECTIONS -> t("studyRoutine.collections"); else -> t("library.kind.$kind") }
        FilterPanel(picker.search, { picker.search = it }, t("bulk.searchPlaceholder"), if (kind == PoolPicker.ALL) emptyList() else listOf(ActiveFilter(name(kind)) { picker.kind = PoolPicker.ALL }), picker::clearFilters, shown.size) {
            FilterSelect(t("routine.kindFilter"), kind, picker.kinds.map { it to name(it) }) { picker.kind = it }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SwitchBtn(t("routine.onlySelected"), picker.selectedOnly, Look.outline, onChange = picker::showSelected)
            Btn(t("routine.selectVisible", "n" to shown.size), Icons.CheckSquare, look = Look.outline, enabled = shown.isNotEmpty()) { picker.pickShown(true) }
            Btn(t("routine.clearVisible"), look = Look.outline, enabled = shown.isNotEmpty()) { picker.pickShown(false) }
        }
        if (shown.isEmpty()) if (picker.isEmpty) EmptyState(t("routine.noMaterials"), t("routine.noMaterialsHint")) else Txt(if (picker.selectedOnly) t("routine.noneSelected", "group" to group.name) else t("common.noResults"), T.sm.muted.center, Modifier.fillMaxWidth().padding(vertical = 24.dp))
    } }
    rows(shown, "material", { it.entry.poolKey }) { r ->
    val own = picker.sections(r); val on = own.count { it.second in group }; val expanded = r.item != null && open == r.item.id; val others = picker.others(r); val elsewhere = picker.elsewhere(r)
    Column(Modifier.padding(vertical = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CheckBox(r.entry in group, { d.pick(listOf(r.entry), it) }, Modifier.weight(1f), label = r.title) {
                Column { Txt(r.title, T.sm.medium); Txt(listOfNotNull(r.composer, t(if (r.item == null) "studyRoutine.collections" else "library.kind.${r.item.kind}").takeIf { kind == PoolPicker.ALL }, t("routine.alsoIn", "groups" to others).takeIf { others.isNotEmpty() }, t("routine.elsewhere", "routines" to elsewhere).takeIf { elsewhere.isNotEmpty() }).joinToString(" · "), T.xs.muted) }
            }
            if (r.item == null) Btn({ picker.enter(r.entry.id); open = null }, look = Look.outline, size = Size.sm, label = t("filters.collectionContents", "name" to r.title)) { Ic(Icons.ChevronDown); Txt(t("collection.items")) }
            if (own.isNotEmpty()) t("routine.sectionsCount", "on" to on, "n" to own.size).let { words ->
                val toggle = { open = if (expanded) null else r.item?.id }
                Btn(toggle, Modifier.expandable(expanded, toggle), Look.outline, Size.sm, label = "${r.title}: $words") { Txt(words, LocalTextStyle.current.num); Ic(if (expanded) Icons.ChevronUp else Icons.ChevronDown) }
            }
        }
        if (expanded) Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(R4.md).background(C.secondary.alpha(0.3f)).padding(12.dp)) {
            FlowRow(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
                Btn(t("common.selectAll"), look = Look.ghost, size = Size.sm) { d.pick(own.map { it.second }, true) }; Btn(t("common.removeAll"), look = Look.ghost, size = Size.sm) { d.pick(own.map { it.second }, false) }
                SwitchBtn(t("routine.onlySelected"), chosenSections, Look.ghost, Size.sm) { chosenSections = it }
            }
            Ruled(if (chosenSections) own.filter { it.second in group } else own, Modifier.ruleTop().ruleBottom()) { (s, entry) -> CheckBox(entry in group, { d.pick(listOf(entry), it) }, Modifier.fillMaxWidth().padding(vertical = 4.dp), s.label) }
        }
    }
    }
    }
}
/** A button that stays pressed. */
@Composable
private fun SwitchBtn(text: String, on: Boolean, off: Look, size: Size = Size.normal, onChange: (Boolean) -> Unit) = Btn(text, Icons.Check, Modifier.semantics { selected = on }, if (on) Look.secondary else off, size) { onChange(!on) }

/** The order the group's sections are studied in, and which of them are studied together. */
@Composable
private fun poolOrder(d: RoutineForm, group: StudyGroup): LazyListScope.() -> Unit {
    val names = d.names; val custom = d.order == SubtaskOrder.custom; val pool = d.studied(group)
    val link = @Composable { i: Int, e: StudyPoolEntry ->
        val before = pool.getOrNull(i - 1)
        if (before != null && names.near(before, e)) IconBtn(Icons.Link, t("tasks.joinNextLabel", "a" to names.name(before), "b" to names.name(e)), tint = C.mutedForeground) { d.patch(group.joining(before, e)) }
    }
    val unlink = @Composable { e: StudyPoolEntry -> if (!e.with.isNullOrEmpty()) IconBtn(Icons.Unlink, t("tasks.splitGroupLabel", "label" to names.name(e)), tint = C.mutedForeground) { d.patch(group.splitting(e)) } }
    val words = { e: StudyPoolEntry -> if (e.type == PoolType.segment) names.sections(e) else names.name(e) ?: "—" }
    val none = !(custom && pool.size > 1) && pool.indices.none { names.near(pool.getOrNull(it - 1), pool[it]) || !pool[it].with.isNullOrEmpty() }
    // Sections stand under the name of their piece.
    val runs = if (none) emptyList() else pool.withIndex().fold(mutableListOf<MutableList<IndexedValue<StudyPoolEntry>>>()) { runs, e -> if (runs.isNotEmpty() && names.near(runs.last().last().value, e.value)) runs.last() += e else runs += mutableListOf(e); runs }
    return {
        item { Column(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(12.dp)) { OrderSelect(d.order) { d.order = it }; if (none) Txt(t("routine.orderEmpty"), T.xs.muted) else if (!custom) Txt(t("tasks.joinHint"), T.xs.muted) } }
        items(runs, { it[0].value.poolKey }, { "run" }) { run -> Column(Modifier.fillMaxWidth()) {
            if (run[0].value.type == PoolType.segment) Txt(names.item(run[0].value)?.title ?: "—", T.xs.medium.muted, Modifier.padding(top = 8.dp, bottom = 4.dp))
            if (custom) run.forEach { (i, e) -> key(e.poolKey) {
                Row(Modifier.fillMaxWidth().ruleBottom(), verticalAlignment = Alignment.CenterVertically) {
                    Txt(words(e), T.sm, Modifier.weight(1f).padding(vertical = 8.dp)); unlink(e)
                    // The link keeps its column, so a row without one leaves the place empty.
                    Box(Modifier.size(44.dp)) { link(i, e) }; if (pool.size > 1) MoveButtons(words(e), i, pool.size) { to -> d.patch(group.copy(pool = pool.moved(i, to))) }
                }
            } } else FlowRow(verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                run.forEach { (i, e) -> key(e.poolKey) { Row(verticalAlignment = Alignment.CenterVertically) {
                    link(i, e)
                    Row(Modifier.heightIn(min = 44.dp).clip(R4.full).background(C.card).border(1.dp, C.border, R4.full).padding(start = 12.dp, end = if (e.with.isNullOrEmpty()) 12.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) { Txt(words(e), T.of(13, 19.5).medium, Modifier.weight(1f, false)); unlink(e) }
                } } }
            }
        } }
    }
}
/** Methods and repetitions planned on every task a material draws. */
@Composable
private fun poolRepetitions(d: RoutineForm, group: StudyGroup): LazyListScope.() -> Unit {
    val names = d.names; val methods = d.subject?.practiceModifiers.orEmpty()
    return {
    if (group.pool.isEmpty()) item { Txt(t("routine.noneSelected", "group" to group.name), T.xs.muted) }
    rows(group.pool, "repetitions", { it.poolKey }) { e ->
        val name = names.name(e) ?: return@rows
        val patch = { next: StudyPoolEntry -> d.patch(group.replacing(next)) }
        Details(name + e.methods?.let { "\n${it.joinToString()}" }.orEmpty(), style = T.sm, minHeight = 48.dp) {
            Box(Modifier.padding(bottom = 12.dp)) { MethodsPicker(methods, e.methods) { patch(e.copy(methods = it)) } }
            d.planned(e).forEach { s ->
                if (e.type == PoolType.item && s != null) Txt(s.label, T.sm.medium, Modifier.padding(vertical = 8.dp))
                RepetitionsEditor(e.repetitions?.find { it.segmentId == s?.id }?.repetitions.orEmpty(), methods, s?.noteVal ?: names.item(e)?.noteVal) { rows ->
                    patch(e.copy(repetitions = e.repetitions.orEmpty().filter { it.segmentId != s?.id } + if (rows.isEmpty()) emptyList() else listOf(SectionRepetitions(s?.id, rows))))
                }
            }
        }
    }
    }
}
