package com.virtuoso.practicejournal.feature.maestro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LazyPage
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.rows
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkPlan
import com.virtuoso.practicejournal.feature.maestro.domain.Past
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewPoint
import com.virtuoso.practicejournal.feature.questions.ui.QuestionsSheet

/** What Maestro AI was asked and what it answered, the latest first. */
@Composable
fun PastsScreen() {
    val nav = LocalNav.current; val models = LocalMaestro.current; if (!models.shown) return Page { Missing(t("maestro.off"), t("nav.settings"), Screen.Settings()) }
    val pasts = models.pasts; var sure by remember { mutableStateOf(false) }
    LazyPage(narrow = true) {
        item {
            BackLink(models.name) { nav.up(Screen.MaestroHome) }; PageHeader(t("maestro.past")) { if (pasts.isNotEmpty()) Btn(t("maestro.past.removeAll"), Icons.Trash, look = Look.outline, size = Size.sm) { sure = true } }
            if (pasts.isEmpty()) EmptyState(t("maestro.past.empty"), icon = Icons.History) else Txt(t("maestro.past.kept"), T.sm.muted, Modifier.padding(bottom = 16.dp))
            if (sure) ConfirmDialog(t("maestro.past.removeAll"), t("maestro.past.removeAllHint"), { sure = false }) { models.dropAll() }
        }
        rows(pasts, "answer", { it }) { at -> models.past(at)?.let { Row(it) } }
    }
}
@Composable
private fun Row(p: Past) {
    val nav = LocalNav.current; val models = LocalMaestro.current; val count = p.composed?.suggestions?.size ?: p.advice?.proposals?.size ?: 0
    Column(Modifier.fillMaxWidth().press { nav.go(Screen.MaestroPast(p.at)) }.padding(vertical = 12.dp), Arrangement.spacedBy(4.dp)) {
        Txt("${models.kindOf(p)} · ${models.moment(p.at)}", T.xs.num.muted); models.titleOf(p)?.let { Txt(it, T.sm.semibold, lines = 2) }
        (p.composed?.reading ?: p.advice?.reading?.takeIf { models.behaviour.comment } ?: p.review?.said?.takeIf { models.behaviour.comment || it.bare }?.reading).orEmpty().orNull()?.let { Txt(it, T.sm.muted, lines = 2) }
        if (count > 0) Txt(t("maestro.text.found", "count" to count), T.xs.muted)
    }
}

/** One answer of the history: all it suggested is still there, to use again on the journal as it is today, or to change first. */
@Composable
fun PastScreen(at: Long) {
    val nav = LocalNav.current; val models = LocalMaestro.current; if (!models.shown) return Page { Missing(t("maestro.off"), t("nav.settings"), Screen.Settings()) }
    val past = models.past(at) ?: return Page { Missing(t("maestro.past.empty"), t("maestro.past"), Screen.MaestroPasts) }; val up = { nav.up(Screen.MaestroPasts) }
    Page(narrow = true) {
        BackLink(t("maestro.past"), up); PageHeader(models.kindOf(past)) { IconBtn(Icons.Trash, t("common.delete")) { models.drop(past); up() } }
        Column(Modifier.widthIn(max = 720.dp).fillMaxWidth(), Arrangement.spacedBy(16.dp)) {
            if (past.plans.isEmpty()) models.titleOf(past)?.let { Txt(it, T.sm.semibold) }
            past.composed?.let { c ->
                val model = remember(at) { models.composeOf(past) }; val cards = model.cards
                TextLink(t("maestro.past.words"), Icons.Pencil) { nav.go(Screen.FromText(text = c.text, question = c.question)) }
                Column { Answer(c, models); ReadIn(c) }
                if (cards.isNotEmpty()) Column { SectionHeader(t("maestro.text.found", "count" to cards.size)) { if (model.ready.size > 1) Btn(t("maestro.text.all", "count" to model.ready.size), Icons.Check, look = Look.outline, size = Size.sm) { model.save(model.ready) } }; Ruled(cards, pad = 16.dp, id = { it.suggestion.id }) { SuggestionRow(it, model) } }
                Txt(t("maestro.byAi"), T.xs.muted)
            }
            past.advice?.let { a ->
                val model = remember(at) { models.adviceOf(past) }; Txt(models.moment(at), T.xs.num.muted); if (a.reading.isNotEmpty() && models.behaviour.comment) Txt(a.reading, T.sm)
                Ruled(model.cards, pad = 16.dp, id = { it.proposal.about }) { card -> ProposalRow(card, model) { nav.open(Screen.Today(practice = card.proposal.task!!)) } }; Txt(t("maestro.byAi"), T.xs.muted)
            }
            past.review?.let { r ->
                val model = remember(at) { models.reviewOf(past) }; var asking by remember { mutableStateOf<ReviewPoint?>(null) }; Txt(models.moment(at), T.xs.num.muted); Findings(r.said, model, { asking = it }) {}
                asking?.let { p -> QuestionsSheet(p.item!!, p.name, p.segment, p.text) { asking = null } }
            }
            if (past.plans.isNotEmpty()) { Txt(models.moment(at), T.xs.num.muted); Ruled(past.plans, pad = 16.dp, id = { it.homework.id }) { PlanRow(it, past) }; Txt(t("maestro.byAi"), T.xs.muted) }
        }
    }
}
@Composable
private fun PlanRow(plan: HomeworkPlan, past: Past) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    val nav = LocalNav.current; val models = LocalMaestro.current; val ready = models.planAgain(plan); val words = t("maestro.past.propose")
    Txt(plan.homework.text, T.sm.semibold); plan.entries.forEach { e -> Txt(models.nameOf(e) ?: t("maestro.noMaterial"), T.sm.medium); if (e.why.isNotEmpty()) Txt(e.why, T.sm.muted) }
    models.fateOf(past, "${plan.homework.id}")?.let { Txt(it, T.xs.medium) }; if (ready == null) Txt(t("maestro.past.planned"), T.xs.warning)
    Btn(words, look = Look.outline, size = Size.sm, enabled = ready != null, label = "$words: ${plan.homework.text}") { if (ready != null && models.propose(ready)) nav.go(Screen.Homework) }
}
