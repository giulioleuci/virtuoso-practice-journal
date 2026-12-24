package com.virtuoso.practicejournal.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import com.virtuoso.practicejournal.core.domain.progression
import java.util.Locale
import kotlin.math.roundToInt

@Composable
private fun RatingIcon(heart: Boolean, size: Dp, color: Color, filled: Boolean = true) = Ic(if (heart) Icons.Heart else Icons.Star, size, color, filled)
/** Five symbols filled in proportion to `value` (0-5): stars for confidence, hearts for relaxation. Without `label` the words beside it say the value. */
@Composable
fun StarMeter(value: Double, label: String? = null, hearts: Boolean = false) = Box(Modifier.label(label)) {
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
