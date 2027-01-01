package com.virtuoso.practicejournal.feature.maestro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SettingRow
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Toggle
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.feature.maestro.domain.Reading
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewPoint
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.maestro.state.ReviewModel
import com.virtuoso.practicejournal.feature.questions.ui.QuestionsSheet

/** The quiet way to an analysis of the sessions of `of`, by its own `words` or the usual ones; not there while Maestro AI is switched off. */
@Composable
fun ReviewLink(of: ReviewOf, words: String? = null) {
    val models = LocalMaestro.current; if (!models.shown) return
    var open by remember(of) { mutableStateOf<ReviewModel?>(null) }
    TextLink(words ?: t("maestro.review.ask", "name" to models.name), Icons.Sparkles, style = T.sm.muted) { open = review(models, of) }
    open?.let { ReviewSheet(it) { open = null } }
}

/** Opened on an analysis there is, or asking for the first one. */
fun review(models: MaestroModels, of: ReviewOf) = models.review(of).also { if (models.stand.usable && it.result == null) it.ask() }

/** What the sessions say: how it has gone, three short lists and what to ask the teacher. It changes nothing by itself: what to try can become activities, by way of the suggestions from a text. `choices`: what to choose before asking. */
@Composable
fun ReviewSheet(model: ReviewModel, choices: @Composable () -> Unit = {}, onClose: () -> Unit) {
    val models = LocalMaestro.current; val nav = LocalNav.current; val result = model.result; var asking by remember { mutableStateOf<ReviewPoint?>(null) }
    Sheet(t("maestro.review.title"), { models.understood(); onClose() }, model.heading) {
        if (!model.busy) choices()
        Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(12.dp)) {
            if (model.busy) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(t("maestro.working"), T.sm.muted, Modifier.weight(1f)); Btn(t("common.cancel"), look = Look.outline, size = Size.sm, onClick = models::cancel) }
            model.trouble?.let { Txt(it, T.sm.warning) }
            model.unchanged?.let { Txt(t("maestro.unchanged", "time" to it), T.sm.muted) }
            if (result != null) {
                Findings(result, model, { asking = it }, onClose)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            if (!models.stand.usable) Btn(t("maestro.connect", "name" to models.name)) { onClose(); nav.go(Screen.Maestro) }
            else Btn(t(if (result == null) "maestro.ask" else "maestro.askAgain"), look = Look.outline, enabled = !model.blocked && !model.busy, busy = model.busy, onClick = model::ask)
            TextLink(t("maestro.settings", "name" to models.name)) { onClose(); nav.go(Screen.Maestro) }
        }
    }
    asking?.let { p -> QuestionsSheet(p.item!!, p.name, p.segment, p.text) { asking = null } }
}
/** What an analysis found. `ask`: a question for the teacher about a point; `leave`: closes what it is in, before going elsewhere. */
@Composable
internal fun Findings(result: Reading, model: ReviewModel, ask: (ReviewPoint) -> Unit, leave: () -> Unit) {
    val models = LocalMaestro.current; val nav = LocalNav.current
    Txt(result.reading, T.sm)
    listOf("going" to result.going, "stuck" to result.stuck, "next" to result.next).filter { it.second.isNotEmpty() }.forEach { (name, points) ->
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Heading(t("maestro.review.$name"), T.sm.semibold)
            points.forEach { p -> Point(p) { if (name == "next") FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val make = t(if (model.routine == null) "maestro.review.make" else "maestro.review.change"); val teacher = t("library.askTeacher")
                Btn(make, look = Look.outline, size = Size.sm, label = "$make: ${p.text}") { leave(); nav.go(Screen.FromText(text = model.wordsOf(p))) }
                if (models.teaches && p.item != null) Btn(teacher, look = Look.ghost, size = Size.sm, label = "$teacher: ${p.text}") { ask(p) }
            } } }
        }
    }
    if (models.teaches && result.questions.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Heading(t("lessons.questionsForTeacher"), T.sm.semibold); result.questions.forEach { q -> key(q) { Question(q, model) } } }
    Txt(t("maestro.byAi"), T.xs.muted)
}
/** How far back the analysis of the last days goes, and whether it reads what was skipped too: both are kept for the next one. */
@Composable
internal fun RecentChoices(models: MaestroModels) = Column {
    val days = t("maestro.review.window"); SettingRow(days) { NumberInput(models.recent.days, { it?.let(models::readDays) }, days, Modifier.width(96.dp), max = 3, style = T.control.num) }
    val skipped = t("maestro.review.skipped"); SettingRow(skipped, tip = t("maestro.review.skippedHint")) { Toggle(models.recent.skipped, models::readSkipped, skipped) }
}
/** What was said of a line, under its name and over the figures the app has of it. */
@Composable
private fun Point(p: ReviewPoint, more: @Composable () -> Unit = {}) = Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics { isTraversalGroup = true }, Arrangement.spacedBy(4.dp)) {
    if (p.name.isNotEmpty()) Txt(p.name, T.sm.medium); Txt(p.text, T.sm); evidenceOf(p.evidence).ifEmpty { null }?.let { Txt(it, T.xs.num.muted) }; more()
}
/** A question to keep for the lesson, corrected first if one wants. */
@Composable
private fun Question(q: ReviewPoint, model: ReviewModel) = Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).semantics { isTraversalGroup = true }, Arrangement.spacedBy(6.dp)) {
    var text by remember { mutableStateOf(q.text) }; val ask = t("rate.ask")
    if (q.name.isNotEmpty()) Txt(q.name, T.sm.medium); Input(text, { text = it }, t("rate.question"), multiline = true, max = 300, minHeight = 64.dp)
    Btn(ask, look = Look.outline, size = Size.sm, enabled = text.isNotBlank(), label = "$ask: ${q.text}") { model.save(q, text) }
}
