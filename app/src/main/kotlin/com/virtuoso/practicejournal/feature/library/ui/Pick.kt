package com.virtuoso.practicejournal.feature.library.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.DoneBtn
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Notice
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Ruled
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.SubjectSelect
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.drawerEnd
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.rememberLeave
import com.virtuoso.practicejournal.core.ui.rememberListState
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.library.state.CollectionModel
import com.virtuoso.practicejournal.feature.library.state.ItemForm
import com.virtuoso.practicejournal.feature.library.state.MaterialSearch

/** How many finds stand in the page; the others are in a sheet. */
private const val IN_PAGE = 8

/** One field over the materials and the collections of every subject, with what it finds. `onFree`: what was typed is something to do, not a material. */
@Composable
fun MaterialFinder(search: MaterialSearch, onItem: (Int) -> Unit, onCollection: (Int) -> Unit, onFree: (String) -> Unit) = Column {
    var all by remember { mutableStateOf(false) }; val typed = search.query.trim()
    SearchField(search)
    if (search.asked) {
        val collections = search.collections.take(IN_PAGE); val count = search.items.size + search.collections.size
        Ruled(search.items.take(IN_PAGE - minOf(collections.size, IN_PAGE / 2))) { ItemPick(search, it) { onItem(it.id) } }
        Ruled(collections.take(maxOf(IN_PAGE / 2, IN_PAGE - search.items.size)), Modifier.ruleTop()) { (c, inside) -> CollectionPick(c, inside) { onCollection(c.id) } }
        if (count > IN_PAGE) TextLink(t("pick.showAll", "count" to count)) { all = true }
    } else if (search.offered.isNotEmpty()) {
        Txt(t("pick.recent"), T.xs.medium.muted, Modifier.padding(bottom = 4.dp)); Ruled(search.offered) { ItemPick(search, it) { onItem(it.id) } }
    }
    Column(Modifier.fillMaxWidth().ruleTop().padding(top = 8.dp)) {
        NewMaterial(search, onItem)
        TextLink(if (typed.isEmpty()) t("link.freeTask") else t("pick.free", "title" to typed), Icons.Pencil) { onFree(typed) }
    }
    if (all) Sheet(t("pick.what"), { all = false }, tall = true, scrolls = false) {
        SearchField(search)
        LazyColumn(Modifier.fillMaxWidth(), rememberListState(search.query, search.filter), drawerEnd()) {
            items(search.items) { ItemPick(search, it) { onItem(it.id) } }
            items(search.collections) { (c, inside) -> CollectionPick(c, inside) { onCollection(c.id) } }
        }
    }
}

/** The same search to tick many: a collection stands for its materials. */
@Composable
fun MaterialsSheet(search: MaterialSearch, chosen: Set<Int>, onClose: () -> Unit, onPick: (List<Int>, Boolean) -> Unit) = Sheet(t("pick.addMore"), onClose, footer = { DoneBtn(onClose) }, tall = true, scrolls = false) {
    val found = search.items
    SearchField(search)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Btn(t("common.selectAll"), look = Look.ghost, size = Size.sm) { onPick(found.map { it.id }, true) }; Btn(t("common.removeAll"), look = Look.ghost, size = Size.sm) { onPick(found.map { it.id }, false) } }
    LazyColumn(Modifier.fillMaxWidth(), rememberListState(search.query, search.filter), drawerEnd(bare = false)) {
        item { NewMaterial(search) { onPick(listOf(it), true) } }
        items(search.collections) { (c, inside) -> val ticked = inside.count { it in chosen }
            CheckBox(ticked == inside.size, { onPick(inside, it) }, Modifier.fillMaxWidth().padding(vertical = 4.dp), label = c.name, partial = ticked in 1..<inside.size) { CollectionWords(c, inside) }
        }
        items(found) { item -> CheckBox(item.id in chosen, { onPick(listOf(item.id), it) }, Modifier.fillMaxWidth().padding(vertical = 4.dp), label = item.title) { ItemWords(search, item) } }
    }
}

/** `collections`: whether they are among what is shown. */
@Composable
fun SearchField(search: MaterialSearch, collections: Boolean = true) {
    val filter = search.filter
    FilterPanel(search.query, { search.query = it }, t(if (collections) "pick.search" else "library.searchTitleComposer"), listOfNotNull(
        filter.subjectId?.let { id -> ActiveFilter("${t("common.subject")}: ${search.subjects.find { it.id == id }?.name ?: id}") { search.filter = filter.copy(subjectId = null) } },
        filter.kind?.let { ActiveFilter(t("library.kind.$it")) { search.filter = filter.copy(kind = null) } },
        filter.composer?.let { ActiveFilter("${t("collection.author")}: $it") { search.filter = filter.copy(composer = null) } },
        filter.collectionId?.let { id -> ActiveFilter("${t("link.collection")}: ${search.allCollections.find { it.id == id }?.name ?: id}") { search.filter = filter.copy(collectionId = null) } },
        filter.techniqueId?.let { id -> ActiveFilter("${search.techniques.find { it.id == id }?.name ?: id}") { search.filter = filter.copy(techniqueId = null) } },
        if (filter.favoritesOnly) ActiveFilter(t("filters.favoritesOnly")) { search.filter = filter.copy(favoritesOnly = false) } else null,
        if (filter.repertoireOnly) ActiveFilter(t("repertoire.title")) { search.filter = filter.copy(repertoireOnly = false) } else null,
    ), search::clear, search.items.size + if (collections) search.collections.size else 0) {
        FilterSelect(t("common.subject"), filter.subjectId, listOf(null to t("library.allSubjects")) + search.subjects.map { it.id to it.name }) { search.filter = filter.copy(subjectId = it) }
        FilterSelect(t("library.materialType"), filter.kind, listOf(null to t("common.all")) + LibraryKind.entries.map { it to t("library.kind.$it") }) { search.filter = filter.copy(kind = it) }
        FilterSelect(t("collection.author"), filter.composer, listOf(null to t("collection.allAuthors")) + search.composers.map { it to it }) { search.filter = filter.copy(composer = it) }
        FilterSelect(t("link.filterByCollection"), filter.collectionId, listOf(null to t("link.allCollections")) + search.allCollections.map { it.id to it.name }) { search.filter = filter.copy(collectionId = it) }
        FilterSelect(t("filters.technique"), filter.techniqueId, listOf(null to t("common.all")) + search.techniques.map { it.id to it.name }) { search.filter = filter.copy(techniqueId = it) }
        CheckBox(filter.favoritesOnly, { search.filter = filter.copy(favoritesOnly = it) }, text = t("filters.favoritesOnly")); CheckBox(filter.repertoireOnly, { search.filter = filter.copy(repertoireOnly = it) }, text = t("repertoire.title"))
    }
}
@Composable
private fun PickRow(onClick: () -> Unit, words: @Composable () -> Unit) = Box(Modifier.fillMaxWidth().press(onClick = onClick).heightIn(min = 48.dp).padding(vertical = 6.dp), Alignment.CenterStart) { words() }
@Composable
private fun ItemPick(search: MaterialSearch, item: LibraryItem, onClick: () -> Unit) = PickRow(onClick) { ItemWords(search, item) }
@Composable
private fun CollectionPick(collection: Collection, inside: List<Int>, onClick: () -> Unit) = PickRow(onClick) { CollectionWords(collection, inside) }
@Composable
private fun ItemWords(search: MaterialSearch, item: LibraryItem) { val subject = search.subjects.find { it.id == item.subjectId }; PickWords(item.title, { SubjectDot(subject) }, item.composer, subject?.name) }
@Composable
private fun CollectionWords(collection: Collection, inside: List<Int>) = PickWords(collection.name, { Ic(Icons.FolderOpen, 12.dp, C.mutedForeground) }, collection.composer, t("pick.materials", "count" to inside.size))
@Composable
private fun PickWords(title: String, mark: @Composable () -> Unit, vararg facts: String?) = Column {
    Txt(title, T.sm.medium)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { mark(); Txt(facts.filterNot { it.isNullOrEmpty() }.joinToString(" · "), T.xs.muted) }
}

/** Writes the material that the search did not find, and picks it. */
@Composable
private fun NewMaterial(search: MaterialSearch, onPicked: (Int) -> Unit) {
    var writing by remember { mutableStateOf(false) }; val typed = search.query.trim()
    TextLink(if (typed.isEmpty()) t("newMaterial.title") else t("pick.create", "title" to typed), Icons.Plus) { writing = true }
    if (writing) NewMaterialSheet(typed, search.filter.subjectId ?: search.lastSubject, { writing = false }) { search.clear(); onPicked(it) }
}

/** The few things a new material needs, and all the others when asked. */
@Composable
private fun ShortFields(form: ItemForm, onTwin: (Int) -> Unit) {
    var draft by form::draft; var more by remember { mutableStateOf(false) }; val untitled = remember { draft.title.isEmpty() }
    form.twin?.let { twin -> Notice(t("newMaterial.twin", "title" to listOfNotNull(twin.title, twin.composer?.let { "($it)" }).joinToString(" "))) { Btn(t("newMaterial.use"), look = Look.outline, size = Size.sm) { onTwin(twin.id) } } }
    if (more) return ItemFields(form)
    Small(t("common.title")) { Input(draft.title, { draft = draft.copy(title = it) }, t("common.title"), placeholder = t("library.placeholder.${draft.kind}"), max = 140, autoFocus = untitled) }
    Small(t("collection.author")) { Input(draft.composer.orEmpty(), { typed -> draft = draft.copy(composer = typed.orNull()) }, t("collection.author"), max = 120) }
    Small(t("library.materialType")) { Select(draft.kind, LibraryKind.entries.map { it to t("library.kind.$it") }, { draft = draft.copy(kind = it) }, t("library.materialType")) }
    if (form.subjects.size > 1) Small(t("common.subject")) { SubjectSelect(form.subjects, draft.subjectId, { draft = draft.copy(subjectId = it!!) }, t("common.subject")) }
    TextLink(t("newMaterial.more")) { more = true }
}
/** A new material written where it is needed, without leaving the page. `onPicked`: the one saved, or one already there with the same title. */
@Composable
fun NewMaterialSheet(title: String, subject: Int?, onClose: () -> Unit, onPicked: (Int) -> Unit) {
    val models = LocalLibrary.current; val form = remember { models.newMaterial(title, subject) }; val leave = rememberLeave(form.changed)
    Sheet(t("newMaterial.title"), { leave(onClose) }, asks = form.changed, footer = { SaveRow({ leave(onClose) }, t("common.add"), form.errors.isEmpty()) { if (form.save()) { onClose(); onPicked(form.savedId!!) } } }) {
        ShortFields(form) { onClose(); onPicked(it) }
    }
}
/** The same from inside a collection, one after the other: to copy its index. */
@Composable
fun PlacedMaterialSheet(model: CollectionModel, title: String, onClose: () -> Unit) {
    var form by remember { mutableStateOf(model.newMaterial(title)) }; val item = form.item; val leave = rememberLeave(item.changed); val next = { form = model.newMaterial("", form) }
    Sheet(t("newMaterial.title"), { leave(onClose) }, asks = item.changed, footer = { FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End), Arrangement.spacedBy(8.dp)) {
        Btn(t("collection.addNext"), look = Look.outline, enabled = form.valid) { if (form.save()) next() }; Btn(t("common.add"), Icons.Check, enabled = form.valid) { if (form.save()) onClose() }
    } }) { key(form) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Small(t("collection.number"), Modifier.weight(1f)) { Input(form.reference.orEmpty(), { form.reference = it.orNull() }, t("collection.number"), max = 120) }
            Small(t("collection.page"), Modifier.weight(1f)) { NumberInput(form.page, { form.page = it }, t("collection.page")) }
        }
        ShortFields(item) { if (form.use(it)) next() }
    } }
}
