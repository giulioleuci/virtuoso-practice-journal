package com.virtuoso.practicejournal.feature.performances.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.formatClock
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.RatingFields
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.shortLandscape
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.metronome.ui.KeepAwake
import com.virtuoso.practicejournal.feature.performances.state.Rehearsed
import kotlinx.coroutines.delay

/** The whole programme played in order, as on the day: the pieces to come, the one being played and, at the end, how each went. */
@Composable
fun RehearsalScreen(id: Int) {
    val nav = LocalNav.current; val models = LocalPerformances.current; val kept = rememberSerializable { mutableStateOf(Rehearsed()) }; val model = remember(id) { models.rehearsal(id, kept) }
    val event = model.event; val back = { nav.back(Screen.Event(id)) }; val leave = rememberPageLeave(model.isPlaying || model.isOver, onBack = back)
    if (event == null || model.stops.isEmpty() && !model.isPlaying && !model.isOver) return Page { Missing(t("event.notFound"), t("event.back"), Screen.Performances) }
    KeepAwake(model.isPlaying)
    // A screen reader hears where it has come: at the start and at the end from the focus, from piece to piece without leaving the button.
    val focus = remember { FocusRequester() }; LaunchedEffect(model.isPlaying, model.isOver) { if (model.isPlaying || model.isOver) focus.requestFocus() }
    val again = @Composable { model.previous?.let { TextLink(t("rehearsal.back", "piece" to it.title), Icons.RotateCcw, onClick = model::back) } }
    Page(narrow = true, bar = {
        if (model.isPlaying) {
            if (model.following != null) Btn(t("rehearsal.stop"), look = Look.ghost) { model.next(stop = true) }
            Btn(t(if (model.following != null) "rehearsal.next" else "rehearsal.finish")) { model.next() }
        } else if (model.isOver) {
            Btn(t("common.cancel"), look = Look.ghost) { leave(back) }
            Btn(t("session.saveSession"), Icons.Check, enabled = model.canSave) { if (model.save()) back() }
        } else Btn(t("practice.start"), Icons.Play, onClick = model::start)
    }) {
        BackLink(event.name) { leave(back) }
        if (!model.isPlaying || !shortLandscape) PageHeader(t("rehearsal.title")) // the time stays above the buttons
        if (model.isPlaying) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var now by remember { mutableStateOf(model.elapsed()) }; LaunchedEffect(Unit) { while (true) { now = model.elapsed(); delay(250) } }
            Column(Modifier.focusTarget(focus).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(8.dp)) {
                Txt(t("rehearsal.position", "n" to model.at, "count" to model.count), T.sm.num.muted)
                Heading(model.current?.title ?: "—", T.of(28, 35, Fonts.serif).semibold); model.current?.item?.composer?.let { Txt(it, T.sm.muted.italic) }
            }
            Txt(formatClock(now), T.of(48, 60).num, Modifier.padding(vertical = 16.dp))
            model.following?.let { Txt(t("rehearsal.then", "piece" to it.title), T.sm.muted) }
            again()
        } else if (model.isOver) {
            Txt(t("rehearsal.total", "time" to formatClock(model.total)), T.sm.num, Modifier.focusTarget(focus)); Txt(t("rehearsal.rateHint"), T.sm.muted, Modifier.padding(top = 4.dp, bottom = 12.dp)); again()
            Ruled(model.played, Modifier.padding(top = 12.dp).ruleTop()) { turn -> Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
                Column { Heading(turn.title, T.of(20, 25, Fonts.serif).semibold); Txt(formatClock(model.timeOf(turn)), T.sm.num.muted) }
                RatingFields(model.mark(turn), { model.rate(turn, it) }, model.fromMemory(turn))
            } }
        } else {
            Txt(t("rehearsal.hint"), T.sm.muted, Modifier.padding(bottom = 16.dp))
            Ruled(model.stops.withIndex().toList(), Modifier.ruleTop()) { (i, stop) -> Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) { Txt("${i + 1}. ${stop.name}", T.of(16, 20, Fonts.serif)); if (stop.draw != null) Txt(stop.odds, T.xs.num.muted) } }
        }
    }
}
