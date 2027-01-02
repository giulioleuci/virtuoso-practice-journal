package com.virtuoso.practicejournal.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Quote
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.dayOfWeek
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.weekdayName
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

// ---------- Titles, links and notices ----------

/** Words with a control at the end of their row or, when that would leave them less than `least` or than their longest word, below. */
@Composable
fun Beside(modifier: Modifier = Modifier, least: Dp = 96.dp, align: Alignment.Vertical = Alignment.CenterVertically, words: @Composable () -> Unit, control: @Composable () -> Unit) = Layout({ Box { words() }; Box { control() } }, modifier.fillMaxWidth()) { (text, other), limits ->
    val gap = 12.dp.roundToPx(); val loose = limits.copy(minWidth = 0, minHeight = 0); val end = other.measure(loose)
    val room = limits.maxWidth - if (end.width == 0) 0 else end.width + gap; val below = end.width > 0 && room < maxOf(least.roundToPx(), text.minIntrinsicWidth(Constraints.Infinity))
    val start = text.measure(if (below) loose else loose.copy(maxWidth = room)); val height = if (below) start.height + gap + end.height else maxOf(start.height, end.height, limits.minHeight)
    layout(limits.maxWidth, height) { if (below) { start.place(0, 0); end.place(0, start.height + gap) } else { start.place(0, align.align(start.height, height)); end.place(limits.maxWidth - end.width, align.align(end.height, height)) } }
}
/** The page's title, with its actions beside it or, when they do not fit, below. */
@Composable
fun PageHeader(title: String, actions: @Composable FlowRowScope.() -> Unit = {}) = Beside(Modifier.padding(bottom = if (wide) 24.dp else 16.dp), 152.dp, words = {
    Heading(title, (if (wide) T.of(36, 41.4, Fonts.serif) else T.of(28, 32.2, Fonts.serif)).semibold.copy(letterSpacing = (-0.025).em))
}) { FlowRow(Modifier, Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically, content = actions) }
/** A page in two: what it is about and what surrounds it, beside it where there is room and otherwise below. */
@Composable
fun WithAside(main: @Composable ColumnScope.() -> Unit, aside: @Composable ColumnScope.() -> Unit) {
    val width = LocalWindow.current.width
    if (width >= 900.dp) Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { Column(Modifier.weight(1f), Arrangement.spacedBy(32.dp), content = main); Column(Modifier.width(if (width >= 1151.dp) 340.dp else 260.dp), content = aside) }
    else Column { Column(Modifier.padding(bottom = 32.dp), Arrangement.spacedBy(32.dp), content = main); aside() }
}
/** An entry of a list: its words and what can be done with it, at the end of the row or below on phones. */
@Composable
fun Entry(words: @Composable () -> Unit, actions: @Composable RowScope.() -> Unit) =
    if (wide) Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Box(Modifier.weight(1f)) { words() }; actions() }
    else Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(8.dp)) { words(); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically, content = actions) }
/** One setting: its name, a hint and the control that changes it. `tip`: what one need not read to use it. */
@Composable
fun SettingRow(label: String, hint: String? = null, tip: String? = null, control: @Composable () -> Unit) = Beside(Modifier.ruleTop().padding(vertical = 8.dp).heightIn(min = 40.dp), words = {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f, fill = false)) { Txt(label, T.sm.medium); hint?.let { Txt(it, T.xs.muted) } }; tip?.let { Tip(label, it) } }
}, control = control)
/** What is worth knowing once, behind an "i": `words` explain `about`. */
@Composable
fun Tip(about: String, words: String) {
    var open by remember { mutableStateOf(false) }; IconBtn(Icons.Info, t("common.tip", "name" to about), tint = C.mutedForeground) { open = true }
    if (open) CenterDialog(about, { open = false }, words) {}
}
@Composable
fun SectionHeader(title: String, color: Color = Color.Unspecified, action: (@Composable FlowRowScope.() -> Unit)? = null) = FlowRow(Modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    Heading(title, T.xl2.serif.copy(color = color)); if (action != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically, content = action)
}
/** A line of coloured words that opens another screen or acts. */
@Composable
fun TextLink(text: String, icon: Char? = null, modifier: Modifier = Modifier, style: TextStyle = T.sm.medium.primary, onClick: () -> Unit) =
    Row(modifier.heightIn(min = 44.dp).press(onClick = onClick), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { ProvideTextStyle(style) { icon?.let { Ic(it) }; Txt(text) } }
@Composable
fun BackLink(text: String, onClick: () -> Unit) = TextLink(text, Icons.ChevronLeft, Modifier.padding(bottom = 4.dp), onClick = onClick)

/** How many wait, beside a name; nothing when none do. */
@Composable
fun CountBadge(count: Int) { if (count > 0) Txt("$count", T.xs.num.copy(color = C.onPrimary), Modifier.background(C.primary, R4.full).padding(6.dp, 2.dp)) }

/** Nothing here yet, and what to do about it. */
@Composable
fun EmptyState(title: String? = null, hint: String? = null, icon: Char? = null, action: String? = null, actionIcon: Char = Icons.Plus, onAction: () -> Unit = {}, secondary: String? = null, onSecondary: () -> Unit = {}, quote: Quote? = null) =
    Column(Modifier.fillMaxWidth().ruleTop().ruleBottom().padding(16.dp, 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        quote?.let { Txt("“${it.text}”", T.of(20, 27.5, Fonts.serif, C.foreground.alpha(0.85f)).italic.center); Txt(it.author, T.xs.muted.center, Modifier.padding(top = 8.dp, bottom = 16.dp)) }
        icon?.let { Ic(it, 28.dp, C.mutedForeground.alpha(0.6f), modifier = Modifier.padding(bottom = 12.dp)) }
        title?.let { Txt(it, T.of(20, 27.5, Fonts.serif).semibold.center) }
        hint?.let { Txt(it, T.sm.muted.center, Modifier.padding(top = 8.dp).widthIn(max = 480.dp)) }
        if (action != null || secondary != null) FlowRow(Modifier.padding(top = 20.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(8.dp)) {
            action?.let { Btn(it, actionIcon, onClick = onAction) }; secondary?.let { Btn(it, look = Look.ghost, onClick = onSecondary) }
        }
    }

/** A state the user should read, in the page. */
@Composable
fun Notice(text: String, action: (@Composable RowScope.() -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().paperCard().semantics { liveRegion = LiveRegionMode.Polite }.padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp)) {
        Ic(Icons.Info, modifier = Modifier.padding(top = 2.dp)); Txt(text, T.sm, Modifier.weight(1f)); action?.invoke(this)
    }
/** What keeps a form from being saved, a line each. */
@Composable
fun FormErrors(errors: List<String>, modifier: Modifier = Modifier) { if (errors.isNotEmpty()) Column(modifier.semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp)) { errors.distinct().forEach { Txt("• $it", T.xs.destructive) } } }

/** The first `size` of the items and how many more there are, which shows them all. */
@Composable
fun <X> FirstOf(items: List<X>, size: Int, content: @Composable (List<X>) -> Unit) {
    var all by rememberSaveable { mutableStateOf(false) }; val more = items.size - size; content(if (all) items else items.take(size))
    if (more > 0 && !all) Row(Modifier.fillMaxWidth().ruleTop().press { all = true }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) { Txt(t("history.more", "count" to more), T.xs.medium.primary) }
}

/** The raised sheet of paper a page's form is written on. */
@Composable
fun FormCard(max: Dp = 920.dp, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.widthIn(max = max).fillMaxWidth().paperRaised().padding(if (wide) 24.dp else 16.dp), content = content)
/** A part of a form, under a line. */
@Composable
fun Modifier.part(gap: Dp = 24.dp) = padding(top = gap).ruleTop().padding(top = gap)

/** Content folded behind a ruled row, with how many it holds. */
@Composable
fun Fold(title: String, count: Int, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().ruleTop()) {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().unfold(open) { open = !open }.heightIn(min = 48.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Txt(title, T.sm.medium); Txt(if (count > 0) "$count" else "", T.sm.num.muted, Modifier.weight(1f)); Ic(if (open) Icons.ChevronUp else Icons.ChevronDown, color = C.mutedForeground)
    }
    if (open) content()
}

// ---------- Subjects and days ----------

@Composable
fun Dot(color: Color, name: String? = null, size: Dp = 10.dp, modifier: Modifier = Modifier) = Box(modifier.size(size).background(color, R4.full).label(name))
@Composable
fun SubjectDot(subject: Subject?, modifier: Modifier = Modifier, size: Dp = 10.dp) = Dot(subject.tint, subject?.name, size, modifier)
/** With `none` the pick can be cleared. */
@Composable
fun SubjectSelect(subjects: List<Subject>, value: Int?, onChange: (Int?) -> Unit, label: String?, modifier: Modifier = Modifier, none: String? = null, placeholder: String = "", invalid: String? = null) =
    Select(value, listOfNotNull(none?.let { null to it }) + subjects.map { it.id to it.name }, onChange, label, modifier, placeholder, invalid = invalid)

fun weekdayInitial(day: Int, lang: Lang): String = dayOfWeek(day).getDisplayName(java.time.format.TextStyle.NARROW_STANDALONE, Locale.forLanguageTag(lang.locale)).uppercase()
/** Seven weekday initials: the chosen days are inked, the rest faint. */
@Composable
fun WeekdayDots(days: kotlin.collections.Collection<Int>) {
    val lang = i18n.lang; val side = 16.dp.grown; val week = week()
    Row(Modifier.clearAndSetSemantics { contentDescription = week.filter { it in days }.joinToString { weekdayName(it, lang, true) } }, Arrangement.spacedBy(2.dp)) {
        week.forEach { Box(Modifier.size(side).background(if (it in days) C.primary.alpha(0.15f) else Color.Transparent, R4.full), Alignment.Center) { Txt(weekdayInitial(it, lang), T.tiny.semibold.copy(color = if (it in days) C.primary else C.mutedForeground.alpha(0.5f))) } }
    }
}

// ---------- Choices ----------

/** Any number of `options`, picked from a list; the picked ones follow as removable chips, or with `summary` only as their count. */
@Composable
fun <V> MultiPicker(options: List<Pair<V, String>>, value: List<V>, onChange: (List<V>) -> Unit, label: String, empty: String? = null, placeholder: String? = null, summary: Boolean = false) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    Txt(label, T.xs.medium)
    if (options.isEmpty()) return@Column Txt(empty ?: t("common.noneDefinedYet"), T.xs.muted.italic)
    val hint = placeholder ?: "${t("common.select")}…"; val picked = options.filter { it.first in value }
    var open by remember { mutableStateOf(false) }; var listing by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth().clip(R4.field).background(C.muted).ruleBottom(C.input, 2.dp).press(label) { open = true }.expandable(open) { open = !open }.heightIn(min = 44.dp).padding(12.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Txt(if (summary || picked.isEmpty()) hint else if (picked.size <= 2) picked.joinToString { it.second } else t("common.selected", "count" to picked.size), if (picked.isEmpty()) T.sm.muted else T.sm, Modifier.weight(1f), 1)
                Ic(Icons.ChevronDown, color = C.foreground.alpha(0.6f))
            }
            val all = @Composable { shown: List<V> -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Btn(t("common.selectAll"), look = Look.ghost, size = Size.sm) { onChange((value + shown).distinct()) }; Btn(t("common.removeAll"), look = Look.ghost, size = Size.sm) { onChange(value - shown.toSet()) } } }
            val row = @Composable { option: V, words: String -> CheckBox(option in value, { on -> onChange(if (on) value + option else value - option) }, Modifier.fillMaxWidth().padding(horizontal = 8.dp), words) }
            if (open && options.size > MENU_ROOM) ChoiceSheet(label, options, { open = false }, { DoneBtn { open = false } }, all, row)
            else if (open) Popover({ open = false }, Align.start, width = 384.dp, pad = 4.dp) { all(options.map { it.first }); options.forEach { (option, words) -> row(option, words) } }
        }
        if (summary) Box {
            Box(Modifier.defaultMinSize(44.dp, 44.dp).clip(R4.md).border(1.dp, C.input, R4.md).press("$label: ${t("common.selected", "count" to picked.size)}", picked.isNotEmpty()) { listing = true }, Alignment.Center) { Txt("${picked.size}", T.sm.num) }
            if (listing) Popover({ listing = false }, Align.end, width = 384.dp, pad = 8.dp, title = label) { Ruled(picked) { Txt(it.second, T.sm, Modifier.padding(8.dp)) } }
        }
    }
    if (!summary && picked.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { picked.forEach { (option, words) -> Chip(words) { onChange(value - option) } } }
}
/** Something chosen; pressing it takes it away. */
@Composable
fun Chip(text: String, onRemove: () -> Unit) = Btn(onRemove, look = Look.secondary, size = Size.sm, label = t("common.removeItem", "label" to text)) { Txt(text, modifier = Modifier.weight(1f, false)); Ic(Icons.Close) }

class ActiveFilter(val label: String, val remove: () -> Unit)
/** Search, filters and order of a list; the page owns the criteria. */
@Composable
fun FilterPanel(
    search: String? = null, onSearch: (String) -> Unit = {}, placeholder: String = "", active: List<ActiveFilter>, onReset: () -> Unit, results: Int? = null,
    lead: (@Composable () -> Unit)? = null, tail: @Composable () -> Unit = {}, sorting: (@Composable ColumnScope.() -> Unit)? = null, filters: (@Composable ColumnScope.() -> Unit)?,
) = Column(Modifier.fillMaxWidth().padding(bottom = if (lead == null && search != null) 16.dp else 8.dp), Arrangement.spacedBy(8.dp)) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.End), Alignment.CenterVertically) {
        if (search != null) Box(Modifier.weight(1f), Alignment.CenterStart) {
            Input(search, onSearch, placeholder, placeholder = placeholder, search = true, start = 40.dp, end = if (search.isEmpty()) 12.dp else 48.dp)
            Ic(Icons.Search, color = C.mutedForeground, modifier = Modifier.padding(start = 12.dp))
            if (search.isNotEmpty()) IconBtn(Icons.Close, t("filters.clearSearch"), Modifier.align(Alignment.CenterEnd)) { onSearch("") }
        }
        if (lead != null) Box(Modifier.weight(1f)) { ProvideTextStyle(T.of(13, 19.5).muted) { lead() } }
        if (filters != null) FilterButton(t("common.filters"), Icons.SlidersHorizontal, active.size, filters)
        if (sorting != null) FilterButton(t("link.sortBy"), Icons.ArrowUpDown, 0, sorting)
        tail()
    }
    if (active.isNotEmpty()) FlowRow(Modifier.label(t("common.filtersActive")), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) { active.forEach { Chip(it.label, it.remove) } }
    if (active.isNotEmpty() || !search.isNullOrEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        if (results != null) Txt(t("filters.results", "count" to results), T.xs.num.muted, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        IconBtn(Icons.RotateCcw, t("states.clearFilters"), onClick = onReset)
    }
}
@Composable
private fun FilterButton(label: String, icon: Char, count: Int, content: @Composable ColumnScope.() -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconBtn(icon, if (count > 0) "$label ($count)" else label, Modifier.expandable(open) { open = !open }, if (open) Look.secondary else Look.ghost) { open = true }
        if (count > 0) Box(Modifier.align(Alignment.TopEnd).defaultMinSize(16.dp, 16.dp).background(C.primary, R4.full).padding(horizontal = 4.dp).clearAndSetSemantics { }, Alignment.Center) { Txt("$count", T.of(10, 16).num.copy(color = C.onPrimary)) }
        if (open && !wide) Sheet(label, { open = false }, footer = { DoneBtn { open = false } }, content = content)
        else if (open) Popover({ open = false }, Align.end, width = 576.dp, title = label) { Txt(label, T.sm.medium, Modifier.padding(bottom = 12.dp)); Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content) }
    }
}
/** Closes what has already been applied. */
@Composable
fun DoneBtn(onClick: () -> Unit) = Btn(t("schedule.done"), null, Modifier.fillMaxWidth(), onClick = onClick)
@Composable
fun <V> FilterSelect(label: String, value: V, options: List<Pair<V, String>>, onChange: (V) -> Unit) = Small(label) { Select(value, options, onChange, label) }
@Composable
fun FilterDates(from: String, to: String, onChange: (from: String, to: String) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Labeled(t("common.from"), Modifier.weight(1f)) { DateField(from, { onChange(it, to) }, t("common.from"), max = to.ifEmpty { null }) }
    Labeled(t("common.to"), Modifier.weight(1f)) { DateField(to, { onChange(from, it) }, t("common.to"), min = from.ifEmpty { null }) }
}

// ---------- Rows ----------

/** A row of a list that opens another screen. */
@Composable
fun LinkRow(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Row(Modifier.fillMaxWidth().ruleBottom().press(onClick = onClick).heightIn(min = 48.dp).padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f), content = content); Ic(Icons.ChevronRight, color = C.mutedForeground) }

/** The two buttons under a form in a sheet, sharing its width. */
@Composable
fun SaveRow(onCancel: () -> Unit, save: String, enabled: Boolean, onSave: () -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    Btn(t("common.cancel"), null, Modifier.weight(1f), Look.ghost, onClick = onCancel); Btn(save, null, Modifier.weight(1f), enabled = enabled, onClick = onSave)
}
@Composable
fun Small(label: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Labeled(label, modifier.fillMaxWidth(), content = content)

/** Moves `name` up or down a list. */
@Composable
fun MoveButtons(name: String, index: Int, count: Int, look: Look = Look.ghost, onMove: (Int) -> Unit) = Row {
    val place = Modifier.semantics { stateDescription = "${index + 1}" } // said again once it has moved
    IconBtn(Icons.ArrowUp, "${t("segments.moveUp")}: $name", place, look, enabled = index > 0) { onMove(index - 1) }
    IconBtn(Icons.ArrowDown, "${t("segments.moveDown")}: $name", place, look, enabled = index < count - 1) { onMove(index + 1) }
}
