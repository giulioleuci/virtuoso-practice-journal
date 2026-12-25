package com.virtuoso.practicejournal.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Overlay
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.settings.state.UpdatesModel

/** The version in use, the new one, and what to do about it; nothing while none is offered. */
@Composable
fun UpdateScreen(model: UpdatesModel) { val version = model.offered ?: return; Overlay(model::close, solid = true) {
    val browser = LocalUriHandler.current; val title = t("update.title"); val both = t("update.fromTo", "from" to model.version, "to" to version); val button = Modifier.fillMaxWidth()
    Column(Modifier.align(Alignment.Center).safeDrawingPadding().verticalScroll(rememberScrollState()).widthIn(max = 448.dp).fillMaxWidth().padding(24.dp).semantics { paneTitle = title }, Arrangement.spacedBy(12.dp)) {
        Heading(title, T.xl2.semibold.serif.center, button)
        Row(button.padding(vertical = 20.dp).clearAndSetSemantics { contentDescription = both }, verticalAlignment = Alignment.CenterVertically) {
            val side = @Composable { number: String, words: String, modifier: Modifier -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) { Txt(number, T.xl2.num.center, shrink = true); Txt(words, T.sm.muted.center) } }
            side(model.version, t("update.inUse"), Modifier.weight(1f)); Ic(Icons.ArrowRight, 24.dp, C.primary); side(version, t("update.new"), Modifier.weight(1f))
        }
        Txt(t("update.hint"), T.sm.muted.center, button.padding(bottom = 12.dp))
        Btn(t("update.download"), Icons.Download, button) { model.download(browser::openUri) }
        // Without a check at launch there is nothing to put off or to ignore.
        if (model.atLaunch) { Btn(t("update.later"), null, button, Look.outline, onClick = model::close); Btn(t("update.ignore"), null, button, Look.ghost, onClick = model::ignore) }
        else Btn(t("update.notNow"), null, button, Look.outline, onClick = model::close)
    }
} }
