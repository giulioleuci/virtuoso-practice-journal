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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.layerLabel
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.nameTaken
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
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.live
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
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.data.addTechnique
import com.virtuoso.practicejournal.data.createSubject
import com.virtuoso.practicejournal.data.editLayers
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.removeSubject
import com.virtuoso.practicejournal.data.removeTechnique
import com.virtuoso.practicejournal.data.setPracticeModifiers
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.library.ui.ColorPicker
import com.virtuoso.practicejournal.feature.planning.ui.EditSection
import com.virtuoso.practicejournal.feature.planning.ui.RowButton
import com.virtuoso.practicejournal.feature.reminders.Notice

/** The subjects studied; with an id, one of them with its aspects, techniques, study methods and look. */
@Composable
fun StudySetupScreen(id: Int?) = Page {
    val nav = LocalNav.current; val subjects = live { subjects.active() }
    if (id != null) {
        TextLink(t("nav.studySetup"), Icons.ChevronLeft, Modifier.padding(bottom = 16.dp), T.control.medium.muted) { nav.up(Screen.StudySetup()) }
        subjects.find { it.id == id }?.let { SubjectDetail(it, subjects) } ?: Notice(t("subjects.notFound"))
        return@Page
    }
    PageHeader(t("nav.studySetup")); val techniques = live { techniques.active() }.groupingBy { it.subjectId }.eachCount()
    Column(verticalArrangement = Arrangement.spacedBy(32.dp)) { SubjectType.offered.forEach { type -> Column {
        val group = subjects.filter { it.type.group == type }; val add = t("onb.subjects.add.$type")
        var adding by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Heading(t(if (group.any { it.type != type }) "reps.otherSubjects" else "onb.subjects.of.$type"), T.xl2.serif.semibold); Txt("${group.size}", T.sm.num.muted) }
        Column(Modifier.ruleBottom()) { group.forEach { s -> Row(Modifier.fillMaxWidth().ruleTop().press { nav.go(Screen.StudySetup(s.id)) }.heightIn(min = 72.dp).padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).background(s.tint, R4.full))
            Column(Modifier.weight(1f)) { Txt(s.name, T.of(20, 27.5).serif); Txt("${t("subjects.layers")}: ${layersOf(s).size} · ${t("subjects.techniques")}: ${techniques[s.id] ?: 0} · ${t("reps.modifiers")}: ${s.practiceModifiers?.size ?: 0}", T.xs.muted, Modifier.padding(top = 2.dp)) }
            Ic(Icons.ChevronRight, color = C.mutedForeground)
        } } }
        if (group.isEmpty()) Txt(t("common.noneDefinedYet"), T.sm.muted, Modifier.padding(vertical = 12.dp))
        if (adding) NameEdit(add, adding = true, taken = { nameTaken(subjects.names, it) }, onCancel = { adding = false }) { name -> nav.go(Screen.StudySetup(db.createSubject(name, type))) }
        else RowButton(add, icon = Icons.Plus) { adding = true }
    } } }
}
private val List<Subject>.names get() = map { it.id to it.name }

@Composable
private fun NameEdit(label: String, value: String = "", adding: Boolean = false, max: Int = Int.MAX_VALUE, taken: (String) -> Boolean = { false }, onCancel: (() -> Unit)? = null, onSave: (String) -> Unit) = Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
    var text by remember { mutableStateOf(value) }; var clash by remember { mutableStateOf(false) }
    val save = { val name = text.trim(); if (name.isNotEmpty()) { clash = taken(name); if (!clash) attempt { onSave(name) } } }
    Input(text, { text = it; clash = false }, label, max = max, autoFocus = true, invalid = if (clash) t("errors.subjectExists") else null, onSubmit = save)
    if (clash) Txt(t("errors.subjectExists"), T.sm.destructive)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Btn(t(if (adding) "common.add" else "common.save"), enabled = text.isNotBlank(), onClick = save); if (onCancel != null) Btn(t("common.cancel"), look = Look.ghost, onClick = onCancel) }
}
/** A list of names, each renamed or removed in place, and one more to add. */
@Composable
private fun Names(names: List<Pair<Any, String>>, addLabel: String, max: Int = Int.MAX_VALUE, onRename: (Int, String) -> Unit, onRemove: (Int) -> Unit, onAdd: (String) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    Column { names.forEachIndexed { i, (id, name) -> key(id) { Box(Modifier.ruleBottom()) {
        var editing by remember { mutableStateOf(false) }
        if (editing) NameEdit(t("common.name"), name, max = max, onCancel = { editing = false }) { onRename(i, it); editing = false }
        else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).press { editing = true }.heightIn(min = 48.dp).padding(vertical = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Txt(name, T.base, Modifier.weight(1f, false)); Ic(Icons.Pencil, 14.dp, C.mutedForeground) }
            MenuButton("${t("common.more")}: $name", Icons.MoreVertical, look = Look.ghost) { close -> MenuItem(t("common.remove"), Icons.Trash, danger = true) { close(); attempt { onRemove(i) } } }
        }
    } } } }
    if (adding) NameEdit(addLabel, adding = true, max = max, onCancel = { adding = false }) { onAdd(it); adding = false } else Btn(addLabel, Icons.Plus, look = Look.outline) { adding = true }
}

private val HEX = Regex("#[0-9a-f]{6}")
@Composable
private fun SubjectDetail(subject: Subject, all: List<Subject>) {
    val nav = LocalNav.current; val id = subject.id; val layers = layersOf(subject); val methods = subject.practiceModifiers.orEmpty(); val techniques = live(id) { techniques.active("{subjectId} = ?", id) }; var deleting by remember { mutableStateOf(false) }
    fun <E> List<E>.with(i: Int, value: E) = toMutableList().also { it[i] = value }
    PageHeader(subject.name)
    Column(Modifier.ruleBottom()) {
        EditSection(t("common.name"), subject.name, title = t("subjects.editSubjectName")) { NameEdit(t("subjects.editSubjectName"), subject.name, taken = { nameTaken(all.names, it, id) }) { name -> db.subjects.update(id) { it.copy(name = name) } } }
        val labels = layers.map { layerLabel(subject, it, i18n) }
        EditSection("${t("subjects.layers")} · ${layers.size}", labels.joinToString().ifEmpty { t("subjects.layersHint") }, title = t("subjects.layers")) {
            Txt(t("subjects.layersHelp"), T.sm.muted); Names(layers.zip(labels), t("subjects.addLayer"), onRename = { i, name -> db.editLayers(id) { it.with(i, name) } }, onRemove = { i -> db.editLayers(id) { it - layers[i] } }) { name -> db.editLayers(id) { it + name } }
        }
        EditSection("${t("subjects.techniques")} · ${techniques.size}", techniques.joinToString { it.name }.ifEmpty { t("subjects.techniquesHint") }, title = t("subjects.techniques")) {
            if (techniques.isEmpty()) Txt(t("subjects.techniquesHint"), T.sm.muted)
            Names(techniques.map { it.id to it.name }, t("subjects.addTechnique"), onRename = { i, name -> db.techniques.update(techniques[i].id) { it.copy(name = name) } }, onRemove = { db.removeTechnique(techniques[it].id) }) { name -> if (!nameTaken(techniques.map { it.id to it.name }, name)) db.addTechnique(id, name) }
        }
        EditSection("${t("reps.modifiers")} · ${methods.size}", methods.joinToString().ifEmpty { t("reps.modifierHint") }, title = t("reps.modifiers")) {
            Txt(t("reps.modifierHint"), T.sm.muted); Names(methods.map { it to it }, t("reps.addModifier"), 120, { i, name -> db.setPracticeModifiers(id, methods.with(i, name)) }, { db.setPracticeModifiers(id, methods - methods[it]) }) { db.setPracticeModifiers(id, methods + it) }
        }
        val key = subject.color ?: subject.type.color
        EditSection(t("subjects.appearance"), subject.customColor ?: t("subjects.color.$key"), dot = subject.tint) {
            Txt(t("subjects.colorLabel"), T.sm.muted); ColorPicker(COLOR_KEYS, if (subject.customColor == null) key else null) { color -> attempt { db.subjects.update(id) { it.copy(color = color, customColor = null) } } }
            var hex by remember(subject.customColor) { mutableStateOf(subject.customColor.orEmpty()) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(subject.tint, R4.sm).border(1.dp, C.border, R4.sm))
                Input(hex, { hex = it }, t("subjects.customColor"), Modifier.width(112.dp), "#a0522d", max = 7, onBlur = { hex.trim().lowercase().let { color -> if (HEX.matches(color) && color != subject.customColor) attempt { db.subjects.update(id) { it.copy(customColor = color) } } } }); Txt(t("subjects.customColor"), T.sm)
            }
            if (subject.customColor != null) Btn(t("common.reset"), look = Look.ghost) { attempt { db.subjects.update(id) { it.copy(customColor = null) } } }
        }
    }
    Box(Modifier.padding(top = 32.dp).ruleBottom()) { RowButton(t("subjects.deleteSubject"), icon = Icons.Trash, danger = true) { deleting = true } }
    if (deleting) ConfirmDialog(t("dialog.deleteSubject", "name" to subject.name), t("dialog.deleteSubjectDesc"), { deleting = false }) { if (attempt { db.removeSubject(id) }) { toast(t("toast.subjectDeleted")); nav.up(Screen.StudySetup()) } }
}
