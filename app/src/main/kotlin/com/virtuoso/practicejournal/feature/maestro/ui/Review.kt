package com.virtuoso.practicejournal.feature.maestro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.state.MaestroModels
import com.virtuoso.practicejournal.feature.maestro.state.ReviewModel

/** The quiet way to an analysis of the sessions of `of`; not there while Maestro AI is switched off. */
@Composable
fun ReviewLink(of: ReviewOf) {
    val models = LocalMaestro.current; if (!models.shown) return
    var open by remember(of) { mutableStateOf<ReviewModel?>(null) }
    TextLink(t("maestro.review.ask", "name" to models.name), Icons.Lightbulb, style = T.sm.muted) { open = review(models, of) }
    open?.let { ReviewSheet(it) { open = null } }
}

/** Opened on an analysis there is, or asking for the first one. */
fun review(models: MaestroModels, of: ReviewOf) = models.review(of).also { if (models.stand.usable && it.result == null) it.ask() }

/** What the sessions say: how it has gone, and three short lists. It changes nothing. */
@Composable
fun ReviewSheet(model: ReviewModel, onClose: () -> Unit) {
    val models = LocalMaestro.current; val nav = LocalNav.current; val result = model.result
    Sheet(t("maestro.review.title"), { models.understood(); onClose() }, model.heading) {
        Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(12.dp)) {
            if (model.busy) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { Txt(t("maestro.working"), T.sm.muted, Modifier.weight(1f)); Btn(t("common.cancel"), look = Look.outline, size = Size.sm, onClick = models::cancel) }
            model.trouble?.let { Txt(it, T.sm.warning) }
            model.unchanged?.let { Txt(t("maestro.unchanged", "time" to it), T.sm.muted) }
            if (result != null) {
                Txt(result.reading, T.sm)
                listOf("going" to result.going, "stuck" to result.stuck, "next" to result.next).filter { it.second.isNotEmpty() }.forEach { (name, points) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { Heading(t("maestro.review.$name"), T.sm.semibold); points.forEach { Txt("· $it", T.sm) } }
                }
                Txt(t("maestro.byAi"), T.xs.muted)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            if (!models.stand.usable) Btn(t("maestro.connect", "name" to models.name)) { onClose(); nav.go(Screen.Maestro) }
            else if (!model.busy) Btn(t(if (result == null) "maestro.ask" else "maestro.askAgain"), look = Look.outline, enabled = !model.blocked, onClick = model::ask)
            TextLink(t("maestro.settings", "name" to models.name)) { onClose(); nav.go(Screen.Maestro) }
        }
    }
}
