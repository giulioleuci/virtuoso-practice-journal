package com.virtuoso.practicejournal.feature.maestro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.feature.lessons.ui.AboutField
import com.virtuoso.practicejournal.feature.lessons.ui.DayChips
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkPlan
import com.virtuoso.practicejournal.feature.maestro.state.Work

/** Asks for tasks for all the homework without any; not there while it cannot. `then`: what follows the tap. */
@Composable
fun ProposeButton(then: () -> Unit = {}) { val models = LocalMaestro.current; if (models.canPropose || models.proposing) Btn(t("maestro.propose"), Icons.Lightbulb, look = Look.outline, size = Size.sm, enabled = models.canPropose, busy = models.proposing) { models.propose(); then() } }

/** How that is going, above the list, and the switch to have it done without asking. */
@Composable
fun ProposalNews() {
    val models = LocalMaestro.current; if (!models.shown || !models.stand.usable) return
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
            if (models.proposing) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(t("maestro.workingHomework"), T.sm.muted, Modifier.weight(1f)); Btn(t("common.cancel"), look = Look.outline, size = Size.sm, onClick = models::cancel) }
            models.trouble?.takeIf { it.first.kind == Work.Kind.homework && !models.proposing }?.let { (_, words) -> Txt(words, T.sm.warning, Modifier.padding(bottom = 8.dp)) }
        }
        ByItself(Automation.homework, t("maestro.autoHomework"))
    }
}

/** The tasks proposed for one homework: its materials and days can be changed before anything is created. `more`: the usual way to plan it. */
@Composable
fun HomeworkProposal(given: HomeworkPlan, more: () -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 12.dp).ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
    val models = LocalMaestro.current; val today = today(); var plan by remember(given) { mutableStateOf(given) }; var tying by remember(given) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Txt(t("maestro.proposes", "name" to models.name), T.xs.medium.muted, Modifier.weight(1f)); IconBtn(Icons.Pencil, t("homework.about"), tint = C.mutedForeground) { tying = !tying } }
    if (tying) AboutField(plan.subject, plan.homework.text, plan.about) { plan = plan.about(it) }
    plan.entries.forEachIndexed { i, entry -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Txt(models.nameOf(entry) ?: t("maestro.noMaterial"), T.sm.medium)
        listOfNotNull(entry.tempo?.label, entry.minutes.takeIf { it > 0 }?.let { t("practice.breakMinutes", "count" to it) }, entry.methods.joinToString().ifEmpty { null }).joinToString(" · ").ifEmpty { null }?.let { Txt(it, T.sm.num) }
        DayChips(((0..6).map { shiftDay(today, it) } + entry.days).distinct().sorted(), entry.days) { date, on -> plan = plan.copy(entries = plan.entries.mapIndexed { at, e -> if (at == i) e.copy(days = (if (on) e.days + date else e.days - date).sorted()) else e }) }
        if (entry.why.isNotEmpty()) Txt(entry.why, T.sm.muted)
    } }
    // What the library does not have yet is made from the same words.
    if (plan.entries.any { it.picked == null }) { val nav = LocalNav.current; TextLink(t("maestro.missing"), Icons.Lightbulb) { nav.go(Screen.FromText(plan.homework.id)) } }
    Txt(t("maestro.byAi"), T.xs.muted); val count = models.countOf(plan)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        Btn(t("assignments.create", "count" to maxOf(1, count)), Icons.Plus, size = Size.sm, enabled = count > 0) { models.create(plan) }
        val no = t("maestro.no"); Btn(no, look = Look.outline, size = Size.sm, label = "$no: ${plan.homework.text}") { models.refuse(given) }
        Btn(t("assignments.moreOptions"), look = Look.ghost, size = Size.sm, onClick = more)
    }
}
