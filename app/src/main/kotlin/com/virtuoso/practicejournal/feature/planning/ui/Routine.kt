package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.SectionRepetitions
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.StudyAdaptivity
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.SubtaskOrder
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collection as valid
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.segment
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoRule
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
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Paged
import com.virtuoso.practicejournal.core.ui.PlanTab
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.ToggleRow
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.WEEK
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.ask
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.rememberSave
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.createRoutine
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.updateRoutine
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.library.ui.moved
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.collectRoutineWarnings
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.poolKey
import com.virtuoso.practicejournal.feature.planning.domain.ref
import java.util.UUID

private const val MAX_PER_DAY = 10

/** A routine as its editor holds it: the draft, what it implies and the ways to change it. */
@Stable
private class RoutineDraft(val initial: StudyRoutine?) {
    var name by mutableStateOf(initial?.name.orEmpty())
    var subjectId by mutableStateOf(initial?.subjectId ?: db.subjects.active().firstOrNull()?.id); private set
    var groups by mutableStateOf(initial?.groups ?: listOf(newGroup(t("routine.groupDaily"))))
    var matrix by mutableStateOf(initial?.matrix.orEmpty())
    var weeks by mutableIntStateOf(initial?.weeksAhead ?: 4)
    private var ownCap by mutableStateOf(initial?.repetitionCap)
    var order by mutableStateOf(initial?.subtaskOrder ?: SubtaskOrder.library)
    var adaptivity by mutableStateOf(initial?.draws ?: StudyAdaptivity.uniform)
    var apart by mutableStateOf(initial?.avoidBackToBack ?: true)
    var start by mutableStateOf(initial?.startDate ?: today())
    var tempo by mutableStateOf(initial?.tempoRule); var tempoValid by mutableStateOf(true)
    var skip by mutableStateOf(SkipChoice(initial?.skipLevels, initial?.skipWindow, initial?.skipRunDays))
    /** From when the edit redraws the days already generated; a new routine has none. */
    var scope by mutableStateOf(ApplyScope())
    private var fillingId by mutableStateOf<String?>(null)
    /** The group that gets the materials picked. */
    val filling get() = groups.find { it.id == fillingId } ?: groups.firstOrNull()

    fun newGroup(name: String) = StudyGroup(UUID.randomUUID().toString(), name)
    fun fill(id: String?) { fillingId = id }
    fun patch(group: StudyGroup) { groups = groups.map { if (it.id == group.id) group else it } }
    fun move(from: Int, to: Int) { fillingId = filling?.id; groups = groups.moved(from, to) }
    fun remove(id: String) { groups = groups.filter { it.id != id }; matrix = matrix.mapValues { it.value - id } }
    fun changeSubject(id: Int) { subjectId = id; groups = groups.map { it.copy(pool = emptyList()) } }
    /** Picks or drops entries of the group being filled. A section dropped from a joined entry splits it and keeps its other sections. */
    fun pick(entries: List<StudyPoolEntry>, on: Boolean) = filling?.let { g ->
        patch(g.copy(pool = if (on) g.pool + entries.filter { !g.has(it) } else g.pool.flatMap { x ->
            if (entries.none { x.holds(it) }) listOf(x) else if (x.with == null) emptyList() else (x.ref.members - entries.filter { it.type == PoolType.segment }.map { it.id }.toSet()).map { StudyPoolEntry(PoolType.segment, it) }
        }))
    }

    // Amounts per day.
    fun count(day: Int, group: String) = matrix["$day"]?.get(group) ?: 0
    fun total(day: Int) = groups.sumOf { count(day, it.id) }
    fun set(day: Int, group: String, n: Int) { matrix = matrix + ("$day" to matrix["$day"].orEmpty() + (group to n)) }
    private fun row(day: Int) = groups.associate { it.id to count(day, it.id) }
    fun copyDay(from: Int, to: List<Int>) { val row = row(from); matrix = matrix + to.map { "$it" to row } }
    val days get() = WEEK.filter { total(it) > 0 }
    val uneven get() = days.filter { row(it) != row(days[0]) }
    /** The one amount of a routine with a single group and equal days. */
    val perDay get() = groups.singleOrNull()?.takeIf { days.isNotEmpty() && uneven.isEmpty() }?.let { count(days[0], it.id) }
    fun toggle(day: Int, on: Boolean) { val n = if (on) perDay ?: 1 else 0; matrix = matrix + ("$day" to groups.associate { it.id to n }) }
    fun setPerDay(n: Int) { val id = groups.single().id; matrix = matrix + days.map { "$it" to mapOf(id to n) } }
    var cap: Int get() = ownCap ?: days.size.coerceIn(1, 20); set(n) { ownCap = n }
    val warnings get() = collectRoutineWarnings(groups, matrix, cap).distinctBy { it.groupName }

    fun nameOf(g: StudyGroup) = g.name.ifBlank { t("routine.groupFallback") }
    // What is missing, by row.
    val noGroups get() = listOfNotNull(t("studyRoutine.errorNoGroups").takeIf { groups.isEmpty() }, t("routine.errorGroupName").takeIf { groups.any { it.name.isBlank() } })
    val noMaterials get() = groups.withIndex().filter { it.value.pool.isEmpty() }.map { (i, g) -> t("routine.errorGroupEmpty", "group" to g.name.ifBlank { t("routine.groupName", "n" to i + 1) }) }
    val noDays get() = listOfNotNull(t("studyRoutine.errorNoDays").takeIf { days.isEmpty() })
    val valid get() = subjectId != null && noGroups.isEmpty() && noMaterials.isEmpty() && noDays.isEmpty() && (initial == null || scope.problem == null) && tempoValid

    fun save(fallback: String) {
        val change = { r: StudyRoutine -> r.copy(
            name = name.trim().ifEmpty { fallback }, subjectId = subjectId!!, groups = groups, matrix = days.associate { "$it" to row(it) }, weeksAhead = weeks, repetitionCap = cap, subtaskOrder = order, adaptivity = adaptivity, avoidBackToBack = apart,
            startDate = start, tempoRule = tempo, skipLevels = skip.skipLevels, skipWindow = skip.skipWindow, skipRunDays = skip.skipRunDays,
        ) }
        if (initial != null) db.updateRoutine(initial.id, scope.range(today()), change) else db.createRoutine(change(StudyRoutine(subjectId = subjectId!!, weeksAhead = weeks, repetitionCap = cap, startDate = start)))
    }
}
/** A section drawn within a joined entry counts as held. */
private fun StudyPoolEntry.holds(e: StudyPoolEntry) = poolKey == e.poolKey || type == PoolType.segment && e.type == PoolType.segment && e.with == null && e.id in ref.members
private fun StudyGroup.has(e: StudyPoolEntry) = pool.any { it.holds(e) }

@Composable
fun RoutineScreen(id: Int) {
    val nav = LocalNav.current; val initial = remember { db.studyRoutines[id]?.takeIf { it.active } }; val back = { nav.up(Screen.Plan(PlanTab.routines)) }
    if (id != 0 && initial == null) return Page { PageHeader(t("routine.editTitle")); EmptyState(t("tasks.noTasks"), action = t("nav.plan"), actionIcon = Icons.ChevronLeft, onAction = back) }
    val d = remember { RoutineDraft(initial) }; val save = rememberSave(); val context = LocalContext.current; val subjects = live { subjects.active() }; val lang = i18n.lang
    var tried by remember { mutableIntStateOf(0) }; val rows = remember { List(4) { FocusRequester() } }; var evening by remember { mutableStateOf(false) }
    val suggested = t("routine.suggestedName", "subject" to subjects.find { it.id == d.subjectId }?.name.orEmpty())
    val submit: () -> Unit = {
        if (!d.valid) tried += 1 else if (save { d.save(suggested) }) { toast(t(if (initial != null) "toast.routineUpdated" else "toast.routineCreated")); back() }
    }
    LaunchedEffect(tried) { if (tried > 0) rows[if (d.noGroups.isNotEmpty()) 0 else if (d.noMaterials.isNotEmpty()) 1 else if (d.noDays.isNotEmpty() || initial == null) 2 else 3].requestFocus() }
    Page(bar = { Btn(t("common.cancel"), look = Look.ghost) { back() }; Btn(t(if (initial != null) "routine.save" else "routine.create"), Icons.Check, onClick = submit) }) {
        PageHeader(t(if (initial != null) "routine.editTitle" else "routine.newTitle"))
        FormCard {
            Cells(listOf(0, 1), if (wide) 2 else 1, gap = 16.dp) {
                if (it == 0) Labeled(t("studyRoutine.name"), Modifier.fillMaxWidth(), T.xs.medium) { Input(d.name, { d.name = it }, t("studyRoutine.name"), placeholder = suggested, max = 80, onSubmit = submit) }
                else Labeled(t("common.subject"), Modifier.fillMaxWidth(), T.xs.medium) {
                    SubjectSelect(subjects, d.subjectId, { picked -> if (d.groups.any { it.pool.isNotEmpty() }) context.ask(t("routine.subjectChangeWarning")) { d.changeSubject(picked!!) } else d.changeSubject(picked!!) }, t("common.subject"))
                }
            }
            fun List<String>.hint() = joinToString(" · ").orNull()
            Column(Modifier.padding(top = 24.dp).ruleBottom()) {
                EditSection(t("routine.groups"), d.groups.joinToString { d.nameOf(it) }.ifEmpty { "—" }, d.noGroups.hint(), Modifier.focusRequester(rows[0])) { GroupsEditor(d) }
                EditSection(t("routine.materials"), t("routine.previewPool", "count" to d.groups.flatMap { it.pool }.distinctBy { it.poolKey }.size), d.noMaterials.hint(), Modifier.focusRequester(rows[1])) { MaterialsEditor(d) }
                val amounts = if (d.days.isEmpty()) "—" else "${d.days.joinToString { weekdayName(it, lang) }} · ${if (d.uneven.isEmpty()) t("routine.perDayFixed", "n" to d.total(d.days[0])) else t("routine.irregularWeek")}"
                EditSection(t("routine.when"), amounts, d.noDays.hint() ?: t("routine.warningsTitle").takeIf { d.warnings.isNotEmpty() }, Modifier.focusRequester(rows[2])) { WhenEditor(d) { evening = true } }
                EditSection(t("schedule.advanced"), listOfNotNull(t("routine.optionsSummary", "weeks" to d.weeks, "cap" to d.cap), t(d.adaptivity.words), t("tempo.title").takeIf { d.tempo?.enabled == true }).joinToString(" · "), title = t("routine.options")) { OptionsEditor(d) }
                if (initial != null) ScopeSection(d.scope, today(), Modifier.focusRequester(rows[3])) { d.scope = it }
            }
            Txt(t("routine.previewMax", "n" to d.days.sumOf(d::total) * d.weeks, "weeks" to d.weeks), T.sm.num, Modifier.padding(top = 16.dp)); Txt(t("routine.previewNote"), T.xs.muted, Modifier.padding(top = 4.dp))
            if (tried > 0 && !d.valid) Txt(t("routine.errorsTitle"), T.sm.warning, Modifier.padding(top = 16.dp).semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
    if (evening) ConfirmDialog(t("routine.uniformize"), t("routine.uniformizeDesc", "day" to t("weekday.${d.days[0]}")), { evening = false }, t("common.confirm"), false, {
        d.uneven.forEach { Txt("${t("weekday.$it")}: ${d.total(it)} → ${d.total(d.days[0])}", T.sm.num) }
    }) { d.copyDay(d.days[0], d.days) }
}
private val StudyAdaptivity.words get() = "studyRoutine.adaptivity${name.replaceFirstChar(Char::uppercase)}"

/** The groups, in the order "today" presents them. */
@Composable
private fun GroupsEditor(d: RoutineDraft) {
    Txt(t("routine.orderHint"), T.xs.muted)
    if (d.groups.isEmpty()) Txt(t("routine.groupsHint"), T.xs.muted)
    Ruled(d.groups.withIndex().toList(), Modifier.ruleTop().ruleBottom()) { (i, g) -> key(g.id) {
        Column(Modifier.padding(vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
            t("routine.groupName", "n" to i + 1).let { Input(g.name, { typed -> d.patch(g.copy(name = typed)) }, it, placeholder = it, max = 80) }
            Txt(t("routine.groupCount", "count" to g.pool.size), T.xs.num.muted)
            ImportanceSelect(g.importance, "${t("importance.label")}: ${g.name}") { d.patch(g.copy(importance = it)) }
            ToggleRow(g.combine == true, { d.patch(g.copy(combine = it)) }) { Txt(t("routine.combineGroup"), T.sm) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                MoveButtons(g.name, i, d.groups.size, Look.outline) { d.move(i, it) }
                Btn(t("routine.clearGroup"), look = Look.ghost, enabled = g.pool.isNotEmpty()) { d.patch(g.copy(pool = emptyList())) }
                Btn({ d.remove(g.id) }, look = Look.ghost) { Ic(Icons.Trash, color = C.destructive); Txt(t("studyRoutine.removeGroup"), LocalTextStyle.current.destructive) }
            }
        }
    } }
    Btn(t("routine.addGroup"), Icons.Plus, look = Look.outline) { d.groups += d.newGroup("") }
}

/** The study days, how many of each group per day, and the days that result. */
@Composable
private fun WhenEditor(d: RoutineDraft, onEven: () -> Unit) {
    val lang = i18n.lang; var at by rememberSaveable { mutableIntStateOf(1) }; val only = d.groups.singleOrNull()
    @Composable fun stepper(g: StudyGroup, label: String, value: Int, least: Int, set: (Int) -> Unit) = Stepper(value, least..MAX_PER_DAY, label, t("routine.lessOne", "group" to g.name), t("routine.moreOne", "group" to g.name), set)
    WeekdayPicker(d.days, t("routine.studyDays"), d::toggle)
    Btn(t("quick.repeat.weekdays"), look = Look.outline, size = Size.sm) { WEEK.forEach { d.toggle(it, it in WORKDAYS) } }
    Txt(t("routine.dayHint"), T.xs.muted)
    val perDay = d.perDay
    if (perDay != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) { Txt(t("routine.perDay"), T.sm.medium); stepper(only!!, t("routine.perDay"), perDay, 1, d::setPerDay) }
    else if (d.days.isNotEmpty()) {
        if (d.uneven.isEmpty()) Txt(t("routine.perDayFixed", "n" to d.total(d.days[0])), T.sm.num) else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Txt(t("routine.irregularWeek"), T.sm.muted); Column { d.days.forEach { Txt("${t("weekday.$it")}: ${d.total(it)}", T.sm.num) } }
            Btn(t("routine.uniformize"), look = Look.outline, size = Size.sm, onClick = onEven)
        }
    }
    Column(Modifier.ruleTop().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
        Heading(t("routine.customizeWeek"), T.xl.serif.semibold)
        Cells(WEEK, 7, Modifier.selectableGroup().label(t("routine.dayTabs")), 2.dp) { day ->
            val on = day == at; val ink = if (on) C.primary else C.mutedForeground
            Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).ruleBottom(if (on) C.primary else C.border, if (on) 2.dp else 1.dp).selectable(on, role = Role.Tab) { at = day }.padding(vertical = 6.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Txt(weekdayName(day, lang), T.xs.copy(color = ink), lines = 1); Txt(d.total(day).takeIf { it > 0 }?.toString().orEmpty(), T.xs.num.copy(color = ink), Modifier.height(16.dp))
            }
        }
        d.groups.forEach { g ->
            Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(d.nameOf(g), T.sm, Modifier.weight(1f)); stepper(g, "${g.name} ${t("weekday.$at")}", d.count(at, g.id), 0) { d.set(at, g.id, it) } }
        }
        if (d.total(at) == 0) Txt(t("routine.dayRest", "day" to t("weekday.$at")), T.xs.muted)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Btn(t("routine.copyWeekdays"), Icons.Copy, look = Look.outline, size = Size.sm) { d.copyDay(at, WORKDAYS) }
            Btn(t("routine.copyAll"), look = Look.outline, size = Size.sm) { d.copyDay(at, WEEK) }; Btn(t("routine.rest"), look = Look.outline, size = Size.sm) { d.toggle(at, false) }
        }
    }
    if (d.warnings.isNotEmpty()) Column(Modifier.label(t("routine.warningsTitle")), Arrangement.spacedBy(4.dp)) {
        d.warnings.forEach { w -> Txt(w.day?.let { t("routine.warnDayExceedsPool", "day" to t("weekday.$it"), "group" to w.groupName) } ?: t("routine.warnCapTooLow", "group" to w.groupName), T.xs.warning) }
    }
    if (d.days.isNotEmpty() && d.start.isNotEmpty()) MonthPreview((0 until d.weeks * 7).map { shiftDay(d.start, it) }.filter { weekday(it) in d.days }.toSet(), d.start)
}

/** When and how long the routine generates, how it picks, the tempo rule and the skipped-task notice. */
@Composable
private fun OptionsEditor(d: RoutineDraft) {
    @Composable fun number(label: String, value: Int, range: IntRange, set: (Int) -> Unit) = SettingRow(label) { NumberInput(value, { it?.let { n -> set(n.coerceIn(range)) } }, label, Modifier.width(160.dp), max = 2, style = T.control.num) }
    Column(Modifier.ruleBottom()) {
        SettingRow(t("studyRoutine.startDate")) { DateField(d.start, { if (it.isNotEmpty()) d.start = it }, t("studyRoutine.startDate"), Modifier.width(160.dp)) }
        number(t("routine.weeks"), d.weeks, 1..48) { d.weeks = it }
        number(t("studyRoutine.repetitionCap"), d.cap, 1..20) { d.cap = it }
        SettingRow(t("studyRoutine.adaptivity"), t("${d.adaptivity.words}Desc")) { Select(d.adaptivity, StudyAdaptivity.entries.map { it to t(it.words) }, { d.adaptivity = it }, t("studyRoutine.adaptivity"), Modifier.width(160.dp)) }
        SettingRow(t("studyRoutine.avoidBackToBack"), t("studyRoutine.avoidBackToBackDesc")) { Toggle(d.apart, { d.apart = it }, t("studyRoutine.avoidBackToBack")) }
    }
    TempoRuleFields(d.tempo, { d.tempoValid = it }) { d.tempo = it }
    SkipFields(d.skip) { d.skip = it }
}

// ---------- Materials ----------

private enum class PoolTab(val key: String) { pick("routine.tabPick"), order("routine.tabOrder"), reps("reps.routine") }

/** Which materials feed each group, in what order, and how often each is repeated. */
@Composable
private fun MaterialsEditor(d: RoutineDraft) {
    val group = d.filling ?: return Txt(t("routine.groupsHint"), T.xs.muted)
    val library = live(d.subjectId) { library.active("{subjectId} = ?", d.subjectId) }; val sections = live { segments.active(order = "{position}, id") }; val collections = live { collections.active() }
    var tab by rememberSaveable { mutableStateOf(PoolTab.pick) }
    if (d.groups.size > 1) Choices(t("routine.assignTo"), group.id, d.groups.map { Choice(it.id, "${d.nameOf(it)}  ${it.pool.size}") }, { d.fill(it) }, 2)
    Tabs(tab, PoolTab.entries.map { it to t(it.key) }, { tab = it }, boxed = true)
    key(group.id) {
        when (tab) { PoolTab.pick -> PoolPicker(d, group, library, sections.groupBy { it.itemId }, collections); PoolTab.order -> PoolOrder(d, group, library, sections, collections); PoolTab.reps -> PoolRepetitions(d, group, library, sections, collections) }
    }
}

private class PoolRow(val entry: StudyPoolEntry, val title: String, val composer: String?, val kind: String, val item: Int?)
@Composable
private fun PoolPicker(d: RoutineDraft, group: StudyGroup, library: List<LibraryItem>, sections: Map<Int, List<Segment>>, collections: List<Collection>) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    var search by remember { mutableStateOf("") }; var kind by remember { mutableStateOf("all") }; var within by remember { mutableStateOf<Int?>(null) }; var open by remember { mutableStateOf<Int?>(null) }
    /** The rows picked when "selected only" was switched on, so that unticking one does not make it vanish under the finger. */
    var pinned by remember { mutableStateOf<Set<String>?>(null) }; var chosenSections by remember { mutableStateOf(false) }
    val links = live { collectionItems.rows(order = "{position}, id") }.groupBy({ it.collectionId }, { it.itemId }); val byId = library.associateBy { it.id }
    val source = if (within == null) library else links[within].orEmpty().mapNotNull { byId[it] }
    fun matches(i: LibraryItem) = matchesSearch(search, i.title, i.composer, i.catalog, *sections[i.id].orEmpty().map { it.label }.toTypedArray())
    val rows = source.filter { matches(it) && (kind == "all" || if (kind == "repertoire") it.inRepertoire == true else it.kind.name == kind) }.map { PoolRow(StudyPoolEntry(PoolType.item, it.id), it.title, it.composer, t("library.kind.${it.kind}"), it.id) } +
        collections.filter { c -> within == null && (kind == "all" || kind == "collection") && (matchesSearch(search, c.name, c.composer) || links[c.id].orEmpty().any { id -> byId[id]?.let(::matches) == true }) }.map { PoolRow(StudyPoolEntry(PoolType.collection, it.id), it.name, it.composer, t("studyRoutine.collections"), null) }
    val shown = pinned?.let { kept -> rows.filter { it.entry.poolKey in kept } } ?: rows
    collections.find { it.id == within }?.let { c ->
        Column(Modifier.ruleBottom().padding(bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
            Btn(t("filters.backToCollections"), look = Look.ghost) { within = null; kind = "collection"; open = null }
            val entry = StudyPoolEntry(PoolType.collection, c.id); CheckBox(group.has(entry), { d.pick(listOf(entry), it) }, text = c.name, style = T.sm.medium); Txt(t("filters.collectionSelectionHint"), T.xs.muted)
        }
    }
    val kinds = listOf("all" to t("routine.kindAll"), "repertoire" to t("repertoire.title")) + LibraryKind.entries.filter { k -> source.any { it.kind == k } }.map { it.name to t("library.kind.$it") } + listOfNotNull(("collection" to t("studyRoutine.collections")).takeIf { within == null && collections.isNotEmpty() })
    FilterPanel(search, { search = it }, t("bulk.searchPlaceholder"), if (kind == "all") emptyList() else listOf(ActiveFilter(kinds.find { it.first == kind }?.second ?: kind) { kind = "all" }), { search = ""; kind = "all" }, shown.size) {
        FilterSelect(t("routine.kindFilter"), kind, kinds) { kind = it }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SwitchBtn(t("routine.onlySelected"), pinned != null, Look.outline) { on -> pinned = if (on) rows.filter { r -> group.has(r.entry) || sections[r.item].orEmpty().any { group.has(StudyPoolEntry(PoolType.segment, it.id)) } }.map { it.entry.poolKey }.toSet() else null }
        Btn(t("routine.selectVisible", "n" to shown.size), Icons.CheckSquare, look = Look.outline, enabled = shown.isNotEmpty()) { d.pick(shown.map { it.entry }, true) }
        Btn(t("routine.clearVisible"), look = Look.outline, enabled = shown.isNotEmpty()) { d.pick(shown.map { it.entry }, false) }
    }
    if (shown.isEmpty()) return@Column if (source.isEmpty() && collections.isEmpty()) EmptyState(t("routine.noMaterials"), t("routine.noMaterialsHint")) else Txt(if (pinned != null) t("routine.noneSelected", "group" to group.name) else t("common.noResults"), T.sm.muted.center, Modifier.fillMaxWidth().padding(vertical = 24.dp))
    Paged(shown, 8, search, kind, within, pinned) { page ->
        Ruled(page, Modifier.ruleTop().ruleBottom()) { r -> key(r.entry.poolKey) {
            val own = sections[r.item].orEmpty().map { it to StudyPoolEntry(PoolType.segment, it.id) }; val on = own.count { group.has(it.second) }; val expanded = r.item != null && open == r.item
            val others = d.groups.filter { it.id != group.id && it.has(r.entry) }.joinToString { d.nameOf(it) }
            Column(Modifier.padding(vertical = 10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CheckBox(group.has(r.entry), { d.pick(listOf(r.entry), it) }, Modifier.weight(1f), label = r.title) {
                        Column { Txt(r.title, T.sm.medium); Txt(listOfNotNull(r.composer, r.kind.takeIf { kind == "all" }, t("routine.alsoIn", "groups" to others).takeIf { others.isNotEmpty() }).joinToString(" · "), T.xs.muted) }
                    }
                    if (r.item == null) Btn({ within = r.entry.id; kind = "all"; search = ""; open = null }, look = Look.outline, size = Size.sm, label = t("filters.collectionContents", "name" to r.title)) { Ic(Icons.ChevronDown); Txt(t("collection.items")) }
                    if (own.isNotEmpty()) t("routine.sectionsCount", "on" to on, "n" to own.size).let { words ->
                        val toggle = { open = if (expanded) null else r.item }
                        Btn(toggle, Modifier.expandable(expanded, toggle), Look.outline, Size.sm, label = "${r.title}: $words") { Txt(words, LocalTextStyle.current.num); Ic(if (expanded) Icons.ChevronUp else Icons.ChevronDown) }
                    }
                }
                if (expanded) Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(R4.md).background(C.secondary.alpha(0.3f)).padding(12.dp)) {
                    FlowRow(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
                        Btn(t("common.selectAll"), look = Look.ghost, size = Size.sm) { d.pick(own.map { it.second }, true) }; Btn(t("common.removeAll"), look = Look.ghost, size = Size.sm) { d.pick(own.map { it.second }, false) }
                        SwitchBtn(t("routine.onlySelected"), chosenSections, Look.ghost, Size.sm) { chosenSections = it }
                    }
                    Paged(if (chosenSections) own.filter { group.has(it.second) } else own, 5, chosenSections) { some -> Ruled(some, Modifier.ruleTop().ruleBottom()) { (s, entry) -> CheckBox(group.has(entry), { d.pick(listOf(entry), it) }, Modifier.fillMaxWidth().padding(vertical = 4.dp), s.label) } }
                }
            }
        } }
    }
}
/** A button that stays pressed. */
@Composable
private fun SwitchBtn(text: String, on: Boolean, off: Look, size: Size = Size.normal, onChange: (Boolean) -> Unit) = Btn(text, Icons.Check, Modifier.semantics { selected = on }, if (on) Look.secondary else off, size) { onChange(!on) }

/** Names of pool entries. */
private class PoolNames(val library: List<LibraryItem>, val sections: List<Segment>, val collections: List<Collection>) {
    fun head(e: StudyPoolEntry) = if (e.type == PoolType.segment) sections.find { it.id == e.id } else null
    fun item(e: StudyPoolEntry) = (if (e.type == PoolType.item) e.id else head(e)?.itemId)?.let { id -> library.find { it.id == id } }
    fun sections(e: StudyPoolEntry) = e.ref.members.joinToString(" + ") { id -> sections.find { it.id == id }?.label ?: "—" }
    /** Null when what it points at is gone. */
    fun name(e: StudyPoolEntry): String? = when (e.type) { PoolType.collection -> collections.find { it.id == e.id }?.name; PoolType.item -> item(e)?.title; PoolType.segment -> item(e)?.let { "${it.title} — ${sections(e)}" } }
}
/** The order the group's sections are studied in, and which of them are studied together. */
@Composable
private fun PoolOrder(d: RoutineDraft, group: StudyGroup, library: List<LibraryItem>, sections: List<Segment>, collections: List<Collection>) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val names = PoolNames(library, sections, collections); val custom = d.order == SubtaskOrder.custom
    // Outside a custom order the list follows the score, so neighbours here are neighbours in the piece.
    val pool = if (custom) group.pool else group.pool.sortedWith(compareBy({ names.head(it)?.itemId ?: 0 }, { names.head(it)?.position ?: 0 }))
    fun near(a: StudyPoolEntry?, b: StudyPoolEntry) = a != null && names.head(a) != null && names.head(a)?.itemId == names.head(b)?.itemId
    fun edit(change: (List<StudyPoolEntry>) -> List<StudyPoolEntry>) = d.patch(group.copy(pool = change(group.pool)))
    // The link joins a section with the one before it, also across a page break.
    val link = @Composable { i: Int, e: StudyPoolEntry ->
        val before = pool.getOrNull(i - 1)
        if (near(before, e)) IconBtn(Icons.Link, t("tasks.joinNextLabel", "a" to names.name(before!!), "b" to names.name(e)), tint = C.mutedForeground) {
            edit { all -> all.mapNotNull { if (it.poolKey == before.poolKey) StudyPoolEntry(PoolType.segment, before.id, (before.ref.members + e.ref.members).drop(1)) else if (it.poolKey == e.poolKey) null else it } }
        }
    }
    val unlink = @Composable { e: StudyPoolEntry -> if (!e.with.isNullOrEmpty()) IconBtn(Icons.Unlink, t("tasks.splitGroupLabel", "label" to names.name(e)), tint = C.mutedForeground) { edit { all -> all.flatMap { if (it.poolKey == e.poolKey) e.ref.members.map { id -> StudyPoolEntry(PoolType.segment, id) } else listOf(it) } } } }
    val words = { e: StudyPoolEntry -> if (e.type == PoolType.segment) names.sections(e) else names.name(e) ?: "—" }
    OrderSelect(d.order) { d.order = it }
    if (!(custom && pool.size > 1) && pool.indices.none { near(pool.getOrNull(it - 1), pool[it]) || !pool[it].with.isNullOrEmpty() }) return@Column Txt(t("routine.orderEmpty"), T.xs.muted)
    if (!custom) Txt(t("tasks.joinHint"), T.xs.muted)
    Paged(pool.withIndex().toList(), 12) { page ->
        // Sections stand under the name of their piece.
        val runs = page.fold(mutableListOf<MutableList<IndexedValue<StudyPoolEntry>>>()) { runs, e -> if (runs.isNotEmpty() && near(runs.last().last().value, e.value)) runs.last() += e else runs += mutableListOf(e); runs }
        Column(if (custom) Modifier.fillMaxWidth().border(1.dp, C.border, R4.md).padding(horizontal = 12.dp) else Modifier.fillMaxWidth()) {
            runs.forEach { run ->
                if (run[0].value.type == PoolType.segment) Txt(names.item(run[0].value)?.title ?: "—", T.xs.medium.muted, Modifier.padding(top = 8.dp, bottom = 4.dp))
                if (custom) run.forEach { (i, e) -> key(e.poolKey) {
                    Row(Modifier.fillMaxWidth().ruleBottom(), verticalAlignment = Alignment.CenterVertically) {
                        Txt(words(e), T.sm, Modifier.weight(1f).padding(vertical = 8.dp)); unlink(e)
                        // The link keeps its column, so a row without one leaves the place empty.
                        Box(Modifier.size(44.dp)) { link(i, e) }; if (pool.size > 1) MoveButtons(words(e), i, pool.size) { to -> edit { it.moved(i, to) } }
                    }
                } } else FlowRow(verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    run.forEach { (i, e) -> key(e.poolKey) { Row(verticalAlignment = Alignment.CenterVertically) {
                        link(i, e)
                        Row(Modifier.heightIn(min = 44.dp).clip(R4.full).background(C.card).border(1.dp, C.border, R4.full).padding(start = 12.dp, end = if (e.with.isNullOrEmpty()) 12.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) { Txt(words(e), T.of(13, 19.5).medium, Modifier.weight(1f, false)); unlink(e) }
                    } } }
                }
            }
        }
    }
}
/** Methods and repetitions planned on every task a material draws. */
@Composable
private fun PoolRepetitions(d: RoutineDraft, group: StudyGroup, library: List<LibraryItem>, sections: List<Segment>, collections: List<Collection>) {
    val names = PoolNames(library, sections, collections); val methods = live(d.subjectId) { subjects[d.subjectId]?.practiceModifiers }.orEmpty()
    if (group.pool.isEmpty()) return Txt(t("routine.noneSelected", "group" to group.name), T.xs.muted)
    Ruled(group.pool, Modifier.ruleTop().ruleBottom()) { e -> key(e.poolKey) {
        val name = names.name(e) ?: return@Ruled
        val patch = { next: StudyPoolEntry -> d.patch(group.copy(pool = group.pool.map { if (it.poolKey == e.poolKey) next else it })) }
        val own = if (e.type == PoolType.item) sections.filter { it.itemId == e.id } else listOfNotNull(names.head(e))
        Details(name + e.methods?.let { "\n${it.joinToString()}" }.orEmpty(), style = T.sm, minHeight = 48.dp) {
            Box(Modifier.padding(bottom = 12.dp)) { MethodsPicker(methods, e.methods) { patch(e.copy(methods = it)) } }
            own.ifEmpty { listOf(null) }.forEach { s ->
                if (e.type == PoolType.item && s != null) Txt(s.label, T.sm.medium, Modifier.padding(vertical = 8.dp))
                RepetitionsEditor(e.repetitions?.find { it.segmentId == s?.id }?.repetitions.orEmpty(), methods, s?.noteVal ?: names.item(e)?.noteVal) { rows ->
                    patch(e.copy(repetitions = e.repetitions.orEmpty().filter { it.segmentId != s?.id } + if (rows.isEmpty()) emptyList() else listOf(SectionRepetitions(s?.id, rows))))
                }
            }
        }
    } }
}
