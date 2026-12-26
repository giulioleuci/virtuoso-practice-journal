package com.virtuoso.practicejournal.feature.planning.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.TempoOwner
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.core.ui.Beside
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.Choice
import com.virtuoso.practicejournal.core.ui.Choices
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.DateField
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Shares
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.feature.planning.state.PauseModel

/** Until when a series or routine is suspended, with the way back. */
@Composable
fun PauseLine(model: PauseModel, owner: TempoOwner, name: String) {
    val pause = model.pauseOf(owner) ?: return; val lang = i18n.lang
    Beside(Modifier.padding(bottom = 8.dp), words = { Txt(if (model.isOn(pause)) t("pause.until", "date" to formatDate(pause.to, lang)) else t("pause.between", "from" to formatDate(pause.from, lang), "to" to formatDate(pause.to, lang)), T.sm.medium) }) {
        Btn(t("pause.resume"), look = Look.outline, size = Size.sm, label = "${t("pause.resume")}: $name") { model.resume(owner) }
    }
}
/** What suspending and going on ask. `nameOf`: of the one asked about. */
@Composable
fun PauseDialogs(model: PauseModel, nameOf: (Int) -> String) {
    val lang = i18n.lang
    model.asked?.let { owner -> Sheet(t("pause.title", "name" to nameOf(owner.id)), model::close, footer = { SaveRow(model::close, t("pause.suspend"), model.tasks != null) { if (model.save()) model.close() } }) {
        Shares(Modifier.fillMaxWidth(), 12.dp, 2, even = true) {
            Small(t("common.from")) { DateField(model.from, { model.from = it }, t("common.from"), min = today()) }
            Small(t("common.to")) { DateField(model.to, { model.to = it }, t("common.to"), min = model.from.ifEmpty { today() }) }
        }
        if (model.others > 0) CheckBox(model.all, { model.all = it }, text = t("pause.others", "count" to model.others))
        model.tasks?.let { (gone, kept) -> Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(4.dp)) {
            Txt(t("pause.resumes", "date" to formatDate(shiftDay(model.to, 1), lang)), T.sm); Txt(t("pause.gone", "count" to gone), T.sm.muted); if (kept > 0) Txt(t("pause.kept", "count" to kept), T.sm.muted)
        } }
    } }
    model.resuming?.let { owner -> var all by remember { mutableStateOf(false) }
        ConfirmDialog(t("pause.resumeTitle", "name" to nameOf(owner.id)), t("pause.resumeDesc"), { model.resuming = null }, t("pause.resume"), destructive = false, content = {
            Choices(t("pause.resume"), all, listOf(Choice(false, t("pause.onlyThis")), Choice(true, t("pause.all"))), { all = it }, 2, style = T.xs.center)
        }) { model.resume(owner, all) }
    }
}
