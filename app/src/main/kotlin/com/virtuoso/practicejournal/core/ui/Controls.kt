package com.virtuoso.practicejournal.core.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.DialogInterface
import android.graphics.Matrix
import android.view.ContextThemeWrapper
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as Area
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.domain.day
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.isDay
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.math.roundToInt

/** Any text. `shrink`: written smaller when its place is too narrow, for the short names that must stay whole on one line. */
@Composable
fun Txt(text: String, style: TextStyle = LocalTextStyle.current, modifier: Modifier = Modifier, lines: Int = Int.MAX_VALUE, shrink: Boolean = false) = Text(
    text, modifier, style.color.takeOrElse { LocalTextStyle.current.color }, if (shrink) TextAutoSize.StepBased(6.sp, style.fontSize, 0.5.sp) else null, maxLines = if (shrink) 1 else lines, overflow = TextOverflow.Ellipsis,
    // A word longer than its line is divided as its language does.
    style = style.copy(hyphens = Hyphens.Auto, localeList = LocalLocales.current),
)
@Composable
fun Heading(text: String, style: TextStyle, modifier: Modifier = Modifier, lines: Int = Int.MAX_VALUE) = Txt(text, style, modifier.semantics { heading() }, lines)

fun Modifier.label(text: String?) = if (text == null) this else semantics { contentDescription = text }
/** Tells a screen reader what is wrong here; null = nothing. */
fun Modifier.wrong(text: String?) = if (text == null) this else semantics { error(text) }
fun Modifier.dashed(color: Color, radius: Dp) = drawBehind { drawRoundRect(color, cornerRadius = CornerRadius(minOf(radius.toPx(), size.height / 2)), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))) }
fun Modifier.dimmed(on: Boolean) = if (on) alpha(0.5f) else this
/** Tells a screen reader whether what this opens is open. */
fun Modifier.expandable(open: Boolean, toggle: () -> Unit) = semantics { if (open) collapse { toggle(); true } else expand { toggle(); true } }
/** A rule on one side only. */
@Composable
fun Modifier.ruleTop(color: Color = C.border) = drawBehind { drawLine(color, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx()) }
@Composable
fun Modifier.ruleBottom(color: Color = C.border, width: Dp = 1.dp) = drawBehind { drawLine(color, Offset(0f, size.height - width.toPx() / 2), Offset(size.width, size.height - width.toPx() / 2), width.toPx()) }
/** Selectable tiles and nested fields. */
@Composable
fun Modifier.paperCard(fill: Color = C.card, line: Color = C.border) = clip(R4.md).background(fill).border(1.dp, line, R4.md)
/** Forms and other tactile surfaces. */
@Composable
fun Modifier.paperRaised() = soft().clip(R4.lg).background(C.card)

/** Children separated by thin rules, with `pad` on both sides of each and none at the ends. `id`: what tells one from another where they change places, so that the focus goes with the one moved. */
@Composable
fun <X> Ruled(items: List<X>, modifier: Modifier = Modifier, pad: Dp = 0.dp, id: (X) -> Any? = { null }, row: @Composable ColumnScope.(X) -> Unit) = Column(modifier.fillMaxWidth()) {
    items.forEachIndexed { i, item -> key(id(item) ?: i) { Column(if (i == 0) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().padding(top = pad).ruleTop().padding(top = pad)) { row(item) } } }
}
/** Equal columns, row after row. */
@Composable
fun <X> Cells(items: List<X>, columns: Int, modifier: Modifier = Modifier, gap: Dp = 0.dp, rowGap: Dp = gap, cell: @Composable BoxScope.(X) -> Unit) = Column(modifier.fillMaxWidth(), Arrangement.spacedBy(rowGap)) {
    items.chunked(columns).forEach { row -> Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(gap)) { row.forEach { Box(Modifier.weight(1f)) { cell(it) } }; repeat(columns - row.size) { Box(Modifier.weight(1f)) } } }
}

/** True while the microphone listens, which would hear the phone shake. */
val LocalListening = compositionLocalOf { false }
/** Answers the finger with a touch of the phone's motor, unless the microphone listens. */
@Composable
fun rememberTouch(): (HapticFeedbackType) -> Unit { val haptics = LocalHapticFeedback.current; val listening = LocalListening.current; return { if (!listening) haptics.performHapticFeedback(it) } }
/** [onChange] of a switch that is felt. */
@Composable
private fun felt(onChange: (Boolean) -> Unit): (Boolean) -> Unit { val touch = rememberTouch(); return { touch(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff); onChange(it) } }

enum class Look(val fill: (Palette) -> Color, val ink: (Palette) -> Color, val line: ((Palette) -> Color)? = null) {
    primary({ it.primary }, { it.onPrimary }), destructive({ it.destructive }, { it.onPrimary }), outline({ it.card }, { it.foreground }, { it.border }), secondary({ it.secondary }, { it.foreground }), ghost({ Color.Transparent }, { it.mutedForeground })
}
enum class Size(val side: Dp) { normal(16.dp), sm(12.dp), icon(0.dp) }

private val Pill = Dim(R4.full)
/** The colours of an AI at work. */
private val Thinking = listOf(Color(0xFF4285F4), Color(0xFF9B72CB), Color(0xFFD96570), Color(0xFFF2A83B), Color(0xFF4285F4))
/** A border whose colours go round a pill while an answer is waited for. Compose itself holds it still where the phone has animations off. */
@Composable
private fun Modifier.working(on: Boolean): Modifier {
    if (!on) return this
    val turn = rememberInfiniteTransition("working").animateFloat(0f, 360f, infiniteRepeatable(tween(1600, easing = LinearEasing)), "turn")
    return drawWithContent {
        drawContent()
        val line = 2.5.dp.toPx()
        val brush = object : ShaderBrush() { override fun createShader(size: Area) = SweepGradientShader(size.center, Thinking).apply { setLocalMatrix(Matrix().apply { setRotate(turn.value, size.width / 2, size.height / 2) }) } }
        drawRoundRect(brush, Offset(line / 2, line / 2), Area(size.width - line, size.height - line), CornerRadius(size.height / 2), style = Stroke(line))
    }
}
/** A pill of any content. `label` replaces what it shows for a screen reader. `busy`: what it asked for is on its way; it takes no second tap. */
@Composable
fun Btn(onClick: () -> Unit, modifier: Modifier = Modifier, look: Look = Look.primary, size: Size = Size.normal, enabled: Boolean = true, label: String? = null, busy: Boolean = false, content: @Composable RowScope.() -> Unit) = Row(
    modifier.dimmed(!enabled && !busy).defaultMinSize(if (size == Size.icon) 48.dp else if (look == Look.ghost) 0.dp else 72.dp, 48.dp).clip(R4.full).background(look.fill(C)).then(look.line?.let { Modifier.border(1.dp, it(C), R4.full) } ?: Modifier)
        .working(busy).clickable(null, Pill, enabled && !busy, role = Role.Button, onClick = onClick).label(label).padding(horizontal = size.side),
    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
) { ProvideTextStyle((if (size == Size.sm) T.of(12, 16, Fonts.control) else T.control).medium.center.copy(color = look.ink(C))) { content() } }
@Composable
fun Btn(text: String, icon: Char? = null, modifier: Modifier = Modifier, look: Look = Look.primary, size: Size = Size.normal, enabled: Boolean = true, label: String? = null, busy: Boolean = false, onClick: () -> Unit) =
    Btn(onClick, modifier, look, size, enabled, label, busy) { icon?.let { Ic(it) }; Text(text, Modifier.weight(1f, fill = false)) }
@Composable
fun IconBtn(icon: Char, label: String, modifier: Modifier = Modifier, look: Look = Look.ghost, enabled: Boolean = true, tint: Color = Color.Unspecified, busy: Boolean = false, onClick: () -> Unit) = Btn(onClick, modifier, look, Size.icon, enabled, label, busy) { Ic(icon, color = tint) }

/** Any content that acts when pressed, without a look of its own; `round` for circles and pills, so that the ring of the focus follows them. */
fun Modifier.press(label: String? = null, enabled: Boolean = true, role: Role? = Role.Button, round: Boolean = false, onClick: () -> Unit) =
    dimmed(!enabled).then(if (round) Modifier.clickable(null, Pill, enabled, role = role, onClick = onClick) else Modifier.clickable(enabled, role = role, onClick = onClick)).label(label)
/** Opens and closes something when pressed, and tells a screen reader which. */
fun Modifier.unfold(open: Boolean, toggle: () -> Unit) = press(onClick = toggle).expandable(open, toggle)

@Composable
private fun Mark(on: Boolean, partial: Boolean) = Box(Modifier.size(18.dp).clip(R4.sm).background(if (on || partial) C.primary else C.background).border(2.dp, if (on || partial) C.primary else C.mutedForeground, R4.sm), Alignment.Center) {
    if (on || partial) Ic(if (partial) Icons.Minus else Icons.Check, 14.dp, C.onPrimary)
}
/** A tick box with its words; the whole row ticks it. Without words give a `label`. */
@Composable
fun CheckBox(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, text: String? = null, label: String? = null, partial: Boolean = false, style: TextStyle = T.sm, content: (@Composable () -> Unit)? = null) = Row(
    modifier.toggleable(checked, role = Role.Checkbox, onValueChange = onChange).label(label).defaultMinSize(48.dp, 48.dp), Arrangement.spacedBy(8.dp, if (text == null && content == null) Alignment.CenterHorizontally else Alignment.Start), Alignment.CenterVertically,
) { Mark(checked, partial); if (text != null) Txt(text, style); content?.invoke() }
@Composable
fun RadioRow(checked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) = Row(
    modifier.selectable(checked, role = Role.RadioButton, onClick = onClick).defaultMinSize(minHeight = 48.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) {
    Box(Modifier.size(20.dp).border(2.dp, if (checked) C.primary else C.mutedForeground, R4.full), Alignment.Center) { if (checked) Box(Modifier.size(10.dp).background(C.primary, R4.full)) }
    content()
}
@Composable
fun Toggle(checked: Boolean, onChange: (Boolean) -> Unit, label: String?) = Box(
    (if (label == null) Modifier else Modifier.toggleable(checked, role = Role.Switch, onValueChange = felt(onChange)).label(label)).size(44.dp), Alignment.CenterStart,
) {
    Box(Modifier.fillMaxWidth().height(24.dp).background(if (checked) C.primary else C.input, R4.full))
    Box(Modifier.offset(x = if (checked) 22.dp else 2.dp).size(20.dp).raised(R4.full).background(C.background, R4.full))
}
/** A switch at the end of its words; the whole row turns it. */
@Composable
fun ToggleRow(checked: Boolean, onChange: (Boolean) -> Unit, words: @Composable ColumnScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = felt(onChange)), Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
) { Column(Modifier.weight(1f), content = words); Toggle(checked, onChange, null) }

/** Something that is not a field but can be brought into view and read out by `focus`. */
fun Modifier.focusTarget(focus: FocusRequester) = focusRequester(focus).focusable()

/** A field under its name. */
@Composable
fun Labeled(label: String, modifier: Modifier = Modifier, style: TextStyle = T.xs.medium, gap: Dp = 6.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier, Arrangement.spacedBy(gap)) { Txt(label, style, Modifier.clearAndSetSemantics { }); content() }

@Composable
fun Modifier.field(active: Boolean) = clip(R4.field).background(if (active) C.muted.alpha(0.8f) else C.muted).ruleBottom(if (active) C.primary else C.input, 2.dp)

enum class Typing(val keyboard: KeyboardType) { text(KeyboardType.Text), number(KeyboardType.Number), decimal(KeyboardType.Decimal), /** Never shown, learnt or suggested. */ password(KeyboardType.Password), /** Of a server: as it is written. */ address(KeyboardType.Uri) }
/** A text field. `lines` over 1 makes it grow from that height; `onSubmit` runs on the keyboard's action key, which a taller field without it keeps for line breaks. */
@Composable
fun Input(
    value: String, onChange: (String) -> Unit, label: String?, modifier: Modifier = Modifier, placeholder: String = "", typing: Typing = Typing.text, multiline: Boolean = false, minHeight: Dp = 80.dp, max: Int = Int.MAX_VALUE,
    invalid: String? = null, style: TextStyle = T.control, focus: FocusRequester? = null, search: Boolean = false, onBlur: () -> Unit = {}, start: Dp = 12.dp, end: Dp = 12.dp, autoFocus: Boolean = false, onSubmit: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val manager = LocalFocusManager.current; val target = focus ?: remember { FocusRequester() }
    LaunchedEffect(Unit) { if (autoFocus) target.requestFocus() }
    val size = if (multiline || wide) style else style.size(T.base.fontSize)
    // Holds the cursor, after the text in a field that opens ready to type; the words are the caller's.
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(if (autoFocus) value.length else 0))) }; var last by remember(value) { mutableStateOf(value) }
    BasicTextField(
        field.copy(text = value), { typed -> field = typed; if (typed.text != last) { last = typed.text; onChange((if (typing == Typing.decimal) typed.text.replace(',', '.') else typed.text).take(max)) } },
        modifier.fillMaxWidth().focusRequester(target).onFocusChanged { if (focused && !it.isFocused) onBlur(); focused = it.isFocused }.semantics { if (label != null) contentDescription = label; if (invalid != null) error(invalid) },
        textStyle = size.copy(color = C.foreground), cursorBrush = SolidColor(C.primary), singleLine = !multiline,
        keyboardOptions = KeyboardOptions(if (search || typing != Typing.text) KeyboardCapitalization.None else KeyboardCapitalization.Sentences, if (typing == Typing.password || typing == Typing.address) false else null, typing.keyboard, imeAction = if (search) ImeAction.Search else if (multiline && onSubmit == null) ImeAction.Default else ImeAction.Done),
        visualTransformation = if (typing == Typing.password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardActions = KeyboardActions { onSubmit?.invoke(); if (!multiline) manager.clearFocus() },
        decorationBox = { inner ->
            Box(Modifier.field(focused || invalid != null).then(if (multiline) Modifier.heightIn(min = minHeight).padding(start, 8.dp, end, 8.dp) else Modifier.heightIn(min = 44.dp).padding(start = start, end = end)), if (multiline) Alignment.TopStart else Alignment.CenterStart) {
                if (value.isEmpty() && placeholder.isNotEmpty()) Txt(placeholder, size.muted, Modifier.clearAndSetSemantics { }, if (multiline) Int.MAX_VALUE else 1)
                inner()
            }
        },
    )
}
/** A whole number typed freely and passed on once it is one, `null` when the field is emptied; leaving the field shows what was kept. */
@Composable
fun NumberInput(value: Int?, onChange: (Int?) -> Unit, label: String?, modifier: Modifier = Modifier, placeholder: String = "", invalid: String? = null, style: TextStyle = T.control, max: Int = 6) {
    var typed by remember { mutableStateOf(value?.toString().orEmpty()) }; var seen by remember { mutableStateOf(value) }
    val keep = { if (typed.toIntOrNull() != value) typed = value?.toString().orEmpty() }
    if (seen != value) { seen = value; keep() }
    Input(typed, { text -> text.filter(Char::isDigit).let { typed = it; onChange(it.toIntOrNull()) } }, label, modifier, placeholder, Typing.number, max = max, invalid = invalid, style = style, onBlur = keep)
}

@Composable
private fun FieldButton(shown: String, icon: Char, label: String?, modifier: Modifier, enabled: Boolean = true, active: Boolean = false, invalid: String? = null, faint: Boolean = false, style: TextStyle, expandable: Modifier = Modifier, onClick: () -> Unit) = Row(
    modifier.fillMaxWidth().dimmed(!enabled).field(active || invalid != null).clickable(enabled, role = Role.DropdownList, onClick = onClick).then(expandable).semantics { if (label != null) { contentDescription = label; stateDescription = shown }; if (invalid != null) error(invalid) }.heightIn(min = 44.dp).padding(horizontal = 12.dp),
    Arrangement.spacedBy(8.dp, Alignment.Start), Alignment.CenterVertically,
) { Txt(shown.ifEmpty { "—" }, style.copy(color = if (faint) C.mutedForeground else C.foreground), Modifier.weight(1f), 1); Ic(icon, color = if (icon == Icons.ChevronDown) C.mutedForeground else C.foreground) }

/** Android's own dialogs follow the theme of the app: the window's is the light one. */
private val pickerContext @Composable get() = LocalContext.current.let { if (C.dark) ContextThemeWrapper(it, R.style.Picker_Dark) else it }
/** The platform's calendar; the value is `YYYY-MM-DD`, empty when cleared. */
@Composable
fun DateField(value: String, onChange: (String) -> Unit, label: String?, modifier: Modifier = Modifier, min: String? = null, max: String? = null, invalid: String? = null) {
    val context = pickerContext; val clear = t("rating.clear")
    fun day(text: String?) = text?.takeIf(::isDay)?.let(LocalDate::parse)
    fun millis(day: LocalDate) = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    FieldButton(if (day(value) == null) "" else formatDate(value, i18n.lang), Icons.CalendarDays, label, modifier, invalid = invalid, style = if (wide) T.control else T.base.copy(fontFamily = Fonts.control)) {
        val from = day(value) ?: LocalDate.now()
        DatePickerDialog(context, { _, y, m, d -> onChange("${LocalDate.of(y, m + 1, d)}") }, from.year, from.monthValue - 1, from.dayOfMonth).apply {
            day(min)?.let { datePicker.minDate = millis(it) }; day(max)?.let { datePicker.maxDate = millis(it) }
            setButton(DialogInterface.BUTTON_NEUTRAL, clear) { _, _ -> onChange("") }
        }.show()
    }
}
/** The platform's clock; the value is `HH:MM`, empty when cleared. */
@Composable
fun TimeField(value: String, onChange: (String) -> Unit, label: String?, modifier: Modifier = Modifier) {
    val context = pickerContext; val clear = t("rating.clear")
    FieldButton(value, Icons.Clock, label, modifier, style = if (wide) T.control else T.base.copy(fontFamily = Fonts.control)) {
        TimePickerDialog(context, { _, h, m -> onChange("%02d:%02d".format(Locale.ROOT, h, m)) }, value.take(2).toIntOrNull() ?: 12, value.drop(3).toIntOrNull() ?: 0, true)
            .apply { setButton(DialogInterface.BUTTON_NEUTRAL, clear) { _, _ -> onChange("") } }.show()
    }
}

/** One of `options` (value to words), from a list that opens under the field. */
@Composable
fun <V> Select(value: V, options: List<Pair<V, String>>, onChange: (V) -> Unit, label: String?, modifier: Modifier = Modifier, placeholder: String = "", enabled: Boolean = true, invalid: String? = null, style: TextStyle = T.control) {
    var open by remember { mutableStateOf(false) }
    val chosen = options.find { it.first == value }?.second
    Box(modifier) {
        FieldButton(chosen ?: placeholder, Icons.ChevronDown, label, Modifier, enabled, open, invalid, chosen == null, style, Modifier.expandable(open) { open = !open }) { open = true }
        val row = @Composable { option: V, words: String -> MenuRow({ open = false; if (option != value) onChange(option) }, chosen = option == value, role = Role.RadioButton, tick = true) { Txt(words, T.of(14, 20, Fonts.control)) } }
        if (open && options.size > MENU_ROOM) ChoiceSheet(label.orEmpty(), options, { open = false }, row = row)
        else if (open) Popover({ open = false }, Align.start, pad = 4.dp, minWidth = 192.dp) { options.forEach { (option, words) -> row(option, words) } }
    }
}

/** Takes only `height` of the page while it can be touched over `reach`. */
private fun Modifier.slim(height: Dp, reach: Dp) = layout { measurable, limits -> val it = measurable.measure(limits.copy(minHeight = reach.roundToPx(), maxHeight = reach.roundToPx())); layout(it.width, height.roundToPx()) { it.place(0, (height.roundToPx() - it.height) / 2) } }
/** A track that answers to taps, drags and the screen reader. */
@Composable
fun Slider(value: Int, onChange: (Int) -> Unit, range: IntRange, label: String, modifier: Modifier = Modifier, valueText: String? = null) {
    val state = remember(range) { SliderState(value.toFloat(), trackRange = range.first.toFloat()..range.last.toFloat()) }
    if (state.value.roundToInt() != value) state.value = value.toFloat()
    val touched = remember { MutableInteractionSource() }; val focused by touched.collectIsFocusedAsState()
    val move = { typed: Float -> typed.roundToInt().coerceIn(range).let { if (it != value) onChange(it) } }
    // Android's slider keeps what it is and what it is called apart, and a screen reader stops twice, once on a control without a name: here it is all one.
    Box(modifier.slim(8.dp, 32.dp).clearAndSetSemantics {
        contentDescription = label; if (valueText != null) stateDescription = valueText
        progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat()); setProgress { move(it); true }
    }) { androidx.compose.material3.Slider(
        state, move, interactionSource = touched,
        thumb = { Box(Modifier.size(20.dp).background(if (focused) C.foreground else C.background, R4.full).border(2.dp, C.primary, R4.full)) },
        track = { // as wide as the control: the knob stops half its width before each end
            val colors = C
            Box(Modifier.fillMaxWidth().height(8.dp).drawBehind {
                val end = 10.dp.toPx(); val all = size.copy(width = size.width + 2 * end); val round = CornerRadius(size.height / 2); val done = (value - range.first) / (range.last - range.first).coerceAtLeast(1).toFloat()
                drawRoundRect(colors.secondary, Offset(-end, 0f), all, round); drawRoundRect(colors.primary, Offset(-end, 0f), all.copy(width = end + done * size.width), round)
            })
        },
    ) }
}
@Composable
fun ProgressBar(share: Float, modifier: Modifier = Modifier, color: Color, height: Dp) =
    Box(modifier.fillMaxWidth().height(height).clip(R4.full).background(C.secondary)) { Box(Modifier.fillMaxHeight().fillMaxWidth(share.coerceIn(0f, 1f)).background(color)) }

/**
 * Things side by side over the whole width, `columns` to a row and fewer when the longest word of one would not fit. `even`: all as wide, in a grid;
 * otherwise a row is shared by what each needs.
 */
@Composable
fun Shares(modifier: Modifier, gap: Dp, columns: Int, even: Boolean = false, content: @Composable () -> Unit) = Layout(content, modifier) { parts, limits ->
    val space = gap.roundToPx(); val words = parts.map { it.minIntrinsicWidth(Constraints.Infinity) }; val lines = parts.map { it.maxIntrinsicWidth(Constraints.Infinity) }
    fun widths(row: List<Int>, across: Int): List<Int>? {
        val free = limits.maxWidth - space * (across - 1); val own = if (even) null else if (row.sumOf(lines::get) <= free) lines else words
        return if (own == null) row.map { free / across }.takeIf { row.all { at -> words[at] <= free / across } } else (free - row.sumOf(own::get)).takeIf { it >= 0 }?.let { spare -> row.map { own[it] + spare / row.size } }
    }
    val rows = (1..columns).firstNotNullOfOrNull { r -> val across = (columns + r - 1) / r; parts.indices.chunked(across).map { row -> row to (widths(row, if (even) across else row.size) ?: return@firstNotNullOfOrNull null) } }
        ?: parts.indices.map { listOf(it) to listOf(limits.maxWidth) }
    val placed = rows.map { (row, widths) ->
        val height = row.indices.maxOf { parts[row[it]].maxIntrinsicHeight(widths[it]) }
        row.mapIndexed { i, at -> parts[at].measure(Constraints.fixed(widths[i], height)) }
    }
    val between = if (even) space else 0
    layout(limits.maxWidth, placed.sumOf { it[0].height } + between * (placed.size - 1).coerceAtLeast(0)) {
        var y = 0
        placed.forEach { row -> var x = 0; row.forEach { it.place(x, y); x += it.width + space }; y += row[0].height + between }
    }
}
/** One of many, as a grid of filled buttons. `name` replaces a glyph for a screen reader. */
class Choice<V>(val value: V, val text: String, val name: String? = null, val enabled: Boolean = true)
@Composable
fun <V> Choices(label: String, value: V, options: List<Choice<V>>, onChange: (V) -> Unit, columns: Int, enabled: Boolean = true, style: TextStyle = T.of(14, 17.5).num.medium.center) = Shares(Modifier.fillMaxWidth().selectableGroup().label(label), 6.dp, columns, even = true) {
    options.forEach { option ->
        val on = option.value == value
        Box(Modifier.dimmed(!(enabled && option.enabled)).heightIn(min = 44.dp).clip(R4.md).background(if (on) C.primary else C.background).border(1.dp, if (on) C.primary else C.input, R4.md)
            .selectable(on, enabled && option.enabled, Role.RadioButton) { onChange(option.value) }.label(option.name).padding(6.dp, 4.dp), Alignment.Center) { Txt(option.text, style.copy(color = if (on) C.onPrimary else C.foreground)) }
    }
}

/** Underlined tabs: on phones they share the width, on wide screens or when `lined` they line up on the left; what does not fit goes on in a second row. `boxed` fills the chosen one instead. */
@Composable
fun <V> Tabs(value: V, tabs: List<Pair<V, String>>, onChange: (V) -> Unit, modifier: Modifier = Modifier, boxed: Boolean = false, lined: Boolean = false, bare: Boolean = false, mark: (V) -> (@Composable () -> Unit)? = { null }) {
    val roomy = (wide || lined) && !boxed
    val each = @Composable {
        tabs.forEach { (tab, words) ->
            val on = tab == value
            Row(
                Modifier.selectable(on, role = Role.Tab) { onChange(tab) }
                    .then(if (boxed) Modifier.heightIn(min = 36.dp).clip(R4.sm).background(if (on) C.background else Color.Transparent).padding(8.dp, 4.dp) else Modifier.heightIn(min = if (lined) 36.dp else 44.dp).ruleBottom(if (on) C.primary else Color.Transparent, 2.dp).padding(bottom = 6.dp)),
                Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
            ) {
                Txt(words, (if (boxed || roomy) T.of(14, 17.5, Fonts.control) else T.of(12, 15, Fonts.control)).medium.center.copy(color = if (on) (if (boxed) C.foreground else C.primary) else C.mutedForeground), Modifier.weight(1f, false))
                mark(tab)?.invoke()
            }
        }
    }
    val row = if (boxed) modifier.clip(R4.md).background(C.muted).padding(4.dp) else if (bare) modifier else modifier.fillMaxWidth().padding(bottom = if (lined) 4.dp else 20.dp).ruleBottom()
    if (roomy) FlowRow(row, Arrangement.spacedBy(24.dp)) { each() } else Shares(row, if (boxed) 0.dp else 8.dp, tabs.size, content = each)
}

/** Content folded behind a line of words. */
@Composable
fun Details(summary: String, modifier: Modifier = Modifier, startOpen: Boolean = false, style: TextStyle = T.sm.muted.medium, minHeight: Dp = 44.dp, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(startOpen) }
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.unfold(open) { open = !open }.heightIn(min = minHeight), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            ProvideTextStyle(style) { Ic(if (open) Icons.ChevronDown else Icons.ChevronRight); Txt(summary) }
        }
        if (open) content()
    }
}
