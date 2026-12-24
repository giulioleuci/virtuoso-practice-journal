package com.virtuoso.practicejournal.feature.metronome.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.audio.Metronome
import com.virtuoso.practicejournal.core.audio.ReferenceTone
import com.virtuoso.practicejournal.core.audio.keepPlaying
import com.virtuoso.practicejournal.core.domain.ACCENT_PATTERNS
import com.virtuoso.practicejournal.core.domain.BEAT_CHOICES
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.BeatAccent
import com.virtuoso.practicejournal.core.domain.ClickLevel
import com.virtuoso.practicejournal.core.domain.ClickSettings
import com.virtuoso.practicejournal.core.domain.DROPOUT_BARS
import com.virtuoso.practicejournal.core.domain.Dropout
import com.virtuoso.practicejournal.core.domain.DropoutStrength
import com.virtuoso.practicejournal.core.domain.Meter
import com.virtuoso.practicejournal.core.domain.MetronomeConfig
import com.virtuoso.practicejournal.core.domain.MetronomePreset
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.SLIDER_BPM_MAX
import com.virtuoso.practicejournal.core.domain.accentAt
import com.virtuoso.practicejournal.core.domain.audible
import com.virtuoso.practicejournal.core.domain.barBeats
import com.virtuoso.practicejournal.core.domain.beatSeconds
import com.virtuoso.practicejournal.core.domain.beatSubdivisions
import com.virtuoso.practicejournal.core.domain.clampBpm
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.meterLabel
import com.virtuoso.practicejournal.core.domain.next
import com.virtuoso.practicejournal.core.domain.rhythmGlyphs
import com.virtuoso.practicejournal.core.domain.tap
import com.virtuoso.practicejournal.core.domain.text
import com.virtuoso.practicejournal.core.ui.Align
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalWindow
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.MenuLabel
import com.virtuoso.practicejournal.core.ui.MenuRow
import com.virtuoso.practicejournal.core.ui.MenuRule
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Popover
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Slider
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.ToggleRow
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.dashed
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.field
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.line
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.paperRaised
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.rememberPicker
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.share
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.undoable
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.metronome.domain.exportPresets
import com.virtuoso.practicejournal.feature.metronome.domain.parsePresets
import com.virtuoso.practicejournal.graph
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Keeps the screen awake while `on`: practice happens with the instrument in hand. */
@Composable
fun KeepAwake(on: Boolean) { val view = LocalView.current; DisposableEffect(view, on) { view.keepScreenOn = on; onDispose { view.keepScreenOn = false } } }

/** A metronome that lives as long as the screen that shows it. */
@Composable
fun rememberMetronome(settings: ClickSettings): Metronome {
    val metronome = remember { Metronome() }
    SideEffect { metronome.settings = settings }
    val context = LocalContext.current
    LifecycleStartEffect(Unit) { context.keepPlaying(false); onStopOrDispose { if (metronome.on) context.keepPlaying(true) } }
    DisposableEffect(Unit) { onDispose { metronome.stop(); context.keepPlaying(false) } }
    return metronome
}
@Composable
fun rememberReferenceTone(): ReferenceTone {
    val tone = remember { ReferenceTone { toast(t("practice.referenceError")) } }
    LifecycleStartEffect(Unit) { onStopOrDispose { tone.stop() } }
    return tone
}

/** Milliseconds since `beat` began, up to `length`, for the drawing alone. */
@Composable
private fun sinceBeat(beat: Int, length: Int): () -> Float {
    val time = remember { Animatable(0f) }
    LaunchedEffect(beat) { time.snapTo(0f); if (beat > 0) time.animateTo(length.toFloat(), tween(length, easing = LinearEasing)) }
    return { time.value }
}

/** One bar per beat, its height the accent (taller is louder, dashed is silent). With `onAccents` a tap on a beat changes its accent; a second row of dots follows the second voice. */
@Composable
fun BeatDots(metronome: Metronome, beatsPerBar: Int, click: ClickLevel?, accents: List<BeatAccent>?, polyBeats: Int?, dense: Boolean = false, onAccents: (List<BeatAccent>) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) {
    val levels = List(beatsPerBar) { accentAt(it, beatsPerBar, accents) }; val pulse = metronome.pulse; val time = sinceBeat(pulse, 300)
    val quiet = C.foreground.alpha(0.6f)
    FlowRow(Modifier.fillMaxWidth()) {
        levels.forEachIndexed { i, level ->
            val active = pulse > 0 && (pulse - 1) % beatsPerBar == i && audible(pulse - 1, beatsPerBar, click)
            Box(Modifier.weight(1f).widthIn(min = 28.dp).heightIn(min = if (dense) 36.dp else 44.dp).press(t("metronome.beatAccent", "beat" to i + 1, "accent" to t("accent.$level"))) { onAccents(levels.mapIndexed { j, a -> if (j == i) a.next else a }) }, Alignment.Center) {
                Box(Modifier.size(10.dp, when (level) { BeatAccent.weak -> 8.dp; BeatAccent.medium -> 16.dp; else -> 24.dp }).graphicsLayer { alpha = if (active) 1 - 0.65f * time() / 300 else if (metronome.on) 0.35f else 1f }
                    .then(if (level == BeatAccent.mute) Modifier.dashed(quiet, 4.dp) else Modifier.background(if (level == BeatAccent.strong) C.primary else quiet, R4.sm)))
            }
        }
    }
    if (polyBeats != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(polyBeats) { i -> Box(Modifier.size(8.dp).clip(R4.full).background(if (pulse > 0 && (pulse - 1) % polyBeats == i) C.foreground.alpha(0.7f) else Color.Transparent).border(1.dp, C.mutedForeground.alpha(0.4f), R4.full)) }
    }
}

/** One clockwise turn per beat from the left mark, where the click sounds; the ticks split the turn into the beat's subdivisions, so that the eye counts them.
 *  Each beat starts the turn again, so it cannot drift from the click. Without animations nothing turns, and the beat dots carry the pulse. */
@Composable
fun Pendulum(metronome: Metronome, bpm: Int, beatsPerBar: Int, meter: Meter?, subdivisionPulse: Boolean, modifier: Modifier = Modifier.size(64.dp)) {
    val context = LocalContext.current; val still = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    if (still) return Box(modifier)
    val pulse = metronome.pulse; val beat = maxOf(0, pulse - 1); val running = pulse > 0; val parts = beatSubdivisions(meter, beat); val accent = running && beat % barBeats(meter, beatsPerBar) == 0
    val length = (beatSeconds(meter, beat, bpm) * 1000).toInt(); val time = sinceBeat(pulse, length)
    Canvas(modifier) {
        val unit = size.minDimension / 48; val now = if (running) time() else 0f
        fun ring(color: Color, width: Float = 1.5f, scale: Float = 1f) = drawCircle(color, 20 * unit * scale, style = Stroke(width * unit * scale))
        fun around(share: Float) = (share * 2 * PI).let { center - Offset(cos(it).toFloat(), sin(it).toFloat()) * (20 * unit) }
        ring(C.border)
        repeat(parts) { drawCircle(if (it == 0) C.primary else C.mutedForeground.alpha(0.6f), (if (it == 0) 3.5f else 2f) * unit, around(it / parts.toFloat())) }
        if (running) {
            val left = 1 - now / (if (accent) 350 else 300)
            if (left > 0) if (accent) ring(C.primary.alpha(left), 2.5f, 1 + 0.06f * left) else ring(C.mutedForeground.alpha(0.55f * left))
            // Fainter than the beat: a flash of the ring as the hand reaches each tick.
            if (subdivisionPulse) for (k in 1 until parts) { val since = now - k * length / parts.toFloat(); if (since in 0f..250f) ring(C.mutedForeground.alpha(0.3f * (1 - since / 250))) }
        }
        rotate(360 * now / length) { drawLine(C.primary, center, center - Offset(17 * unit, 0f), 2.5f * unit, StrokeCap.Round) }
        drawCircle(if (accent) C.primary else C.background, 3 * unit); drawCircle(C.primary, 3 * unit, style = Stroke(1.5f * unit))
    }
}

// ---------- What shapes the click ----------

private fun clickChoices(beatsPerBar: Int, now: ClickLevel) = ClickLevel.entries.filter { it != ClickLevel.oneThree || beatsPerBar == 4 || now == it }
@Composable
private fun dropouts() = listOf<Dropout?>(null) + DropoutStrength.entries.map { Dropout.Random(it) } + DROPOUT_BARS.map { (on, off) -> Dropout.Bars(on, off) }
@Composable
private fun dropoutName(d: Dropout?) = when (d) { null -> t("dropout.off"); is Dropout.Random -> t("dropout.${d.strength}"); is Dropout.Bars -> t("dropout.bars", "on" to d.on, "off" to d.off) }
private val SECOND_VOICES = listOf(null, 2, 3, 4, 5, 7)
@Composable
private fun voiceName(beats: Int?) = if (beats == null) t("metronome.secondVoiceOff") else t("metronome.secondVoiceBeats", "count" to beats)

/** A small label over the current choice, which opens its menu. */
@Composable
private fun ClickMenu(label: String, value: String, modifier: Modifier, spoken: String = value, enabled: Boolean = true, lines: Int = 1, num: Boolean = true, align: Align = Align.center, up: Boolean = false, width: Dp? = null, menu: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(R4.sm).press("$label: $spoken", enabled) { open = true }.expandable(open) { open = !open }.padding(top = 6.dp), Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) {
            Txt(label, T.of(11, 16.5).muted, lines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Txt(value, T.sm.center.let { if (num) it.num else it }, Modifier.weight(1f, false), lines); Ic(Icons.ChevronDown, 14.dp, C.mutedForeground) }
        }
        if (open) Popover({ open = false }, align, up, width, 4.dp) { menu { open = false } }
    }
}
@Composable
private fun <V> MenuChoices(options: List<V>, value: V, num: Boolean = false, name: @Composable (V) -> String, onPick: (V) -> Unit) = options.forEach { option ->
    MenuRow({ onPick(option) }, chosen = option == value, tick = true, role = Role.RadioButton) { Txt(name(option), T.of(14, 20, Fonts.control).let { if (num) it.num else it }) }
}
@Composable
private fun ClickMenus(c: MetronomeConfig, onChange: (MetronomeConfig) -> Unit, flash: Boolean, onFlash: (Boolean) -> Unit, clicks: Boolean, onClicks: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().ruleTop().padding(top = 8.dp), Arrangement.spacedBy(4.dp)) {
    val third = Modifier.weight(1f)
    ClickMenu(t("practice.beatsPerBar"), "${c.beatsPerBar}", third, enabled = !c.meter.irregular, align = Align.start) { close ->
        MenuChoices(BEAT_CHOICES, c.beatsPerBar, true, { "$it" }) { onChange(c.copy(beatsPerBar = it, accents = null)); close() }
        MenuRule(); MenuLabel(t("metronome.patterns"))
        ACCENT_PATTERNS.forEach { (name, accents) -> MenuItem(t("pattern.$name")) { onChange(c.copy(beatsPerBar = accents.size, accents = accents)); close() } }
        MenuRule(); MenuLabel(t("metronome.secondVoice"))
        MenuChoices(SECOND_VOICES, c.polyBeats, name = { voiceName(it) }) { onChange(c.copy(polyBeats = it)); close() }
    }
    ClickMenu(t("practice.meter"), meterLabel(c.meter, i18n, true), third, meterLabel(c.meter, i18n), up = true, width = 288.dp) { close ->
        Cells(Meter.entries, 2) { m -> MenuChoices(listOf(m), c.meter, true, { meterLabel(it, i18n) }) { onChange(c.copy(meter = it, accents = null)); close() } }
        MenuRule()
        CheckBox(flash, onFlash, Modifier.fillMaxWidth().padding(horizontal = 8.dp), t("practice.subdivisionPulse")); CheckBox(clicks, onClicks, Modifier.fillMaxWidth().padding(horizontal = 8.dp), t("practice.subdivisionClicks"))
    }
    val level = t("click.${c.click.key}")
    ClickMenu(t("practice.clickLevel"), level, third, level + if (c.dropout == null) "" else ", ${t("dropout.title")}: ${dropoutName(c.dropout)}", lines = 2, num = false, align = Align.end) { close ->
        MenuChoices(clickChoices(c.beatsPerBar, c.click), c.click, name = { t("click.${it.key}") }) { onChange(c.copy(click = it)); close() }
        MenuRule(); MenuLabel(t("dropout.title"))
        MenuChoices(dropouts(), c.dropout, name = { dropoutName(it) }) { onChange(c.copy(dropout = it)); close() }
    }
}

/** Practice mode: one button that names the click setup and opens all that shapes it in a sheet. A change of bar or meter forgets the accents. */
@Composable
fun ClickOptions(c: MetronomeConfig, onChange: (MetronomeConfig) -> Unit, note: NoteVal, onNote: (NoteVal) -> Unit, flash: Boolean, onFlash: (Boolean) -> Unit, clicks: Boolean, onClicks: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }; val title = t("practice.clickOptions")
    IconBtn(Icons.SlidersHorizontal, "$title: ${listOf("${c.beatsPerBar}", meterLabel(c.meter, i18n, true), note.glyph, t("click.${c.click.key}")).joinToString(" · ")}", look = Look.outline) { open = true }
    if (open) Sheet(title, { open = false }, footer = { Btn(t("common.close"), null, Modifier.fillMaxWidth()) { open = false } }) {
        val group = @Composable { label: String, body: @Composable () -> Unit -> Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) { Txt(label, T.xs.medium.muted); body() } }
        val words = T.of(14, 17.5).medium.center
        t("practice.beatsPerBar").let { label -> group(label) { Choices(label, c.beatsPerBar, BEAT_CHOICES.map { Choice(it, "$it") }, { onChange(c.copy(beatsPerBar = it, accents = null)) }, 5, enabled = !c.meter.irregular) } }
        t("practice.meter").let { label -> group(label) { Choices(label, c.meter, Meter.entries.map { Choice(it, meterLabel(it, i18n, true), meterLabel(it, i18n)) }, { onChange(c.copy(meter = it, accents = null)) }, 3) } }
        t("practice.noteLabel").let { label -> group(label) { Choices(label, note, (NoteVal.simple + NoteVal.compound).map { Choice(it, it.glyph, t("note.${it.key}")) }, onNote, 4, style = T.of(16, 16).center) } }
        t("practice.clickLevel").let { label -> group(label) { Choices(label, c.click, clickChoices(c.beatsPerBar, c.click).map { Choice(it, t("click.${it.key}")) }, { onChange(c.copy(click = it)) }, 2, style = words) } }
        ToggleRow(clicks, onClicks) { Txt(t("practice.subdivisionClicks"), T.sm) }
        ToggleRow(flash, onFlash) { Txt(t("practice.subdivisionPulse"), T.sm) }
        Details(t("practice.moreClickOptions"), Modifier.ruleTop(), style = T.sm.medium.muted) {
            Column(Modifier.padding(vertical = 8.dp), Arrangement.spacedBy(16.dp)) {
                group(t("metronome.patterns")) { Cells(ACCENT_PATTERNS.toList(), 3, gap = 6.dp) { (name, accents) -> Btn({ onChange(c.copy(beatsPerBar = accents.size, accents = accents)) }, Modifier.fillMaxWidth(), Look.outline, Size.sm) { Txt(t("pattern.$name"), T.sm.center) } } }
                t("metronome.secondVoice").let { label -> group(label) { Choices(label, c.polyBeats, SECOND_VOICES.map { Choice(it, voiceName(it)) }, { onChange(c.copy(polyBeats = it)) }, 3, style = words) } }
                t("dropout.title").let { label -> group(label) { Choices(label, c.dropout, dropouts().map { Choice(it, dropoutName(it)) }, { onChange(c.copy(dropout = it)) }, 2, style = words) } }
            }
        }
    }
}

// ---------- The free metronome ----------

/** Saved metronome setups: load, rename, duplicate, delete with undo, and share as a file. */
@Composable
private fun PresetsSheet(current: MetronomePreset, onLoad: (MetronomePreset) -> Unit, onClose: () -> Unit) {
    val presets = live { profiles.profile?.metronomePresets }.orEmpty(); val context = LocalContext.current
    val store = { next: List<MetronomePreset> -> graph.profiles.update { it.copy(metronomePresets = next) } }
    val suggested = t("metronome.presetName", "beats" to current.beatsPerBar, "meter" to meterLabel(current.meter, i18n, true), "bpm" to current.bpm)
    var name by remember { mutableStateOf(suggested) }; var renaming by remember { mutableStateOf<MetronomePreset?>(null) }
    val add = { if (name.isNotBlank()) attempt { store(presets + current.copy(id = "${UUID.randomUUID()}", name = name.trim())) } }
    val pick = rememberPicker(t("presets.importInvalid")) { text -> val read = parsePresets(text); if (attempt { store(presets + read) }) toast(t("presets.imported", "count" to read.size)) }
    Sheet(t("metronome.presets"), onClose, footer = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Input(name, { name = it }, t("presets.name"), Modifier.weight(1f), max = 60, onSubmit = add); Btn(t("presets.save"), onClick = add) }
        Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
            Btn(t("presets.import"), null, Modifier.weight(1f), Look.outline, onClick = pick)
            Btn(t("presets.export"), null, Modifier.weight(1f), Look.outline, enabled = presets.isNotEmpty()) { context.share("metronome-presets.json", exportPresets(presets)) }
        }
    }) {
        if (presets.isEmpty()) Txt(t("presets.empty"), T.sm.muted)
        Ruled(presets) { p ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val draft = renaming?.takeIf { it.id == p.id }
                if (draft != null) Input(draft.name, { renaming = draft.copy(name = it) }, t("presets.rename"), Modifier.weight(1f), max = 60, autoFocus = true, onBlur = { renaming = null }) {
                    if (draft.name.isNotBlank()) attempt { store(presets.map { if (it.id == p.id) p.copy(name = draft.name.trim()) else it }) }
                    renaming = null
                } else Column(Modifier.weight(1f).press { onLoad(p); onClose() }.heightIn(min = 48.dp), Arrangement.Center) {
                    Txt(p.name, T.sm.medium, lines = 1); Txt("${p.bpm} · ${p.beatsPerBar} · ${meterLabel(p.meter, i18n, true)}", T.xs.num.muted)
                }
                MenuButton("${t("common.more")}: ${p.name}") { close ->
                    MenuItem(t("presets.rename")) { renaming = p; close() }
                    MenuItem(t("presets.duplicate")) { attempt { store(presets.flatMap { if (it.id == p.id) listOf(it, it.copy(id = "${UUID.randomUUID()}", name = "${it.name} 2".take(60))) else listOf(it) }) }; close() }
                    MenuItem(t("presets.delete")) { undoable(t("presets.deleted"), { store(presets.filter { it.id != p.id }) }) { store(presets) }; close() }
                }
            }
        }
    }
}

/** A tap that sets the tempo once there are two. */
@Composable
fun rememberTap(onTempo: (Int) -> Unit): () -> Unit { val taps = remember { mutableListOf<Long>() }; return { val (kept, bpm) = tap(taps.toList(), SystemClock.uptimeMillis()); taps.clear(); taps += kept; bpm?.let(onTempo) } }
/** The buttons that move the tempo: `middle` stands between the slower and the faster ones. */
@Composable
fun TempoSteps(bpm: Int, onChange: (Int) -> Unit, look: Look = Look.outline, middle: @Composable (Modifier) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
    listOf(-5, -1, 0, 1, 5).forEach { d ->
        if (d == 0) middle(Modifier.weight(1f))
        else Btn({ onChange(clampBpm(bpm + d)) }, Modifier.weight(1f), look, Size.icon, label = t(if (d < 0) "practice.bpmDecrease" else "practice.bpmIncrease", "step" to abs(d))) { Txt(if (d > 0) "+$d" else "$d", LocalTextStyle.current.num) }
    }
}

/** Free-practice metronome: no task, no log, just tempo and meter. */
@Composable
fun MetronomeScreen() = Page(narrow = true) {
    var bpm by remember { mutableIntStateOf(80) }; var config by remember { mutableStateOf(MetronomeConfig(1)) }; var muted by remember { mutableStateOf(false) }; var presets by remember { mutableStateOf(false) }
    // Like the rest of the free metronome, the aids for the subdivision start off at every visit.
    var flash by remember { mutableStateOf(false) }; var clicks by remember { mutableStateOf(false) }
    val beats = barBeats(config.meter, config.beatsPerBar); val now = config.copy(beatsPerBar = beats)
    val metronome = rememberMetronome(ClickSettings(bpm, beats, muted, config.click, config.meter, clicks, config.accents, config.dropout, config.polyBeats, live { profiles.profile?.metronomeCountIn } ?: 1))
    val reference = rememberReferenceTone(); val roomy = wide; val height = LocalWindow.current.height; val digits = if (roomy) 128f else minOf(96f, height.value * 0.11f); val tapTempo = rememberTap { bpm = it }
    KeepAwake(metronome.on || reference.playing)
    PageHeader(t("practice.metronome"), true) {
        IconBtn(Icons.Bookmark, t("metronome.presets"), look = Look.outline) { presets = true }
        IconBtn(if (muted) Icons.VolumeX else Icons.Volume, t(if (muted) "practice.unmute" else "practice.mute"), look = Look.outline) { muted = !muted }
    }
    if (presets) PresetsSheet(MetronomePreset("", "", bpm, beats, config.meter, config.click, config.accents, config.dropout, config.polyBeats), { bpm = it.bpm; config = it.config }) { presets = false }
    Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 544.dp).fillMaxWidth().paperRaised().padding(if (roomy) 32.dp else 16.dp), Arrangement.spacedBy(if (roomy) 16.dp else 12.dp)) {
        Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            Pendulum(metronome, bpm, beats, config.meter, flash, Modifier.size(if (roomy) minOf(128.dp, height * 0.13f) else 64.dp))
            BeatDots(metronome, beats, config.click, config.accents, config.polyBeats) { config = now.copy(accents = it) }
        }
        val count = metronome.count
        Txt("${if (count > 0) count else bpm}", T.of(digits, digits).num.center.copy(color = if (count > 0) C.mutedForeground else C.foreground), Modifier.fillMaxWidth().then(if (count > 0) Modifier.clearAndSetSemantics { } else Modifier))
        TempoSteps(bpm, { bpm = it }) { Btn({ tapTempo() }, it, Look.outline, Size.icon) { Txt(t("metronome.tap"), LocalTextStyle.current, lines = 1) } }
        Slider(minOf(bpm, SLIDER_BPM_MAX), { bpm = it }, BPM_MIN..SLIDER_BPM_MAX, t("practice.bpmUnit"))
        ClickMenus(now, { config = it }, flash, { flash = it }, clicks) { clicks = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn({ reference.stop(); metronome.toggle() }, Modifier.weight(1f)) { Txt(t(if (metronome.on) "practice.stop" else "practice.start"), LocalTextStyle.current.size(16.sp).line(24)) }
            ReferenceButton(reference, Modifier.weight(1f)) { metronome.stop() }
        }
    }
}
/** Plays concert A; `before` silences what would sound over it. */
@Composable
fun ReferenceButton(reference: ReferenceTone, modifier: Modifier = Modifier, enabled: Boolean = true, before: () -> Unit) =
    Btn(t(if (reference.playing) "practice.stopReference" else "practice.playReference"), if (reference.playing) Icons.Square else Icons.Music, modifier, if (reference.playing) Look.secondary else Look.outline, Size.sm, enabled) { before(); reference.toggle() }

/** Rhythm editor: a text built with the Musical Rhythms glyphs (private-use characters), to copy into any text field. */
@Composable
fun RhythmsScreen() = Page(narrow = true) {
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }; var search by rememberSaveable { mutableStateOf("") }; val context = LocalContext.current
    val big = T.of(30, 48); val put = { next: String -> text = TextFieldValue(next, TextRange(next.length)) }
    PageHeader(t("rhythms.title"), true)
    Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        BasicTextField(text, { text = it }, Modifier.fillMaxWidth().label(t("rhythms.text")), textStyle = big.copy(color = C.foreground), cursorBrush = SolidColor(C.primary), decorationBox = { inner ->
            Box(Modifier.field(false, true).heightIn(min = 162.dp).padding(12.dp, 8.dp)) { if (text.text.isEmpty()) Txt(t("rhythms.placeholder"), big.muted, Modifier.clearAndSetSemantics { }); inner() }
        })
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val some = text.text.isNotEmpty()
            Btn(t("rhythms.copy"), Icons.Copy, enabled = some) { context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(null, text.text)); toast(t("rhythms.copied")) }
            Btn(t("rhythms.backspace"), Icons.Backspace, look = Look.outline, enabled = some) { put(text.text.dropLast(1)) }
            Btn(t("rhythms.clear"), Icons.Trash, look = Look.outline, enabled = some) { put("") }
        }
        Input(search, { search = it }, t("rhythms.search"), placeholder = t("rhythms.search"), search = true)
        val needle = search.trim().lowercase()
        rhythmGlyphs.forEach { group ->
            val hits = group.glyphs.filter { needle.isEmpty() || needle in it.name.lowercase() || it.key.lowercase() == needle }
            if (hits.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Heading(group.name, T.xl.serif.semibold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    hits.forEach { g ->
                        Box(Modifier.weight(1f).widthIn(min = 72.dp).height(80.dp).clip(R4.md).background(C.card).border(1.dp, C.border, R4.md).press(g.name) {
                            val at = text.selection; text = TextFieldValue(text.text.replaceRange(at.min, at.max, g.glyph), TextRange(at.min + g.glyph.length))
                        }, Alignment.Center) { Txt(g.glyph, T.xl5) }
                    }
                }
            }
        }
    }
}
