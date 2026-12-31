package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.RecurrenceKind
import com.virtuoso.practicejournal.core.domain.SkipChoice
import com.virtuoso.practicejournal.core.domain.SkipSettings
import com.virtuoso.practicejournal.core.domain.StepKind
import com.virtuoso.practicejournal.core.domain.TaskRecurrence
import com.virtuoso.practicejournal.core.domain.TempoDecrease
import com.virtuoso.practicejournal.core.domain.TempoIncreaseBase
import com.virtuoso.practicejournal.core.domain.TempoProgressionRule
import com.virtuoso.practicejournal.core.domain.TempoStep
import com.virtuoso.practicejournal.core.domain.WORKDAYS
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.monthStart
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.domain.tempoRule
import com.virtuoso.practicejournal.core.domain.weekKey
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.core.domain.weekdayName
import com.virtuoso.practicejournal.core.domain.with
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.DoneBtn
import com.virtuoso.practicejournal.core.ui.Dot
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.SettingRow
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.ToggleRow
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.Typing
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.field
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.part
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.core.ui.week
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.lessons.ui.LocalLessons
import com.virtuoso.practicejournal.feature.planning.domain.ApplyMode
import com.virtuoso.practicejournal.feature.planning.domain.ApplyScope
import com.virtuoso.practicejournal.feature.planning.domain.EndMode
import com.virtuoso.practicejournal.feature.planning.domain.RecurrenceState
import com.virtuoso.practicejournal.feature.planning.domain.changedTo
import com.virtuoso.practicejournal.feature.planning.domain.days
import com.virtuoso.practicejournal.feature.planning.domain.expandTaskRecurrence
import com.virtuoso.practicejournal.feature.planning.domain.last
import com.virtuoso.practicejournal.feature.planning.state.Rules

// ---------- Rows of an editor ----------

/** A tappable row: what it sets over what is set now, or without a `summary` one line saying what it does, which `about` explains. */
@Composable
fun RowButton(label: String, summary: String? = null, hint: String? = null, modifier: Modifier = Modifier, icon: Char = Icons.Pencil, danger: Boolean = false, dot: Color? = null, about: String? = null, onClick: () -> Unit) =
    Row(modifier.fillMaxWidth().ruleTop().press(onClick = onClick).heightIn(min = 56.dp).padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Txt(label, if (summary != null) T.xs.medium.muted else if (danger) T.sm.medium.destructive else T.sm.medium)
            summary?.let { Row(Modifier.padding(top = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { if (dot != null) Dot(dot, size = 12.dp); Txt(it, T.sm.medium) } }
            about?.let { Txt(it, T.xs.muted, Modifier.padding(top = 2.dp)) }
            hint?.let { Txt(it, T.xs.warning, Modifier.padding(top = 4.dp)) }
        }
        Box(Modifier.size(44.dp).clip(R4.md).background(C.background).border(1.dp, if (danger) C.destructive.alpha(0.4f) else C.input, R4.md), Alignment.Center) { Ic(icon, color = if (danger) C.destructive else C.foreground) }
    }
/** A row and the sheet it opens. The sheet holds the controls for that one job and edits the page's draft live, so "done" only closes it. `asked`: opens it too, each time it grows. */
@Composable
fun EditSection(label: String, summary: String, hint: String? = null, modifier: Modifier = Modifier, title: String = label, description: String? = null, dot: Color? = null, asked: Int = 0, content: @Composable ColumnScope.() -> Unit) {
    var open by remember { mutableStateOf(false) }; LaunchedEffect(asked) { if (asked > 0) open = true }
    RowButton(label, summary, hint, modifier, dot = dot) { open = true }
    if (open) Sheet(title, { open = false }, description, { DoneBtn { open = false } }, content = content)
}

// ---------- Days ----------

/** The month of `key`, as a title. */
@Composable
fun monthTitle(key: String) = formatDate(key, i18n.lang, DateStyle.monthYear).replaceFirstChar(Char::uppercase)

/** One month with the days that get an activity marked. `out`: days excluded; `own`: days with amounts of their own; `open`: the days that can be tapped. */
@Composable
fun MonthPreview(dates: Set<String>, anchor: String, out: Set<String>, own: Set<String> = emptySet(), open: (String) -> Boolean, onDay: (String) -> Unit) = Column(Modifier.fillMaxWidth().label(t("schedule.monthPreview"))) {
    var offset by remember(anchor) { mutableIntStateOf(0) }
    val first = monthStart(anchor, offset); val next = monthStart(anchor, offset + 1); val lang = i18n.lang; val start = week()[0]
    val days = generateSequence(weekKey(first, start)) { shiftDay(it, 7) }.takeWhile { it < next }.flatMap { week -> (0..6).map { shiftDay(week, it) } }.toList()
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconBtn(Icons.ChevronLeft, t("schedule.prevMonth")) { offset-- }
        Txt(monthTitle(first), T.sm.medium, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        IconBtn(Icons.ChevronRight, t("schedule.nextMonth")) { offset++ }
    }
    Cells(days.take(7), 7, Modifier.padding(bottom = 8.dp).clearAndSetSemantics { }, 4.dp) { Txt(weekdayName(weekday(it), lang).take(2), T.xs.muted.center, Modifier.fillMaxWidth()) }
    Cells(days, 7, gap = 4.dp) { key ->
        val on = key in dates; val taps = open(key); val ink = if (on) C.onPrimary else C.foreground
        val words = listOfNotNull(formatDate(key, lang, DateStyle.weekdayLong), if (key in out) t("schedule.excluded") else if (key in own) t("schedule.changed") else null).joinToString()
        Box(Modifier.align(Alignment.Center).size(36.dp).graphicsLayer { alpha = if (key in first..<next) 1f else 0.3f }.clip(R4.full).background(if (on) C.primary else Color.Transparent)
            .then(if (key == today() && !on) Modifier.border(1.dp, C.primary, R4.full) else Modifier).then(if (taps) Modifier.press { onDay(key) } else Modifier).then(if (on || taps) Modifier.label(words) else Modifier), Alignment.Center) {
            Txt("${day(key).dayOfMonth}", T.xs.num.center.copy(color = ink).struck(key in out))
            if (key in own && key !in out) Dot(ink, size = 4.dp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp))
        }
    }
}
/** Whether the days off of the settings get nothing. */
@Composable
fun HolidaysToggle(on: Boolean, onChange: (Boolean) -> Unit) = ToggleRow(on, onChange) { Txt(t("schedule.skipHolidays"), T.sm.medium); Txt(t("schedule.skipHolidaysHint"), T.xs.muted) }
/** Minus, value, plus. */
@Composable
fun Stepper(value: Int, range: IntRange, label: String, less: String = t("schedule.less"), more: String = t("schedule.more"), onChange: (Int) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
    IconBtn(Icons.Minus, less, look = Look.outline, enabled = value > range.first) { onChange(value - 1) }
    Txt("$value", T.sm.num.center, Modifier.widthIn(min = 36.dp).semantics { contentDescription = "$label: $value"; liveRegion = LiveRegionMode.Polite })
    IconBtn(Icons.Plus, more, look = Look.outline, enabled = value < range.last) { onChange(value + 1) }
}
/** Seven toggles (0 = Sunday). */
@Composable
fun WeekdayPicker(days: Collection<Int>, label: String, onToggle: (Int, Boolean) -> Unit) = i18n.lang.let { lang ->
    Cells(week(), 7, Modifier.label(label), 4.dp) { day ->
        val on = day in days
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(R4.md).background(if (on) C.primary else C.background).border(1.dp, if (on) C.primary else C.input, R4.md).toggleable(on, role = Role.Checkbox) { onToggle(day, it) }.label(weekdayName(day, lang, true)), Alignment.Center) {
            Txt(weekdayName(day, lang), T.xs.medium.center.copy(color = if (on) C.onPrimary else C.mutedForeground), shrink = true)
        }
    }
}

// ---------- Repeating ----------

/** "every 2 days · until 30/06/2026" for a series; weekday series leave their days to the caller. */
@Composable
fun recurrenceSummary(rec: TaskRecurrence): String = listOfNotNull(
    if (rec.kind == RecurrenceKind.weekdays) null else t("recurrence.summaryEvery", "count" to (rec.everyXDays ?: 1)),
    (rec.finished ?: rec.endDate)?.let { t("recurrence.summaryUntil", "date" to formatDate(it, i18n.lang)) } ?: rec.occurrences?.let { t("recurrence.summaryOccurrences", "count" to it) },
    t("recurrence.summaryOnce").takeIf { rec.once != null && rec.finished == null },
).joinToString(" · ")

private enum class Pattern(val key: String) { none("recurrence.none"), daily("quick.repeat.daily"), weekdays("quick.repeat.weekdays"), days("recurrence.specificDays"), interval("recurrence.interval") }
private val RecurrenceState.pattern get() = when {
    !enabled -> Pattern.none
    kind == RecurrenceKind.interval -> if (everyX == 1) Pattern.daily else Pattern.interval
    days.toSet() == WORKDAYS.toSet() -> Pattern.weekdays
    else -> Pattern.days
}
/** The "repeat" row of a task: presets, weekdays, end and the days that result, each of which can be left out. `saved`: what the series being edited goes by until now. */
@Composable
fun RecurrenceSection(state: RecurrenceState, nextLesson: String?, saved: TaskRecurrence? = null, asked: Int = 0, onChange: (RecurrenceState) -> Unit) {
    val models = LocalPlanning.current; val today = today()
    val rec = state.build(nextLesson)?.let { saved?.changedTo(it, today, models::isOff) ?: it }; val weekly = state.kind == RecurrenceKind.weekdays
    val since = rec?.takeIf { saved != null && it.startDate.isNotEmpty() }?.let { formatDate(it.startDate, i18n.lang) }
    val summary = if (rec == null) t("recurrence.none") else listOfNotNull(
        week().filter { it in state.days }.map { weekdayName(it, i18n.lang) }.joinToString().takeIf { weekly }, since?.let { t("tasks.fromDate", "date" to it) }, recurrenceSummary(rec),
    ).filter { it.isNotEmpty() }.joinToString(" · ")
    EditSection(t(if (saved == null) "recurrence.repeat" else "routine.when"), summary, state.errors(nextLesson, i18n).firstOrNull(), description = if (saved == null) t("recurrence.scheduleDesc") else "${t("recurrence.fromTomorrow")} ${t("scope.kept")}", asked = asked) {
        // Once begun it cannot begin on another day: the days gone by are written.
        if (saved != null) SettingRow(t("studyRoutine.startDate")) {
            if (saved.startDate > today) DateField(state.startDate, { if (it.isNotEmpty()) onChange(state.copy(startDate = it)) }, t("studyRoutine.startDate"), Modifier.width(160.dp), min = today) else Txt(since.orEmpty(), T.sm.num)
        }
        Txt(t("recurrence.pattern"), T.xs.medium.muted)
        Choices(t("recurrence.pattern"), state.pattern, Pattern.entries.filter { saved == null || it != Pattern.none }.map { Choice(it, t(it.key)) }, { picked ->
            onChange(when (picked) {
                Pattern.none -> state.copy(enabled = false)
                Pattern.daily -> state.copy(enabled = true, kind = RecurrenceKind.interval, everyX = 1)
                Pattern.interval -> state.copy(enabled = true, kind = RecurrenceKind.interval, everyX = maxOf(2, state.everyX))
                Pattern.weekdays -> state.copy(enabled = true, kind = RecurrenceKind.weekdays, days = WORKDAYS)
                Pattern.days -> state.copy(enabled = true, kind = RecurrenceKind.weekdays, days = state.days.takeIf { weekly && it.isNotEmpty() } ?: listOf(weekday(state.startDate)))
            })
        }, 2)
        if (rec == null) return@EditSection
        if (weekly) WeekdayPicker(state.days, t("routine.studyDays")) { day, on -> onChange(state.copy(days = if (on) state.days + day else state.days - day)) }
        else FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Txt(t("recurrence.every"), T.sm.medium); Stepper(state.everyX, 1..60, t("recurrence.every")) { onChange(state.copy(everyX = it)) }; Txt(t("recurrence.daysWord"), T.sm.muted)
        }
        Txt(t("recurrence.ends"), T.xs.medium.muted)
        Choices(t("recurrence.ends"), state.endMode, listOfNotNull(
            Choice(EndMode.never, t("recurrence.endSchoolYear")),
            Choice(EndMode.nextLesson, t("recurrence.untilNextLesson") + (nextLesson?.let { " (${formatDate(it, i18n.lang)})" } ?: " ${t("recurrence.untilNextLessonNone")}"), enabled = nextLesson != null).takeIf { saved == null && LocalLessons.current.shown },
            Choice(EndMode.date, t("recurrence.onADate")), Choice(EndMode.count, t("recurrence.afterNOccurrences")),
        ), { onChange(state.copy(endMode = it)) }, 2)
        if (state.endMode == EndMode.date) Labeled(t("recurrence.onADate")) { DateField(state.endDate, { onChange(state.copy(endDate = it)) }, t("recurrence.onADate"), min = state.startDate.ifEmpty { null }) }
        if (state.endMode == EndMode.count) FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Txt(t("recurrence.afterNOccurrences"), T.sm.medium); Stepper(state.occurrences, 1..200, t("recurrence.afterNOccurrences")) { onChange(state.copy(occurrences = it)) }
        }
        ToggleRow(state.once, { onChange(state.copy(once = it)) }) { Txt(t("recurrence.once"), T.sm.medium); Txt(t("recurrence.onceHint"), T.xs.muted) }
        fun days(rule: TaskRecurrence) = if (state.startDate.isEmpty()) emptySet() else expandTaskRecurrence(rule, models::isOff).toSet()
        val all = remember(rec) { days(rec) }; val out = remember(rec) { days(rec.copy(excluded = null, occurrences = null)).intersect(state.excluded.toSet()) }
        val from = maxOf(state.startDate, today); val to = if (state.startDate.isEmpty()) "" else rec.last
        MonthPreview(all, if (saved == null) state.startDate.ifEmpty { today } else from, out, state.included.toSet(), { it in from..to }) {
            onChange(when (it) {
                in state.included -> state.copy(included = state.included - it)
                in out -> state.copy(excluded = state.excluded - it)
                in all -> state.copy(excluded = state.excluded + it)
                else -> state.copy(included = state.included + it, excluded = state.excluded - it)
            })
        }
        Txt(t("recurrence.excludeHint"), T.xs.muted)
        HolidaysToggle(state.skipHolidays) { onChange(state.copy(skipHolidays = it)) }
    }
}

/** "From when does this edit apply", for a routine or a series. `day`: the day being edited. */
@Composable
fun ScopeSection(scope: ApplyScope, day: String, modifier: Modifier = Modifier, modes: List<ApplyMode> = ApplyMode.entries, onChange: (ApplyScope) -> Unit) {
    @Composable fun show(date: String) = formatDate(date, i18n.lang, DateStyle.medium)
    val range = scope.range(day)
    val reach = if (range.to == null) t("scope.rangeFrom", "from" to show(range.from)) else if (range.to == range.from) t("scope.rangeOnly", "day" to show(range.from)) else t("scope.rangeBetween", "from" to show(range.from), "to" to show(range.to))
    EditSection(t("scope.label"), "${t("scope.${scope.mode}")} · $reach", scope.problem?.let { t("scope.$it") }, modifier, description = t("scope.day", "day" to show(day))) {
        Choices(t("scope.label"), scope.mode, modes.map { Choice(it, t("scope.$it")) }, { onChange(scope.copy(mode = it, from = if (it == ApplyMode.custom) scope.from ?: range.from else scope.from)) }, 2)
        Txt(reach, T.sm.medium)
        if (scope.mode == ApplyMode.custom) {
            Labeled(t("scope.from")) { DateField(scope.from.orEmpty(), { onChange(scope.copy(from = it.orNull())) }, t("scope.from"), min = today()) }
            Labeled(t("scope.to")) { DateField(scope.to.orEmpty(), { onChange(scope.copy(to = it.orNull())) }, t("scope.to"), min = scope.from ?: today()) }
        }
        Txt(t("scope.kept"), T.xs.muted)
    }
}

/** A day: today, tomorrow or another. */
@Composable
fun DayField(date: String, label: String, onChange: (String) -> Unit) = Labeled(label) {
    val today = today(); val tomorrow = shiftDay(today, 1); var other by remember { mutableStateOf(date != today && date != tomorrow) }
    Choices(label, date.takeIf { !other }, listOf(Choice(today, t("common.today")), Choice(tomorrow, t("quick.tomorrow")), Choice(null, t("quick.pickDate"))), { day: String? -> other = day == null; day?.let(onChange) }, 3)
    if (other) DateField(date, onChange, label)
}

// ---------- Rules of a series or a routine ----------

@Composable
fun RuleFields(rules: Rules) { TempoRuleFields(rules.tempo, { rules.valid = it }) { rules.tempo = it }; SkipFields(rules.skip) { rules.skip = it } }

/** Whether it has thresholds of its own, in place of the ones of the settings. */
val SkipSettings.isSet get() = skipLevels != null || skipWindow != null || skipRunDays != null

/** The skipped-task notice: three thresholds in a row, and the look-back of the soft "sometimes skipped" one. `inherit`: nothing set means "as in the settings". */
@Composable
fun SkipFields(value: SkipSettings, inherit: Boolean = true, onChange: (SkipChoice) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    val base = LocalPlanning.current.skipDefaults
    val shown = SkipChoice(value.skipLevels ?: base.skipLevels, value.skipWindow ?: base.skipWindow, value.skipRunDays ?: base.skipRunDays)
    val on = !inherit || value.isSet
    if (inherit) ToggleRow(on, { onChange(if (it) base else SkipChoice()) }) { Txt(t("skip.title"), T.sm.medium); Txt(t("skip.hintSeries"), T.xs.muted) }
    else Column { Txt(t("skip.title"), T.sm.medium); Txt(t("skip.hint"), T.xs.muted) }
    if (!on) return@Column
    Cells(shown.skipLevels!!.withIndex().toList(), 3, gap = 12.dp) { (i, n) ->
        Labeled(t("skip.level", "n" to i + 1), style = T.sm) { NumberInput(n, { typed -> if (typed != null && typed >= 1) onChange(shown.copy(skipLevels = shown.skipLevels.with(i, typed))) }, t("skip.level", "n" to i + 1), max = 3) }
    }
    Labeled(t("skip.runDays"), style = T.sm) { NumberInput(shown.skipRunDays, { if (it in 1..365) onChange(shown.copy(skipRunDays = it)) }, t("skip.runDays"), Modifier.width(112.dp), max = 3); Txt(t("skip.runDaysHint"), T.xs.muted) }
    Labeled(t("skip.window"), style = T.sm) { NumberInput(shown.skipWindow, { if (it in 0..99) onChange(shown.copy(skipWindow = it)) }, t("skip.window"), Modifier.width(112.dp), max = 2); Txt(t("skip.windowHint"), T.xs.muted) }
}

/** The tempo rule as typed, decimals with a point: a field may be empty or wrong while it is being written. */
private data class RuleDraft(
    val successes: String, val window: String, val confidence: String, val relaxation: String, val up: StepDraft, val base: TempoIncreaseBase,
    val decrease: Boolean, val failures: String, val down: StepDraft, val release: Boolean,
) {
    constructor(r: TempoProgressionRule?) : this(
        "${r?.successes ?: 3}", r?.window?.toString().orEmpty(), "${r?.minConfidence ?: 4}", r?.minRelaxation?.toString().orEmpty(), StepDraft(r?.increase ?: TempoStep(StepKind.fixed, 2.0)), r?.increase?.base ?: TempoIncreaseBase.gap,
        r?.decrease != null, "${r?.decrease?.failures ?: 2}", StepDraft(r?.decrease?.step ?: TempoStep(StepKind.percent, 5.0)), r?.releaseClick == true,
    )
    /** The rule, or null while something is missing or out of range. */
    val rule: TempoProgressionRule? get() {
        fun optional(typed: String) = if (typed.isEmpty()) null else typed.toIntOrNull() ?: 0
        return TempoProgressionRule(
            true, true.takeIf { release }, successes.toIntOrNull() ?: 0, optional(window), confidence.toIntOrNull() ?: 0, optional(relaxation),
            up.step.let { if (it.kind == StepKind.percent) it.copy(base = base) else it }, if (decrease) TempoDecrease(failures.toIntOrNull() ?: 0, down.step) else null,
        ).takeIf { problems { tempoRule(it) }.isEmpty() }
    }
}
private data class StepDraft(val kind: StepKind, val value: String, val note: NoteVal) {
    constructor(s: TempoStep) : this(s.kind, decimal(s.value, Lang.default), s.noteVal ?: NoteVal.quarter)
    val step get() = TempoStep(kind, value.toDoubleOrNull() ?: 0.0, note.takeIf { kind == StepKind.fixed })
}
/** The tempo progression of a series or a routine. `onChange` gets every complete rule, `onValid` whether what is typed is one. */
@Composable
private fun TempoRuleFields(value: TempoProgressionRule?, onValid: (Boolean) -> Unit, onChange: (TempoProgressionRule?) -> Unit) = Column(Modifier.fillMaxWidth().ruleTop().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
    var on by remember { mutableStateOf(value?.enabled == true) }; var draft by remember { mutableStateOf(RuleDraft(value)) }
    val change = { next: RuleDraft -> draft = next; next.rule?.let(onChange); onValid(next.rule != null) }
    // A sheet closed on an unfinished rule keeps the last complete one.
    DisposableEffect(Unit) { onDispose { onValid(true) } }
    val field = @Composable { key: String, typed: String, decimal: Boolean, set: (String) -> Unit ->
        Labeled(t("tempo.$key"), Modifier.fillMaxWidth(), T.sm) { Input(typed, set, t("tempo.$key"), typing = if (decimal) Typing.decimal else Typing.number, max = 6) }
    }
    val step = @Composable { key: String, s: StepDraft, set: (StepDraft) -> Unit ->
        val percent = s.kind == StepKind.percent
        Cells(listOfNotNull("kind", "value", "base".takeIf { percent && key == "increase" }, "note".takeIf { !percent }), if (wide) 2 else 1, gap = 12.dp) { part ->
            when (part) {
                "kind" -> Labeled(t("tempo.${key}Kind"), Modifier.fillMaxWidth(), T.sm) { Select(s.kind, StepKind.entries.map { it to t("tempo.$it") }, { set(s.copy(kind = it)) }, t("tempo.${key}Kind")) }
                "value" -> field("${key}Value", s.value, percent) { set(s.copy(value = it)) }
                "base" -> Labeled(t("tempo.increaseBase"), Modifier.fillMaxWidth(), T.sm) { Select(draft.base, TempoIncreaseBase.entries.map { it to t("tempo.base.$it") }, { change(draft.copy(base = it)) }, t("tempo.increaseBase")) }
                else -> Labeled(t("tempo.${key}Note"), Modifier.fillMaxWidth(), T.sm) { Select(s.note, NoteVal.entries.map { it to t("note.${it.key}") }, { set(s.copy(note = it)) }, t("tempo.${key}Note")) }
            }
        }
    }
    ToggleRow(on, { on = it; if (it) change(draft) else { onChange(value?.copy(enabled = false)); onValid(true) } }) { Txt(t("tempo.title"), T.lg.serif.semibold) }
    if (!on) return@Column
    Cells(listOf(0, 1, 2, 3), if (wide) 2 else 1, gap = 12.dp) {
        when (it) {
            0 -> field("successes", draft.successes, false) { v -> change(draft.copy(successes = v)) }
            1 -> field("window", draft.window, false) { v -> change(draft.copy(window = v)) }
            2 -> field("confidence", draft.confidence, false) { v -> change(draft.copy(confidence = v)) }
            else -> field("relaxation", draft.relaxation, false) { v -> change(draft.copy(relaxation = v)) }
        }
    }
    Txt(t("tempo.relaxationHint"), T.sm.muted)
    if (draft.window.isEmpty()) Txt(t("tempo.consecutive"), T.sm.muted)
    Heading(t("tempo.increase"), T.base.serif.medium); step("increase", draft.up) { change(draft.copy(up = it)) }
    ToggleRow(draft.decrease, { change(draft.copy(decrease = it)) }) { Txt(t("tempo.decrease")) }
    if (draft.decrease) { field("failures", draft.failures, false) { change(draft.copy(failures = it)) }; step("decrease", draft.down) { change(draft.copy(down = it)) } }
    ToggleRow(draft.release, { change(draft.copy(release = it)) }) { Txt(t("tempo.releaseClick")); Txt(t("tempo.releaseClickHint"), T.xs.muted) }
    if (draft.rule == null) Txt(t("tempo.invalidRule"), T.sm.destructive, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}
