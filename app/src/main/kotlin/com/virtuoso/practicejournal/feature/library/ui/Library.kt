package com.virtuoso.practicejournal.feature.library.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.Page
import com.virtuoso.practicejournal.core.domain.Collection
import com.virtuoso.practicejournal.core.domain.CollectionItem
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.QuotePool
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.alphabetical
import com.virtuoso.practicejournal.core.domain.collection
import com.virtuoso.practicejournal.core.domain.collectionLink
import com.virtuoso.practicejournal.core.domain.decimal
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.pickQuote
import com.virtuoso.practicejournal.core.domain.plan
import com.virtuoso.practicejournal.core.domain.problems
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
import com.virtuoso.practicejournal.core.ui.TaskPrefill
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.center
import com.virtuoso.practicejournal.core.ui.destructive
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.italic
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.orNull
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.core.ui.today
import com.virtuoso.practicejournal.core.ui.undoable
import com.virtuoso.practicejournal.core.ui.wide
import com.virtuoso.practicejournal.data.addToCollection
import com.virtuoso.practicejournal.data.isStudied
import com.virtuoso.practicejournal.data.linksOf
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.removeCollection
import com.virtuoso.practicejournal.data.removeFromCollection
import com.virtuoso.practicejournal.data.removeItem
import com.virtuoso.practicejournal.data.reorderCollection
import com.virtuoso.practicejournal.data.restoreCollection
import com.virtuoso.practicejournal.data.restoreItem
import com.virtuoso.practicejournal.data.restoreLink
import com.virtuoso.practicejournal.data.setInRepertoire
import com.virtuoso.practicejournal.data.updateLink
import com.virtuoso.practicejournal.data.weeklyBest
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.library.domain.LibraryFilter
import com.virtuoso.practicejournal.feature.library.domain.LibrarySort
import com.virtuoso.practicejournal.feature.library.domain.filterLibrary
import com.virtuoso.practicejournal.feature.library.domain.sortLibrary
import com.virtuoso.practicejournal.feature.questions.ui.QuestionsSheet
import kotlin.math.max
import kotlin.math.min

/** Opens the form for a task on this material, or on some of its sections. */
fun Nav.study(item: LibraryItem, vararg sections: Int) = go(Screen.NewTask(today(), TaskPrefill(item.subjectId, item.id, sections.toList())))
/** Short facts on one or more lines. */
@Composable
fun Facts(vararg facts: String?, modifier: Modifier = Modifier, lead: (@Composable () -> Unit)? = null) = FlowRow(modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) { lead?.invoke(); facts.forEach { if (it != null) Txt(it, T.xs.num.muted) } }

@Composable
fun LibraryScreen() = Page {
    val nav = LocalNav.current
    var kind by rememberSaveable { mutableStateOf(LibraryKind.piece) }
    /** The editor: null closed, an unsaved item for a new one. */
    var editing by remember { mutableStateOf<LibraryItem?>(null) }; var creating by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf<LibraryItem?>(null) }; var deleting by remember { mutableStateOf<LibraryItem?>(null) }
    var search by rememberSaveable { mutableStateOf("") }; var filter by remember { mutableStateOf(LibraryFilter()) }
    var sort by rememberSaveable { mutableStateOf(LibrarySort.recent) }; var starred by rememberSaveable { mutableStateOf(true) }; var kept by rememberSaveable { mutableStateOf(true) }; var grouped by rememberSaveable { mutableStateOf(false) }
    val lang = i18n.lang; val names = alphabetical(lang.locale)
    val items = live(kind) { library.active("{kind} = ?", kind) }; val subjects = live { subjects.active() }
    val collections = live { collections.active() }.sortedWith(compareBy(names) { it.name }); val links = live { collectionItems.rows() }; val techniques = live { techniques.active() }
    val sections = live { segments.active() }.groupingBy { it.itemId }.eachCount(); val questions = live { helpRequests.rows() }.groupBy { it.itemId }; val best = if (wide) live { weeklyBest() } else emptyMap()
    val found = sortLibrary(filterLibrary(items, filter, links).filter { matchesSearch(search, it.title, it.composer, it.catalog, it.notes, *it.tags.orEmpty().toTypedArray()) }, sort, lang.locale, kept, starred)
    val composers = items.mapNotNull { it.composer }.distinct().sortedWith(names)

    PageHeader(t("nav.library")) { Btn(t("library.add"), Icons.Plus) { creating = true } }
    val tabs = @Composable { Tabs(kind, LibraryKind.entries.map { it to t("library.kind.$it") }, { kind = it }, Modifier.label(t("library.materials")), bare = wide) }
    val tiles = listOf(Triple(Icons.FolderOpen, "library.collections", Screen.Collections()), Triple(Icons.BookmarkCheck, "repertoire.tab", Screen.Repertoire()), Triple(Icons.Flag, "library.events", Screen.Repertoire(performances = true)))
    if (wide) FlowRow(Modifier.fillMaxWidth().padding(bottom = 20.dp).ruleBottom(), Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.Bottom) {
        tabs()
        Row { tiles.forEach { (icon, name, screen) -> TextLink(t(name), icon, Modifier.padding(horizontal = 12.dp), T.of(13, 16.25, Fonts.control).medium.muted) { nav.go(screen) } } }
    } else {
        tabs()
        Cells(tiles, 3, Modifier.ruleBottom().padding(bottom = 12.dp), 4.dp) { (icon, name, screen) ->
            Column(Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(R4.md).press { nav.go(screen) }.padding(4.dp, 8.dp), Arrangement.spacedBy(4.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { Ic(icon, color = C.mutedForeground); Txt(t(name), T.of(12, 15, Fonts.control).medium.muted.center) }
        }
        Box(Modifier.height(20.dp))
    }
    FilterPanel(
        search, { search = it }, t("library.searchTitleComposer"),
        listOfNotNull(
            filter.subjectId?.let { id -> ActiveFilter("${t("common.subject")}: ${subjects.find { it.id == id }?.name ?: id}") { filter = filter.copy(subjectId = null) } },
            filter.composer?.let { ActiveFilter("${t("collection.author")}: $it") { filter = filter.copy(composer = null) } },
            filter.collectionId?.let { id -> ActiveFilter("${t("link.collection")}: ${collections.find { it.id == id }?.name ?: id}") { filter = filter.copy(collectionId = null) } },
            filter.techniqueId?.let { id -> ActiveFilter("${techniques.find { it.id == id }?.name ?: id}") { filter = filter.copy(techniqueId = null) } },
            if (filter.favoritesOnly) ActiveFilter(t("filters.favoritesOnly")) { filter = filter.copy(favoritesOnly = false) } else null,
            if (filter.repertoireOnly) ActiveFilter(t("repertoire.title")) { filter = filter.copy(repertoireOnly = false) } else null,
        ), { search = ""; filter = LibraryFilter() }, found.size,
        sorting = {
            FilterSelect(t("link.sortBy"), sort, listOf(LibrarySort.recent to t("library.sortRecent"), LibrarySort.title to t("library.sortTitle"), LibrarySort.titleDesc to t("library.sortTitleDesc"), LibrarySort.composer to t("library.sortComposer"))) { sort = it }
            Btn(t(if (grouped) "library.groupedByCollection" else "library.groupByCollection"), Icons.Layers, look = if (grouped) Look.secondary else Look.outline) { grouped = !grouped }
            CheckBox(starred, { starred = it }, text = t("library.favoritesFirst")); CheckBox(kept, { kept = it }, text = t("library.repertoireFirst"))
        },
    ) {
        FilterSelect(t("common.subject"), filter.subjectId, listOf(null to t("library.allSubjects")) + subjects.map { it.id to it.name }) { filter = filter.copy(subjectId = it) }
        FilterSelect(t("collection.author"), filter.composer, listOf(null to t("collection.allAuthors")) + composers.map { it to it }) { filter = filter.copy(composer = it) }
        FilterSelect(t("link.filterByCollection"), filter.collectionId, listOf(null to t("link.allCollections")) + collections.map { it.id to it.name }) { filter = filter.copy(collectionId = it) }
        FilterSelect(t("filters.technique"), filter.techniqueId, listOf(null to t("common.all")) + techniques.map { it.id to it.name }) { filter = filter.copy(techniqueId = it) }
        CheckBox(filter.favoritesOnly, { filter = filter.copy(favoritesOnly = it) }, text = t("filters.favoritesOnly")); CheckBox(filter.repertoireOnly, { filter = filter.copy(repertoireOnly = it) }, text = t("repertoire.title"))
    }
    val rows = @Composable { list: List<LibraryItem> ->
        Paged(list, 5, kind, search, filter, sort, starred, kept, grouped) { page ->
            Column(Modifier.ruleTop()) {
                page.forEach { item -> key(item.id) {
                    ItemRow(
                        item, subjects.find { it.id == item.subjectId }, item.techniqueIds.orEmpty().mapNotNull { id -> techniques.find { it.id == id }?.name }, sections[item.id] ?: 0, questions[item.id].orEmpty(),
                        best[item.id]?.takeIf { item.kind.tempo }, { editing = item }, { asking = item },
                    ) { if (db.isStudied(item.id)) deleting = item else undoable(t("toast.deleted"), { db.removeItem(item.id) }) { it?.let(db::restoreItem) } }
                } }
            }
        }
    }
    if (items.isEmpty()) EmptyState(hint = t("library.empty"), quote = remember(lang) { pickQuote(QuotePool.library, lang) }, action = t("library.addToLibrary"), onAction = { creating = true })
    else if (found.isEmpty()) EmptyState(t("library.noItemsMatch"), icon = Icons.SearchX)
    else if (!grouped) rows(found)
    else Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
        val loose = found.filter { item -> links.none { it.itemId == item.id && collections.any { c -> c.id == it.collectionId } } }
        collections.forEach { c -> key(c.id) {
            val inside = links.filter { it.collectionId == c.id }.map { it.itemId }.toSet().let { ids -> found.filter { it.id in ids } }
            Column {
                SectionHeader(c.name) { TextLink(t("library.collections"), Icons.FolderOpen) { nav.go(Screen.OneCollection(c.id)) } }
                if (inside.isEmpty()) Txt(t("library.emptyCollection"), T.xs.muted.italic, Modifier.fillMaxWidth().ruleTop().padding(vertical = 16.dp)) else rows(inside)
            }
        } }
        if (loose.isNotEmpty()) Column { SectionHeader(t("library.uncollected")); rows(loose) }
    }

    if (creating) ItemSheet(kind, null) { creating = false }
    editing?.let { ItemSheet(it.kind, it) { editing = null } }
    asking?.let { QuestionsSheet(it.id, it.title) { asking = null } }
    deleting?.let { item -> ConfirmDialog(t("dialog.deleteItem"), t("dialog.deleteItemDesc"), { deleting = null }) { db.removeItem(item.id); toast(t("toast.archivedKeptInHistory")) } }
}

/** A material in the library's list. `best`: its tempo week by week, drawn on wide screens. */
@Composable
private fun ItemRow(item: LibraryItem, subject: Subject?, techniques: List<String>, sections: Int, questions: List<HelpRequest>, best: List<Double>?, onEdit: () -> Unit, onAsk: () -> Unit, onDelete: () -> Unit) {
    val nav = LocalNav.current
    val words = @Composable { modifier: Modifier ->
        Column(modifier) {
            Row(Modifier.press { nav.go(Screen.Item(item.id)) }, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Heading(item.title, T.of(20, 25, Fonts.serif).semibold, Modifier.weight(1f, false)); if (item.inRepertoire == true) Ic(Icons.Bookmark, color = C.primary, filled = true, label = t("repertoire.title"))
            }
            FlowRow(Modifier.padding(top = 4.dp), Arrangement.spacedBy(12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) {
                SubjectDot(subject); item.composer?.let { Txt(it, T.xs.num.muted.italic) }
                val tempo = if (item.kind.startTempo) "${item.startBpm ?: "—"} → ${item.targetBpm ?: "—"} BPM".takeIf { item.startBpm != null || item.targetBpm != null } else item.targetBpm?.let { tempoLabel(item.noteVal ?: NoteVal.quarter, it) }
                (listOfNotNull(tempo, if (sections > 0) t("library.segments", "count" to sections) else null, item.catalog) + item.tags.orEmpty().map { "#$it" } + techniques).forEach { Txt(it, T.xs.num.muted) }
            }
        }
    }
    val actions = @Composable { modifier: Modifier ->
        Row(modifier, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
            Btn(t("library.plan"), Icons.ListPlus, look = Look.outline, size = Size.sm, label = "${t("library.practiceThis")}: ${item.title}") { nav.study(item) }
            if (!wide) Box(Modifier.weight(1f))
            val star = item.isFavorite == true
            Btn({ attempt { db.library.update(item.id) { it.copy(isFavorite = !star) } } }, look = Look.ghost, size = Size.icon, label = "${t(if (star) "library.removeFavorite" else "library.addFavorite")}: ${item.title}") { Ic(Icons.Star, color = if (star) C.primary else C.mutedForeground, filled = star) }
            Box {
                IconBtn(Icons.MessageCircleQuestion, "${t("library.askTeacher")}: ${item.title}" + if (questions.isEmpty()) "" else " (${questions.size})", tint = C.mutedForeground, onClick = onAsk)
                val open = questions.any { !it.resolved }
                if (questions.isNotEmpty()) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).defaultMinSize(14.dp, 14.dp).background(if (open) C.primary else C.muted, R4.full).padding(horizontal = 4.dp).clearAndSetSemantics { }, Alignment.Center) { Txt("${questions.size}", T.of(10, 12).num.copy(color = if (open) C.onPrimary else C.mutedForeground)) }
            }
            MenuButton("${t("common.more")}: ${item.title}") { close ->
                MenuItem(t("common.edit"), Icons.Pencil) { close(); onEdit() }
                MenuItem(t("library.analysis.menu"), Icons.LineChart) { close(); nav.go(Screen.Item(item.id, ItemTab.analysis)) }
                val kept = item.inRepertoire == true
                if (item.kind.performable) MenuItem(t(if (kept) "repertoire.remove" else "repertoire.add"), Icons.BookmarkCheck) { close(); if (attempt { db.setInRepertoire(item.id, !kept) }) toast(t(if (kept) "repertoire.removed" else "repertoire.added")) }
                MenuItem(t("common.delete"), Icons.Trash, danger = true) { close(); onDelete() }
            }
        }
    }
    if (wide) Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 20.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) { words(Modifier.weight(1f)); best?.let { Sparkline(it) }; actions(Modifier) }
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
    val nav = LocalNav.current; val names = alphabetical(i18n.lang.locale)
    var kind by rememberSaveable { mutableStateOf(first ?: CollectionKind.collection) }; var search by remember { mutableStateOf("") }; var composer by remember(kind) { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }; var editing by remember { mutableStateOf<Collection?>(null) }
    val all = live(kind) { collections.active("{kind} = ?", kind) }; val counts = live { collectionItems.rows() }.groupingBy { it.collectionId }.eachCount()
    val found = all.filter { (composer == null || it.composer == composer) && matchesSearch(search, it.name, it.composer, it.catalog, it.edition) }.sortedWith(compareBy(names) { it.name })
    BackLink(t("nav.library")) { nav.up(Screen.Library) }
    PageHeader(t("collections.title")) { Btn(t("collections.newByKind.$kind"), Icons.Plus) { creating = true } }
    Tabs(kind, listOf(CollectionKind.manual, CollectionKind.collection).map { it to t("collections.kind.$it") }, { kind = it }, Modifier.label(t("collections.title")))
    FilterPanel(search, { search = it }, t("library.searchTitleComposer"), listOfNotNull(composer?.let { ActiveFilter("${t("collection.author")}: $it") { composer = null } }), { search = ""; composer = null }, found.size) {
        FilterSelect(t("collection.author"), composer, listOf(null to t("collection.allAuthors")) + all.mapNotNull { it.composer }.distinct().sortedWith(names).map { it to it }) { composer = it }
    }
    if (all.isEmpty()) EmptyState(hint = t("collections.emptyByKind.$kind"), icon = Icons.FolderOpen, action = t("collections.newByKind.$kind"), onAction = { creating = true })
    else if (found.isEmpty()) EmptyState(t("common.noResults"))
    else Paged(found, 5, kind, search, composer) { page ->
        Column(Modifier.ruleTop()) {
            page.forEach { c ->
                val name = @Composable { modifier: Modifier ->
                    Row(modifier, Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        Dot(c.color?.let(C.key::getValue) ?: C.muted, size = 12.dp)
                        Column(Modifier.weight(1f)) {
                            Heading(c.name, T.of(20, 25, Fonts.serif).semibold, Modifier.press { nav.go(Screen.OneCollection(c.id)) })
                            FlowRow(Modifier.padding(top = 2.dp), Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                                if (c.composer != null || c.catalog != null) Txt(listOfNotNull(c.composer, c.catalog, c.edition).joinToString(" · "), T.xs.num.muted.italic)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.BookMarked, 12.dp, C.mutedForeground); Txt(t("collections.materialCount", "count" to (counts[c.id] ?: 0)), T.xs.num.muted) }
                            }
                        }
                    }
                }
                val actions = @Composable {
                    Btn(t("collection.manage"), Icons.FolderOpen, look = Look.outline, size = Size.sm) { nav.go(Screen.OneCollection(c.id)) }
                    IconBtn(Icons.Pencil, "${t("common.edit")} ${c.name}") { editing = c }
                    IconBtn(Icons.Trash, "${t("common.delete")} ${c.name}") { undoable(t("toast.collectionRemoved"), { db.removeCollection(c.id) }) { db.restoreCollection(c, it) } }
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
    val nav = LocalNav.current; val names = alphabetical(i18n.lang.locale)
    val collection = live(id) { collections[id] }?.takeIf { it.deletedAt == null } ?: return@Page EmptyState(t("collection.notFound"), action = t("collection.all"), actionIcon = Icons.ChevronLeft, onAction = { nav.up(Screen.Collections()) })
    val library = live { library.active() }; val subjects = live { subjects.active() }.associateBy { it.id }; val links = live(id) { linksOf(id) }
    val inside = links.mapNotNull { link -> library.find { it.id == link.itemId }?.let { link to it } }
    var search by remember { mutableStateOf("") }; var composer by remember { mutableStateOf<String?>(null) }; var editing by remember { mutableStateOf(false) }; var linking by remember { mutableStateOf<CollectionItem?>(null) }
    BackLink(t("collection.all")) { nav.up(Screen.Collections(collection.kind)) }
    PageHeader(collection.name) { Btn(t("collections.editCollection"), Icons.Pencil, look = Look.outline) { editing = true } }
    SectionHeader(t("collection.items")) { if (inside.isNotEmpty()) Btn(t("collection.study"), Icons.ListPlus) { nav.go(Screen.NewTask(today(), TaskPrefill(collection.defaultSubjectId ?: inside[0].second.subjectId, collection = id))) } }
    if (inside.isEmpty()) Txt(t("collection.emptyItems"), T.sm.muted, Modifier.fillMaxWidth().ruleTop().padding(vertical = 24.dp))
    else Column(Modifier.ruleTop()) {
        inside.forEachIndexed { i, (link, item) -> key(link.id) {
            Column(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SubjectDot(subjects[item.subjectId], Modifier.padding(top = 6.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(item.title, T.base.medium, Modifier.press { nav.go(Screen.Item(item.id)) }); item.composer?.let { Txt(it, T.xs.muted.italic) }
                        Txt(listOfNotNull(t("library.kind.${item.kind}"), link.reference, link.pageStart?.let { "${t("collection.pageStart")}: $it${link.pageEnd?.let { end -> "–$end" }.orEmpty()}" }).joinToString(" · "), T.xs.muted)
                    }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                    /** Swaps with the neighbour shown, whatever deleted material lies between. */
                    val swap = { other: Int -> attempt { val ids = links.map { it.itemId }; db.reorderCollection(id, ids.moved(ids.indexOf(item.id), ids.indexOf(inside[other].second.id))) } }
                    IconBtn(Icons.ArrowUp, t("segments.moveUp"), enabled = i > 0) { swap(i - 1) }; IconBtn(Icons.ArrowDown, t("segments.moveDown"), enabled = i < inside.lastIndex) { swap(i + 1) }
                    IconBtn(Icons.Pencil, t("collection.editLink")) { linking = link }; Box(Modifier.weight(1f))
                    IconBtn(Icons.Close, t("collection.removeNamed", "title" to item.title)) { undoable(t("toast.pieceRemoved"), { db.removeFromCollection(id, listOf(item.id)) }) { db.restoreLink(link) } }
                }
                linking?.takeIf { it.id == link.id }?.let { draft ->
                    val valid = problems { collectionLink(draft) }.isEmpty(); val save = { if (valid && attempt { db.updateLink(draft) }) linking = null }
                    Column(Modifier.fillMaxWidth().ruleTop().padding(top = 12.dp), Arrangement.spacedBy(12.dp)) {
                        Labeled(t("collection.reference"), style = T.xs.medium) { Input(draft.reference.orEmpty(), { linking = draft.copy(reference = it.orNull()) }, t("collection.reference"), max = 120, autoFocus = true, onSubmit = save) }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Labeled(t("collection.pageStart"), Modifier.weight(1f), T.xs.medium) { NumberInput(draft.pageStart, { linking = draft.copy(pageStart = it) }, t("collection.pageStart"), invalid = t("collection.error.pages").takeIf { !valid }) }
                            Labeled(t("collection.pageEnd"), Modifier.weight(1f), T.xs.medium) { NumberInput(draft.pageEnd, { linking = draft.copy(pageEnd = it) }, t("collection.pageEnd"), invalid = t("collection.error.pages").takeIf { !valid }) }
                        }
                        if (!valid) Txt(t("collection.error.pages"), T.xs.destructive)
                        SaveRow({ linking = null }, t("common.save"), valid, save)
                    }
                }
            }
        } }
    }
    Box(Modifier.height(40.dp))
    val rest = (library.map { it.id }.toSet() - links.map { it.itemId }.toSet()).let { ids -> library.filter { it.id in ids } }
    val found = rest.filter { (composer == null || it.composer == composer) && matchesSearch(search, it.title, it.composer) }.sortedWith(compareBy(names) { it.title })
    SectionHeader(t("collection.addFromLibrary"))
    FilterPanel(search, { search = it }, t("collection.search"), listOfNotNull(composer?.let { ActiveFilter("${t("collection.author")}: $it") { composer = null } }), { search = ""; composer = null }, found.size) {
        FilterSelect(t("collection.author"), composer, listOf(null to t("collection.allAuthors")) + rest.mapNotNull { it.composer }.distinct().sortedWith(names).map { it to it }) { composer = it }
    }
    if (found.isEmpty()) EmptyState(t("collection.noCandidates"), t("collection.noCandidatesHint"))
    else Paged(found, 5, search, composer) { page ->
        Column(Modifier.ruleTop()) {
            page.forEach { item ->
                Row(Modifier.fillMaxWidth().ruleBottom().padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                    SubjectDot(subjects[item.subjectId])
                    Column(Modifier.weight(1f)) { Txt(item.title, T.sm.medium); item.composer?.let { Txt(it, T.xs.muted.italic) }; Txt(t("library.kind.${item.kind}"), T.xs.muted) }
                    IconBtn(Icons.Plus, t("collection.addNamed", "title" to item.title), look = Look.outline) { if (attempt { db.addToCollection(id, listOf(item.id)) }) toast(t("toast.pieceAdded")) }
                }
            }
        }
    }
    if (editing) CollectionSheet(collection.kind, collection, { editing = false })
}
