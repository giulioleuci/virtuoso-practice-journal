package com.virtuoso.practicejournal.core.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Quote
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.WEEK
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.confidenceLabel
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.marks
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.progression
import com.virtuoso.practicejournal.core.domain.weekdayName
import java.time.DayOfWeek
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

// ---------- Titles, links and notices ----------

/** The page's title, with its actions beside it or, when they do not fit, below. */
@Composable
fun PageHeader(title: String, narrow: Boolean = false, actions: (@Composable FlowRowScope.() -> Unit)? = null) = Layout({
    Heading(title, if (wide) T.of(36, 41.4, Fonts.serif).semibold.copy(letterSpacing = (-0.025).em) else T.of(28, 32.2, Fonts.serif).semibold.copy(letterSpacing = (-0.025).em), if (narrow) Modifier.widthIn(max = 260.dp) else Modifier)
    if (actions != null) FlowRow(Modifier.padding(top = 6.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically, content = actions)
}, Modifier.fillMaxWidth().padding(bottom = if (wide) 24.dp else 16.dp)) { parts, limits ->
    val gap = 16.dp.roundToPx(); val loose = limits.copy(minWidth = 0, minHeight = 0)
    val buttons = parts.getOrNull(1)?.measure(loose)
    val beside = buttons == null || buttons.width + gap + 152.dp.roundToPx() <= limits.maxWidth
    val words = parts[0].measure(loose.copy(maxWidth = if (beside && buttons != null) limits.maxWidth - buttons.width - gap else limits.maxWidth))
    val top = if (beside) 0 else words.height + 12.dp.roundToPx()
    layout(limits.maxWidth, maxOf(words.height, top + (buttons?.height ?: 0))) { words.place(0, 0); buttons?.place(if (beside) limits.maxWidth - buttons.width else 0, top) }
}
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified, action: (@Composable FlowRowScope.() -> Unit)? = null) = FlowRow(modifier.fillMaxWidth().padding(bottom = 12.dp), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    Heading(title, T.xl2.serif.copy(color = color)); if (action != null) FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically, content = action)
}
/** A line of coloured words that opens another screen or acts. */
@Composable
fun TextLink(text: String, icon: Char? = null, modifier: Modifier = Modifier, style: TextStyle = T.sm.medium.primary, label: String? = null, onClick: () -> Unit) =
    Row(modifier.heightIn(min = 44.dp).press(label, onClick = onClick), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { ProvideTextStyle(style) { icon?.let { Ic(it) }; Txt(text) } }
@Composable
fun BackLink(text: String, onClick: () -> Unit) = TextLink(text, Icons.ChevronLeft, Modifier.padding(bottom = 4.dp), onClick = onClick)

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

enum class Tone(val icon: Char, val ink: Color, val fill: Color, val line: Color) {
    info(Icons.Info, C.foreground, C.card, C.border), success(Icons.CheckCircle, C.foreground, C.primary.alpha(0.05f), C.primary.alpha(0.3f))
}
/** A state the user should read, in the page. */
@Composable
fun Notice(text: String, modifier: Modifier = Modifier, tone: Tone = Tone.info, action: (@Composable RowScope.() -> Unit)? = null) =
    Row(modifier.fillMaxWidth().clip(R4.md).background(tone.fill).border(1.dp, tone.line, R4.md).semantics { liveRegion = LiveRegionMode.Polite }.padding(16.dp, 12.dp), Arrangement.spacedBy(12.dp)) {
        Ic(tone.icon, color = tone.ink, modifier = Modifier.padding(top = 2.dp)); Txt(text, T.sm.copy(color = tone.ink), Modifier.weight(1f)); action?.invoke(this)
    }
/** What keeps a form from being saved, a line each. */
@Composable
fun FormErrors(errors: List<String>, modifier: Modifier = Modifier) { if (errors.isNotEmpty()) Column(modifier.semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(2.dp)) { errors.distinct().forEach { Txt("• $it", T.xs.destructive) } } }

@Composable
fun Pager(page: Int, pages: Int, onChange: (Int) -> Unit) {
    if (pages > 1) Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        IconBtn(Icons.ChevronLeft, t("pager.previous"), enabled = page > 0) { onChange(page - 1) }
        Txt("${page + 1} / $pages", T.xs.num.muted)
        IconBtn(Icons.ChevronRight, t("pager.next"), enabled = page < pages - 1) { onChange(page + 1) }
    }
}
/** One page of `items` at a time, with its pager; back to the first page when `reset` changes. */
@Composable
fun <X> Paged(items: List<X>, size: Int, vararg reset: Any?, content: @Composable (List<X>) -> Unit) {
    var page by remember(*reset) { mutableIntStateOf(0) }
    val pages = maxOf(1, (items.size + size - 1) / size); val at = minOf(page, pages - 1)
    content(items.drop(at * size).take(size)); Pager(at, pages) { page = it }
}

/** The raised sheet of paper a page's form is written on. */
@Composable
fun FormCard(max: Dp = 920.dp, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.widthIn(max = max).fillMaxWidth().paperRaised().padding(if (wide) 24.dp else 16.dp), content = content)
/** A part of a form, under a line. */
fun Modifier.part(gap: Dp = 24.dp) = padding(top = gap).ruleTop().padding(top = gap)

/** Content folded behind a ruled row, with how many it holds. */
@Composable
fun Fold(title: String, count: Int = 0, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().ruleTop()) {
    var open by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().press { open = !open }.expandable(open) { open = !open }.heightIn(min = 48.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Txt(title, T.sm.medium); Txt(if (count > 0) "$count" else "", T.sm.num.muted, Modifier.weight(1f)); Ic(if (open) Icons.ChevronUp else Icons.ChevronDown, color = C.mutedForeground)
    }
    if (open) content()
}

// ---------- Subjects, days and ratings ----------

@Composable
fun Dot(color: Color, name: String? = null, size: Dp = 10.dp, modifier: Modifier = Modifier) = Box(modifier.size(size).background(color, R4.full).label(name))
@Composable
fun SubjectDot(subject: Subject?, modifier: Modifier = Modifier, size: Dp = 10.dp) = Dot(subject.tint, subject?.name, size, modifier)
/** With `none` the pick can be cleared. */
@Composable
fun SubjectSelect(subjects: List<Subject>, value: Int?, onChange: (Int?) -> Unit, label: String?, modifier: Modifier = Modifier, none: String? = null, placeholder: String = "", enabled: Boolean = true, invalid: Boolean = false) =
    Select(value, listOfNotNull(none?.let { null to it }) + subjects.map { it.id to it.name }, onChange, label, modifier, placeholder, enabled, invalid)

fun weekdayInitial(day: Int, lang: Lang): String = DayOfWeek.of(if (day == 0) 7 else day).getDisplayName(java.time.format.TextStyle.NARROW_STANDALONE, Locale.forLanguageTag(lang.locale)).uppercase()
/** Seven weekday initials, Monday first: the chosen days are inked, the rest faint. */
@Composable
fun WeekdayDots(days: kotlin.collections.Collection<Int>) {
    val lang = i18n.lang
    Row(Modifier.clearAndSetSemantics { contentDescription = WEEK.filter { it in days }.joinToString { weekdayName(it, lang, true) } }, Arrangement.spacedBy(2.dp)) {
        WEEK.forEach { Box(Modifier.size(16.dp).background(if (it in days) C.primary.alpha(0.15f) else Color.Transparent, R4.full), Alignment.Center) { Txt(weekdayInitial(it, lang), T.tiny.semibold.copy(color = if (it in days) C.primary else C.mutedForeground.alpha(0.5f))) } }
    }
}

@Composable
private fun RatingIcon(heart: Boolean, size: Dp, color: Color, filled: Boolean = true) = Ic(if (heart) Icons.Heart else Icons.Star, size, color, filled)
/** Five symbols filled in proportion to `value` (0-5): stars for confidence, hearts for relaxation. Without `label` the words beside it say the value. */
@Composable
fun StarMeter(value: Double, label: String? = null, modifier: Modifier = Modifier, hearts: Boolean = false) = Box(modifier.label(label)) {
    val row = @Composable { color: Color, inside: Modifier -> Row(inside) { repeat(5) { RatingIcon(hearts, 12.dp, color) } } }
    row(C.border, Modifier)
    row(if (hearts) C.sage else C.primary, Modifier.drawWithContent { clipRect(right = size.width * (value / 5).coerceIn(0.0, 1.0).toFloat()) { this@drawWithContent.drawContent() } })
}

/** Mean confidence in stars and relaxation in hearts, the ones there are. */
@Composable
fun RatingMeters(confidence: Double?, relaxation: Double?, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(8.dp)) {
    fun one(v: Double) = "%.1f".format(Locale.ROOT, v)
    confidence?.let { StarMeter(it, t("diary.confidenceAvg", "value" to one(it))) }; relaxation?.let { StarMeter(it, t("diary.relaxationAvg", "value" to one(it)), hearts = true) }
}
/** Share of the target tempo reached, `grown` while it is being drawn. Blue past the target, whatever the confidence; green when the standing is complete: a full bar in terracotta still has something to settle. */
@Composable
fun TempoBar(s: Standing, modifier: Modifier = Modifier, height: Dp = 4.dp, grown: Float = 1f) {
    s.attained?.let { ProgressBar(it.toFloat() * grown, modifier.label(t("diary.tempoReached", "pct" to (it * 100).roundToInt())), if (s.beyond) C.info else if (s.complete) C.success else C.primary, height) }
}
/** How far some material has come: share of the target tempo, confidence and relaxation. Nothing without results. Stars and hearts keep their place also when absent, so that every bar is as long. */
@Composable
fun StandingRow(s: Standing) { if (s.attained != null || s.confidence != null || s.relaxation != null) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    Box(Modifier.weight(1f)) { TempoBar(s) }
    Row(Modifier.width(132.dp), Arrangement.SpaceBetween) { RatingMeters(s.confidence, null); RatingMeters(null, s.relaxation) }
} }

/**
 * One 1-5 rating. The meaning of the chosen symbol (or the scale, before any choice) is spelled out, so state never relies on colour; a visible button clears it.
 * `compact`: a single row, the question, the symbols and the clear button.
 */
@Composable
private fun RatingScale(label: String, name: String, labels: List<String>, value: Int?, onChange: (Int?) -> Unit, invalid: Boolean, required: Boolean, compact: Boolean, hearts: Boolean, focus: FocusRequester?) {
    val clear = "${t("rating.clear")}: $name"
    val symbols = @Composable {
        labels.forEachIndexed { i, words ->
            val filled = value != null && i < value
            Box(Modifier.size(if (compact) 32.dp else 48.dp, if (compact) 44.dp else 48.dp).clip(R4.md).then(if (invalid && i == 0 && focus != null) Modifier.focusTarget(focus) else Modifier).selectable(value == i + 1, role = Role.RadioButton) { onChange(i + 1) }.label("${i + 1} — $words"), Alignment.Center) {
                RatingIcon(hearts, if (compact) 20.dp else 24.dp, if (filled) (if (hearts) C.sage else C.gold) else C.mutedForeground, filled)
            }
        }
    }
    if (compact) return Column(Modifier.fillMaxWidth()) {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
            Txt(label, T.sm.medium)
            Row(Modifier.selectableGroup().label(name), verticalAlignment = Alignment.CenterVertically) {
                symbols()
                Box(Modifier.size(28.dp, 44.dp).then(if (value == null) Modifier else Modifier.press(clear) { onChange(null) }), Alignment.Center) { if (value != null) Ic(Icons.Close, color = C.mutedForeground) }
            }
        }
        if (invalid) Txt(t("rating.unanswered"), T.xs.medium.destructive)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Txt(label, T.xs.medium)
        Row(Modifier.selectableGroup().label(label), Arrangement.spacedBy(4.dp)) { symbols() }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Txt(value?.let { labels[it - 1] } ?: ((if (required) "${t("rating.unanswered")} · " else "") + t("rating.scaleHint", "low" to labels[0], "high" to labels[4])), if (invalid) T.xs.medium.destructive else T.xs.muted, Modifier.weight(1f))
            if (value != null) Row(Modifier.heightIn(min = 48.dp).press(clear) { onChange(null) }.padding(horizontal = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { Ic(Icons.Close, 14.dp, C.mutedForeground); Txt(t("rating.clear"), T.xs.medium.muted) }
        }
    }
}

enum class RatingPart { all, main, extras }
/**
 * The four ratings and the note of one section. Confidence is required for a new session, relaxation only when the section's progression counts it.
 * `compact` is practice mode and the log card: single rows, the optional ones folded or (`part`) shown elsewhere.
 */
@Composable
fun RatingFields(mark: SegmentMark, onChange: (SegmentMark) -> Unit, required: Boolean = true, showErrors: Boolean = false, compact: Boolean = false, part: RatingPart = RatingPart.all, focus: FocusRequester? = null, between: @Composable () -> Unit = {}) {
    val scale = @Composable { key: RatingKey ->
        val needed = required && (key == RatingKey.confidence || key == RatingKey.relaxation && mark.progression?.minRelaxation != null)
        val name = if (key == RatingKey.confidence) t("session.confidenceLabel") else t("rating.$key")
        val value = key.of(mark)?.takeIf { it in 1..5 }
        RatingScale(if (compact && key == RatingKey.confidence) t("practice.howDidItGo") else if (compact && key == RatingKey.relaxation) t("practice.howRelaxed") else name, name, (1..5).map { t("rating.$key.$it") }, value,
            { onChange(key.set(mark, it)) }, needed && showErrors && value == null, needed, compact, key == RatingKey.relaxation, focus)
    }
    val note = @Composable { hint: String -> Input(mark.notes.orEmpty(), { onChange(mark.copy(notes = it.ifEmpty { null })) }, t("rating.sectionNote"), placeholder = hint, multiline = true, max = 2000) }
    if (compact) Column(verticalArrangement = Arrangement.spacedBy(if (part == RatingPart.extras) 4.dp else 0.dp)) {
        if (part != RatingPart.extras) { scale(RatingKey.confidence); scale(RatingKey.relaxation) } else { scale(RatingKey.mood); scale(RatingKey.focus); note(t("rating.sectionNote")) }
        if (part == RatingPart.all) Details(t("rating.moreDetails"), Modifier.ruleTop(), listOfNotNull(mark.mood, mark.focus, mark.notes).isNotEmpty(), minHeight = if (wide) 44.dp else 32.dp) {
            Column(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(4.dp)) { scale(RatingKey.mood); scale(RatingKey.focus); note(t("rating.sectionNote")) }
        }
    } else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        scale(RatingKey.confidence); scale(RatingKey.relaxation); between()
        Details(t("rating.optionalContext"), Modifier.ruleTop().padding(top = 12.dp)) { Cells(listOf(RatingKey.mood, RatingKey.focus), if (wide) 2 else 1, Modifier.padding(top = 12.dp), 16.dp) { scale(it) } }
        Details(t("rating.sectionNote"), Modifier.ruleTop().padding(top = 12.dp), !mark.notes.isNullOrEmpty()) { note(t("session.notesPlaceholder")) }
    }
}

// ---------- Choices ----------

/** One of many, as a grid of filled buttons. `name` replaces a glyph for a screen reader. */
class Choice<V>(val value: V, val text: String, val name: String? = null, val enabled: Boolean = true)
@Composable
fun <V> Choices(label: String, value: V, options: List<Choice<V>>, onChange: (V) -> Unit, columns: Int, modifier: Modifier = Modifier, enabled: Boolean = true, style: TextStyle = T.of(14, 17.5).num.medium.center) = Cells(options, columns, modifier.selectableGroup().label(label), 6.dp) { option ->
    val on = option.value == value
    Box(Modifier.fillMaxWidth().dimmed(!(enabled && option.enabled)).heightIn(min = 44.dp).clip(R4.md).background(if (on) C.primary else C.background).border(1.dp, if (on) C.primary else C.input, R4.md)
        .selectable(on, enabled && option.enabled, Role.RadioButton) { onChange(option.value) }.label(option.name).padding(6.dp, 4.dp), Alignment.Center) { Txt(option.text, style.copy(color = if (on) C.onPrimary else C.foreground)) }
}

/** Any number of `options`, picked from a list; the picked ones follow as removable chips, or with `summary` only as their count. */
@Composable
fun <V> MultiPicker(options: List<Pair<V, String>>, value: List<V>, onChange: (List<V>) -> Unit, label: String? = null, empty: String? = null, placeholder: String? = null, summary: Boolean = false) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    if (label != null) Txt(label, T.xs.medium)
    if (options.isEmpty()) return@Column Txt(empty ?: t("common.noneDefinedYet"), T.xs.muted.italic)
    val hint = placeholder ?: "${t("common.select")}…"; val picked = options.filter { it.first in value }
    var open by remember { mutableStateOf(false) }; var listing by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth().clip(R4.field).background(C.muted).ruleBottom(C.input, 2.dp).press(label ?: hint) { open = true }.expandable(open) { open = !open }.heightIn(min = 44.dp).padding(12.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Txt(if (summary || picked.isEmpty()) hint else if (picked.size <= 2) picked.joinToString { it.second } else t("common.selected", "count" to picked.size), if (picked.isEmpty()) T.sm.muted else T.sm, Modifier.weight(1f), 1)
                Ic(Icons.ChevronDown, color = C.foreground.alpha(0.6f))
            }
            if (open) Popover({ open = false }, Align.start, width = 384.dp, pad = 4.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Btn(t("common.selectAll"), look = Look.ghost, size = Size.sm) { onChange(options.map { it.first }) }; Btn(t("common.removeAll"), look = Look.ghost, size = Size.sm) { onChange(emptyList()) } }
                options.forEach { (option, words) -> CheckBox(option in value, { on -> onChange(if (on) value + option else value - option) }, Modifier.fillMaxWidth().padding(horizontal = 8.dp), words) }
            }
        }
        if (summary) Box {
            Box(Modifier.defaultMinSize(44.dp, 44.dp).clip(R4.md).border(1.dp, C.input, R4.md).press("${label ?: hint}: ${t("common.selected", "count" to picked.size)}", picked.isNotEmpty()) { listing = true }, Alignment.Center) { Txt("${picked.size}", T.sm.num) }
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
    search: String? = null, onSearch: (String) -> Unit = {}, placeholder: String = t("common.search"), active: List<ActiveFilter> = emptyList(), onReset: (() -> Unit)? = null, results: Int? = null,
    lead: (@Composable () -> Unit)? = null, sorting: (@Composable ColumnScope.() -> Unit)? = null, filters: (@Composable ColumnScope.() -> Unit)? = null,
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
    }
    if (active.isNotEmpty()) FlowRow(Modifier.label(t("common.filtersActive")), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) { active.forEach { Chip(it.label, it.remove) } }
    if ((active.isNotEmpty() || !search.isNullOrEmpty()) && (results != null || onReset != null)) Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        if (results != null) Txt(t("filters.results", "count" to results), T.xs.num.muted, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (onReset != null) IconBtn(Icons.RotateCcw, t("states.clearFilters"), onClick = onReset)
    }
}
@Composable
private fun FilterButton(label: String, icon: Char, count: Int, content: @Composable ColumnScope.() -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconBtn(icon, if (count > 0) "$label ($count)" else label, Modifier.expandable(open) { open = !open }, if (open) Look.secondary else Look.ghost) { open = true }
        if (count > 0) Box(Modifier.align(Alignment.TopEnd).defaultMinSize(16.dp, 16.dp).background(C.primary, R4.full).padding(horizontal = 4.dp).clearAndSetSemantics { }, Alignment.Center) { Txt("$count", T.of(10, 16).num.copy(color = C.onPrimary)) }
        if (open) Popover({ open = false }, Align.end, width = 576.dp, title = label) { Txt(label, T.sm.medium, Modifier.padding(bottom = 12.dp)); Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content) }
    }
}
@Composable
fun <V> FilterSelect(label: String, value: V, options: List<Pair<V, String>>, modifier: Modifier = Modifier, onChange: (V) -> Unit) = Labeled(label, modifier.fillMaxWidth(), T.xs.medium) { Select(value, options, onChange, label) }
@Composable
fun FilterDates(from: String, to: String, onChange: (from: String, to: String) -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Labeled(t("common.from"), Modifier.weight(1f), T.xs.medium) { DateField(from, { onChange(it, to) }, t("common.from"), max = to.ifEmpty { null }) }
    Labeled(t("common.to"), Modifier.weight(1f), T.xs.medium) { DateField(to, { onChange(from, it) }, t("common.to"), min = from.ifEmpty { null }) }
}

// ---------- Charts ----------

/** About five whole-number ticks covering `lo`..`hi`. */
fun ticks(lo: Double, hi: Double): List<Double> {
    val raw = maxOf(1.0, (hi - lo) / 4); val unit = 10.0.pow(floor(log10(raw)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * unit }.first { it >= raw && it % 1 == 0.0 }
    return generateSequence(floor(lo / step) * step) { it + step }.takeWhile { it < hi + step }.toList()
}
/** Monotone cubic through the points: smooth, never overshooting a value. */
private fun smooth(p: List<Offset>) = Path().apply {
    if (p.size < 2) return@apply
    val slope = p.zipWithNext { a, b -> (b.y - a.y) / (b.x - a.x).let { if (it == 0f) 1f else it } }
    val tangent = p.indices.map { i -> val a = slope.getOrElse(i - 1) { slope[i] }; val b = slope.getOrElse(i) { slope[i - 1] }; if (a * b <= 0) 0f else 2 * a * b / (a + b) }
    moveTo(p[0].x, p[0].y)
    p.zipWithNext().forEachIndexed { i, (a, b) -> val third = (b.x - a.x) / 3; cubicTo(a.x + third, a.y + tangent[i] * third, b.x - third, b.y - tangent[i + 1] * third, b.x, b.y) }
}
/** The line and bar charts of progress and tempo history. `points`: x (0..`xMax`) to value, null for a gap; `domain` fixes the y range. */
@Composable
fun PlotChart(points: List<Pair<Int, Double?>>, xMax: Int, xLabel: (Int) -> String, modifier: Modifier = Modifier, bars: Boolean = false, domain: ClosedFloatingPointRange<Double>? = null, dashed: Boolean = false, refY: Double? = null, refX: Int? = null, color: Color = C.primary, label: String) {
    val measurer = rememberTextMeasurer(); val small = T.of(10, 12).muted
    Canvas(modifier.fillMaxWidth().label(label)) {
        val left = 34.dp.toPx(); val top = 8.dp.toPx(); val w = size.width - left - 8.dp.toPx(); val h = size.height - top - 18.dp.toPx()
        val values = points.mapNotNull { it.second } + listOfNotNull(refY)
        val fitted = ticks(domain?.start ?: values.minOrNull() ?: 0.0, domain?.endInclusive ?: values.maxOrNull() ?: 1.0)
        val lo = domain?.start ?: fitted.first(); val hi = domain?.endInclusive ?: maxOf(fitted.last(), lo + 1)
        val marks = if (domain == null) fitted else fitted.filter { it in lo..<hi } + hi
        val slot = w / (xMax + 1)
        fun px(x: Int) = left + if (bars) (x + 0.5f) * slot else if (xMax == 0) w / 2 else x * w / xMax
        fun py(y: Double) = (top + h - (y - lo) / (hi - lo).coerceAtLeast(1e-9) * h).toFloat()
        val dots = { on: Dp, off: Dp -> PathEffect.dashPathEffect(floatArrayOf(on.toPx(), off.toPx())) }
        marks.forEach { v ->
            drawLine(C.border, Offset(left, py(v)), Offset(left + w, py(v)), 1.dp.toPx(), pathEffect = if (dashed) dots(3.dp, 3.dp) else null)
            measurer.measure("${v.toInt()}", small).let { drawText(it, topLeft = Offset(left - 6.dp.toPx() - it.size.width, py(v) - it.size.height / 2)) }
        }
        val every = maxOf(1, ceil(64.dp.toPx() / (w / maxOf(1, xMax))).toInt())
        (0..xMax).filter { it == xMax || it % every == 0 && xMax - it >= every }.forEach { x ->
            measurer.measure(xLabel(x), small, maxLines = 1).let { drawText(it, topLeft = Offset(px(x) - if (x == 0) 0f else if (x == xMax) it.size.width.toFloat() else it.size.width / 2f, size.height - it.size.height)) }
        }
        refY?.let { drawLine(C.mutedForeground, Offset(left, py(it)), Offset(left + w, py(it)), 1.dp.toPx(), pathEffect = dots(4.dp, 4.dp)) }
        refX?.let { drawLine(C.primary, Offset(px(it), top), Offset(px(it), top + h), 1.5.dp.toPx()) }
        val plotted = points.mapNotNull { (x, y) -> y?.let { Offset(px(x), py(it)) } }
        if (bars) plotted.forEach { p ->
            val round = CornerRadius(minOf(3.dp.toPx(), top + h - p.y))
            drawPath(Path().apply { addRoundRect(RoundRect(p.x - slot * 0.4f, p.y, p.x + slot * 0.4f, top + h, round, round)) }, color.alpha(0.7f))
        } else {
            drawPath(smooth(plotted), color, style = Stroke(2.dp.toPx()))
            plotted.forEach { drawCircle(C.background, 2.dp.toPx(), it); drawCircle(color, 2.dp.toPx(), it, style = Stroke(2.dp.toPx())) }
        }
    }
}
class DataPoint(val label: String, val value: Double?, val open: (() -> Unit)? = null)
/** A readable alternative to a chart, mounted only when asked for. */
@Composable
fun ChartData(points: List<DataPoint>, label: String, valueLabel: String = label) = Details("${t("analysis.dataTable")}: $label", style = T.xs.primary) {
    val cell = T.xs.num
    Row { Txt(t("common.date"), cell.semibold, Modifier.weight(1f).padding(vertical = 8.dp)); Txt(valueLabel, cell.semibold, Modifier.weight(1f).padding(vertical = 8.dp)) }
    points.forEach { point ->
        Row(Modifier.fillMaxWidth().ruleTop(), verticalAlignment = Alignment.CenterVertically) {
            if (point.open != null) TextLink(point.label, modifier = Modifier.weight(1f), style = T.base.primary, onClick = point.open) else Txt(point.label, cell, Modifier.weight(1f).padding(vertical = 8.dp))
            Txt(point.value?.let(::decimal) ?: "—", cell, Modifier.weight(1f).padding(vertical = 8.dp))
        }
    }
}

/** A row of a list that opens another screen. */
@Composable
fun LinkRow(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Row(modifier.fillMaxWidth().ruleBottom().press(onClick = onClick).heightIn(min = 48.dp).padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Column(Modifier.weight(1f), content = content); Ic(Icons.ChevronRight, color = C.mutedForeground) }

/** The two buttons under a form in a sheet, sharing its width. */
@Composable
fun SaveRow(onCancel: () -> Unit, save: String, enabled: Boolean = true, onSave: () -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    Btn(t("common.cancel"), null, Modifier.weight(1f), Look.ghost, onClick = onCancel); Btn(save, null, Modifier.weight(1f), enabled = enabled, onClick = onSave)
}
@Composable
fun Small(label: String, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) = Labeled(label, modifier.fillMaxWidth(), T.xs.medium, content = content)
