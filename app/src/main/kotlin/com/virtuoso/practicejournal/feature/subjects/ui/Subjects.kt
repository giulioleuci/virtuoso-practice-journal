package com.virtuoso.practicejournal.feature.subjects.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.layerLabel
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.COLOR_KEYS
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.Notice
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.tint
import com.virtuoso.practicejournal.feature.library.ui.ColorPicker
import com.virtuoso.practicejournal.feature.planning.ui.EditSection
import com.virtuoso.practicejournal.feature.planning.ui.RowButton
import com.virtuoso.practicejournal.feature.reminders.domain.Notice
import com.virtuoso.practicejournal.feature.subjects.state.SubjectModel
import com.virtuoso.practicejournal.feature.subjects.state.SubjectModels

val LocalSubjects = staticCompositionLocalOf<SubjectModels> { error("No subjects") }

/** The subjects studied; with an id, one of them with its aspects, techniques, study methods and look. */
@Composable
fun StudySetupScreen(id: Int?) = Page {
    val nav = LocalNav.current; val models = LocalSubjects.current
    if (id != null) {
        TextLink(t("nav.studySetup"), Icons.ChevronLeft, Modifier.padding(bottom = 16.dp), T.control.medium.muted) { nav.up(Screen.StudySetup()) }
        val model = remember(id) { models.subject(id) }
        model.subject?.let { SubjectDetail(it, model) } ?: Notice(t("subjects.notFound"))
        return@Page
    }
    PageHeader(t("nav.studySetup"))
    Column(verticalArrangement = Arrangement.spacedBy(32.dp)) { SubjectType.offered.forEach { type -> Column {
        val group = models.active.filter { it.type.group == type }; val add = t("onb.subjects.add.$type")
        var adding by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Heading(t(if (group.any { it.type != type }) "reps.otherSubjects" else "onb.subjects.of.$type"), T.xl2.serif.semibold); Txt("${group.size}", T.sm.num.muted) }
        Column(Modifier.ruleBottom()) { group.forEach { s -> Row(Modifier.fillMaxWidth().ruleTop().press { nav.go(Screen.StudySetup(s.id)) }.heightIn(min = 72.dp).padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).background(s.tint, R4.full))
            Column(Modifier.weight(1f)) { Txt(s.name, T.of(20, 27.5).serif); Txt("${t("subjects.layers")}: ${layersOf(s).size} · ${t("subjects.techniques")}: ${models.techniques[s.id] ?: 0} · ${t("reps.modifiers")}: ${s.practiceModifiers?.size ?: 0}", T.xs.muted, Modifier.padding(top = 2.dp)) }
            Ic(Icons.ChevronRight, color = C.mutedForeground)
        } } }
        if (group.isEmpty()) Txt(t("common.noneDefinedYet"), T.sm.muted, Modifier.padding(vertical = 12.dp))
        if (adding) NameEdit(add, adding = true, taken = models::taken, onCancel = { adding = false }) { name -> models.create(name, type)?.let { nav.go(Screen.StudySetup(it)) } }
        else RowButton(add, icon = Icons.Plus) { adding = true }
    } } }
}

@Composable
private fun NameEdit(label: String, value: String = "", adding: Boolean = false, max: Int = Int.MAX_VALUE, taken: (String) -> Boolean = { false }, onCancel: (() -> Unit)? = null, onSave: (String) -> Unit) = Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
    var text by remember { mutableStateOf(value) }; var clash by remember { mutableStateOf(false) }
    val save = { val name = text.trim(); if (name.isNotEmpty()) { clash = taken(name); if (!clash) onSave(name) } }
    Input(text, { text = it; clash = false }, label, max = max, autoFocus = true, invalid = if (clash) t("errors.subjectExists") else null, onSubmit = save)
    if (clash) Txt(t("errors.subjectExists"), T.sm.destructive)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Btn(t(if (adding) "common.add" else "common.save"), enabled = text.isNotBlank(), onClick = save); if (onCancel != null) Btn(t("common.cancel"), look = Look.ghost, onClick = onCancel) }
}
/** A list of names, each renamed or removed in place, and one more to add. */
@Composable
private fun Names(names: List<Pair<Any, String>>, addLabel: String, max: Int = Int.MAX_VALUE, onRename: (Int, String) -> Boolean, onRemove: (Int) -> Unit, onAdd: (String) -> Boolean) {
    var adding by remember { mutableStateOf(false) }
    Column { names.forEachIndexed { i, (id, name) -> key(id) { Box(Modifier.ruleBottom()) {
        var editing by remember { mutableStateOf(false) }
        if (editing) NameEdit(t("common.name"), name, max = max, onCancel = { editing = false }) { if (onRename(i, it)) editing = false }
        else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).press { editing = true }.heightIn(min = 48.dp).padding(vertical = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Txt(name, T.base, Modifier.weight(1f, false)); Ic(Icons.Pencil, 14.dp, C.mutedForeground) }
            MenuButton("${t("common.more")}: $name", Icons.MoreVertical, look = Look.ghost) { close -> MenuItem(t("common.remove"), Icons.Trash, danger = true) { close(); onRemove(i) } }
        }
    } } } }
    if (adding) NameEdit(addLabel, adding = true, max = max, onCancel = { adding = false }) { if (onAdd(it)) adding = false } else Btn(addLabel, Icons.Plus, look = Look.outline) { adding = true }
}

@Composable
private fun SubjectDetail(subject: Subject, model: SubjectModel) {
    val nav = LocalNav.current; val layers = model.layers; val methods = model.methods; val techniques = model.techniques; var deleting by remember { mutableStateOf(false) }
    PageHeader(subject.name)
    Column(Modifier.ruleBottom()) {
        EditSection(t("common.name"), subject.name, title = t("subjects.editSubjectName")) { NameEdit(t("subjects.editSubjectName"), subject.name, taken = model::taken) { model.rename(it) } }
        val labels = layers.map { layerLabel(subject, it, i18n) }
        EditSection("${t("subjects.layers")} · ${layers.size}", labels.joinToString().ifEmpty { t("subjects.layersHint") }, title = t("subjects.layers")) {
            Txt(t("subjects.layersHelp"), T.sm.muted); Names(layers.zip(labels), t("subjects.addLayer"), onRename = model::renameLayer, onRemove = { model.removeLayer(it) }, onAdd = model::addLayer)
        }
        EditSection("${t("subjects.techniques")} · ${techniques.size}", techniques.joinToString { it.name }.ifEmpty { t("subjects.techniquesHint") }, title = t("subjects.techniques")) {
            if (techniques.isEmpty()) Txt(t("subjects.techniquesHint"), T.sm.muted)
            Names(techniques.map { it.id to it.name }, t("subjects.addTechnique"), onRename = model::renameTechnique, onRemove = { model.removeTechnique(it) }, onAdd = model::addTechnique)
        }
        EditSection("${t("reps.modifiers")} · ${methods.size}", methods.joinToString().ifEmpty { t("reps.modifierHint") }, title = t("reps.modifiers")) {
            Txt(t("reps.modifierHint"), T.sm.muted); Names(methods.map { it to it }, t("reps.addModifier"), 120, onRename = model::renameMethod, onRemove = { model.removeMethod(it) }, onAdd = model::addMethod)
        }
        val key = subject.color ?: subject.type.color
        EditSection(t("subjects.appearance"), subject.customColor ?: t("subjects.color.$key"), dot = subject.tint) {
            Txt(t("subjects.colorLabel"), T.sm.muted); ColorPicker(COLOR_KEYS, if (subject.customColor == null) key else null) { model.paint(it) }
            var hex by remember(subject.customColor) { mutableStateOf(subject.customColor.orEmpty()) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(subject.tint, R4.sm).border(1.dp, C.border, R4.sm))
                Input(hex, { hex = it }, t("subjects.customColor"), Modifier.width(112.dp), "#a0522d", max = 7, onBlur = { model.paintCustom(hex) }); Txt(t("subjects.customColor"), T.sm)
            }
            if (subject.customColor != null) Btn(t("common.reset"), look = Look.ghost) { model.paintCustom(null) }
        }
    }
    Box(Modifier.padding(top = 32.dp).ruleBottom()) { RowButton(t("subjects.deleteSubject"), icon = Icons.Trash, danger = true) { deleting = true } }
    if (deleting) ConfirmDialog(t("dialog.deleteSubject", "name" to subject.name), t("dialog.deleteSubjectDesc"), { deleting = false }) { model.remove().also { if (it) nav.up(Screen.StudySetup()) } }
}
