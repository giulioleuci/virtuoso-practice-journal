package com.virtuoso.practicejournal.feature.maestro

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.maestro.data.MOST_SENT
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.Limits
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.state.Stand
import com.virtuoso.practicejournal.feature.maestro.state.Work
import com.virtuoso.practicejournal.feature.practice.data.SessionInput
import com.virtuoso.practicejournal.fixture
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SECRET = "made-up-key-4f2a"
fun adviceOf(vararg proposals: String) = Reply.Text("""{"reading":"The theme has stopped growing.","proposals":[${proposals.joinToString()}]}""")
fun proposalOf(kind: String, task: String = "", line: String = "", methods: String = "", minutes: Int = 0, bpm: Int = 0, text: String = "") =
    """{"kind":"$kind","task":"$task","line":"$line","why":"Because","methods":[$methods],"minutes":$minutes,"bpm":$bpm,"text":"$text"}"""
/** A first section told, and one that is not there. */
private fun toldOn(r: JsonObject) = (r["sections"] as JsonArray).firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content.orEmpty().let { """{"marks":[{"section":"$it","bpm":61,"note":"none","minutes":0,"confidence":0,"relaxation":2,"fromMemory":"unsaid","methods":["Invented"]},{"section":"s99","bpm":70}],"minutes":20,"notes":"Only once","next":""}""" }
/** Switches the part on and connects it, as the settings do. */
fun Bench.connectMaestro() { graph.profiles.update { it.show(Feature.maestro, true) }; graph.maestroModels.saveKey(SECRET); graph.maestroModels.agree(true) }

/** A provider with something to say about whatever it is asked: a proposal of each kind on the first lines, two days for each homework. */
fun Bench.answerMaestro() { reply = { ask ->
    val r = if (ask.user.startsWith('{')) json.parseToJsonElement(ask.user).jsonObject else null
    fun JsonElement?.first(): JsonObject = (this as JsonArray)[0].jsonObject
    fun JsonObject.id() = getValue("id").jsonPrimitive.content
    if (r == null) Reply.Text("""{"ok":true}""") else if ("materials" in r && "days" in r && "sessions" in r) r["materials"].first()["lines"].first().id().let { l -> Reply.Text("""{"reading":"Steady work.","going":[{"line":"$l","text":"The theme is cleaner."}],"stuck":[],"next":[{"line":"$l","text":"Slow down the coda."}],"questions":[{"line":"$l","text":"Which fingering suits the last bars?"}]}""") } else if ("text" in r && "sections" in r) Reply.Text(toldOn(r)) else if ("allowed" in r) suggestionsOn(r) else if ("tasks" in r) {
        val task = (r["tasks"] as JsonArray).map { it.jsonObject }.first { t -> "Ballade" in "${t["title"]}" }; val line = task["lines"].first(); val outside = r["outside"].first().id()
        adviceOf(proposalOf("start", task.id()), proposalOf("minutes", task.id(), line.id(), minutes = 25), proposalOf("add", line = outside, minutes = 10), proposalOf("ask", line = outside, text = "Which fingering is best in the last bars?"))
    } else { val days = (r["days"] as JsonArray).map { it.jsonObject }.filter { it["off"] == null }.take(2).joinToString { "${it["date"]}" }
        Reply.Text("""{"plans":[${(r["homework"] as JsonArray).joinToString { h -> """{"homework":${h.jsonObject["id"]},"material":"","sections":[],"why":"Two days are enough.","bpm":0,"note":"none","minutes":10,"methods":[],"days":[$days]}""" }}]}""") }
} }
/** Maestro AI over the README's journal, with a provider that answers what the test says. */
@RunWith(RobolectricTestRunner::class)
class MaestroTest {
    // Noon, so that no test crosses midnight.
    private var now = LocalDate.now().atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val bench = Bench().apply { clock = { now }; graph.backup.import(fixture()) }
    private val graph = bench.graph; private val models = graph.maestroModels; private val desk = graph.maestroDesk
    private fun work() = runBlocking { desk.work() }
    private fun undo() = graph.feedback.toasts.last().onAction()
    private fun connected() { bench.connectMaestro(); bench.reply = { Reply.Text("""{"ok":true}""") }; models.test(); work(); bench.asked.clear(); assertEquals(Stand.works, models.stand) }
    private fun sent(i: Int = bench.asked.lastIndex) = json.parseToJsonElement(bench.asked[i].first.user).jsonObject
    private fun answers(vararg replies: Reply) { val left = replies.toMutableList(); bench.reply = { if (left.size > 1) left.removeAt(0) else left[0] } }
    private fun advise() { models.advice(); work() }
    private fun JsonObject.lines() = getValue("tasks").jsonArray.flatMap { t -> t.jsonObject.getValue("lines").jsonArray.map { t.jsonObject.getValue("id").jsonPrimitive.content to it.jsonObject } }
    private fun JsonObject.id() = getValue("id").jsonPrimitive.content
    /** Asks once to see what is there, and builds an answer from it. */
    private fun adviseWith(answer: (JsonObject) -> Reply) { bench.reply = { ask -> answer(json.parseToJsonElement(ask.user).jsonObject) }; advise() }
    private fun minutesFor(ask: JsonObject) = ask.lines().first { it.second["tempoRule"] == null }.let { (task, line) -> proposalOf("minutes", task, line.id(), minutes = 17) }

    @Test fun `it starts off, and nothing of it shows`() {
        assertFalse(models.shown); assertNull(models.row); assertFalse(models.canPropose); desk.ask(Work(Work.Kind.test)); assertNull(desk.waiting); work(); desk.follow(); assertEquals(0, bench.asked.size)
        graph.profiles.update { it.show(Feature.maestro, true) }; assertNull(graph.profiles.profile!!.hiddenFeatures); assertEquals(listOf(Feature.maestro), graph.profiles.profile!!.shownFeatures)
        assertTrue(models.row!!.leads)
        graph.profiles.update { it.show(Feature.maestro, false) }; assertNull(graph.profiles.profile!!.shownFeatures)
        assertTrue(models.rename("  Il mio\n maestro ")); assertEquals("Il mio maestro", models.name); models.rename(" "); assertEquals("Maestro AI", models.name); assertNull(graph.profiles.profile!!.maestroName)
    }
    @Test fun `the connection says what the last request found`() {
        graph.profiles.update { it.show(Feature.maestro, true) }; assertEquals(Stand.connect, models.stand); assertFalse(models.saveKey("no good")); assertTrue(models.saveKey(" $SECRET ")); assertEquals("4f2a", models.keyEnd)
        assertEquals(Stand.connect, models.stand); models.test(); work(); assertEquals(0, bench.asked.size) // no consent, nothing sent
        models.agree(true); assertEquals(Stand.untested, models.stand); assertEquals(graph.texts("maestro.today"), models.row!!.text) // the first thing asked for is the test
        fun after(reply: Reply): Stand { answers(reply); models.test(); work(); return models.stand }
        assertEquals(Stand.works, after(Reply.Text("{}"))); assertEquals(SECRET, bench.asked.single().second); assertEquals(1, models.used.all)
        assertEquals(Stand.key, after(Reply.Failed(Failure.key, status = 401))); assertTrue(models.row!!.leads); assertTrue("wait a minute" in models.trouble!!.second)
        assertEquals(Stand.refused, after(Reply.Failed(Failure.refused, status = 404))); assertEquals(Stand.works, after(Reply.Failed(Failure.cut)))
        assertEquals(5 - 1, models.used.all); assertEquals(Stand.offline, after(Reply.Failed(Failure.offline, sent = false))); assertEquals(4, models.used.all) // it never left the phone
        assertEquals(Stand.quota, after(Reply.Failed(Failure.quota, now + 60_000))); assertFalse(models.row!!.enabled); val before = bench.asked.size; models.test(); work(); assertEquals(before, bench.asked.size)
        now += 61_000; graph.shell.follow(); assertEquals(Stand.works, models.stand); assertEquals(Stand.quota, after(Reply.Failed(Failure.quota))); assertTrue(models.row!!.enabled); assertEquals(Stand.works, after(Reply.Text("{}")))
        // Another address is another agreement, and the key does not follow it.
        models.choose(Provider.openai); assertEquals(Stand.connect, models.stand); assertNull(models.keyEnd); assertFalse(models.consent); models.choose(Provider.google); assertEquals("4f2a", models.keyEnd)
        // So is the same machine without encryption, or behind another port.
        models.choose(Provider.other); models.setAddress("https://10.0.0.5/v1"); models.saveKey(SECRET); models.agree(true); assertEquals("4f2a", models.keyEnd); listOf("http://10.0.0.5/v1", "https://10.0.0.5:8443/v1").forEach { models.setAddress(it); assertNull(models.keyEnd, it); assertFalse(models.consent, it) }
        models.setAddress("https://10.0.0.5/v2"); assertEquals("4f2a", models.keyEnd); assertTrue(models.consent); models.choose(Provider.google); models.saveKey(SECRET)
        models.agree(true); bench.opens = false; val used = models.used.all; models.test(); work(); assertEquals(Stand.connect, models.stand); assertNull(models.keyEnd); assertEquals(used, models.used.all)
    }
    @Test fun `an answer is waited for as chosen, and who stops waiting is told`() {
        connected(); models.waitFor(5); assertEquals(30, models.limits.wait); models.waitFor(90); answers(Reply.Failed(Failure.slow)); models.test(); work()
        assertEquals(90, bench.asked.last().first.seconds); assertEquals(Stand.offline, models.stand); assertTrue(graph.feedback.toasts.last().text.startsWith("No answer within 90 seconds."))
    }
    @Test fun `every model offered has its file and its words`() {
        Provider.entries.forEach { models.choose(it); assertTrue(it.model.isEmpty() || it.model in models.offered); models.offered.forEach { id -> assertTrue(models.aboutModel(id)!!.isNotEmpty()) }; models.aboutCatalog }
        models.choose(Provider.google); assertEquals("gemini-flash-latest", models.endpoint.model); assertTrue("20 requests a day" in models.aboutModel(models.endpoint.model)!!)
    }
    @Test fun `a pause for quota is of the model that refused, not of the next one`() {
        connected(); answers(Reply.Failed(Failure.quota, now + 3_600_000)); models.test(); work(); assertNotNull(desk.pausedUntil)
        models.setModel("another-model"); assertNull(desk.pausedUntil)
    }
    @Test fun `the limit of the day is never passed`() {
        connected(); models.limit(Limits(3, 1)); answers(Reply.Text("nonsense")); advise(); assertEquals(2, bench.asked.size) // the first and one repair
        assertTrue("could not be used" in bench.asked[1].first.user); assertEquals(3, models.used.all); advise(); assertEquals(2, bench.asked.size); assertTrue("3" in models.trouble!!.second)
        now += 86_400_000; graph.shell.follow(); assertEquals(0, models.used.all)
    }
    @Test fun `advice is applied, taken back and turned down`() {
        connected(); adviseWith { ask -> adviceOf(minutesFor(ask), ask.lines().last().let { (task, _) -> proposalOf("start", task) }) }; val model = models.advice(); assertEquals(1, bench.asked.size); assertEquals(2, model.cards.size)
        val card = model.cards.first { it.proposal.kind == ProposalKind.minutes }; val old = graph.tasks[card.proposal.task]!!; assertTrue(card.valid); assertTrue(model.accept(card.proposal))
        fun line() = graph.tasks[old.id]!!.plan.first { it.segmentId == card.proposal.entry.segmentId }
        assertEquals(17, line().minutes); assertEquals(1, model.cards.size); assertFalse(model.accept(card.proposal))
        undo(); assertEquals(old, graph.tasks[old.id]); assertEquals(2, model.cards.size)
        graph.tasks.updateTask(old.id) { t -> t.copy(plan = t.plan.map { it.copy(minutes = 33) }) }; assertFalse(model.cards.first { it.proposal.kind == ProposalKind.minutes }.valid); assertFalse(model.accept(card.proposal)); graph.tasks.restore(old)
        model.decline(card.proposal); assertEquals(1, model.cards.size); undo(); assertEquals(2, model.cards.size); model.decline(card.proposal)
        // What was turned down is said, and not taken again.
        model.ask(); work(); assertEquals(1, sent().getValue("declined").jsonArray.size); assertEquals(listOf(ProposalKind.start), model.cards.map { it.proposal.kind }); model.decline(model.cards.single().proposal); assertEquals(graph.texts("maestro.today"), models.row!!.text)
    }
    @Test fun `the other kinds write what they say`() {
        connected(); val teacher = graph.questions.all().size
        adviseWith { ask -> val outside = ask.getValue("outside").jsonArray.first().jsonObject.id(); val (task, line) = ask.lines().first { (_, l) -> "cleanBest" in l && l["tempoRule"] == null && "${l["target"]}" != "${l["cleanBest"]}" }
            val method = json.parseToJsonElement(ask.toString()).jsonObject.getValue("subjects").jsonArray.flatMap { it.jsonObject.getValue("methods").jsonArray }.map { "$it" }.first { it !in "${line["methods"]}" }
            adviceOf(proposalOf("method", task, line.id(), methods = method), proposalOf("tempo", task, line.id(), bpm = line.getValue("cleanBest").jsonPrimitive.content.substringBefore(' ').toInt()), proposalOf("add", line = outside, minutes = 10), proposalOf("ask", line = outside, text = "Which fingering is best here?")) }
        val model = models.advice(); fun of(kind: ProposalKind) = model.cards.first { it.proposal.kind == kind }
        val before = graph.tasks.on(bench.today).size
        // Two changes of one line: the first does not put the second out of date.
        val tempo = of(ProposalKind.tempo).proposal; model.accept(of(ProposalKind.method).proposal); assertTrue(of(ProposalKind.tempo).valid); model.accept(of(ProposalKind.tempo).proposal)
        graph.tasks[tempo.task]!!.plan.first { it.segmentId == tempo.entry.segmentId }.let { assertEquals(tempo.tempo!!.bpm, it.bpm); assertEquals(1, it.methods!!.size - tempo.entry.methods.orEmpty().size) }
        model.accept(of(ProposalKind.add).proposal); assertEquals(before + 1, graph.tasks.on(bench.today).size); undo(); assertEquals(before, graph.tasks.on(bench.today).size)
        model.accept(of(ProposalKind.ask).proposal, "Which one?"); assertEquals("Which one?", graph.questions.all().maxBy { it.id }.question); undo(); assertEquals(teacher, graph.questions.all().size)
    }
    @Test fun `the history is read, without notes unless allowed, and the analysis kept`() {
        connected(); bench.answerMaestro(); val piece = graph.library.active().first { it.title.startsWith("Ballade") }; val of = ReviewOf(item = piece.id); val model = models.review(of); model.ask(); work()
        assertEquals("The theme is cleaner.", model.result!!.going.single().text); assertTrue(model.result!!.going.single().name.startsWith(piece.title)); assertEquals(piece.id, model.result!!.going.single().item); assertEquals(listOf(piece.title), sent().getValue("materials").jsonArray.map { it.jsonObject.getValue("title").jsonPrimitive.content }); assertFalse("\"notes\"" in bench.asked.last().first.user)
        model.ask(); work(); assertEquals(1, bench.asked.size); assertNotNull(model.unchanged)
        models.review(models.month).ask(); work(); assertTrue(sent().getValue("materials").jsonArray.size > 1); assertTrue(bench.asked.last().first.user.length <= MOST_SENT)
        models.review(ReviewOf(from = "1990-01-01", to = "1990-01-02")).ask(); work(); assertEquals(2, bench.asked.size); assertEquals(graph.texts("maestro.fail.nothing"), models.trouble!!.second)
    }
    @Test fun `the analysis of the last days is still there the day after`() {
        connected(); bench.answerMaestro(); models.review(models.month).ask(); work(); assertNotNull(models.review(models.month).result); now += 86_400_000; assertNotNull(models.review(models.month).result)
    }
    @Test fun `a question of the analysis goes to the teacher, once`() {
        connected(); bench.answerMaestro(); val piece = graph.library.active().first { it.title.startsWith("Ballade") }; val model = models.review(ReviewOf(item = piece.id)); model.ask(); work(); val before = graph.questions.all().size
        val q = model.result!!.questions.single(); model.save(q, " ${q.text} "); assertEquals(0, model.result!!.questions.size); graph.questions.all().maxBy { it.id }.let { assertEquals(piece.id, it.itemId); assertEquals(q.text, it.question) }
        undo(); assertEquals(before, graph.questions.all().size); assertEquals(1, model.result!!.questions.size); model.save(q, q.text)
        // The line has a question waiting now: it is said, and another one on it is not taken.
        model.ask(); work(); assertTrue(""""asked":true""" in bench.asked.last().first.user); assertEquals(0, model.result!!.questions.size)
        graph.profiles.update { it.show(Feature.lessons, false) }; model.ask(); work(); assertNull(sent()["teacher"]); assertEquals(0, model.result!!.questions.size)
    }
    @Test fun `what to study first follows the programme of a performance`() {
        connected(); bench.answerMaestro(); val studied = graph.library.active().first { it.title.startsWith("Ballade") }; val fresh = graph.library.saveItem(studied.copy(id = 0, title = "Never opened"), emptyList())
        val id = graph.performances.save(PerformanceEvent(name = "Secret recital", kind = PerformanceKind.concert, date = shiftDay(bench.today, 20), venue = "Hidden hall", createdAt = 1), listOf(studied.id, fresh)).id
        val model = models.review(ReviewOf(event = id)); model.ask(); work(); assertNotNull(model.result); assertEquals("concert in 20 days", sent().getValue("performance").jsonPrimitive.content); assertEquals(setOf(studied.title, "Never opened"), sent().getValue("materials").jsonArray.map { it.jsonObject.getValue("title").jsonPrimitive.content }.toSet())
        listOf("Secret recital", "Hidden hall").forEach { assertFalse(it in bench.asked.last().first.user, it) }
        val asked = bench.asked.size; graph.profiles.update { it.show(Feature.performances, false) }; model.ask(); work(); assertEquals(asked, bench.asked.size)
    }
    @Test fun `what is said about today is sent, and a task can be put off`() {
        connected(); adviseWith { adviceOf() }; assertNull(sent()["wish"]); val model = models.advice()
        bench.reply = { ask -> val r = json.parseToJsonElement(ask.user).jsonObject; adviceOf(proposalOf("later", r.lines().first().first)) }; model.ask(" Only 30 minutes "); work(); assertEquals("Only 30 minutes", sent().getValue("wish").jsonPrimitive.content); assertEquals("Only 30 minutes", model.wish)
        val later = model.cards.single().proposal; assertEquals(ProposalKind.later, later.kind); val task = graph.tasks[later.task]!!; assertTrue(model.accept(later)); assertEquals(shiftDay(bench.today, 1), graph.tasks[task.id]!!.date); assertEquals(0, model.cards.size); undo(); assertEquals(task, graph.tasks[task.id])
        // Not turned down for two weeks: it was a matter of today.
        model.decline(later); assertEquals(0, model.cards.size); model.ask(); work(); assertNull(sent()["declined"])
    }
    @Test fun `what the musician says of themselves goes with every question`() {
        connected(); bench.answerMaestro(); assertTrue(models.tellAbout("  Piano, sixth year ")); models.advice(); work(); models.review(models.month).ask(); work(); models.compose(null).ask("A new piece"); work()
        assertEquals(3, bench.asked.size); bench.asked.forEach { (ask) -> assertEquals("Piano, sixth year", json.parseToJsonElement(ask.user).jsonObject.getValue("musician").jsonPrimitive.content) }; assertFalse("sixth year" in graph.backup.export())
    }
    @Test fun `a session told in words fills in the log, and leaves the rest to be said`() {
        connected(); bench.answerMaestro(); val task = graph.tasks.on(bench.today).first { t -> !t.done && t.itemId != null && t.plan.count { it.segmentId != null } > 1 }; val form = graph.practiceModels.logTask(task.id)!!; val before = form.marks
        models.tell("First at 61, stiff hands", LogFacts(task.title, form.sections, form.options.methods, form.options.tempo)); work(); val told = models.told!!; form.fill(told.marks, told.minutes, told.notes, told.next); models.taken(); assertNull(models.told)
        val first = form.marks.first { it.segmentId == form.sections[0].first }; assertEquals(61, first.bpm); assertNotNull(first.noteVal); assertEquals(2, first.relaxation); assertNull(first.confidence); assertEquals(before.filter { it.segmentId != first.segmentId }, form.marks.filter { it.segmentId != first.segmentId })
        assertEquals("Only once", form.draft.value.notes); assertEquals(20 * 60_000L, form.draft.value.durationMs); assertTrue(form.errors.isNotEmpty()) // the confidence was not said: the form asks for it
        form.fill(emptyList(), null, "And again", ""); assertEquals("Only once\nAnd again", form.draft.value.notes); assertEquals(20 * 60_000L, form.draft.value.durationMs)
    }
    @Test fun `a score fills in what is empty, and nothing else of the journal goes with it`() {
        connected(); val form = graph.libraryModels.itemForm(0, LibraryKind.piece)!!; val page = byteArrayOf(1); fun ask() { models.read(listOf(page), ScoreFacts(form.draft.title, form.draft.composer, form.sections, form.techniques.map { it.id to it.name })); work() }
        bench.reply = { Reply.Text("""{"systems":[{"page":1,"first":1,"last":30}],"type":"study","title":"Étude","composer":"Chopin","catalogue":"Op. 10","bpm":176,"note":"quarter","techniques":[],"sections":[{"id":"","label":"A","from":1,"to":16},{"id":"","label":"B","from":17,"to":30}],"doubts":""}""") }
        ask(); assertEquals(listOf(page), bench.asked.last().first.images); assertEquals(setOf("language", "pages", "sections", "techniques"), sent().keys); models.score!!.let { form.fill(it.item, it.parts) }; models.taken(); assertNull(models.score)
        assertEquals("Étude", form.draft.title); assertEquals(LibraryKind.study, form.draft.kind); assertEquals(176, form.draft.targetBpm); assertEquals(listOf(1 to 16, 17 to 30), form.sections.map { it.barStart to it.barEnd }); assertTrue(form.errors.isEmpty()); assertTrue(form.save())
        // What is there stays, sections that had no bars get them, and a new one takes its place among them.
        val again = graph.libraryModels.itemForm(form.savedId!!, LibraryKind.study)!!; again.updateSection(1, again.sections[1].copy(barStart = null, barEnd = null)); val ids = again.sections.map { it.id }
        again.fill(LibraryItem(subjectId = 0, kind = LibraryKind.piece, title = "Other", composer = "Nobody", targetBpm = 60, noteVal = NoteVal.half, createdAt = 0), listOf(0 to Segment(label = "x", position = 0, barStart = 2, barEnd = 3), 1 to Segment(label = "y", position = 0, barStart = 20, barEnd = 30), null to Segment(label = "Bridge", position = 0, barStart = 17, barEnd = 19)))
        assertEquals("Étude", again.draft.title); assertEquals("Chopin", again.draft.composer); assertEquals(176, again.draft.targetBpm); assertEquals(LibraryKind.study, again.draft.kind); assertEquals(listOf("A", "Bridge", "B"), again.sections.map { it.label }); assertEquals(listOf(1, 17, 20), again.sections.map { it.barStart }); assertEquals(listOf(ids[0], 0, ids[1]), again.sections.map { it.id })
    }
    @Test fun `a model that reads no images leaves the connection as it was`() {
        connected(); val before = models.stand; bench.reply = { Reply.Failed(Failure.refused, status = 400) }; models.read(listOf(ByteArray(1)), ScoreFacts("", null, emptyList(), emptyList())); work()
        assertEquals(graph.texts("maestro.fail.blind"), models.trouble!!.second); assertEquals(before, models.stand); models.compose(null).ask("Words"); work(); assertEquals(Stand.refused, models.stand)
    }
    @Test fun `a tempo that has stopped is told without asking anyone`() {
        connected(); val item = graph.library.active().first { it.title.startsWith("Ballade") }; val id = graph.tasks.createTask(Task(date = bench.today, subjectId = item.subjectId, linkType = TaskLinkType.item, itemId = item.id, title = "Whole", plan = listOf(SegmentEntry(bpm = 200, noteVal = NoteVal.quarter)))); val task = graph.tasks[id]!!
        fun play(bpm: Int) = graph.log.logSession(SessionTarget(subjectId = item.subjectId, linkType = TaskLinkType.item, itemId = item.id, title = item.title), SessionInput(bench.today, listOf(SegmentMark(bpm = bpm, noteVal = NoteVal.quarter, confidence = 4, relaxation = 4)), "", null, null, emptyList(), null, null)).also { now += 1000 }
        play(180); repeat(4) { play(170) }; assertNull(models.stopped(task)); play(180); assertTrue("5" in models.stopped(task)!!); assertEquals(0, bench.asked.size)
        play(181); assertNull(models.stopped(task)); repeat(5) { play(181) }; assertNotNull(models.stopped(task)); graph.tasks.updateTask(id) { it.copy(plan = listOf(SegmentEntry(bpm = 180, noteVal = NoteVal.quarter))) }; assertNull(models.stopped(graph.tasks[id]!!)) // the target was reached
    }
    @Test fun `the same question is not asked twice`() {
        connected(); adviseWith { adviceOf() }; assertTrue(graph.texts("maestro.nothing") in models.row!!.text); val model = models.advice(); model.ask(); work(); assertEquals(1, bench.asked.size); assertNotNull(model.unchanged)
        // About one task: its own question, unless today's advice already speaks of it.
        val task = graph.tasks.on(bench.today).first { models.advises(it) }; models.advice(task); work(); assertEquals(2, bench.asked.size); assertEquals("task", sent()["scope"]!!.jsonPrimitive.content); assertEquals(1, sent()["tasks"]!!.jsonArray.size)
        now += 86_400_000; desk.follow(); assertNull(desk.advice(null)); assertNull(desk.advice(task.id))
    }
    @Test fun `an answer about a journal that was replaced is thrown away`() {
        connected(); bench.reply = { graph.settingsModels.import(fixture()); adviceOf() }; advise(); assertNull(desk.advice(null)); assertEquals(Stand.works, models.stand)
        bench.reply = { now += 86_400_000; adviceOf() }; advise(); assertNull(desk.advice(null))
        graph.settingsModels.wipe(); graph.backup.import(fixture()); graph.profiles.update { it.show(Feature.maestro, true) }; assertEquals(Stand.connect, models.stand); assertNull(models.keyEnd); assertFalse(models.consent); assertEquals(0, models.used.all)
    }

    // ---------- Homework ----------

    private fun give(text: String, about: List<Picked> = emptyList()): Int { val lesson = graph.lessons.ensureLesson(subject, null, bench.today); return graph.lessons.addAssignment(lesson, text, about) }
    private val subject get() = graph.library.active().first().subjectId
    private fun planOf(ask: JsonObject, id: String, days: Int = 2) = ask.getValue("days").jsonArray.map { it.jsonObject }.filter { it["off"] == null }.take(days).joinToString { "${it["date"]}" }.let { """{"homework":"$id","material":"m1","sections":[],"why":"Daily","bpm":96,"note":"quarter","minutes":10,"methods":[],"days":[$it]}""" }

    @Test fun `homework becomes tasks, and comes back`() {
        connected(); graph.lessons.homeworkToPlan().forEach { graph.lessons.ignoreAssignment(it.id, true) }; val item = graph.library.active().first(); val id = give("${item.title} at 96, daily"); assertTrue(models.canPropose)
        bench.reply = { ask -> Reply.Text("""{"plans":[${planOf(json.parseToJsonElement(ask.user).jsonObject, "h1")}]}""") }; models.propose(); work()
        val homework = graph.lessons.homeworkToPlan().single { it.id == id }; val plan = assertNotNull(models.planFor(homework)); assertFalse(models.canPropose); assertTrue(models.countOf(plan) > 0); val before = graph.tasks.between("0000", "9999").map { it.id }.toSet()
        models.create(plan); val made = graph.tasks.between("0000", "9999").filter { it.id !in before }; assertEquals(models.countOf(plan), made.size); assertTrue(made.all { it.executionNotes == homework.text && it.plan.sumOf { e -> e.minutes ?: 0 } == 10 && it.plan.all { e -> e.bpm == 96 } })
        assertTrue(graph.lessons.homeworkToPlan().none { it.id == id }); assertNull(models.planFor(homework)); undo(); assertEquals(before, graph.tasks.between("0000", "9999").map { it.id }.toSet()); assertNotNull(models.planFor(graph.lessons.homeworkToPlan().single { it.id == id }))
        models.refuse(plan); assertNull(models.planFor(homework)); assertTrue(models.canPropose); models.setByItself(Automation.homework, true); desk.follow(); assertNull(desk.waiting)
    }

    // ---------- By itself ----------

    @Test fun `nothing is asked by itself unless all of it is so`() {
        connected(); desk.follow(); assertNull(desk.waiting); models.setByItself(Automation.today, true); fun starts(): Boolean { desk.follow(); return (desk.waiting?.byItself == true).also { desk.cancel() } }
        graph.profiles.update { it.show(Feature.maestro, false) }; assertFalse(starts()); graph.profiles.update { it.show(Feature.maestro, true) }
        models.limit(Limits(10, 0)); assertFalse(starts()); models.limit(Limits()); models.agree(false); assertFalse(starts()); models.agree(true)
        models.test(); desk.follow(); assertFalse(desk.waiting!!.byItself); answers(Reply.Failed(Failure.quota, now + 60_000)); work(); assertFalse(starts()); now += 61_000
        val open = graph.tasks.on(bench.today).filter { !it.done }; graph.tasks.setSkipped(open.map { it.id }, true); assertFalse(starts()); graph.tasks.setSkipped(open.map { it.id }, false)
        assertTrue(starts()); assertFalse(starts()) // once a day, even when given up
    }
    @Test fun `without a network it tries once more, after a refusal never`() {
        connected(); models.setByItself(Automation.today, true); answers(Reply.Failed(Failure.offline)); desk.follow(); work(); assertNull(models.trouble); assertEquals(1, bench.asked.size); desk.follow(); assertNull(desk.waiting)
        now += 15 * 60_000; desk.follow(); assertNotNull(desk.waiting); work(); assertEquals(2, bench.asked.size); now += 60 * 60_000; desk.follow(); assertNull(desk.waiting)
        now += 86_400_000; graph.tasks.on(shiftDay(bench.today, -1)).first { it.itemId != null && !it.done }.let { graph.tasks.moveTasks(listOf(it.id), bench.today) }; answers(Reply.Failed(Failure.key, status = 401)); desk.follow(); work(); assertEquals(3, bench.asked.size); assertEquals(Stand.key, models.stand); now += 60 * 60_000; desk.follow(); assertNull(desk.waiting)
    }
    @Test fun `homework given after the switch is proposed once`() {
        connected(); models.setByItself(Automation.homework, true); desk.follow(); assertNull(desk.waiting); now += 1000; give("Something new to play"); answers(Reply.Text("""{"plans":[]}""")); desk.follow(); work(); assertEquals(1, bench.asked.size)
        assertEquals(1, sent()["homework"]!!.jsonArray.size); desk.follow(); assertNull(desk.waiting); give("And another"); desk.follow(); assertNotNull(desk.waiting)
    }

    // ---------- What leaves the device ----------

    private fun texts(e: JsonElement): List<String> = when (e) { is JsonObject -> e.values.flatMap(::texts); is JsonArray -> e.flatMap(::texts); is JsonPrimitive -> listOf(e.content) }
    /** Writes a mark of its own in every text of the journal, so that each can be told in what is sent. */
    private fun marked(e: JsonElement, path: String = ""): JsonElement = when (e) {
        is JsonObject -> JsonObject(e.mapValues { (k, v) -> marked(v, if (k.toIntOrNull() == null) "$path.$k" else path) }); is JsonArray -> JsonArray(e.map { marked(it, path) })
        is JsonPrimitive -> if (e.isString && FREE.containsMatchIn(path)) JsonPrimitive("${e.content} <$path>") else e
    }
    private val FREE = Regex("(name|teacher|title|composer|catalog|notes|text|question|answer|nextFocus|label|venue|location|executionNotes|taskTitle|edition|reminderCustomTitle|maestroName|practiceModifiers|tags|reference)$")

    @Test fun `only what the consent lists is sent`() {
        val journal = json.parseToJsonElement(graph.backup.export()).jsonObject; val whole = marked(journal).jsonObject; val marks = texts(whole).mapNotNull { Regex("<(.+)>$").find(it)?.groupValues?.get(1) }.toSet(); assertTrue(marks.size > 15, "$marks")
        graph.backup.import(whole.toString()); connected(); val item = graph.library.active().first { it.kind.performable }; graph.lessons.homeworkToPlan(); give("${item.title} <given>", listOf(Picked(item.id)))
        answers(adviceOf()); fun found(): Set<String> { val all = bench.asked.map { it.first.user }.joinToString(" "); bench.asked.clear(); return Regex("<([.\\w]+)>").findAll(all).map { it.groupValues[1] }.toSet() }
        val always = Regex("^\\.data\\.(subjects\\.(name|practiceModifiers)|techniques\\.name|library\\.(title|composer|catalog)|segments\\.label|collections\\.name|tasks\\.title|sessions\\.marks\\.methods|tasks\\.plan\\.methods)$")
        advise(); found().let { all -> assertTrue(all.isNotEmpty()); assertEquals(emptyList(), all.filter { !always.matches(it) }) }
        models.sendNotes(true); models.advice().ask(); work(); val notes = Regex("notes|executionNotes|nextFocus|text|question|answer|given"); found().let { all -> assertTrue(all.any { notes.containsMatchIn(it) }, "$all"); assertEquals(emptyList(), all.filter { !always.matches(it) && !notes.containsMatchIn(it) }) }
        models.sendNotes(false); models.propose(); work(); found().let { all -> assertTrue("given" in all); assertEquals(emptyList(), all.filter { !always.matches(it) && it != "given" && it != ".data.assignments.text" }) }
        assertFalse(SECRET in graph.backup.export())
    }
    @Test fun `a request never grows past its limit`() {
        connected(); models.sendNotes(true); run { val item = graph.library.active().first { graph.library.sectionsOf(it.id).size > 1 }; val sections = graph.library.sectionsOf(item.id)
            repeat(60) { n -> graph.tasks.createTask(Task(date = bench.today, subjectId = item.subjectId, linkType = com.virtuoso.practicejournal.core.domain.TaskLinkType.item, itemId = item.id, title = "Task $n " + "long ".repeat(40), executionNotes = "note ".repeat(100), plan = com.virtuoso.practicejournal.core.domain.syncPlan(emptyList(), sections, item))) } }
        answers(adviceOf()); advise(); assertTrue(bench.asked.single().first.user.length <= MOST_SENT); assertTrue(models.advice().isCut)
        repeat(12) { give("Homework $it " + "words ".repeat(200)) }; answers(Reply.Text("""{"plans":[]}""")); models.propose(); work(); assertTrue(bench.asked.last().first.user.length <= MOST_SENT); assertEquals(8, sent()["homework"]!!.jsonArray.size)
    }
}
