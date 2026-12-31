package com.virtuoso.practicejournal.feature.maestro.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.rememberPages
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.warning
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_PAGES
import com.virtuoso.practicejournal.feature.maestro.domain.Score
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.domain.fitting
import com.virtuoso.practicejournal.feature.maestro.state.Work

/** Fills in the material that is open from the pages of its score: `facts` says what is there already. What comes back is written in the editor, to check before saving. */
@Composable
fun ScoreButton(facts: () -> ScoreFacts, onRead: (Score) -> Unit) {
    val models = LocalMaestro.current; if (!models.shown || !models.stand.usable) return
    var open by remember { mutableStateOf(false) }; var doubts by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        TextLink(t("maestro.score"), Icons.Lightbulb) { open = true }
        // A model can miscount: said every time, whatever it says of itself.
        doubts?.let { Txt(listOf(t("maestro.score.check"), it).filter { x -> x.isNotEmpty() }.joinToString(" "), T.sm.warning) }
    }
    if (open) ScoreSheet(facts, { open = false }) { onRead(it); doubts = it.doubts; open = false }
}

@Composable
private fun ScoreSheet(facts: () -> ScoreFacts, close: () -> Unit, onRead: (Score) -> Unit) {
    val models = LocalMaestro.current; var pages by remember { mutableStateOf(emptyList<ByteArray>()) }; var tooMany by remember { mutableStateOf(false) }
    val source = rememberPages(MOST_PAGES + 1, t("maestro.score.unreadable")) { more -> val all = pages + more; pages = fitting(all); tooMany = pages.size < all.size }
    // However one leaves, an answer still to come must not fill in another material.
    DisposableEffect(Unit) { onDispose { if (models.doing == Work.Kind.score) models.cancel(); models.taken(); models.understood() } }
    LaunchedEffect(models.score) { models.score?.let(onRead) }
    val busy = source.loading || models.doing == Work.Kind.score
    Sheet(t("maestro.score"), close, t("maestro.score.hint"), asks = pages.isNotEmpty() && models.score == null, footer = {
        Asking(models, Work.Kind.score, t("maestro.score.working"), t("maestro.score.read"), pages.isNotEmpty() && !busy) { models.read(pages, facts()) }
    }) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Btn(t("maestro.score.photo"), Icons.Plus, look = Look.outline, enabled = !busy, onClick = source.photograph)
            Btn(t("maestro.score.files"), Icons.FolderOpen, look = Look.outline, enabled = !busy, onClick = source.choose)
        }
        if (source.loading) Txt(t("maestro.score.opening"), T.sm.muted, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (pages.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pages.forEachIndexed { i, page -> key(page) { Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val name = t("maestro.score.page", "number" to i + 1); val small = remember { BitmapFactory.decodeByteArray(page, 0, page.size, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap() }
                small?.let { Image(it, name, Modifier.height(120.dp)) }
                Row(verticalAlignment = Alignment.CenterVertically) { Txt("${i + 1}", T.xs.muted); IconBtn(Icons.Close, "${t("common.delete")}: $name", enabled = !busy) { pages = pages.filter { it !== page }; tooMany = false } }
            } } }
        }
        if (tooMany) Txt(t("maestro.score.tooMany", "count" to pages.size), T.sm.warning)
    }
}
