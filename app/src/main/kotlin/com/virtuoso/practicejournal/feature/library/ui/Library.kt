package com.virtuoso.practicejournal.feature.library.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.QuotePool
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.orNull
import com.virtuoso.practicejournal.core.domain.pickQuote
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.tempo
import com.virtuoso.practicejournal.core.domain.tempoLabel
import com.virtuoso.practicejournal.core.ui.ActiveFilter
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.Cells
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.Dot
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FilterPanel
import com.virtuoso.practicejournal.core.ui.FilterSelect
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.IconBtn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.MenuButton
import com.virtuoso.practicejournal.core.ui.MenuItem
import com.virtuoso.practicejournal.core.ui.Nav
import com.virtuoso.practicejournal.core.ui.NumberInput
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Paged
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.SectionHeader
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.feature.library.domain.LibrarySort
import com.virtuoso.practicejournal.feature.library.state.LibraryListModel
import com.virtuoso.practicejournal.feature.library.state.LibraryModels
import com.virtuoso.practicejournal.feature.library.state.LibraryRow
import com.virtuoso.practicejournal.feature.library.state.LibraryView
import com.virtuoso.practicejournal.feature.questions.ui.LocalQuestions
import com.virtuoso.practicejournal.feature.questions.ui.QuestionsSheet
import kotlin.math.max
import kotlin.math.min
import kotlinx.serialization.json.add

val LocalLibrary = staticCompositionLocalOf<LibraryModels> { error("No library") }

/** Opens the form for a task on this material, or on some of its sections. */
fun Nav.study(item: LibraryItem, vararg sections: Int) = go(Screen.NewTask(prefill = TaskPrefill(item.subjectId, item.id, sections.toList())))
/** Short facts on one or more lines. */
@Composable
fun Facts(vararg facts: String?, modifier: Modifier = Modifier, lead: (@Composable () -> Unit)? = null) = FlowRow(modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) { lead?.invoke(); facts.forEach { if (it != null) Txt(it, T.xs.num.muted) } }

@Composable
fun LibraryScreen() = Page {
    val nav = LocalNav.current; val lang = i18n.lang; val models = LocalLibrary.current; val saved = rememberSerializable { mutableStateOf(LibraryView()) }
    val model = remember { models.list(saved) }; val view = model.view; val filter = model.filter; val rows = model.rows
    /** The editor: null closed, an unsaved item for a new one. */
    var editing by remember { mutableStateOf<LibraryItem?>(null) }; var creating by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<LibraryItem?>(null) }
    PageHeader(t("nav.library")) { Btn(t("library.add"), Icons.Plus) { creating = true } }
    val tabs = @Composable { Tabs(view.kind, LibraryKind.entries.map { it to t("library.kind.$it") }, { model.view = view.copy(kind = it) }, Modifier.label(t("library.materials")), bare = wide) }
    val tiles = listOfNotNull(Triple(Icons.FolderOpen, "library.collections", Screen.Collections()), Triple(Icons.BookmarkCheck, "repertoire.tab", Screen.Repertoire()), Triple(Icons.Flag, "library.events", Screen.Repertoire(performances = true)).takeIf { models.showsPerformances })
    if (wide) FlowRow(Modifier.fillMaxWidth().padding(bottom = 20.dp).ruleBottom(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.Bottom) {
        tabs()
        Row { tiles.forEach { (icon, name, screen) -> TextLink(t(name), icon, Modifier.padding(horizontal = 12.dp), T.of(13, 16.25, Fonts.control).medium.muted) { nav.go(screen) } } }
    } else {
        tabs()
        Cells(tiles, tiles.size, Modifier.ruleBottom().padding(bottom = 12.dp), 4.dp) { (icon, name, screen) ->
            Column(Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(R4.md).press { nav.go(screen) }.padding(4.dp, 8.dp), Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { Ic(icon, color = C.mutedForeground); Txt(t(name), T.of(12, 15, Fonts.control).medium.muted.center) }
        }
        Box(Modifier.height(20.dp))
    }
    FilterPanel(
        view.search, { model.view = view.copy(search = it) }, t("library.searchTitleComposer"),
        listOfNotNull(
            filter.subjectId?.let { id -> ActiveFilter("${t("common.subject")}: ${model.subjects.find { it.id == id }?.name ?: id}") { model.filter = filter.copy(subjectId = null) } },
            filter.composer?.let { ActiveFilter("${t("collection.author")}: $it") { model.filter = filter.copy(composer = null) } },
            filter.collectionId?.let { id -> ActiveFilter("${t("link.collection")}: ${model.collections.find { it.id == id }?.name ?: id}") { model.filter = filter.copy(collectionId = null) } },
            filter.techniqueId?.let { id -> ActiveFilter("${model.techniques.find { it.id == id }?.name ?: id}") { model.filter = filter.copy(techniqueId = null) } },
            if (filter.favoritesOnly) ActiveFilter(t("filters.favoritesOnly")) { model.filter = filter.copy(favoritesOnly = false) } else null,
            if (filter.repertoireOnly) ActiveFilter(t("repertoire.title")) { model.filter = filter.copy(repertoireOnly = false) } else null,
        ), model::clearFilters, rows.size,
        sorting = {
            FilterSelect(t("link.sortBy"), view.sort, listOf(LibrarySort.recent to t("library.sortRecent"), LibrarySort.title to t("library.sortTitle"), LibrarySort.titleDesc to t("library.sortTitleDesc"), LibrarySort.composer to t("library.sortComposer"))) { model.view = view.copy(sort = it) }
            Btn(t(if (view.grouped) "library.groupedByCollection" else "library.groupByCollection"), Icons.Layers, look = if (view.grouped) Look.secondary else Look.outline) { model.view = view.copy(grouped = !view.grouped) }
            CheckBox(view.favoritesFirst, { model.view = view.copy(favoritesFirst = it) }, text = t("library.favoritesFirst")); CheckBox(view.repertoireFirst, { model.view = view.copy(repertoireFirst = it) }, text = t("library.repertoireFirst"))
        },
    ) {
        FilterSelect(t("common.subject"), filter.subjectId, listOf(null to t("library.allSubjects")) + model.subjects.map { it.id to it.name }) { model.filter = filter.copy(subjectId = it) }
        FilterSelect(t("collection.author"), filter.composer, listOf(null to t("collection.allAuthors")) + model.composers.map { it to it }) { model.filter = filter.copy(composer = it) }
        FilterSelect(t("link.filterByCollection"), filter.collectionId, listOf(null to t("link.allCollections")) + model.collections.map { it.id to it.name }) { model.filter = filter.copy(collectionId = it) }
        FilterSelect(t("filters.technique"), filter.techniqueId, listOf(null to t("common.all")) + model.techniques.map { it.id to it.name }) { model.filter = filter.copy(techniqueId = it) }
        CheckBox(filter.favoritesOnly, { model.filter = filter.copy(favoritesOnly = it) }, text = t("filters.favoritesOnly")); CheckBox(filter.repertoireOnly, { model.filter = filter.copy(repertoireOnly = it) }, text = t("repertoire.title"))
    }
    val list = @Composable { shown: List<LibraryRow> ->
        Paged(shown, 5, view, filter) { page ->
            Column(Modifier.ruleTop()) {
                page.forEach { row -> key(row.item.id) { ItemRow(row, model, { editing = row.item }) { asking = row.item } } }
            }
        }
    }
    if (model.isEmpty) EmptyState(hint = t("library.empty"), quote = remember(lang) { pickQuote(QuotePool.library, lang) }, action = t("library.addToLibrary"), onAction = { creating = true })
    else if (rows.isEmpty()) EmptyState(t("library.noItemsMatch"), icon = Icons.SearchX)
    else if (!view.grouped) list(rows)
    else Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
        model.groups.forEach { (c, inside) -> key(c?.id) { Column {
            if (c == null) SectionHeader(t("library.uncollected")) else SectionHeader(c.name) { TextLink(t("library.collections"), Icons.FolderOpen) { nav.go(Screen.OneCollection(c.id)) } }
            if (inside.isEmpty()) Txt(t("library.emptyCollection"), T.xs.muted.italic, Modifier.fillMaxWidth().ruleTop().padding(vertical = 16.dp)) else list(inside)
        } } }
    }

    if (creating) ItemSheet(view.kind, null) { creating = false }
    editing?.let { ItemSheet(it.kind, it) { editing = null } }
    asking?.let { QuestionsSheet(it.id, it.title) { asking = null } }
    model.deleting?.let { item -> ConfirmDialog(t("dialog.deleteItem"), t("dialog.deleteItemDesc"), { model.deleting = null }) { model.archive(item) } }
}

/** A material in the library's list; on wide screens with its best tempo week by week. */
@Composable
private fun ItemRow(row: LibraryRow, model: LibraryListModel, onEdit: () -> Unit, onAsk: () -> Unit) {
    val nav = LocalNav.current; val item = row.item
    val words = @Composable { modifier: Modifier ->
        Column(modifier) {
            Row(Modifier.press { nav.go(Screen.Item(item.id)) }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Heading(item.title, T.of(20, 25, Fonts.serif).semibold, Modifier.weight(1f, false)); if (item.inRepertoire == true) Ic(Icons.Bookmark, color = C.primary, filled = true, label = t("repertoire.title"))
            }
            FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
                SubjectDot(row.subject); item.composer?.let { Txt(it, T.xs.num.muted.italic) }
                val tempo = if (item.kind.startTempo) "${item.startBpm ?: "—"} → ${item.targetBpm ?: "—"} BPM".takeIf { item.startBpm != null || item.targetBpm != null } else item.targetBpm?.let { tempoLabel(item.noteVal ?: NoteVal.quarter, it) }
                (listOfNotNull(tempo, if (row.sections > 0) t("library.segments", "count" to row.sections) else null, item.catalog) + item.tags.orEmpty().map { "#$it" } + row.techniques).forEach { Txt(it, T.xs.num.muted) }
            }
        }
    }
    val actions = @Composable { modifier: Modifier ->
        Row(modifier, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            Btn(t("library.plan"), Icons.ListPlus, look = Look.outline, size = Size.sm, label = "${t("library.practiceThis")}: ${item.title}") { nav.study(item) }
            if (!wide) Box(Modifier.weight(1f))
            val star = item.isFavorite == true
            Btn({ model.toggleFavorite(item) }, look = Look.ghost, size = Size.icon, label = "${t(if (star) "library.removeFavorite" else "library.addFavorite")}: ${item.title}") { Ic(Icons.Star, color = if (star) C.primary else C.mutedForeground, filled = star) }
            if (LocalQuestions.current.shown) Box {
                IconBtn(Icons.MessageCircleQuestion, "${t("library.askTeacher")}: ${item.title}" + if (row.questions == 0) "" else " (${row.questions})", tint = C.mutedForeground, onClick = onAsk)
                if (row.questions > 0) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).defaultMinSize(14.dp, 14.dp).background(if (row.waiting) C.primary else C.muted, R4.full).padding(horizontal = 4.dp).clearAndSetSemantics { }, Alignment.Center) { Txt("${row.questions}", T.of(10, 12).num.copy(color = if (row.waiting) C.onPrimary else C.mutedForeground)) }
            }
            MenuButton("${t("common.more")}: ${item.title}") { close ->
                MenuItem(t("common.edit"), Icons.Pencil) { close(); onEdit() }
                MenuItem(t("library.analysis.menu"), Icons.LineChart) { close(); nav.go(Screen.Item(item.id, ItemTab.analysis)) }
                if (item.kind.performable) MenuItem(t(if (item.inRepertoire == true) "repertoire.remove" else "repertoire.add"), Icons.BookmarkCheck) { close(); model.toggleRepertoire(item) }
                MenuItem(t("common.delete"), Icons.Trash, danger = true) { close(); model.delete(item) }
            }
        }
    }
    if (wide) Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { words(Modifier.weight(1f)); model.best[item.id]?.takeIf { item.kind.tempo }?.let { Sparkline(it) }; actions(Modifier) }
    else Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(12.dp)) { words(Modifier.fillMaxWidth()); actions(Modifier.fillMaxWidth()) }
}
@Composable
private fun Sparkline(best: List<Double>) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    val top = best.max(); val low = best.filter { it > 0 }.min()
    Canvas(Modifier.size(80.dp, 20.dp)) {
        fun at(i: Int) = Offset(i * size.width / (best.size - 1), if (best[i] == 0.0) size.height else size.height - 1.dp.toPx() - ((best[i] - low) / (top - low).coerceAtLeast(1.0) * (size.height - 2.dp.toPx())).toFloat())
        for (i in 1..best.lastIndex) drawLine(C.primary, at(i - 1), at(i), 1.5.dp.toPx(), StrokeCap.Round)
    }
    Txt("${NoteVal.quarter.glyph} = ${decimal(top)}", T.xs.num.muted)
}

// ---------- Collections ----------

@Composable
fun CollectionsScreen(first: CollectionKind?) = Page {
    val nav = LocalNav.current; val models = LocalLibrary.current; val saved = rememberSaveable { mutableStateOf(first ?: CollectionKind.collection) }; val model = remember { models.collections(saved) }
    val kind = model.kind; val composer = model.composer; val found = model.found
    var creating by remember { mutableStateOf(false) }; var editing by remember { mutableStateOf<Collection?>(null) }
    BackLink(t("nav.library")) { nav.up(Screen.Library) }
    PageHeader(t("collections.title")) { Btn(t("collections.newByKind.$kind"), Icons.Plus) { creating = true } }
    Tabs(kind, listOf(CollectionKind.manual, CollectionKind.collection).map { it to t("collections.kind.$it") }, { model.kind = it }, Modifier.label(t("collections.title")))
    FilterPanel(model.search, { model.search = it }, t("library.searchTitleComposer"), listOfNotNull(composer?.let { ActiveFilter("${t("collection.author")}: $it") { model.composer = null } }), model::clearFilters, found.size) {
        FilterSelect(t("collection.author"), composer, listOf(null to t("collection.allAuthors")) + model.composers.map { it to it }) { model.composer = it }
    }
    if (model.isEmpty) EmptyState(hint = t("collections.emptyByKind.$kind"), icon = Icons.FolderOpen, action = t("collections.newByKind.$kind"), onAction = { creating = true })
    else if (found.isEmpty()) EmptyState(t("common.noResults"))
    else Paged(found, 5, kind, model.search, composer) { page ->
        Column(Modifier.ruleTop()) {
            page.forEach { c ->
                val name = @Composable { modifier: Modifier ->
                    Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Dot(c.color?.let(C.key::getValue) ?: C.muted, size = 12.dp)
                        Column(Modifier.weight(1f)) {
                            Heading(c.name, T.of(20, 25, Fonts.serif).semibold, Modifier.press { nav.go(Screen.OneCollection(c.id)) })
                            FlowRow(Modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                                if (c.composer != null || c.catalog != null) Txt(listOfNotNull(c.composer, c.catalog, c.edition).joinToString(" · "), T.xs.num.muted.italic)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.BookMarked, 12.dp, C.mutedForeground); Txt(t("collections.materialCount", "count" to (model.sizes[c.id] ?: 0)), T.xs.num.muted) }
                            }
                        }
                    }
                }
                val actions = @Composable {
                    Btn(t("collection.manage"), Icons.FolderOpen, look = Look.outline, size = Size.sm) { nav.go(Screen.OneCollection(c.id)) }
                    IconBtn(Icons.Pencil, "${t("common.edit")} ${c.name}") { editing = c }
                    IconBtn(Icons.Trash, "${t("common.delete")} ${c.name}") { model.remove(c) }
                }
                if (wide) Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { name(Modifier.weight(1f)); actions() }
                else Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(8.dp)) { name(Modifier.fillMaxWidth()); Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { actions() } }
            }
        }
    }
    if (creating) CollectionSheet(kind, null, { creating = false })
    editing?.let { CollectionSheet(it.kind, it, { editing = null }) }
}

/** One collection: its materials in order, and the rest of the library to add from. */
@Composable
fun CollectionScreen(id: Int) = Page {
    val nav = LocalNav.current; val models = LocalLibrary.current; val model = remember(id) { models.collection(id) }
    val collection = model.collection ?: return@Page EmptyState(t("collection.notFound"), action = t("collection.all"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Collections()) })
    val subjects = model.subjects; val inside = model.inside; val composer = model.composer; val found = model.candidates; var editing by remember { mutableStateOf(false) }
    BackLink(t("collection.all")) { nav.up(Screen.Collections(collection.kind)) }
    PageHeader(collection.name) { Btn(t("collections.editCollection"), Icons.Pencil, look = Look.outline) { editing = true } }
    SectionHeader(t("collection.items")) { if (inside.isNotEmpty()) Btn(t("collection.study"), Icons.ListPlus) { nav.go(Screen.NewTask(prefill = TaskPrefill(collection.defaultSubjectId ?: inside[0].item.subjectId, collection = id))) } }
    if (inside.isEmpty()) Txt(t("collection.emptyItems"), T.sm.muted, Modifier.fillMaxWidth().ruleTop().padding(vertical = 24.dp))
    else Column(Modifier.ruleTop()) {
        inside.forEachIndexed { i, placed -> key(placed.link.id) {
            val (link, item) = placed
            Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SubjectDot(subjects[item.subjectId], Modifier.padding(top = 6.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(item.title, T.base.medium, Modifier.press { nav.go(Screen.Item(item.id)) }); item.composer?.let { Txt(it, T.xs.muted.italic) }
                        Txt(listOfNotNull(t("library.kind.${item.kind}"), link.reference, link.pageStart?.let { "${t("collection.pageStart")}: $it${link.pageEnd?.let { end -> "–$end" }.orEmpty()}" }).joinToString(" · "), T.xs.muted)
                    }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                    IconBtn(Icons.ArrowUp, t("segments.moveUp"), enabled = i > 0) { model.swap(i, i - 1) }; IconBtn(Icons.ArrowDown, t("segments.moveDown"), enabled = i < inside.lastIndex) { model.swap(i, i + 1) }
                    IconBtn(Icons.Pencil, t("collection.editLink")) { model.linking = link }; Box(Modifier.weight(1f))
                    IconBtn(Icons.Close, t("collection.removeNamed", "title" to item.title)) { model.remove(placed) }
                }
                model.linking?.takeIf { it.id == link.id }?.let { draft ->
                    val valid = model.linkValid; val save = model::saveLink
                    Column(Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
                        Labeled(t("collection.reference"), style = T.xs.medium) { Input(draft.reference.orEmpty(), { model.linking = draft.copy(reference = it.orNull()) }, t("collection.reference"), max = 120, autoFocus = true, onSubmit = save) }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Labeled(t("collection.pageStart"), Modifier.weight(1f), T.xs.medium) { NumberInput(draft.pageStart, { model.linking = draft.copy(pageStart = it) }, t("collection.pageStart"), invalid = t("collection.error.pages").takeIf { !valid }) }
                            Labeled(t("collection.pageEnd"), Modifier.weight(1f), T.xs.medium) { NumberInput(draft.pageEnd, { model.linking = draft.copy(pageEnd = it) }, t("collection.pageEnd"), invalid = t("collection.error.pages").takeIf { !valid }) }
                        }
                        if (!valid) Txt(t("collection.error.pages"), T.xs.destructive)
                        SaveRow({ model.linking = null }, t("common.save"), valid, save)
                    }
                }
            }
        } }
    }
    Box(Modifier.height(40.dp))
    SectionHeader(t("collection.addFromLibrary"))
    FilterPanel(model.search, { model.search = it }, t("collection.search"), listOfNotNull(composer?.let { ActiveFilter("${t("collection.author")}: $it") { model.composer = null } }), model::clearFilters, found.size) {
        FilterSelect(t("collection.author"), composer, listOf(null to t("collection.allAuthors")) + model.composers.map { it to it }) { model.composer = it }
    }
    if (found.isEmpty()) EmptyState(t("collection.noCandidates"), t("collection.noCandidatesHint"))
    else Paged(found, 5, model.search, composer) { page ->
        Column(Modifier.ruleTop()) {
            page.forEach { item ->
                Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    SubjectDot(subjects[item.subjectId])
                    Column(Modifier.weight(1f)) { Txt(item.title, T.sm.medium); item.composer?.let { Txt(it, T.xs.muted.italic) }; Txt(t("library.kind.${item.kind}"), T.xs.muted) }
                    IconBtn(Icons.Plus, t("collection.addNamed", "title" to item.title), look = Look.outline) { model.add(item) }
                }
            }
        }
    }
    if (editing) CollectionSheet(collection.kind, collection, { editing = false })
}
