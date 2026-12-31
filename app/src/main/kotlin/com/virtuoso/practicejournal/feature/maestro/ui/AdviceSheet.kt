package com.virtuoso.practicejournal.feature.maestro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.inUnits
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.Proposal
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.state.AdviceCard
import com.virtuoso.practicejournal.feature.maestro.state.AdviceModel
import com.virtuoso.practicejournal.feature.maestro.state.Work
import kotlin.math.roundToInt

/** The one row of Maestro AI on Today: what it can do, is doing or has done; nothing when there is nothing to say. */
@Composable
fun MaestroRow(open: (AdviceModel) -> Unit) {
    val nav = LocalNav.current; val models = LocalMaestro.current; val row = models.row ?: return
    Row(
        Modifier.fillMaxWidth().clip(R4.lg).background(C.card).border(1.dp, C.border, R4.lg).press(enabled = row.enabled) { if (row.leads) nav.go(Screen.Maestro) else open(models.advice()) }.semantics { liveRegion = LiveRegionMode.Polite }.heightIn(min = 48.dp).padding(horizontal = 12.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Ic(Icons.Lightbulb, color = C.mutedForeground)
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) { if (!row.dismissible) Txt(models.name, T.xs.muted); Txt(row.text, if (row.enabled) T.sm.num.medium else T.sm.num.muted) }
        if (row.busy) Btn(t("common.cancel"), look = Look.ghost, size = Size.sm, onClick = models::cancel)
        else if (row.dismissible) IconBtn(Icons.Close, "${t("common.close")}: ${row.text}", tint = C.mutedForeground, onClick = models::dismissOffer)
        else if (row.enabled) Ic(Icons.ArrowRight, color = C.mutedForeground)
    }
}

/** What Maestro AI suggests: each proposal with the figures of the journal, what a tap does, and why. It never changes anything by itself. */
@Composable
fun AdviceSheet(model: AdviceModel, onClose: () -> Unit, onPractice: (Int) -> Unit) {
    val models = LocalMaestro.current; val nav = LocalNav.current; val cards = model.cards; val reading = model.reading
    Sheet(models.name, { models.understood(); onClose() }, model.heading) {
        Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(8.dp)) {
            if (model.busy) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(t("maestro.working"), T.sm.muted, Modifier.weight(1f)); Btn(t("common.cancel"), look = Look.outline, size = Size.sm, onClick = models::cancel) }
            models.trouble?.takeIf { it.first.kind == Work.Kind.advice && !model.busy }?.let { (_, words) -> Txt(words, T.sm.warning) }
            model.unchanged?.let { Txt(it, T.sm.muted) }
            reading?.let { Txt(it.ifEmpty { t("maestro.nothing") }, T.sm) }
            if (model.isCut) Txt(t("maestro.cutDay"), T.xs.muted)
        }
        Ruled(cards, pad = 16.dp, id = { it.proposal.about }) { card -> Card(card, model) { onClose(); onPractice(card.proposal.task!!) } }
        if (reading != null) Txt(t("maestro.byAi"), T.xs.muted)
        if (!model.busy) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Btn(t(if (reading == null) "maestro.ask" else "maestro.askAgain"), look = Look.outline, enabled = !model.blocked, onClick = model::ask)
            TextLink(t("maestro.settings", "name" to models.name)) { onClose(); nav.go(Screen.Maestro) }
        }
        ByItself(Automation.today, t("maestro.autoToday"))
    }
}

@Composable
private fun Card(card: AdviceCard, model: AdviceModel, onPractice: () -> Unit) = Column(Modifier.fillMaxWidth().semantics { isTraversalGroup = true }, Arrangement.spacedBy(6.dp)) {
    val p = card.proposal; val what = changeOf(p); var text by remember { mutableStateOf(p.text) }; val about = listOfNotNull(card.title, card.part).joinToString(" · ")
    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) { Txt(about, T.sm.semibold); Txt(t(if (p.kind == ProposalKind.add) "maestro.outside" else "common.today"), T.xs.muted) }
    evidenceOf(p).ifEmpty { null }?.let { Txt(it, T.xs.num.muted) }
    Txt(what, T.sm.medium)
    if (p.kind == ProposalKind.ask) Input(text, { text = it }, t("rate.question"), multiline = true, max = 300, minHeight = 64.dp)
    Txt(p.why, T.sm)
    if (!card.valid) Txt(t("maestro.changed"), T.xs.warning)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val yes = t(when (p.kind) { ProposalKind.start -> "practice.start"; ProposalKind.ask -> "rate.ask"; else -> "common.add" }); val no = t("maestro.no")
        Btn(yes, size = Size.sm, enabled = card.valid && (p.kind != ProposalKind.ask || text.isNotBlank()), label = "$yes: $what, $about") { if (model.accept(p, text) && p.kind == ProposalKind.start) onPractice() }
        Btn(no, look = Look.outline, size = Size.sm, label = "$no: $what, $about") { model.decline(p) }
    }
}
/** What a tap does, in the words of the app. */
@Composable
private fun changeOf(p: Proposal): String = when (p.kind) {
    ProposalKind.start -> t("maestro.do.start")
    ProposalKind.method -> t("maestro.do.method", "methods" to p.methods.joinToString())
    ProposalKind.minutes -> t("maestro.do.minutes", "count" to p.minutes)
    ProposalKind.tempo -> t("maestro.do.tempo", "tempo" to p.tempo?.label)
    ProposalKind.add -> t("maestro.do.add", "count" to p.minutes)
    else -> t("rate.question")
}
/** The figures of the journal a proposal rests on, never the ones the model wrote: tempos in the note value of the last. */
@Composable
private fun evidenceOf(p: Proposal): String {
    val e = p.evidence; val unit = e.clean.lastOrNull()?.noteVal ?: NoteVal.quarter; fun Tempo.plain() = "${inUnits(unit).roundToInt()}"
    return listOfNotNull(
        e.days?.let { if (it == 0) t("maestro.data.today") else t("maestro.data.days", "count" to it) }, e.clean.ifEmpty { null }?.let { all -> t("maestro.data.clean", "tempos" to all.dropLast(1).joinToString("") { "${it.plain()} · " } + all.last().label) },
        e.withMethods?.let { t("maestro.data.methods", "tempo" to it.label) }, e.confidence?.let { t("maestro.data.confidence", "value" to it) },
    ).joinToString("   ")
}
