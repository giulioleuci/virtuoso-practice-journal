package com.virtuoso.practicejournal.feature.maestro

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.feature.maestro.data.MaestroStore
import com.virtuoso.practicejournal.feature.maestro.domain.Advice
import com.virtuoso.practicejournal.feature.maestro.domain.Composed
import com.virtuoso.practicejournal.feature.maestro.domain.Limits
import com.virtuoso.practicejournal.feature.maestro.domain.Made
import com.virtuoso.practicejournal.feature.maestro.domain.Past
import com.virtuoso.practicejournal.feature.maestro.domain.Proposal
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.Scope
import com.virtuoso.practicejournal.feature.maestro.domain.Source
import com.virtuoso.practicejournal.feature.maestro.domain.again
import com.virtuoso.practicejournal.feature.maestro.domain.kept
import com.virtuoso.practicejournal.feature.maestro.state.ComposeModel
import com.virtuoso.practicejournal.fixture
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What Maestro AI answered, kept apart from its pages, and used again on a journal that has gone on. */
@RunWith(RobolectricTestRunner::class)
class PastTest {
    private var now = LocalDate.now().atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val bench = Bench().apply { clock = { now }; graph.backup.import(fixture()); connectMaestro(); graph.maestroModels.limit(Limits(50)) }
    private val graph = bench.graph; private val models = graph.maestroModels; private val page = models.compose(null)
    private fun ask(model: ComposeModel, text: String = "Something to study", reply: (String) -> Reply) { bench.reply = { reply(it.user) }; model.ask(text); runBlocking { graph.maestroDesk.work() } }
    private fun analyse() = ask(page) { suggestionsOn(json.parseToJsonElement(it).jsonObject) }
    private fun undo() = graph.feedback.toasts.last().onAction()
    private val last get() = models.past(models.pasts.first())!!
    private fun ComposeModel.of(made: Made, change: Boolean = false) = cards.first { it.suggestion.made == made && it.suggestion.isChange == change }
    private fun sonatinas() = graph.library.active().filter { it.title == "Sonatina in C" }

    @Test fun `the page empties with its last suggestion, and the history keeps them all`() {
        analyse(); assertEquals(1, models.pasts.size); page.discard(page.of(Made.event).suggestion); assertNotNull(page.result); assertTrue(page.save(page.ready)); assertNull(page.result); assertEquals("", page.words)
        val old = models.composeOf(last); assertEquals(6, old.cards.size); assertEquals(graph.texts("maestro.past.declined"), old.of(Made.event).fate); assertTrue(old.of(Made.series).fate!!.startsWith("Used")); assertEquals("Something to study", models.titleOf(last))
        undo(); assertEquals(5, page.cards.size); assertNull(old.of(Made.series).fate); assertEquals("Something to study", page.words)
        // An answer that suggests nothing stays until it is taken off.
        val question = models.compose(null, true); ask(question, "How is it going?") { Reply.Text("""{"reading":"Well.","suggestions":[]}""") }; assertEquals("Well.", question.result!!.reading); question.clear(); assertNull(question.result); assertEquals("Well.", last.composed!!.reading); undo(); assertNotNull(question.result); assertNotNull(page.result)
    }
    @Test fun `new things are made again days later, on the material already saved`() {
        analyse(); assertTrue(page.save(page.ready)); val piece = sonatinas().single(); now += 40 * 86_400_000L; val old = models.composeOf(last)
        // The piece is there: nothing to make again; what was on it is made on it, from today.
        assertEquals(graph.texts("maestro.past.same"), old.of(Made.item).trouble); assertTrue(old.ready.isEmpty()); assertTrue(old.of(Made.item).editable); old.itemForm(old.of(Made.item).suggestion)!!.let { form -> assertFalse(form.isNew); form.draft = form.draft.copy(composer = "M. Clementi"); assertTrue(form.save()); old.saved(old.of(Made.item).suggestion, form) }; assertEquals("M. Clementi", sonatinas().single().composer); val task = old.of(Made.task); assertTrue(task.valid && task.waits.isEmpty()); assertEquals(bench.today, task.suggestion.task!!.date)
        assertTrue(old.save(listOf(task.suggestion))); assertTrue(graph.tasks.on(bench.today).any { it.itemId == piece.id && it.seriesId == null }); assertEquals(6, old.cards.size)
        val series = old.of(Made.series).suggestion; assertEquals(bench.today, series.series!!.rule.startDate); assertTrue(series.series.rule.endDate!! > bench.today); val before = graph.tasks.series().size; assertTrue(old.save(listOf(series))); assertEquals(before + 1, graph.tasks.series().size); undo(); assertEquals(before, graph.tasks.series().size)
        val routine = old.of(Made.routine).suggestion; assertTrue(old.save(listOf(routine))); graph.routines.active().filter { it.name == "Mornings" }.let { all -> assertEquals(2, all.size); assertEquals(2, all.flatMap { it.groups }.map { it.id }.toSet().size); assertTrue(all.all { r -> r.matrix.values.flatMap { it.keys }.toSet() == r.groups.map { it.id }.toSet() }) }
        // Its day is over: only its editor can give it another.
        old.of(Made.event).let { assertFalse(it.valid); assertTrue(it.editable) }; assertNotNull(old.eventForm(old.of(Made.event).suggestion))
        // Without the piece, it can be made again, and the rest waits for it.
        graph.library.removeItem(piece.id); assertTrue(old.of(Made.item).valid); assertEquals(listOf("Sonatina in C"), old.of(Made.task).waits); val form = old.itemForm(old.of(Made.item).suggestion)!!; assertTrue(form.isNew); assertTrue(form.save()); old.saved(old.of(Made.item).suggestion, form)
        assertEquals(sonatinas().single().id, old.of(Made.task).suggestion.task!!.itemId)
    }
    @Test fun `a change is made again on what the record has become`() {
        analyse(); val change = page.of(Made.item, true).suggestion; val id = change.item!!.item.id; assertTrue(page.save(listOf(change))); val old = models.composeOf(last); assertEquals(graph.texts("maestro.past.same"), old.of(Made.item, true).trouble); assertEquals(1, old.of(Made.item, true).lines.size)
        // The new section is taken away, and the title changed by hand meanwhile.
        val own = graph.library.sectionsOf(id); val item = graph.library[id]!!; graph.library.saveItem(item.copy(title = "By hand"), own.filter { it.label != "Last page" }); val card = old.of(Made.item, true); assertTrue(card.valid, card.trouble); assertEquals(1, card.lines.size)
        assertTrue(old.save(listOf(card.suggestion))); assertEquals("By hand", graph.library[id]!!.title); assertEquals(own.map { it.label }.toSet(), graph.library.sectionsOf(id).map { it.label }.toSet()); graph.library.removeItem(id); assertEquals(graph.texts("maestro.past.gone"), old.of(Made.item, true).trouble)
    }
    @Test fun `only what was changed is changed again`() {
        val was = LibraryItem(1, 1, LibraryKind.piece, "A", composer = "B", targetBpm = 60, createdAt = 0); assertEquals(was.copy(title = "Mine", targetBpm = 80, composer = null), again(was, was.copy(targetBpm = 80, composer = null), was.copy(title = "Mine", targetBpm = 70)))
        val a = Segment(1, 1, "a", 0); val b = Segment(2, 1, "b", 1); val c = Segment(3, 1, "c", 2); val mine = Segment(9, 1, "mine", 1)
        assertEquals(listOf(a.copy(label = "A"), mine, c), again(listOf(a, b), listOf(a.copy(label = "A"), b.copy(label = "B"), c), listOf(a, mine))); assertEquals(listOf(2, 4), again(listOf(1, 3), listOf(2, 4), listOf(5)))
    }
    @Test fun `advice is used again on the day there is`() {
        bench.reply = { ask -> val r = json.parseToJsonElement(ask.user).jsonObject; val task = r.getValue("tasks").jsonArray.map { it.jsonObject }.first { it["lines"]!!.jsonArray.size > 0 && "Ballade" in "${it["title"]}" }; val line = task["lines"]!!.jsonArray[0].jsonObject["id"]!!.jsonPrimitive.content
            adviceOf(proposalOf("minutes", task["id"]!!.jsonPrimitive.content, line, minutes = 25), proposalOf("add", line = r.getValue("outside").jsonArray[0].jsonObject["id"]!!.jsonPrimitive.content, minutes = 10)) }
        val advice = models.advice(); runBlocking { graph.maestroDesk.work() }; assertEquals(2, advice.cards.size); advice.decline(advice.cards.first { it.proposal.kind == ProposalKind.add }.proposal); assertTrue(advice.accept(advice.cards.single().proposal)); assertEquals("", advice.reading) // nothing old is read once all is dealt with
        now += 400 * 86_400_000L; graph.maestroDesk.follow(); val old = models.adviceOf(last); assertEquals(2, old.cards.size); assertEquals(graph.texts("maestro.past.declined"), old.cards.first { it.proposal.kind == ProposalKind.add }.fate)
        val minutes = old.cards.first { it.proposal.kind == ProposalKind.minutes }; assertTrue(minutes.valid); val before = graph.tasks.on(bench.today).size; assertTrue(old.accept(minutes.proposal)); val made = graph.tasks.on(bench.today); assertEquals(before + 1, made.size); assertEquals(25, made.last { it.itemId == minutes.proposal.item }.plan[0].minutes)
        assertEquals(2, old.cards.size); assertTrue(old.cards.first { it.proposal.kind == ProposalKind.minutes }.fate!!.startsWith("Used")); undo(); assertEquals(before, graph.tasks.on(bench.today).size)
    }
    @Test fun `advice about a free task is not used on another one`() {
        val subject = graph.subjects.active().first().id; fun free(title: String) = graph.tasks.createTask(Task(date = bench.today, subjectId = subject, linkType = TaskLinkType.free, title = title))
        val past = Past(7, advice = Advice(null, bench.today, 7, "m", "r", listOf(Proposal(ProposalKind.minutes, task = free("Buy strings"), why = "Short.", minutes = 10)), "")); val old = models.adviceOf(past)
        MaestroStore(bench.maestroStorage, bench.safe).keep(past); assertTrue(old.cards.single().valid); now += 86_400_000L; free("Something else"); assertFalse(models.adviceOf(past).cards.single().valid)
    }
    @Test fun `a homework plan turned down can be proposed again`() {
        graph.lessons.homeworkToPlan().let { assertTrue(it.isNotEmpty()) }; bench.answerMaestro(); models.propose(); runBlocking { graph.maestroDesk.work() }; val plan = last.plans.first(); val homework = graph.lessons.assignment(plan.homework.id)!!
        models.refuse(models.planFor(homework)!!); assertNull(models.planFor(homework)); assertEquals(graph.texts("maestro.past.declined"), models.fateOf(last, "${homework.id}"))
        now += 10 * 86_400_000L; assertTrue(models.propose(models.planAgain(plan)!!)); assertNotNull(models.planFor(homework)); now -= 10 * 86_400_000L; models.propose(models.planAgain(plan)!!); assertTrue(models.create(models.planFor(homework)!!)); assertNull(models.planAgain(plan)); assertTrue(models.fateOf(last, "${homework.id}")!!.startsWith("Used"))
    }
    @Test fun `it keeps so many, for two years, out of backups and only of this journal`() {
        analyse(); analyse(); assertEquals(2, models.pasts.size); val kept = MaestroStore(bench.maestroStorage, bench.safe); assertEquals(models.pasts, kept.pasts); assertEquals(last, kept.past(kept.pasts[0])) // at the same moment, and read again
        assertFalse("Something to study" in graph.backup.export()); val one = last; models.drop(one); assertEquals(1, models.pasts.size); undo(); assertEquals(one, last)
        // One history, whatever key it was asked with, and there without any.
        models.saveKey(Provider.google, "another-made-up"); analyse(); assertEquals(3, models.pasts.size); models.removeKey(Provider.google); assertEquals(3, models.pasts.size); assertTrue(models.composeOf(last).of(Made.item).valid)
        graph.settingsModels.import(graph.backup.export()); assertEquals(0, models.pasts.size); assertEquals(0, bench.maestroStorage.keys("past.").size)
        repeat(510) { kept.keep(one.copy(at = one.at + 1 + it)) }; assertEquals(500, MaestroStore(bench.maestroStorage, bench.safe).pasts.size); kept.keep(one.copy(at = one.at + 800 * 86_400_000L)); assertEquals(1, kept.pasts.size); assertEquals(1, bench.maestroStorage.keys("past.").size)
    }
    @Test fun `what an earlier version held is gathered once, and links of a web search are not kept`() {
        val store = MaestroStore(bench.maestroStorage, bench.safe); val answer = Composed(text = "x", scope = Scope(), at = 5, model = "m", reading = "r", suggestions = emptyList(), pages = listOf(Source("a", "https://a.org"))); store.composed = listOf(answer); bench.maestroStorage["gathered"] = null
        val next = MaestroStore(bench.maestroStorage, bench.safe); assertEquals(Past(5, composed = answer), next.past(5)); next.drop(5); assertTrue(MaestroStore(bench.maestroStorage, bench.safe).pasts.isEmpty()); assertEquals(emptyList(), answer.copy(searches = "<b>").kept.pages); assertEquals("r", answer.copy(searches = "<b>").kept.reading)
    }
    @Test fun `the whole history goes at once, and nothing else with it`() {
        analyse(); val store = MaestroStore(bench.maestroStorage, bench.safe); store.keep(Past(7)); store.dropAll(); assertTrue(store.pasts.isEmpty()); assertNull(store.past(7))
        MaestroStore(bench.maestroStorage, bench.safe).let { assertTrue(it.pasts.isEmpty()); assertEquals(1, it.composed.size); assertEquals(50, it.limits.all) }
    }
}
