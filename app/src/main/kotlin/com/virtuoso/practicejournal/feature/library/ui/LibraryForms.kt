package com.virtuoso.practicejournal.feature.library.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.KeyInfo
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.MAJOR_CIRCLE
import com.virtuoso.practicejournal.core.domain.MINOR_CIRCLE
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Pitch
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.TechniqueFamily
import com.virtuoso.practicejournal.core.domain.TechniqueSpec
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collection as valid
import com.virtuoso.practicejournal.core.domain.group
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.keyInfo
import com.virtuoso.practicejournal.core.domain.keyName
import com.virtuoso.practicejournal.core.domain.keys
import com.virtuoso.practicejournal.core.domain.layerLabel
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.domain.twinOf
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.Details
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.FormCard
import com.virtuoso.practicejournal.core.ui.FormErrors
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.MultiPicker
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.ToggleRow
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.paperCard
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberLeave
import com.virtuoso.practicejournal.core.ui.rememberPageLeave
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.library.domain.hasBadBars
import com.virtuoso.practicejournal.feature.library.state.ItemForm
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.ui.ScoreButton
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Work aspects of a subject, to pick from. */
@Composable
fun layerOptions(subject: Subject?) = layersOf(subject).map { it to layerLabel(subject, it, i18n) }

/** The editor of a material: a new one of `kind` when `id` is 0. */
@Composable
fun EditItemScreen(id: Int, kind: LibraryKind) {
    val nav = LocalNav.current; val models = LocalLibrary.current; val form = remember { models.itemForm(id, kind) } ?: return Page { Missing(t("item.notFound"), t("item.back"), Screen.Library) }
    ItemEditor(form) { nav.back(Screen.Library) }
}
/** `saved`: told before going `back`. */
@Composable
fun ItemEditor(form: ItemForm, saved: () -> Unit = {}, back: () -> Unit) {
    val errors = form.errors; val leave = rememberPageLeave(form.changed, onBack = back)
    Page(narrow = true, bar = { Btn(t("common.cancel"), look = Look.ghost) { leave(back) }; Btn(t(if (form.everyKey) "technique.create" else if (form.isNew) "library.saveToLibrary" else "collections.saveChanges"), Icons.Check, enabled = errors.isEmpty()) { if (form.save()) { saved(); back() } } }) {
        PageHeader(t(if (form.isNew) "library.add" else "library.editItem"))
        FormCard { Column(verticalArrangement = Arrangement.spacedBy(16.dp)) { Txt(t("library.captureHint"), T.sm.muted); if (!form.everyKey) ScoreButton({ ScoreFacts(form.draft.title, form.draft.composer, form.sections, form.techniques.map { it.id to it.name }) }) { form.fill(it.item, it.parts) }; ItemFields(form, several = form.isNew); FormErrors(errors) } }
    }
}
/** All there is to say of a material. `several`: one in every key can be made of it. */
@Composable
fun ItemFields(form: ItemForm, several: Boolean = false) = Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    var draft by form::draft; var newCollection by remember { mutableStateOf(false) }; val techniques = form.techniques.map { it.id to it.name }
    Small(t("library.materialType")) { Select(draft.kind, LibraryKind.entries.map { it to t("library.kind.$it") }, { draft = draft.copy(kind = it) }, t("library.materialType")) }
    Small(t("common.subject")) { SubjectSelect(form.subjects, draft.subjectId, { draft = draft.copy(subjectId = it!!) }, t("common.subject"), placeholder = t("tasks.pickSubject")) }
    if (!form.everyKey) Small(t("common.title")) { Input(draft.title, { draft = draft.copy(title = it) }, t("common.title"), placeholder = t("library.placeholder.${draft.kind}"), max = 140, style = T.of(18, 28, Fonts.control), autoFocus = true) }
    Details(t("library.optionalDetails"), startOpen = form.isNew && draft.composer != null, style = T.sm.medium) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Cells(listOf(0, 1), if (wide) 2 else 1, gap = 16.dp) {
                if (it == 0) Small(t("library.authorComposer")) { Input(draft.composer.orEmpty(), { typed -> draft = draft.copy(composer = typed.orNull()) }, t("library.authorComposer"), max = 120) }
                else Small(t("library.catalog")) { Input(draft.catalog.orEmpty(), { typed -> draft = draft.copy(catalog = typed.orNull()) }, t("library.catalog"), max = 60) }
            }
            Small(t("library.stableNotes")) { Input(draft.notes.orEmpty(), { draft = draft.copy(notes = it.orNull()) }, t("library.stableNotes"), multiline = true, max = 2000) }
        }
    }
    if (form.structured) TechniqueFields(form, several)
    if (draft.kind.tempo) {
        if (draft.kind.startTempo) Small(t("library.startingTempo")) { NumberInput(draft.startBpm, { draft = draft.copy(startBpm = it) }, t("library.startingTempo")) }
        TempoField(draft.targetBpm, draft.noteVal, t("library.targetTempo")) { bpm, note -> draft = draft.copy(targetBpm = bpm, noteVal = note) }
        Btn(t("library.clearTempo"), look = Look.ghost, size = Size.sm, enabled = draft.targetBpm != null || draft.noteVal != null) { draft = draft.copy(targetBpm = null, noteVal = null) }
    }
    // As its kind is when nothing is said, so that a change of kind still counts.
    if (form.asksMemory) ToggleRow(draft.memorized, { on -> draft = draft.copy(toMemorize = on.takeIf { it != draft.kind.memorized }) }) { Txt(t("memory.aim"), T.sm.medium) }
    MultiPicker(techniques, draft.techniqueIds.orEmpty(), { draft = draft.copy(techniqueIds = it) }, t("library.techniquesCovered"), t("library.addTechniquesHint2"), summary = true)
    Column {
        MultiPicker(form.collections.map { it.id to it.name }, form.collectionIds, { form.collectionIds = it }, t("library.collections"), t("collections.empty"), t("link.assignToCollections"), summary = true)
        TextLink(t("library.newCollectionBtn"), style = T.xs.primary) { newCollection = true }
    }
    if (!form.everyKey) SectionsEditor(form, layerOptions(form.subject), techniques)
    if (newCollection) CollectionSheet(CollectionKind.collection, null, { newCollection = false }) { form.collectionIds += it }
}

/** A tempo: the number, and the note value it is counted in (simple ones, then dotted). */
@Composable
fun TempoField(bpm: Int?, noteVal: NoteVal?, label: String, onChange: (Int?, NoteVal?) -> Unit) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
    Txt(label, T.xs.medium)
    Column(Modifier.fillMaxWidth().paperCard().padding(8.dp), Arrangement.spacedBy(4.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { NumberInput(bpm, { onChange(it, noteVal) }, label, Modifier.width(112.dp), "—", style = T.xl2.num); Txt("BPM", T.xs.muted) }
        Column(Modifier.fillMaxWidth().ruleTop().padding(top = 4.dp).selectableGroup().label(t("note.group")), Arrangement.spacedBy(4.dp)) {
            listOf(NoteVal.simple, NoteVal.compound).forEachIndexed { i, notes ->
                if (i == 1) Box(Modifier.fillMaxWidth().heightIn(1.dp, 1.dp).background(C.border))
                Cells(notes, 5, gap = 4.dp) { NoteKey(it, noteVal == it) { onChange(bpm, it) } }
            }
        }
    }
}
@Composable
fun NoteKey(note: NoteVal, on: Boolean, onClick: () -> Unit) = Box(Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(R4.md).background(if (on) C.primary else Color.Transparent).selectable(on, role = Role.RadioButton, onClick = onClick).label(t("note.${note.key}")), Alignment.Center) {
    Txt(note.glyph, T.of(18, 24, Fonts.control).copy(color = if (on) C.onPrimary else C.foreground))
}

/** The sections of a material, in order; each opens its own bars, tempo, notes, aspects and techniques. */
@Composable
private fun SectionsEditor(form: ItemForm, layers: List<Pair<String, String>>, techniques: List<Pair<Int, String>>) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    val sections = form.sections; val item = form.draft; val last = remember { BringIntoViewRequester() }; var count by remember { mutableIntStateOf(sections.size) }
    // To the one just added; what a score fills in is looked at from the top.
    LaunchedEffect(sections.size) { if (sections.size == count + 1) last.bringIntoView(); count = sections.size }
    Txt(t("segments.label"), T.xs.medium)
    Row(Modifier.fillMaxWidth().paperCard().padding(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Input(form.sectionName, { form.sectionName = it }, t("segments.label"), Modifier.weight(1f), t("segments.placeholder"), max = 140, onSubmit = form::addSection); IconBtn(Icons.Plus, t("common.add"), onClick = form::addSection) }
    if (sections.isEmpty()) return@Column
    Column(Modifier.ruleTop()) {
        sections.forEachIndexed { i, s -> key(s.id.takeIf { it != 0 } ?: "new-$i") {
            val update = { next: Segment -> form.updateSection(i, next) }; val badBars = hasBadBars(s)
            Column(Modifier.fillMaxWidth().then(if (i == sections.lastIndex) Modifier.bringIntoViewRequester(last) else Modifier).ruleBottom().padding(vertical = 12.dp)) {
                Details(listOfNotNull(s.label.ifBlank { t("segments.labelRequired") }, s.barStart?.let { t("segments.bars", "start" to it, "end" to (s.barEnd ?: "")) }).joinToString(" · "), style = T.sm.medium) {
                    Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Input(s.label, { update(s.copy(label = it)) }, t("segments.label"), Modifier.weight(1f), max = 140, invalid = t("segments.labelRequired").takeIf { s.label.isBlank() })
                            IconBtn(Icons.ArrowUp, t("segments.moveUp"), enabled = i > 0) { form.moveSection(i, i - 1) }
                            IconBtn(Icons.ArrowDown, t("segments.moveDown"), enabled = i < sections.lastIndex) { form.moveSection(i, i + 1) }
                            IconBtn(Icons.Close, "${t("common.delete")}: ${s.label}") { form.removeSection(s) }
                        }
                        if (s.label.isBlank()) Txt(t("segments.labelRequired"), T.xs.destructive)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Small(t("segments.barStart"), Modifier.weight(1f)) { NumberInput(s.barStart, { update(s.copy(barStart = it)) }, t("segments.barStart"), invalid = t("segments.barRangeError").takeIf { badBars }) }
                            Small(t("segments.barEnd"), Modifier.weight(1f)) { NumberInput(s.barEnd, { update(s.copy(barEnd = it)) }, t("segments.barEnd"), invalid = t("segments.barRangeError").takeIf { badBars }) }
                        }
                        if (badBars) Txt(t("segments.barRangeError"), T.xs.destructive)
                        val own = s.targetBpm != null || s.noteVal != null
                        Small(t("segments.tempoSource")) {
                            Select(own, listOf(false to t("segments.inherited"), true to t("segments.specific")), { update(if (it) s.copy(targetBpm = item.targetBpm ?: 60, noteVal = item.noteVal ?: NoteVal.quarter) else s.copy(targetBpm = null, noteVal = null)) }, t("segments.tempoSource"))
                        }
                        if (own) TempoField(s.targetBpm, s.noteVal, t("segments.targetLabel")) { bpm, note -> update(s.copy(targetBpm = bpm, noteVal = note)) }
                        else Txt(item.targetBpm?.let { tempoLabel(item.noteVal, it) } ?: t("segments.noInheritedTempo"), T.sm.muted)
                        if (form.asksMemory) Small(t("memory.played")) { Select(s.toMemorize, listOf(null to t("memory.likePiece"), true to t("memory.yes"), false to t("memory.no")), { update(s.copy(toMemorize = it)) }, t("memory.played")) }
                        Small(t("segments.notes")) { Input(s.notes.orEmpty(), { update(s.copy(notes = it.orNull())) }, t("segments.notes"), multiline = true, max = 2000) }
                        MultiPicker(layers, s.layers, { update(s.copy(layers = it)) }, t("tasks.layers"), t("tasks.defineLayersHint"))
                        MultiPicker(techniques, s.techniqueIds.orEmpty(), { update(s.copy(techniqueIds = it)) }, t("tasks.techniques"), t("library.addTechniquesHint2"), summary = true)
                    }
                }
            }
        } }
    }
}

/** Scale, arpeggio or cadence in a key or, for a new material where there is room for `several`, in every key at once. A chosen family always carries a complete technique: what is shown is what is saved. */
@Composable
private fun TechniqueFields(form: ItemForm, several: Boolean) = Details(t("technique.row"), Modifier.fillMaxWidth().ruleTop().padding(top = 8.dp), form.draft.technique != null, T.sm.medium) { Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp)) {
    val value = form.draft.technique; val onChange = form::setTechnique; val i18n = i18n
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TechniqueFamily.entries.forEach { family ->
            Btn(t("technique.family.$family"), null, Modifier, if (value?.family == family) Look.primary else Look.outline) { if (value?.family != family) onChange(TechniqueSpec(family, value?.tonic ?: Pitch.C, family.types[0], modifiers = value?.modifiers)) }
        }
    }
    if (value == null) return@Column
    val every = form.everyKey; val names = value.family.types.map { it to t("technique.${value.family}.$it") }
    if (several) Small(t("technique.tonic")) { Tabs(every, listOf(false to t("technique.oneKey"), true to t("technique.everyKey")), form::inEveryKey, Modifier.label(t("technique.tonic")), boxed = true) }
    if (every) MultiPicker(names, form.types, form::pickTypes, t("technique.type")) else Small(t("technique.type")) { Select(value.type, names, { onChange(value.copy(type = it)) }, t("technique.type")) }
    if (!every) { if (!several) Txt(t("technique.tonic"), T.xs.medium); CircleOfFifths(value.tonic, value.isMinor) { onChange(value.copy(tonic = it)) } }
    if (value.family == TechniqueFamily.cadence) ToggleRow(value.minor == true, { onChange(value.copy(minor = it)) }) { Txt(t("technique.minor"), T.sm) }
    if (!every) keyInfo(value.tonic, value.isMinor)?.let { info -> val minor = value.isMinor
        Txt(t("technique.keyInfo", "signature" to signatures(info), "relative" to keyName(info.relative, !minor, i18n) + if (minor) "" else "m", "one" to keyName(info.one, minor, i18n), "four" to keyName(info.four, minor, i18n), "five" to keyName(info.five, minor, i18n)), T.xs.num.muted)
    }
    val modifiers = form.subject?.practiceModifiers.orEmpty()
    if (modifiers.isNotEmpty()) MultiPicker(modifiers.map { it to it }, value.modifiers.orEmpty(), { onChange(value.copy(modifiers = it.ifEmpty { null })) }, t("technique.modifiers"))
    if (every) {
        Small(t("technique.order")) { Select(form.chromatic, listOf(false to t("technique.circle"), true to t("technique.chromatic", "keys" to keys(minor = false, chromatic = true).take(3).joinToString { keyName(it, false, i18n) })), { form.chromatic = it }, t("technique.order")) }
        Txt(t("technique.willMake", "count" to form.every.size), T.sm.muted, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    }
    Btn(t("technique.clear"), look = Look.ghost) { onChange(null) }
} }
@Composable
private fun signature(count: Int) = if (count == 0) "0" else t(if (count > 0) "technique.sharps" else "technique.flats", "count" to abs(count))
@Composable
private fun signatures(info: KeyInfo) = signature(info.signature) + info.twin?.let { " / ${signature(it)}" }.orEmpty()

/** Twelve keys on a ring; the middle names the signature of the chosen one. */
@Composable
private fun CircleOfFifths(value: Pitch, minor: Boolean, onChange: (Pitch) -> Unit) = Box(Modifier.fillMaxWidth(), Alignment.Center) {
    BoxWithConstraints(Modifier.widthIn(max = 272.dp).fillMaxWidth().aspectRatio(1f).selectableGroup().label(t("technique.circle")), Alignment.Center) {
        keyInfo(value, minor)?.let { Txt(signatures(it), T.lg.num.muted) }
        val ring = maxWidth * 0.4f // keeps the keys clear of each other and of the edge down to about 250 dp
        (if (minor) MINOR_CIRCLE else MAJOR_CIRCLE).forEachIndexed { i, pitch ->
            val angle = i / 6.0 * PI; val on = pitch == value; val suffix = if (minor) "m" else ""; val twin = twinOf(pitch, minor); val style = T.of(if (twin == null) 14 else 11, 14, Fonts.control).copy(color = if (on) C.onPrimary else C.foreground)
            Column(
                Modifier.offset(ring * sin(angle).toFloat(), -ring * cos(angle).toFloat()).size(44.dp).clip(R4.full).background(if (on) C.primary else C.card).border(1.dp, if (on) C.primary else C.input, R4.full).selectable(on, role = Role.RadioButton) { onChange(pitch) }.label(keyName(pitch, minor, i18n) + suffix),
                Arrangement.Center, Alignment.CenterHorizontally,
            ) {
                Txt(t("pitch.${pitch.key}") + suffix, style); twin?.let { Txt(t("pitch.${it.key}") + suffix, style) }
                if (!minor && twin == null) Txt(t("pitch.${keyInfo(pitch, false)!!.relative.key}") + "m", T.of(10, 14, Fonts.control).copy(color = if (on) C.onPrimary.alpha(0.8f) else C.mutedForeground))
            }
        }
    }
}

@Composable
fun CollectionSheet(kind: CollectionKind, collection: Collection?, onClose: () -> Unit, onSaved: (Int) -> Unit = {}) {
    val models = LocalLibrary.current; val form = remember { models.collectionForm(kind, collection) }; var draft by form::draft; val author = t(if (draft.kind == CollectionKind.manual) "library.labelAuthor" else "library.labelComposer")
    val leave = rememberLeave(form.changed)
    Sheet(t(if (collection != null) "collections.editCollection" else "collections.newByKind.${draft.kind}"), { leave(onClose) }, t("collections.groupHintByKind.${draft.kind}"), tall = true, asks = form.changed, footer = {
        SaveRow({ leave(onClose) }, t(if (collection != null) "collections.saveChanges" else "collections.createCollection"), form.valid) { form.save()?.let { onSaved(it); onClose() } }
    }) {
        Small(t("collections.kind")) { Select(draft.kind, CollectionKind.entries.map { it to t("collections.kind.$it") }, { draft = draft.copy(kind = it) }, t("collections.kind")) }
        Small(t("common.name")) { Input(draft.name, { draft = draft.copy(name = it) }, t("common.name"), placeholder = t("collections.namePlaceholder.${draft.kind}"), max = 120, style = T.of(18, 28, Fonts.control), autoFocus = true) }
        Cells(listOf(0, 1), if (wide) 2 else 1, gap = 12.dp) {
            if (it == 0) Small(author) { Input(draft.composer.orEmpty(), { typed -> draft = draft.copy(composer = typed.orNull()) }, author, placeholder = if (draft.kind == CollectionKind.manual) "Hanon" else "Chopin", max = 120) }
            else Small(t("collections.labelCatalog")) { Input(draft.catalog.orEmpty(), { typed -> draft = draft.copy(catalog = typed.orNull()) }, t("collections.labelCatalog"), placeholder = "Op. 9", max = 60) }
        }
        Small(t("collections.edition")) { Input(draft.edition.orEmpty(), { draft = draft.copy(edition = it.orNull()) }, t("collections.edition"), max = 120) }
        Small(t("collections.labelColor")) { ColorPicker(listOf(ColorKey.terracotta, ColorKey.sage, ColorKey.gold, ColorKey.blue, ColorKey.plum), draft.color, none = true) { draft = draft.copy(color = it) } }
        Small(t("collections.labelDefaultSubject")) { SubjectSelect(form.subjects, draft.defaultSubjectId, { draft = draft.copy(defaultSubjectId = it) }, t("collections.labelDefaultSubject"), none = t("common.none")) }
        Small(t("collections.labelNotesOptional")) { Input(draft.notes.orEmpty(), { draft = draft.copy(notes = it.orNull()) }, t("collections.labelNotesOptional"), placeholder = t("collections.notesPlaceholder"), multiline = true, max = 2000) }
    }
}
@Composable
fun ColorPicker(colors: List<ColorKey>, value: ColorKey?, none: Boolean = false, onChange: (ColorKey?) -> Unit) = FlowRow(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
    if (none) Box(Modifier.heightIn(min = 44.dp).clip(R4.full).border(1.dp, if (value == null) C.foreground else C.input, R4.full).selectable(value == null, role = Role.RadioButton) { onChange(null) }.padding(horizontal = 12.dp), Alignment.Center) { Txt(t("common.none"), if (value == null) T.xs else T.xs.muted) }
    colors.forEach { Box(Modifier.size(44.dp).background(C.key.getValue(it), R4.full).border(2.dp, if (value == it) C.foreground else Color.Transparent, R4.full).selectable(value == it, role = Role.RadioButton) { onChange(it) }.label(t("subjects.color.$it"))) }
}
