package com.virtuoso.practicejournal.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.RatingKey
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Standing
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.progression
import kotlin.math.roundToInt

@Composable
private fun RatingIcon(key: RatingKey, size: Dp, color: Color, filled: Boolean = true) = when (key) {
    RatingKey.confidence -> Ic(Icons.Star, size, color, filled)
    RatingKey.relaxation -> Ic(Icons.Heart, size, color, filled)
    else -> Box(Modifier.size(size), Alignment.Center) { Box(Modifier.size(size * 0.7f).then(if (filled) Modifier.background(color, R4.full) else Modifier.border(1.5.dp, color, R4.full))) }
}
/** Five symbols filled in proportion to `value` (0-5): stars for confidence, hearts for relaxation, dots for the rest. Without `label` the words beside it say the value. */
@Composable
fun StarMeter(value: Double, label: String? = null, key: RatingKey = RatingKey.confidence) = Box(Modifier.label(label)) {
    val row = @Composable { color: Color, inside: Modifier -> Row(inside) { repeat(5) { RatingIcon(key, 12.dp, color) } } }
    row(C.border, Modifier)
    row(if (key == RatingKey.relaxation) C.sage else C.primary, Modifier.drawWithContent { clipRect(right = size.width * (value / 5).coerceIn(0.0, 1.0).toFloat()) { this@drawWithContent.drawContent() } })
}

/** Mean confidence in stars and relaxation in hearts, the ones there are. */
@Composable
fun RatingMeters(confidence: Double?, relaxation: Double?, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(8.dp)) {
    confidence?.let { StarMeter(it, t("diary.confidenceAvg", "value" to decimal(it, i18n.lang))) }; relaxation?.let { StarMeter(it, t("diary.relaxationAvg", "value" to decimal(it, i18n.lang)), RatingKey.relaxation) }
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

/** One 1-5 rating in symbols alone: what each is worth is up to the musician. A button clears it. */
@Composable
private fun RatingScale(label: String, name: String, value: Int?, onChange: (Int?) -> Unit, invalid: Boolean, key: RatingKey, focus: FocusRequester?) = Column(Modifier.fillMaxWidth()) {
    val clear = "${t("rating.clear")}: $name"
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
        Txt(label, T.sm.medium)
        Row(Modifier.selectableGroup().label(name), verticalAlignment = Alignment.CenterVertically) {
            for (n in 1..5) {
                val filled = value != null && n <= value
                Box(Modifier.size(32.dp, 44.dp).clip(R4.md).then(if (invalid && n == 1 && focus != null) Modifier.focusTarget(focus) else Modifier).selectable(value == n, role = Role.RadioButton) { onChange(n) }.label(t("rating.outOf", "value" to n)).wrong(t("rating.unanswered").takeIf { invalid && n == 1 }), Alignment.Center) {
                    RatingIcon(key, 20.dp, if (!filled) C.mutedForeground else when (key) { RatingKey.confidence -> C.gold; RatingKey.relaxation -> C.sage; else -> C.primary }, filled)
                }
            }
            Box(Modifier.size(28.dp, 44.dp).then(if (value == null) Modifier else Modifier.press(clear) { onChange(null) }), Alignment.Center) { if (value != null) Ic(Icons.Close, color = C.mutedForeground) }
        }
    }
    if (invalid) Txt(t("rating.unanswered"), T.xs.medium.destructive)
}

/** Whether a result was played from memory; nothing where it is not asked (null). */
@Composable
private fun FromMemory(on: Boolean?, onChange: (Boolean) -> Unit) { if (on != null) ToggleRow(on, onChange) { Txt(t("memory.played"), T.sm.medium) } }

enum class RatingPart { all, main, extras }
/**
 * The four ratings, whether it was from memory (`memory`, null where it is not asked) and the note of one section. The quality is required for a new session, relaxation only when the section's progression counts it.
 * `compact` is practice mode, which has a button of its own for the note, and the log card: the optional ones are folded or (`part`) shown elsewhere.
 */
@Composable
fun RatingFields(mark: SegmentMark, onChange: (SegmentMark) -> Unit, memory: Boolean?, required: Boolean = true, showErrors: Boolean = false, compact: Boolean = false, part: RatingPart = RatingPart.all, focus: FocusRequester? = null, between: @Composable () -> Unit = {}) {
    val scale = @Composable { key: RatingKey ->
        val needed = required && (key == RatingKey.confidence || key == RatingKey.relaxation && mark.progression?.minRelaxation != null)
        val name = if (key == RatingKey.confidence) t("session.confidenceLabel") else t("rating.$key"); val value = key.of(mark)?.takeIf { it in 1..5 }
        RatingScale(when (key) { RatingKey.confidence -> t("practice.howDidItSound"); RatingKey.relaxation -> t("practice.howRelaxed"); else -> name }, name, value, { onChange(key.set(mark, it)) }, needed && showErrors && value == null, key, focus)
    }
    val note = @Composable { hint: String -> Input(mark.notes.orEmpty(), { onChange(mark.copy(notes = it.ifEmpty { null })) }, t("rating.sectionNote"), placeholder = hint, multiline = true, max = 2000) }
    val main = @Composable { scale(RatingKey.confidence); scale(RatingKey.relaxation); FromMemory(memory) { onChange(mark.copy(fromMemory = it)) } }; val extras = @Composable { scale(RatingKey.mood); scale(RatingKey.focus) }
    if (compact) Column(verticalArrangement = Arrangement.spacedBy(if (part == RatingPart.extras) 4.dp else 0.dp)) {
        if (part != RatingPart.extras) main() else { extras(); note(t("rating.sectionNote")) }
        if (part == RatingPart.all) Details(t("rating.optionalContext"), Modifier.ruleTop(), mark.mood != null || mark.focus != null, minHeight = if (wide) 44.dp else 32.dp) { Column(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(4.dp)) { extras() } }
    } else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column { main() }; between()
        Details(t("rating.optionalContext"), Modifier.ruleTop().padding(top = 12.dp)) { Column { extras() } }
        Details(t("rating.sectionNote"), Modifier.ruleTop().padding(top = 12.dp), !mark.notes.isNullOrEmpty()) { note(t("session.notesPlaceholder")) }
    }
}
