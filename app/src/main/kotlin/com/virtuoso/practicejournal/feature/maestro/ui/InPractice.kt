package com.virtuoso.practicejournal.feature.maestro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.paperCard
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_WRITTEN
import com.virtuoso.practicejournal.feature.maestro.domain.Told
import com.virtuoso.practicejournal.feature.maestro.state.AdviceModel
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.maestro.state.Work

// Maestro AI where one plays and logs.

/** Said by the app, from the journal alone, when the tempo of the task has stopped growing; the model is asked only on a tap. */
@Composable
fun StoppedHint(task: Task) {
    val models = LocalMaestro.current; var hidden by rememberSaveable(task.id) { mutableStateOf(false) }; var open by remember { mutableStateOf<AdviceModel?>(null) }
    // Worked out once: what is logged meanwhile ends this page.
    val words = remember(task.id, models.stand) { models.stopped(task) }
    if (words != null && !hidden) Row(Modifier.fillMaxWidth().paperCard(C.primary.alpha(0.05f), C.primary.alpha(0.3f)).padding(12.dp, 8.dp), Arrangement.spacedBy(8.dp)) {
        Ic(Icons.Sparkles, 14.dp, C.primary, modifier = Modifier.padding(top = 2.dp))
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Txt(words, T.xs)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(t("maestro.askTask", "name" to models.name), size = Size.sm) { open = models.advice(task) }; Btn(t("wholeHint.ignore"), look = Look.ghost, size = Size.sm) { hidden = true }
            }
        }
    }
    open?.let { AdviceSheet(it, { open = null }) { open = null } }
}

/** Fills in the log that is open from words: `facts` says what it can take. What comes back is written in the form, to check and complete before saving. */
@Composable
fun TellButton(facts: () -> LogFacts, onTold: (Told) -> Unit) {
    val models = LocalMaestro.current; if (!models.shown || !models.stand.usable) return
    var open by remember { mutableStateOf(false) }; TextLink(t("maestro.tell"), Icons.Sparkles, Modifier.padding(bottom = 12.dp)) { open = true }
    if (!open) return
    var text by rememberSaveable { mutableStateOf("") }; val close = { open = false }
    // However one leaves, an answer still to come must not fill in the log of something else.
    DisposableEffect(Unit) { onDispose { if (models.doing == Work.Kind.log) models.cancel(); models.taken(); models.understood() } }
    LaunchedEffect(models.told) { models.told?.let { onTold(it); text = ""; close() } }
    Sheet(t("maestro.tell"), close, t("maestro.tellHint")) {
        Input(text, { text = it }, t("maestro.tell"), placeholder = t("maestro.tell.example"), multiline = true, minHeight = 112.dp, max = MOST_WRITTEN, autoFocus = true)
        Asking(models, Work.Kind.log, t("maestro.text.working"), t("maestro.tell.fill"), text.isNotBlank()) { models.tell(text, facts()) }
    }
}
/** The end of a sheet that asks for something of its own: what went wrong, the button and, while it works, the way to stop it. */
@Composable
internal fun Asking(models: MaestroModels, kind: Work.Kind, working: String, words: String, ready: Boolean, ask: () -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    val busy = models.doing == kind
    Working(working.takeIf { busy }, models.troubleOf(kind))
    Btn(words, Icons.Sparkles, enabled = ready && !models.blocked, busy = busy, onClick = ask)
}
/** What is being done, with the way to stop it, or why nothing came of it. `mend`: on the way to the settings, when they can put that right; null where leaving would lose what is being written. */
@Composable
internal fun Working(doing: String?, trouble: String?, mend: (() -> Unit)? = null) = Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
    val models = LocalMaestro.current; val nav = LocalNav.current
    if (doing != null) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(doing, T.sm.muted, Modifier.weight(1f)); Btn(t("common.cancel"), look = Look.outline, size = Size.sm, onClick = models::cancel) }
    else if (trouble != null) { Txt(trouble, T.sm.warning); if (mend != null && models.mendable) TextLink(t("maestro.settings", "name" to models.name), Icons.Settings) { mend(); nav.go(Screen.Maestro) } }
}
