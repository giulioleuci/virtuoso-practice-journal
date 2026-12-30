package com.virtuoso.practicejournal.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.spread
import com.virtuoso.practicejournal.core.domain.ticks
import kotlin.math.ceil

/** Monotone cubic through the points: smooth, never overshooting a value. */
private fun smooth(p: List<Offset>) = Path().apply {
    if (p.size < 2) return@apply
    val slope = p.zipWithNext { a, b -> (b.y - a.y) / (b.x - a.x).let { if (it == 0f) 1f else it } }
    val tangent = p.indices.map { i -> val a = slope.getOrElse(i - 1) { slope[i] }; val b = slope.getOrElse(i) { slope[i - 1] }; if (a * b <= 0) 0f else 2 * a * b / (a + b) }
    moveTo(p[0].x, p[0].y)
    p.zipWithNext().forEachIndexed { i, (a, b) -> val third = (b.x - a.x) / 3; cubicTo(a.x + third, a.y + tangent[i] * third, b.x - third, b.y - tangent[i + 1] * third, b.x, b.y) }
}
/**
 * The line and bar charts of progress and tempo history. `points`: x (0..`xMax`) to value, null for a gap; `domain` fixes the y range, bars always stand on 0.
 * The room for the words on both axes is measured: they never meet, whatever the language, the text size and the width.
 */
@Composable
fun PlotChart(points: List<Pair<Int, Double?>>, xMax: Int, xLabel: (Int) -> String, modifier: Modifier, bars: Boolean = false, domain: ClosedFloatingPointRange<Double>? = null, refY: Double? = null, refX: Int? = null, color: Color = C.primary, label: String) {
    val measurer = rememberTextMeasurer(32); val small = T.of(10, 12).muted
    val colors = C
    Canvas(modifier.fillMaxWidth().label(label)) {
        val values = points.mapNotNull { it.second } + listOfNotNull(refY, 0.0.takeIf { bars })
        val fitted = ticks(domain?.start ?: values.minOrNull() ?: 0.0, domain?.endInclusive ?: values.maxOrNull() ?: 1.0)
        val lo = domain?.start ?: fitted.first(); val hi = domain?.endInclusive ?: maxOf(fitted.last(), lo + 1)
        val marks = (if (domain == null) fitted else fitted.filter { it in lo..<hi } + hi).map { it to measurer.measure("${it.toInt()}", small.num) }
        val name = { x: Int -> measurer.measure(xLabel(x), small, maxLines = 1) }; val widest = (0..12).map { name(it * xMax / 12).size }
        val gap = 6.dp.toPx(); val edge = 8.dp.toPx(); val top = maxOf(edge, marks[0].second.size.height / 2f); val left = marks.maxOf { it.second.size.width } + gap
        val w = size.width - left - edge; val h = size.height - top - widest.maxOf { it.height } - gap
        val slot = w / (xMax + 1)
        fun px(x: Int) = left + if (bars) (x + 0.5f) * slot else if (xMax == 0) w / 2 else x * w / xMax
        fun py(y: Double) = (top + h - (y - lo) / (hi - lo).coerceAtLeast(1e-9) * h).toFloat()
        marks.forEach { (v, words) ->
            drawLine(colors.border, Offset(left, py(v)), Offset(left + w, py(v)), 1.dp.toPx())
            drawText(words, topLeft = Offset(left - gap - words.size.width, py(v) - words.size.height / 2))
        }
        // The last one is pushed back inside by up to half its width, towards the one before.
        val most = widest.maxOf { it.width }
        spread(xMax, ceil((most * 1.5f + gap) / if (bars) slot else w / maxOf(1, xMax)).toInt()).forEach { x ->
            name(x).let { drawText(it, topLeft = Offset((px(x) - it.size.width / 2f).coerceIn(0f, size.width - it.size.width), size.height - it.size.height)) }
        }
        refY?.let { drawLine(colors.mutedForeground, Offset(left, py(it)), Offset(left + w, py(it)), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(FloatArray(2) { 4.dp.toPx() })) }
        refX?.let { drawLine(colors.primary, Offset(px(it), top), Offset(px(it), top + h), 1.5.dp.toPx()) }
        val plotted = points.mapNotNull { (x, y) -> y?.let { Offset(px(x), py(it)) } }
        if (bars) plotted.forEach { p ->
            val round = CornerRadius(minOf(3.dp.toPx(), top + h - p.y))
            drawPath(Path().apply { addRoundRect(RoundRect(p.x - slot * 0.4f, p.y, p.x + slot * 0.4f, top + h, round, round)) }, color.alpha(0.7f))
        } else {
            drawPath(smooth(plotted), color, style = Stroke(2.dp.toPx()))
            plotted.forEach { drawCircle(colors.background, 2.dp.toPx(), it); drawCircle(color, 2.dp.toPx(), it, style = Stroke(2.dp.toPx())) }
        }
    }
}
/** One value per day or week, by its ISO date: the chart, and its numbers for whoever asks. `unit` of the values, when it is not said by the title. */
@Composable
fun DatedChart(title: String, points: List<Pair<String, Double?>>, bars: Boolean = false, domain: ClosedFloatingPointRange<Double>? = null, color: Color = C.primary, unit: String = "") {
    val lang = i18n.lang
    if (points.all { it.second == null }) Txt(t("progress.noData"), T.xs.muted.italic.center, Modifier.fillMaxWidth().padding(vertical = 24.dp))
    else PlotChart(points.mapIndexed { i, it -> i to it.second }, points.lastIndex, { formatDate(points[it].first, lang, DateStyle.dayMonth) }, Modifier.height(160.dp), bars, domain, color = color, label = title)
    ChartData(points.map { (day, value) -> DataPoint(formatDate(day, lang, DateStyle.medium), value) }, title, if (unit.isEmpty()) title else "$title ($unit)")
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
            Txt(point.value?.let { decimal(it, i18n.lang) } ?: "—", cell, Modifier.weight(1f).padding(vertical = 8.dp))
        }
    }
}
