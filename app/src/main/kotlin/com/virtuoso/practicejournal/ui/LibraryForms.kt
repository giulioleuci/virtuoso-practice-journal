package com.virtuoso.practicejournal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.saveCollection
import com.virtuoso.practicejournal.data.saveEvent
import com.virtuoso.practicejournal.data.saveItem
import com.virtuoso.practicejournal.data.sectionsOf
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.domain.Collection
import com.virtuoso.practicejournal.domain.CollectionKind
import com.virtuoso.practicejournal.domain.ColorKey
import com.virtuoso.practicejournal.domain.LibraryItem
import com.virtuoso.practicejournal.domain.LibraryKind
import com.virtuoso.practicejournal.domain.MAJOR_CIRCLE
import com.virtuoso.practicejournal.domain.MINOR_CIRCLE
import com.virtuoso.practicejournal.domain.NoteVal
import com.virtuoso.practicejournal.domain.PerformanceEvent
import com.virtuoso.practicejournal.domain.PerformanceKind
import com.virtuoso.practicejournal.domain.Pitch
import com.virtuoso.practicejournal.domain.Segment
import com.virtuoso.practicejournal.domain.Subject
import com.virtuoso.practicejournal.domain.TechniqueFamily
import com.virtuoso.practicejournal.domain.TechniqueSpec
import com.virtuoso.practicejournal.domain.active
import com.virtuoso.practicejournal.domain.collection
import com.virtuoso.practicejournal.domain.collection as valid
import com.virtuoso.practicejournal.domain.group
import com.virtuoso.practicejournal.domain.keyInfo
import com.virtuoso.practicejournal.domain.layerLabel
import com.virtuoso.practicejournal.domain.layersOf
import com.virtuoso.practicejournal.domain.libraryItemErrors
import com.virtuoso.practicejournal.domain.matchesSearch
import com.virtuoso.practicejournal.domain.now
import com.virtuoso.practicejournal.domain.problems
import com.virtuoso.practicejournal.domain.segment
import com.virtuoso.practicejournal.domain.techniqueTitle
import com.virtuoso.practicejournal.domain.tempoLabel
import com.virtuoso.practicejournal.domain.trimmed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The two buttons under a form in a sheet, sharing its width. */
@Composable
fun SaveRow(onCancel: () -> Unit, save: String, enabled: Boolean = true, onSave: () -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    Btn(t("common.cancel"), null, Modifier.weight(1f), Look.ghost, onClick = onCancel); Btn(save, null, Modifier.weight(1f), enabled = enabled, onClick = onSave)
}
@Composable
private fun Small(label: String, modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) = Labeled(label, modifier.fillMaxWidth(), T.xs.medium, content = content)
/** Work aspects of a subject, to pick from. */
fun layerOptions(subject: Subject?) = layersOf(subject).map { it to layerLabel(subject, it, i18n) }

/** The editor of a material: a new one of `kind`, or `item`. */
@Composable
fun ItemSheet(kind: LibraryKind, item: LibraryItem?, onClose: () -> Unit) {
    val subjects = live { subjects.active() }; val profile = live { profile }
    var draft by remember { mutableStateOf(item ?: LibraryItem(subjectId = subjects.firstOrNull()?.id ?: 0, kind = kind, title = "", createdAt = now())) }
    var segments by remember { mutableStateOf(item?.let { db.sectionsOf(it.id) }.orEmpty()) }
    var within by remember { mutableStateOf(item?.let { db.collectionItems.rows("{itemId} = ?", it.id).map { link -> link.collectionId } }.orEmpty()) }
    /** The title the technique made, to tell it apart from one typed. */
    var made by remember { mutableStateOf(item?.technique?.let { techniqueTitle(it, i18n) }) }
    var newCollection by remember { mutableStateOf(false) }
    val collections = live { collections.active() }.sortedBy { it.name.lowercase() }; val subject = subjects.find { it.id == draft.subjectId }
    val techniques = live(draft.subjectId) { techniques.active("{subjectId} = ?", draft.subjectId) }.map { it.id to it.name }
    val structured = profile?.structuredTechnique == true && (draft.kind == LibraryKind.technique || draft.kind == LibraryKind.exercise)
    val result = if (structured) draft else draft.copy(technique = null)
    val errors = libraryItemErrors(result.trimmed(), segments.map { it.trimmed() }, i18n)
    val save = rememberSave()
    Sheet(t(if (item != null) "library.editItem" else "library.add"), onClose, t("library.captureHint"), tall = true, footer = {
        if (errors.isNotEmpty()) Txt(errors.joinToString(" · "), T.xs.muted)
        SaveRow(onClose, t(if (item != null) "collections.saveChanges" else "library.saveToLibrary"), errors.isEmpty()) { if (save { db.saveItem(result, segments, within) }) { toast(t(if (item != null) "toast.updated" else "toast.added")); onClose() } }
    }) {
        Small(t("library.materialType")) { Select(draft.kind, LibraryKind.entries.map { it to t("library.kind.$it") }, { draft = draft.copy(kind = it) }, t("library.materialType")) }
        Small(t("common.subject")) { SubjectSelect(subjects, draft.subjectId, { draft = draft.copy(subjectId = it!!) }, t("common.subject"), placeholder = t("tasks.pickSubject")) }
        Small(t("common.title")) { Input(draft.title, { draft = draft.copy(title = it) }, t("common.title"), placeholder = t("library.placeholder.${draft.kind}"), max = 140, style = T.of(18, 28, Fonts.control), autoFocus = true) }
        Details(t("library.optionalDetails"), style = T.sm.medium) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Cells(listOf(0, 1), if (wide) 2 else 1, gap = 16.dp) {
                    if (it == 0) Small(t("library.authorComposer")) { Input(draft.composer.orEmpty(), { typed -> draft = draft.copy(composer = typed.orNull()) }, t("library.authorComposer"), max = 120) }
                    else Small(t("library.catalog")) { Input(draft.catalog.orEmpty(), { typed -> draft = draft.copy(catalog = typed.orNull()) }, t("library.catalog"), max = 60) }
                }
                Small(t("library.stableNotes")) { Input(draft.notes.orEmpty(), { draft = draft.copy(notes = it.orNull()) }, t("library.stableNotes"), multiline = true, max = 2000) }
            }
        }
        if (structured) TechniqueFields(draft.technique, subject?.practiceModifiers.orEmpty()) { spec ->
            val title = spec?.let { techniqueTitle(it, i18n) }
            draft = draft.copy(technique = spec, title = if (title != null && (draft.title.isBlank() || draft.title == made)) title else draft.title); if (title != null) made = title
        }
        if (draft.kind != LibraryKind.theory) {
            if (draft.kind == LibraryKind.technique) Small(t("library.startingTempo")) { NumberInput(draft.startBpm, { draft = draft.copy(startBpm = it) }, t("library.startingTempo")) }
            TempoField(draft.targetBpm, draft.noteVal, t("library.targetTempo")) { bpm, note -> draft = draft.copy(targetBpm = bpm, noteVal = note) }
            Btn(t("library.clearTempo"), look = Look.ghost, size = Size.sm, enabled = draft.targetBpm != null || draft.noteVal != null) { draft = draft.copy(targetBpm = null, noteVal = null) }
        }
        MultiPicker(techniques, draft.techniqueIds.orEmpty(), { draft = draft.copy(techniqueIds = it) }, t("library.techniquesCovered"), t("library.addTechniquesHint2"), summary = true)
        Column {
            MultiPicker(collections.map { it.id to it.name }, within, { within = it }, t("library.collections"), t("collections.empty"), t("link.assignToCollections"), summary = true)
            TextLink(t("library.newCollectionBtn"), style = T.xs.primary) { newCollection = true }
        }
        SectionsEditor(segments, { segments = it }, draft, layerOptions(subject), techniques)
    }
    if (newCollection) CollectionSheet(CollectionKind.collection, null, { newCollection = false }) { within = within + it }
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
private fun SectionsEditor(sections: List<Segment>, onChange: (List<Segment>) -> Unit, item: LibraryItem, layers: List<Pair<String, String>>, techniques: List<Pair<Int, String>>) = Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    var name by remember { mutableStateOf("") }; var page by remember { mutableIntStateOf(0) }
    val set = { list: List<Segment> -> onChange(list.mapIndexed { i, s -> s.copy(position = i) }) }
    val add = { if (name.isNotBlank()) { page = sections.size / 5; set(sections + Segment(label = name.trim(), position = 0)); name = "" } }
    Txt(t("segments.label"), T.xs.medium)
    Row(Modifier.fillMaxWidth().paperCard().padding(8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Input(name, { name = it }, t("segments.label"), Modifier.weight(1f), t("segments.placeholder"), max = 140, onSubmit = add); IconBtn(Icons.Plus, t("common.add"), onClick = add) }
    if (sections.isEmpty()) return@Column
    val pages = (sections.size + 4) / 5; val at = page.coerceIn(0, pages - 1)
    Column(Modifier.ruleTop()) {
        sections.withIndex().drop(at * 5).take(5).forEach { (i, s) -> key(s.id.takeIf { it != 0 } ?: "new-$i") {
            val update = { next: Segment -> onChange(sections.toMutableList().also { it[i] = next }) }
            val badBars = problems { segment(s.copy(label = "x", targetBpm = null, noteVal = null)) }.any { it.startsWith("bar") } || (s.barStart == null) != (s.barEnd == null)
            Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 12.dp)) {
                Details(s.label.ifBlank { t("segments.labelRequired") }, style = T.sm.medium) {
                    Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Input(s.label, { update(s.copy(label = it)) }, t("segments.label"), Modifier.weight(1f), max = 140, invalid = t("segments.labelRequired").takeIf { s.label.isBlank() })
                            IconBtn(Icons.ArrowUp, t("segments.moveUp"), enabled = i > 0) { set(sections.moved(i, i - 1)) }
                            IconBtn(Icons.ArrowDown, t("segments.moveDown"), enabled = i < sections.lastIndex) { set(sections.moved(i, i + 1)) }
                            IconBtn(Icons.Close, "${t("common.delete")}: ${s.label}") { set(sections - s) }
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
                        Small(t("segments.notes")) { Input(s.notes.orEmpty(), { update(s.copy(notes = it.orNull())) }, t("segments.notes"), multiline = true, max = 2000) }
                        MultiPicker(layers, s.layers, { update(s.copy(layers = it)) }, t("tasks.layers"), t("tasks.defineLayersHint"))
                        MultiPicker(techniques, s.techniqueIds.orEmpty(), { update(s.copy(techniqueIds = it)) }, t("tasks.techniques"), t("library.addTechniquesHint2"), summary = true)
                    }
                }
            }
        } }
    }
    Pager(at, pages) { page = it }
}
fun <X> List<X>.moved(from: Int, to: Int): List<X> = toMutableList().apply { add(to, removeAt(from)) }

/** Scale, arpeggio or cadence in a key. A chosen family always carries a complete technique: what is shown is what is saved. */
@Composable
private fun TechniqueFields(value: TechniqueSpec?, modifiers: List<String>, onChange: (TechniqueSpec?) -> Unit) = Column(Modifier.fillMaxWidth().ruleTop().padding(top = 16.dp), Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TechniqueFamily.entries.forEach { family ->
            Btn(t("technique.family.$family"), null, Modifier.weight(1f), if (value?.family == family) Look.primary else Look.outline) { if (value?.family != family) onChange(TechniqueSpec(family, value?.tonic ?: Pitch.C, family.types[0], modifiers = value?.modifiers)) }
        }
    }
    if (value == null) return@Column
    Small(t("technique.type")) { Select(value.type, value.family.types.map { it to t("technique.${value.family}.$it") }, { onChange(value.copy(type = it)) }, t("technique.type")) }
    Txt(t("technique.tonic"), T.xs.medium)
    CircleOfFifths(value.tonic, value.isMinor) { onChange(value.copy(tonic = it)) }
    if (value.family == TechniqueFamily.cadence) ToggleRow(value.minor == true, { onChange(value.copy(minor = it)) }) { Txt(t("technique.minor"), T.sm) }
    keyInfo(value.tonic, value.isMinor)?.let { info ->
        Txt(t("technique.keyInfo", "signature" to signature(info.signature), "relative" to t("pitch.${info.relative.key}") + if (value.isMinor) "" else "m", "one" to t("pitch.${info.one.key}"), "four" to t("pitch.${info.four.key}"), "five" to t("pitch.${info.five.key}")), T.xs.num.muted)
    }
    if (modifiers.isNotEmpty()) MultiPicker(modifiers.map { it to it }, value.modifiers.orEmpty(), { onChange(value.copy(modifiers = it.ifEmpty { null })) }, t("technique.modifiers"))
    Btn(t("technique.clear"), look = Look.ghost) { onChange(null) }
}
private fun signature(count: Int) = if (count == 0) "0" else t(if (count > 0) "technique.sharps" else "technique.flats", "count" to abs(count))

/** Twelve keys on a ring; the middle names the signature of the chosen one. */
@Composable
private fun CircleOfFifths(value: Pitch, minor: Boolean, onChange: (Pitch) -> Unit) = Box(Modifier.fillMaxWidth(), Alignment.Center) {
    BoxWithConstraints(Modifier.widthIn(max = 272.dp).fillMaxWidth().aspectRatio(1f).selectableGroup().label(t("technique.circle")), Alignment.Center) {
        keyInfo(value, minor)?.let { Txt(signature(it.signature), T.lg.num.muted) }
        val ring = maxWidth * 0.4f // keeps the keys clear of each other and of the edge down to about 250 dp
        (if (minor) MINOR_CIRCLE else MAJOR_CIRCLE).forEachIndexed { i, pitch ->
            val angle = i / 6.0 * PI; val on = pitch == value; val name = t("pitch.${pitch.key}") + if (minor) "m" else ""
            Column(
                Modifier.offset(ring * sin(angle).toFloat(), -ring * cos(angle).toFloat()).size(44.dp).clip(R4.full).background(if (on) C.primary else C.card).border(1.dp, if (on) C.primary else C.input, R4.full).selectable(on, role = Role.RadioButton) { onChange(pitch) }.label(name),
                Arrangement.Center, Alignment.CenterHorizontally,
            ) {
                Txt(name, T.of(14, 14, Fonts.control).copy(color = if (on) C.onPrimary else C.foreground))
                if (!minor) Txt(t("pitch.${keyInfo(pitch, false)!!.relative.key}") + "m", T.of(10, 14, Fonts.control).copy(color = if (on) C.onPrimary.alpha(0.8f) else C.mutedForeground))
            }
        }
    }
}

@Composable
fun CollectionSheet(kind: CollectionKind, collection: Collection?, onClose: () -> Unit, onSaved: (Int) -> Unit = {}) {
    var draft by remember { mutableStateOf(collection ?: Collection(kind = kind, name = "")) }
    val subjects = live { subjects.active() }; val save = rememberSave(); val author = t(if (draft.kind == CollectionKind.manual) "library.labelAuthor" else "library.labelComposer")
    Sheet(t(if (collection != null) "collections.editCollection" else "collections.newByKind.${draft.kind}"), onClose, t("collections.groupHintByKind.${draft.kind}"), tall = true, footer = {
        SaveRow(onClose, t(if (collection != null) "collections.saveChanges" else "collections.createCollection"), problems { valid(draft.trimmed()) }.isEmpty()) {
            if (save { onSaved(db.saveCollection(draft)) }) { toast(t(if (collection != null) "toast.collectionUpdated" else "toast.collectionCreated")); onClose() }
        }
    }) {
        Small(t("collections.kind")) { Select(draft.kind, CollectionKind.entries.map { it to t("collections.kind.$it") }, { draft = draft.copy(kind = it) }, t("collections.kind")) }
        Small(t("common.name")) { Input(draft.name, { draft = draft.copy(name = it) }, t("common.name"), placeholder = t("collections.namePlaceholder.${draft.kind}"), max = 120, style = T.of(18, 28, Fonts.control), autoFocus = true) }
        Cells(listOf(0, 1), if (wide) 2 else 1, gap = 12.dp) {
            if (it == 0) Small(author) { Input(draft.composer.orEmpty(), { typed -> draft = draft.copy(composer = typed.orNull()) }, author, placeholder = if (draft.kind == CollectionKind.manual) "Hanon" else "Chopin", max = 120) }
            else Small(t("collections.labelCatalog")) { Input(draft.catalog.orEmpty(), { typed -> draft = draft.copy(catalog = typed.orNull()) }, t("collections.labelCatalog"), placeholder = "Op. 9", max = 60) }
        }
        Small(t("collections.edition")) { Input(draft.edition.orEmpty(), { draft = draft.copy(edition = it.orNull()) }, t("collections.edition"), max = 120) }
        Small(t("collections.labelColor")) { ColorPicker(listOf(ColorKey.terracotta, ColorKey.sage, ColorKey.gold, ColorKey.blue, ColorKey.plum), draft.color, none = true) { draft = draft.copy(color = it) } }
        Small(t("collections.labelDefaultSubject")) { SubjectSelect(subjects, draft.defaultSubjectId, { draft = draft.copy(defaultSubjectId = it) }, t("collections.labelDefaultSubject"), none = t("common.none")) }
        Small(t("collections.labelNotesOptional")) { Input(draft.notes.orEmpty(), { draft = draft.copy(notes = it.orNull()) }, t("collections.labelNotesOptional"), placeholder = t("collections.notesPlaceholder"), multiline = true, max = 2000) }
    }
}
@Composable
fun ColorPicker(colors: List<ColorKey>, value: ColorKey?, none: Boolean = false, onChange: (ColorKey?) -> Unit) = FlowRow(Modifier.selectableGroup(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp)) {
    if (none) Box(Modifier.heightIn(min = 44.dp).clip(R4.full).border(1.dp, if (value == null) C.foreground else C.input, R4.full).selectable(value == null, role = Role.RadioButton) { onChange(null) }.padding(horizontal = 12.dp), Alignment.Center) { Txt(t("common.none"), if (value == null) T.xs else T.xs.muted) }
    colors.forEach { Box(Modifier.size(44.dp).background(C.key.getValue(it), R4.full).border(2.dp, if (value == it) C.foreground else Color.Transparent, R4.full).selectable(value == it, role = Role.RadioButton) { onChange(it) }.label(t("subjects.color.$it"))) }
}

@Composable
fun EventSheet(event: PerformanceEvent?, onClose: () -> Unit) {
    var draft by remember { mutableStateOf(event ?: PerformanceEvent(name = "", kind = PerformanceKind.concert, date = today())) }
    var programme by remember { mutableStateOf(event?.let { db.performanceItems.rows("{eventId} = ?", it.id).map { link -> link.itemId } }.orEmpty()) }
    var search by remember { mutableStateOf("") }; val save = rememberSave()
    val pieces = live { library.active() }.filter { it.kind.performable }.filter { matchesSearch(search, it.title, it.composer) }.sortedBy { it.title.lowercase() }
    Sheet(t(if (event != null) "performances.edit" else "performances.new"), onClose, t("performances.hint"), footer = {
        SaveRow(onClose, t("common.save"), draft.name.isNotBlank() && draft.date.isNotEmpty()) { if (save { db.saveEvent(draft.copy(name = draft.name.trim()), programme) }) { toast(t(if (event != null) "toast.updated" else "toast.added")); onClose() } }
    }) {
        Small(t("common.name")) { Input(draft.name, { draft = draft.copy(name = it) }, t("common.name"), placeholder = t("performances.namePlaceholder")) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Small(t("performances.kind"), Modifier.weight(1f)) { Select(draft.kind, PerformanceKind.entries.map { it to t("performances.kind.$it") }, { draft = draft.copy(kind = it) }, t("performances.kind")) }
            Small(t("common.date"), Modifier.weight(1f)) { DateField(draft.date, { draft = draft.copy(date = it) }, t("common.date")) }
        }
        Small(t("performances.venue")) { Input(draft.venue.orEmpty(), { draft = draft.copy(venue = it.orNull()) }, t("performances.venue")) }
        Small(t("common.subject")) { SubjectSelect(live { subjects.active() }, draft.subjectId, { draft = draft.copy(subjectId = it) }, t("common.subject"), placeholder = t("tasks.pickSubject")) }
        Small("${t("performances.programme")} · ${programme.size}") {
            Input(search, { search = it }, t("library.searchTitleComposer"), placeholder = t("library.searchTitleComposer"), search = true)
            if (pieces.isEmpty()) Txt(t("common.noResults"), T.sm.muted)
            pieces.forEach { piece ->
                CheckBox(piece.id in programme, { on -> programme = if (on) programme + piece.id else programme - piece.id }, Modifier.fillMaxWidth().paperCard().padding(12.dp)) {
                    Column { Txt(piece.title, T.of(16, 20, Fonts.serif)); piece.composer?.let { Txt(it, T.xs.muted.italic) } }
                }
            }
        }
    }
}
