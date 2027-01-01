package com.virtuoso.practicejournal.feature.maestro

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.maestro.domain.Made
import com.virtuoso.practicejournal.feature.maestro.domain.Reach
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.Scope
import com.virtuoso.practicejournal.feature.maestro.state.ComposeModel
import com.virtuoso.practicejournal.feature.maestro.state.SuggestionCard
import com.virtuoso.practicejournal.fixture
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.system.measureTimeMillis
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

fun suggestionsOf(vararg all: String) = Reply.Text("""{"reading":"A new piece and what to do with it.","suggestions":[${all.joinToString()}]}""")
private fun JsonObject.list(name: String) = this[name]?.jsonArray.orEmpty().map { it.jsonObject }
private fun JsonObject.of(name: String) = getValue(name).jsonPrimitive.content
private const val EVERY_DAY = "[0,1,2,3,4,5,6]"
/** One suggestion of each kind about a new piece, and one change of the first material. */
fun suggestionsOn(r: JsonObject): Reply { val m = r.list("materials").first(); val p = m.of("subject"); val day = shiftDay(r.of("today"), 30)
    return suggestionsOf(
        """{"kind":"item","ref":"n1","subject":"$p","type":"piece","title":"Sonatina in C","composer":"Clementi","catalogue":"op. 36 no. 1","bpm":120,"note":"quarter","sections":[{"id":"","label":"Exposition","from":1,"to":15},{"id":"","label":"Development","from":16,"to":23}],"why":"You named it."}""",
        """{"kind":"series","material":"n1","parts":["Exposition"],"weekdays":$EVERY_DAY,"minutes":10,"bpm":80,"note":"quarter","text":"Hands together","why":"Every day."}""",
        """{"kind":"task","material":"n1","start":"${r.of("today")}","minutes":15}""", """{"kind":"routine","subject":"$p","title":"Mornings","weeks":3,"groups":[{"id":"","name":"Pieces","add":["n1","${m.of("id")}"],"weekdays":[1,3],"perDay":1}]}""",
        """{"kind":"event","title":"School concert","type":"concert","start":"$day","add":["n1"]}""", """{"kind":"change_item","target":"${m.of("id")}","sections":[{"id":"","label":"Last page","from":90,"to":99}],"why":"It lacks it."}""",
    )
}

/** What is made of a text: over the README's journal, with a provider that answers what the test says. */
@RunWith(RobolectricTestRunner::class)
class ComposeTest {
    private var now = LocalDate.now().atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val bench = Bench().apply { clock = { now }; graph.backup.import(fixture()); connectMaestro(); reply = { Reply.Text("{}") } }
    private val graph = bench.graph; private val model = graph.maestroModels.compose(null)
    private val journal get() = listOf(graph.library.active(), graph.library.sections(), graph.tasks.between("0000", "9999").map { it.id }, graph.tasks.series().map { it.id to it.rule }, graph.routines.active().map { it.id to it.groups }, graph.performances.active().map { it to graph.performances.programmeIds(it.id) })
    private fun sent() = json.parseToJsonElement(bench.asked.last().first.user).jsonObject
    private fun undo() = graph.feedback.toasts.last().onAction()
    private fun analyse(model: ComposeModel = this.model, text: String = "Something to study", answer: (JsonObject) -> Reply) { bench.reply = { answer(json.parseToJsonElement(it.user).jsonObject) }; model.ask(text); runBlocking { graph.maestroDesk.work() } }
    private fun card(made: Made, model: ComposeModel = this.model): SuggestionCard = model.cards.first { it.suggestion.made == made }
    private fun SuggestionCard.said(label: String) = lines.filter { it.label == graph.texts(label) }.map { it.was to it.now }

    @Test fun `everything new is saved at once, each thing on the others, and taken back`() {
        val before = journal; analyse(answer = ::suggestionsOn); assertEquals(6, model.cards.size); assertEquals(before, journal) // nothing by itself
        val item = card(Made.item); assertFalse(item.suggestion.isChange); assertEquals(listOf(null to "Clementi"), item.said("library.labelComposer")); assertEquals(2, item.said("history.groupSegment").size)
        assertEquals(listOf("Sonatina in C"), card(Made.series).waits); assertFalse(model.save(listOf(card(Made.series).suggestion))); assertEquals(before, journal)
        assertTrue(model.save(model.ready)); assertEquals(0, model.cards.size)
        val sonatina = graph.library.active().single { it.title == "Sonatina in C" }; val parts = graph.library.sectionsOf(sonatina.id); assertEquals(listOf("Exposition", "Development"), parts.map { it.label }); assertEquals(1 to 15, parts[0].barStart to parts[0].barEnd)
        val series = graph.tasks.series().single { it.itemId == sonatina.id }; assertEquals(listOf(parts[0].id), series.plan.map { it.segmentId }); assertEquals(80, series.plan[0].bpm); assertEquals("Hands together", series.executionNotes)
        assertTrue(graph.tasks.on(bench.today).any { it.itemId == sonatina.id && it.seriesId == null }); assertTrue(graph.routines.active().single { it.name == "Mornings" }.let { r -> r.weeksAhead == 3 && r.matrix.keys == setOf("1", "3") && r.groups[0].pool.any { it.id == sonatina.id } })
        assertEquals(listOf(sonatina.id), graph.performances.programmeIds(graph.performances.active().single { it.name == "School concert" }.id)); assertTrue(graph.library.sections().any { it.label == "Last page" })
        undo(); assertEquals(before, journal); assertEquals(6, model.cards.size)
    }
    @Test fun `a new section is kept whatever id the model gives it`() {
        // "s1" is also the id the request gives to a section of another material, "made-up" is nobody's.
        analyse { r -> suggestionsOf("""{"kind":"item","ref":"n1","subject":"${r.list("materials").first().of("subject")}","type":"piece","title":"Sonatina in C","sections":[{"id":"s1","label":"Exposition"},{"id":"made-up","label":"Development"}]}""") }
        assertTrue(model.save(model.ready)); assertEquals(listOf("Exposition", "Development"), graph.library.sectionsOf(graph.library.active().single { it.title == "Sonatina in C" }.id).map { it.label })
    }
    @Test fun `a change says what was and what would be`() {
        val item = graph.library.active().first { it.kind.tempo && graph.library.sectionsOf(it.id).size > 1 }; val before = journal
        analyse(text = item.title) { r -> val m = r.list("materials").first { it.of("title") == item.title }; suggestionsOf("""{"kind":"change_item","target":"${m.of("id")}","composer":"Somebody Else","sections":[{"id":"${m.list("sections")[0].of("id")}","label":"Opening"}]}""") }
        val card = card(Made.item); val old = graph.library.sectionsOf(item.id); assertTrue(card.suggestion.isChange); assertEquals(item.title, card.title); assertEquals(listOf(item.composer to "Somebody Else"), card.said("library.labelComposer")); assertEquals(2, card.lines.size)
        card.said("history.groupSegment").single().let { (was, new) -> assertTrue(old[0].label in was!!); assertTrue("Opening" in new!!) }
        assertTrue(model.save(listOf(card.suggestion))); assertEquals("Somebody Else", graph.library[item.id]!!.composer); assertEquals(old.map { it.id }, graph.library.sectionsOf(item.id).map { it.id }); undo(); assertEquals(before, journal)
        graph.library.setFavorite(item.id, item.isFavorite != true); assertFalse(card(Made.item).valid); assertFalse(model.save(listOf(card.suggestion))) // the journal went on
    }
    @Test fun `series, routines and performances are changed in place, and put back`() {
        val piece = graph.library.active().first { it.kind.performable }; graph.performances.save(PerformanceEvent(name = "Secret recital", kind = PerformanceKind.concert, date = shiftDay(bench.today, 40), venue = "Hidden hall", notes = "Private words", createdAt = 1), listOf(piece.id)); val before = journal
        analyse { r -> val s = r.list("series").first(); val d = r.list("routines").first(); val g = d.list("groups").first(); val drop = g.getValue("materials").jsonArray.firstOrNull(); val e = r.list("performances").last(); val add = r.list("materials").first { m -> m.of("kind") == "piece" && JsonPrimitive(m.of("id")) !in e.getValue("programme").jsonArray }.of("id")
            suggestionsOf("""{"kind":"change_series","target":"${s.of("id")}","every":3,"text":"Slowly"}""", """{"kind":"change_routine","target":"${d.of("id")}","weeks":9,"groups":[{"id":"${g.of("id")}","name":"Renamed","weekdays":[2],"perDay":2}]}""", """{"kind":"change_event","target":"${e.of("id")}","start":"${shiftDay(bench.today, 50)}","add":["$add"]}""") }
        assertEquals(listOf(Made.series, Made.routine, Made.event), model.cards.map { it.suggestion.made }); assertTrue(model.cards.all { it.suggestion.isChange && it.valid }, "${model.cards.map { it.valid }}")
        assertEquals("Slowly", card(Made.series).said("task.notes").single().second); assertEquals(1, card(Made.series).said("recurrence.repeat").size); assertEquals("9", card(Made.routine).said("routine.weeks").single().second); assertTrue(card(Made.routine).lines.any { it.now == "Renamed" && it.was != null })
        assertEquals(1, card(Made.event).said("common.date").size); assertNull(card(Made.event).said("performances.programme").single().first)
        // The name, the place and the notes of a performance stay here.
        listOf("Secret recital", "Hidden hall", "Private words").forEach { assertFalse(it in bench.asked.last().first.user, it) }
        assertTrue(model.save(model.ready)); assertTrue(graph.routines.active().any { r -> r.weeksAhead == 9 && r.groups.any { it.name == "Renamed" } }); assertTrue(graph.tasks.series().any { it.rule.everyXDays == 3 && it.executionNotes == "Slowly" })
        undo(); assertEquals(before.takeLast(2), journal.takeLast(2)); assertTrue(graph.tasks.series().none { it.executionNotes == "Slowly" || it.rule.everyXDays == 3 })
    }
    @Test fun `only what the musician allows is asked for, and taken`() {
        assertEquals(Scope(), model.scope); analyse(answer = ::suggestionsOn); assertEquals(9, sent().getValue("allowed").jsonArray.size)
        fun kinds() = model.cards.map { it.suggestion.made to it.suggestion.isChange }.toSet()
        model.reach(Reach.create); analyse(answer = ::suggestionsOn); assertTrue(kinds().none { it.second }); assertEquals(5, kinds().size)
        model.reach(Reach.change); analyse(answer = ::suggestionsOn); assertEquals(setOf(Made.item to true), kinds())
        // Nothing new in the library: what was to be on a new piece falls with it.
        model.reach(Reach.existing); analyse(answer = ::suggestionsOn); assertTrue(kinds().none { it.first == Made.item || it.first == Made.series }); assertTrue(sent().getValue("allowed").jsonArray.none { "item" in "$it" })
        model.reach(Reach.all); Made.entries.filter { it != Made.task }.forEach { model.allow(it, false) }; analyse { r -> suggestionsOf("""{"kind":"task","subject":"${r.list("subjects")[0].of("id")}","title":"Buy strings"}""", """{"kind":"event","title":"X","start":"${r.of("today")}"}""") }; assertEquals(setOf(Made.task to false), kinds()); assertTrue(sent().list("routines").isEmpty() && sent().list("series").isEmpty())
        model.reach(Reach.change); assertTrue(model.blocked); model.reach(Reach.all); assertFalse(model.blocked)
        model.allow(Made.event, true); graph.profiles.update { it.show(Feature.performances, false) }; assertFalse(Made.event in model.kinds); assertFalse(Made.event in model.scope.made)
    }
    @Test fun `what makes no sense is left out`() {
        val item = graph.library.active().first(); fun kept(vararg all: (JsonObject) -> String): Int { analyse { r -> suggestionsOf("""{"kind":"task","subject":"${r.list("subjects")[0].of("id")}","title":"Fine"}""", *all.map { it(r) }.toTypedArray()) }; return model.cards.size - 1 }
        val m = { r: JsonObject -> r.list("materials").first().of("id") }; val p = { r: JsonObject -> r.list("materials").first { it.of("title") == item.title }.of("subject") }
        assertEquals(0, kept({ """{"kind":"task","material":"m999"}""" }, { """{"kind":"task","material":"${m(it)}","start":"2020-01-01"}""" }, { """{"kind":"task","material":"${m(it)}","start":"soon"}""" }, { """{"kind":"task","material":"${m(it)}","parts":["Nowhere"]}""" }))
        assertEquals(0, kept({ """{"kind":"series","material":"${m(it)}"}""" }, { """{"kind":"series","material":"${m(it)}","weekdays":[1],"end":"2020-01-01"}""" }, { """{"kind":"series","material":"${m(it)}","weekdays":[9]}""" }, { """{"kind":"change_series","target":"r1"}""" }))
        assertEquals(0, kept({ """{"kind":"item","subject":"${p(it)}","type":"piece","title":"${item.title}"}""" }, { """{"kind":"item","subject":"${p(it)}","type":"poem","title":"Ode"}""" }, { """{"kind":"change_item","target":"${m(it)}"}""" }, { """{"kind":"wipe","target":"m1"}""" }))
        assertEquals(0, kept({ """{"kind":"routine","subject":"${p(it)}","title":"Empty","groups":[]}""" }, { """{"kind":"routine","subject":"${p(it)}","groups":[{"name":"A","add":["m999"],"weekdays":[1],"perDay":1}]}""" }, { """{"kind":"event","title":"Late","start":"2020-01-01"}""" }))
        assertEquals(1, kept({ """{"kind":"change_item","target":"${m(it)}","composer":"One"}""" }, { """{"kind":"change_item","target":"${m(it)}","composer":"Two"}""" }))
        val asked = bench.asked.size; analyse { Reply.Text("sorry") }; assertEquals(asked + 2, bench.asked.size); assertEquals(2, model.cards.size); assertNotNull(graph.maestroModels.trouble) // what there was stays
        analyse { suggestionsOf() }; assertEquals(0, model.cards.size); assertNotNull(model.result)
    }
    @Test fun `each suggestion opens in its own editor, and the others follow what it became`() {
        analyse(answer = ::suggestionsOn); val item = card(Made.item).suggestion; val form = model.itemForm(item)!!; assertTrue(form.isNew); assertEquals("Sonatina in C", form.draft.title)
        form.draft = form.draft.copy(title = "Sonatina, 1st movement"); form.updateSection(0, form.sections[0].copy(label = "First part")); assertTrue(form.save()); model.saved(item, form)
        val saved = graph.library.active().single { it.title == "Sonatina, 1st movement" }; val first = graph.library.sectionsOf(saved.id).first(); assertEquals("First part", first.label); assertTrue(card(Made.series).waits.isEmpty())
        val series = card(Made.series).suggestion; val task = model.taskForm(series); assertTrue(task.repeats.enabled); assertEquals(saved.id, task.task.itemId); assertEquals(listOf(first.id), task.task.sectionIds); assertEquals(80, task.task.plan.single().bpm); assertTrue(task.valid, "${task.errors}")
        assertTrue(task.save()); model.saved(series); assertEquals(80, graph.tasks.series().single { it.itemId == saved.id }.plan.single().bpm)
        val routine = model.routineForm(card(Made.routine).suggestion); assertTrue(routine.isNew && routine.valid); assertEquals("Mornings", routine.name); assertEquals(1, routine.count(3, routine.groups[0].id)); assertTrue(routine.save()); model.saved(card(Made.routine).suggestion)
        val event = model.eventForm(card(Made.event).suggestion)!!; assertEquals(listOf(saved.id), event.programme); assertTrue(event.save()); model.saved(card(Made.event).suggestion); assertEquals(listOf(Made.task, Made.item), model.cards.map { it.suggestion.made })
        val change = card(Made.item).suggestion; val old = change.wasItem!!; val edit = model.itemForm(change)!!; assertFalse(edit.isNew); assertEquals(old.sections.size + 1, edit.sections.size); assertTrue(edit.save()); model.saved(change, edit); assertEquals(old.sections.size + 1, graph.library.sectionsOf(old.item.id).size)
    }
    @Test fun `a changed series opens with the changes, and is saved with them`() {
        analyse { r -> suggestionsOf("""{"kind":"change_series","target":"${r.list("series").first().of("id")}","weekdays":[2,4],"title":"Twice a week"}""") }; val s = card(Made.series).suggestion; val form = model.seriesForm(s)!!; assertEquals(listOf(2, 4), form.repeats.days); assertEquals("Twice a week", form.task.title)
        assertTrue(form.valid, "${form.errors}"); assertTrue(form.save()); graph.tasks.series(s.series!!.id)!!.let { assertEquals(listOf(2, 4), it.rule.days); assertEquals("Twice a week", it.title) }
    }
    @Test fun `each thing a text names is among the first materials sent, with its sections`() {
        analyse(text = "Clementi Sonatina op 36, Ballade first theme") { suggestionsOf() }; assertTrue(sent().list("materials").take(3).any { "Ballade" in it.of("title") && it.list("sections").isNotEmpty() }, "${sent().list("materials").take(3).map { it.of("title") }}")
    }
    @Test fun `a long text on a large library does not hold the screen`() {
        val subject = graph.subjects.active().first().id; graph.library.saveItems((1..600).map { LibraryItem(subjectId = subject, kind = LibraryKind.piece, title = "Study number $it in several words", createdAt = 0) to (1..5).map { n -> Segment(label = "Part $n of it", position = n) } }, emptyList())
        val text = (1..400).joinToString { "study $it" }.take(4000); val took = measureTimeMillis { analyse(text = text) { suggestionsOf() } }; assertNotNull(model.result); assertTrue(took < 4000, "$took ms")
    }
    @Test fun `with performances switched off, none is suggested any more`() {
        analyse(answer = ::suggestionsOn); graph.profiles.update { it.show(Feature.performances, false) }; assertTrue(model.cards.none { it.suggestion.made == Made.event }); assertEquals(5, model.cards.size)
    }
    @Test fun `leaving a new piece out leaves out what was on it`() {
        analyse(answer = ::suggestionsOn); model.discard(card(Made.item).suggestion); assertEquals(setOf(Made.item, Made.routine, Made.event), model.cards.map { it.suggestion.made }.toSet()); assertTrue(card(Made.event).suggestion.event!!.programme.isEmpty()); assertTrue(card(Made.routine).waits.isEmpty()); undo(); assertEquals(6, model.cards.size)
    }
    @Test fun `from a homework, what is planned belongs to it`() {
        val item = graph.library.active().first(); val lesson = graph.lessons.ensureLesson(item.subjectId, null, bench.today); val id = graph.lessons.addAssignment(lesson, "Learn ${item.title} for Friday", listOf(Picked(item.id))); val own = graph.maestroModels.compose(id); assertTrue(item.title in own.words)
        analyse(own, own.words) { r -> assertEquals(item.title, r.list("materials")[0].of("title")); assertEquals(1, r.list("subjects").size); suggestionsOf("""{"kind":"task","material":"m1","minutes":10}""", """{"kind":"series","material":"m1","weekdays":$EVERY_DAY}""") }; assertNull(model.result)
        assertTrue(own.save(own.ready)); fun waiting() = graph.lessons.homeworkToPlan().any { it.id == id }
        assertFalse(waiting()); assertEquals("Learn ${item.title} for Friday", graph.tasks.series().last().executionNotes); undo(); assertTrue(waiting())
        graph.lessons.deleteAssignment(id); assertTrue(graph.maestroModels.compose(id).missing)
    }
}
