package com.virtuoso.practicejournal.feature.settings.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.virtuoso.practicejournal.ExitGuard
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.Chip
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Toaster
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.firstLang
import com.virtuoso.practicejournal.core.ui.focusTarget
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.icon
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.paperCard
import com.virtuoso.practicejournal.core.ui.rememberSave
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.spaced
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.initialize
import com.virtuoso.practicejournal.db

/** First launch: language, name, what is studied. */
@Composable
fun Onboarding() = Box(Modifier.fillMaxSize().background(C.background)) {
    var step by rememberSaveable { mutableIntStateOf(0) }; var name by rememberSaveable { mutableStateOf("") }
    var chosen by remember { mutableStateOf(emptyList<Pair<String, SubjectType>>()) }; val save = rememberSave()
    ExitGuard(step == 0); BackHandler(step > 0) { step-- }
    // Each new step announces itself; the name step focuses its field instead.
    val question = remember { FocusRequester() }
    LaunchedEffect(step) { if (step == 2) question.requestFocus() }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        val column = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 576.dp).fillMaxWidth().padding(horizontal = 24.dp)
        Row(column.padding(top = 40.dp, bottom = 20.dp), Arrangement.spacedBy(8.dp)) { repeat(3) { Box(Modifier.weight(1f).height(4.dp).background(if (it <= step) C.primary else C.border, R4.full)) } }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(column.padding(bottom = 32.dp)) {
                when (step) {
                    0 -> {
                        Heading(t("onb.welcome"), T.xl4.serif, Modifier.padding(bottom = 4.dp)); Txt(t("onb.welcome.sub"), T.base.muted, Modifier.padding(bottom = 32.dp))
                        Txt(t("onb.lang").uppercase(), T.sm.medium.muted.copy(letterSpacing = 0.05.em), Modifier.padding(bottom = 12.dp))
                        Cells(Lang.all, 2, gap = 12.dp) { lang -> Tile(i18n.lang == lang, { firstLang = lang }, 16.dp) { Column { Txt(lang.label, T.xl2.serif); Txt(lang.code.uppercase(), T.xs.muted.spaced) } } }
                    }
                    1 -> {
                        Heading(t("onb.name"), T.xl4.serif, Modifier.padding(bottom = 32.dp))
                        Input(name, { name = it }, t("onb.name"), placeholder = t("onb.name.ph"), style = T.lg, autoFocus = true, onSubmit = { step = 2 })
                    }
                    else -> {
                        Heading(t("onb.subjects"), T.xl4.serif, Modifier.focusTarget(question).padding(bottom = 4.dp)); Txt(t("onb.subjects.sub"), T.base.muted, Modifier.padding(bottom = 24.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) { SubjectType.offered.forEach { type -> SubjectGroup(type, chosen) { chosen = it } } }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().ruleTop()) {
            Row(Modifier.align(Alignment.Center).widthIn(max = 624.dp).fillMaxWidth().padding(24.dp, 16.dp), Arrangement.spacedBy(12.dp)) {
                if (step > 0) Btn(t("common.back"), null, Modifier.weight(1f), Look.ghost) { step-- }
                if (step < 2) Btn(t(if (step == 1 && name.isBlank()) "onb.skipName" else "onb.continue"), null, Modifier.weight(1f)) { step++ }
                else Btn(t("onb.finish"), null, Modifier.weight(1f), enabled = chosen.isNotEmpty()) {
                    save { db.initialize(Profile(name = name.trim().ifEmpty { "Musician" }, lang = i18n.lang, reminderDays = (0..6).toList(), reminderEnabled = false, onboarded = true), chosen.map { (name, type) -> Subject(name = name, type = type, createdAt = 0) }) }
                }
            }
        }
    }
    Toaster()
}
@Composable
private fun Tile(on: Boolean, onClick: () -> Unit, pad: Dp, content: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxWidth().clip(R4.md).background(C.card).border(if (on) 2.dp else 1.dp, if (on) C.primary else C.border, R4.md).toggleable(on, role = Role.Button) { onClick() }.padding(pad), Arrangement.spacedBy(8.dp), Alignment.CenterVertically, content,
)
/** Ready-made subjects of one kind to switch on, and a field for others. */
@Composable
private fun SubjectGroup(type: SubjectType, chosen: List<Pair<String, SubjectType>>, onChange: (List<Pair<String, SubjectType>>) -> Unit) = Column {
    var typed by remember { mutableStateOf("") }; val names = type.presets.map { t("preset.$it") }
    val add = { val name = typed.trim(); if (name.isNotEmpty() && chosen.none { it.first.equals(name, true) }) { onChange(chosen + (name to type)); typed = "" } }
    Row(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Ic(type.icon, 20.dp, C.primary); Heading(t("onb.subjects.of.$type"), T.xl.serif) }
    Cells(names, 2, Modifier.padding(bottom = 12.dp), 8.dp) { name ->
        val on = chosen.any { it.first == name }
        Tile(on, { onChange(if (on) chosen.filter { it.first != name } else chosen + (name to type)) }, 12.dp) { Txt(name, T.base.medium, Modifier.weight(1f), 1); if (on) Ic(Icons.Check, color = C.primary) }
    }
    val others = chosen.filter { it.second == type && it.first !in names }
    if (others.isNotEmpty()) FlowRow(Modifier.padding(bottom = 12.dp), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) { others.forEach { subject -> Chip(subject.first) { onChange(chosen - subject) } } }
    val field = @Composable { modifier: Modifier -> Input(typed, { typed = it }, t("onb.subjects.new.$type"), modifier, t("onb.subjects.new.$type"), onSubmit = add) }
    val button = @Composable { modifier: Modifier -> Btn(t("onb.subjects.add.$type"), Icons.Plus, modifier, Look.secondary, enabled = typed.isNotBlank(), onClick = add) }
    if (wide) Row(Modifier.fillMaxWidth().paperCard().padding(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { field(Modifier.weight(1f)); button(Modifier) }
    else Column(Modifier.fillMaxWidth().paperCard().padding(8.dp), Arrangement.spacedBy(8.dp)) { field(Modifier); button(Modifier.fillMaxWidth()) }
}
