package com.virtuoso.practicejournal.feature.maestro

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Holiday
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.PerformanceEvent
import com.virtuoso.practicejournal.core.domain.PerformanceKind
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.PoolType
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.StudyGroup
import com.virtuoso.practicejournal.core.domain.StudyPoolEntry
import com.virtuoso.practicejournal.core.domain.StudyRoutine
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.maestro.data.MOST_SENT
import com.virtuoso.practicejournal.feature.maestro.data.MaestroStore
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.Begin
import com.virtuoso.practicejournal.feature.maestro.domain.Call
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.Job
import com.virtuoso.practicejournal.feature.maestro.domain.Limits
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.domain.Used
import com.virtuoso.practicejournal.feature.maestro.domain.catalog
import com.virtuoso.practicejournal.feature.maestro.domain.isFree
import com.virtuoso.practicejournal.feature.maestro.domain.ranking
import com.virtuoso.practicejournal.feature.maestro.state.Stand
import com.virtuoso.practicejournal.feature.maestro.state.Trouble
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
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
private const val QUICK = "another-made-up-2b1c"
fun adviceOf(vararg proposals: String) = Reply.Text("""{"reading":"The theme has stopped growing.","proposals":[${proposals.joinToString()}]}""")
fun proposalOf(kind: String, task: String = "", line: String = "", methods: String = "", minutes: Int = 0, bpm: Int = 0, text: String = "") =
    """{"kind":"$kind","task":"$task","line":"$line","why":"Because","methods":[$methods],"minutes":$minutes,"bpm":$bpm,"text":"$text"}"""
/** A first section told, and one that is not there. */
private fun toldOn(r: JsonObject) = (r["sections"] as JsonArray).firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content.orEmpty().let { """{"marks":[{"section":"$it","bpm":61,"note":"none","minutes":0,"quality":0,"relaxation":2,"fromMemory":"unsaid","methods":["Invented"]},{"section":"s99","bpm":70}],"minutes":20,"notes":"Only once","next":""}""" }
/** Switches the part on and connects it, as the settings do. */
fun Bench.connectMaestro() { graph.profiles.update { it.show(Feature.maestro, true) }; graph.maestroModels.saveKey(Provider.google, SECRET); graph.maestroModels.main.agree(true)
    // One model for each thing: the spares have their own test.
    graph.maestroModels.spare.choose(null); graph.maestroModels.quickSpare.choose(null) }

/** A provider with something to say about whatever it is asked: a proposal of each kind on the first lines, two days for each homework. It begins where it likes, warm-up or not. */
fun Bench.answerMaestro() { graph.maestroModels.behave { copy(begin = Begin.model) }; reply = { ask ->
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
    private fun connected() { bench.connectMaestro(); bench.reply = { Reply.Text("""{"ok":true}""") }; models.main.test(); work(); bench.asked.clear(); assertEquals(Stand.works, models.stand) }
    private fun sent(i: Int = bench.asked.lastIndex) = json.parseToJsonElement(bench.asked[i].first.user).jsonObject
    private fun answers(vararg replies: Reply) { val left = replies.toMutableList(); bench.reply = { if (left.size > 1) left.removeAt(0) else left[0] } }
    private fun advise() { models.advice(); work() }
    private fun JsonObject.lines() = getValue("tasks").jsonArray.flatMap { t -> t.jsonObject.getValue("lines").jsonArray.map { t.jsonObject.getValue("id").jsonPrimitive.content to it.jsonObject } }
    private fun JsonObject.id() = getValue("id").jsonPrimitive.content
    /** Asks once to see what is there, and builds an answer from it. */
    private fun adviseWith(answer: (JsonObject) -> Reply) { bench.reply = { ask -> answer(json.parseToJsonElement(ask.user).jsonObject) }; advise() }
    private fun minutesFor(ask: JsonObject) = ask.lines().first { it.second["tempoRule"] == null }.let { (task, line) -> proposalOf("minutes", task, line.id(), minutes = 17) }

    @Test fun `the ranking is one order of models the app knows`() {
        Job.entries.forEach { job -> val all = ranking(job).map { it.provider to it.model }; assertTrue(all.isNotEmpty()); assertEquals(all.distinct(), all, "$job")
            all.forEach { (of, id) -> assertTrue(id in catalog(of).let { c -> (if (job.decides) c.decisions else c.models).map { it.id } }, "$job $of $id") }
            // Who pays nothing has something to be suggested for every job.
            assertTrue(all.any { (of, id) -> isFree(of, id) }, "$job") }
    }
    @Test fun `the suggestion follows the keys and what may be paid for`() {
        graph.profiles.update { it.show(Feature.maestro, true) }; assertTrue(models.main.suggested); assertNull(models.main.provider)
        models.saveKey(Provider.google, SECRET); assertEquals("gemini-flash-lite-latest", models.main.endpoint.model); models.agree(models.main.endpoint); assertTrue(models.main.ready)
        // A second key: what costs nothing on it until paying is allowed, and nothing moves before its terms are read.
        models.saveKey(Provider.openrouter, QUICK); assertEquals(Provider.google, models.main.provider); models.main.allowPaid(Provider.openrouter, true)
        assertEquals(Provider.google, models.main.provider); assertEquals("openai/gpt-6-luna", models.main.better!!.model); models.agree(models.main.better!!); assertEquals("openai/gpt-6-luna", models.main.endpoint.model); assertNull(models.main.better)
        // The spare is another model, of the other provider first; nothing is paid for unless allowed for it too.
        models.spare.suggest(); assertEquals("gemini-flash-lite-latest", models.spare.endpoint.model)
        models.main.choose(Provider.openrouter); assertEquals(10, models.main.offered.size); models.main.allowPaid(Provider.openrouter, false); assertEquals(listOf("~z-ai/glm-latest:free"), models.main.offered)
        assertTrue(models.main.setModel("openai/gpt-6.1-terra")) // any name may still be typed
        // Pages go to Helium: on OpenRouter once paying is allowed there, else the free one of Google.
        models.scores.allowPaid(Provider.openrouter, true); assertEquals(Provider.openrouter to "google/gemini-helium", models.scores.endpoint.let { it.provider to it.model }); models.scores.allowPaid(Provider.openrouter, false)
        // The pages start on the app's choice too, and "as for texts" is kept once chosen.
        assertEquals("gemini-helium", models.scores.endpoint.model); models.scores.choose(null); assertFalse(models.scores.suggested); assertNull(MaestroStore(bench.maestroStorage, bench.safe).score.provider)
    }
    @Test fun `past the warning line nothing is sent without a yes`() {
        connected(); models.main.allowPaid(Provider.google, true); models.main.setModel("gemini-3.1-pro-preview"); models.limitSpend(1)
        answers(Reply.Text("{}", Used(100_000, 50_000))); models.main.test(); work(); assertEquals(1, bench.asked.size); assertNull(desk.costly)
        assertEquals(0.8, models.spent, 1e-9); assertFalse(models.nearCap) // 100,000 in at $2 and 50,000 out at $12 a million
        fun asking(go: Boolean) = runBlocking { models.main.test(); val job = launch { desk.work() }; yield(); val costly = assertNotNull(desk.costly); assertFalse(costly.over); costly.answer(go); job.join() }
        asking(false); assertEquals(1, bench.asked.size); assertNull(desk.costly); assertNull(desk.waiting); assertNull(models.trouble)
        answers(Reply.Text("{}", Used(usd = 0.3))); asking(true); assertEquals(2, bench.asked.size); assertEquals(1.1, models.spent, 1e-9); assertTrue(models.nearCap)
        // What is free asks nothing.
        models.main.allowPaid(Provider.google, false); models.main.setModel("gemini-flash-lite-latest"); models.main.test(); work(); assertEquals(3, bench.asked.size)
    }
    @Test fun `it starts off, and nothing of it shows`() {
        assertFalse(models.shown); assertNull(models.row); assertFalse(models.canPropose); desk.ask(Work(Work.Kind.test)); assertNull(desk.waiting); work(); desk.follow(); assertEquals(0, bench.asked.size)
        graph.profiles.update { it.show(Feature.maestro, true) }; assertNull(graph.profiles.profile!!.hiddenFeatures); assertEquals(listOf(Feature.maestro), graph.profiles.profile!!.shownFeatures)
        assertTrue(models.row!!.leads)
        graph.profiles.update { it.show(Feature.maestro, false) }; assertNull(graph.profiles.profile!!.shownFeatures)
        assertTrue(models.rename("  Il mio\n maestro ")); assertEquals("Il mio maestro", models.name); models.rename(" "); assertEquals("Maestro AI", models.name); assertNull(graph.profiles.profile!!.maestroName)
    }
    @Test fun `the connection says what the last request found`() {
        graph.profiles.update { it.show(Feature.maestro, true) }; assertEquals(Stand.connect, models.stand); assertFalse(models.saveKey(Provider.google, "no good")); assertTrue(models.saveKey(Provider.google, " $SECRET ")); assertEquals("4f2a", models.keyEnd(Provider.google))
        assertEquals(Stand.connect, models.stand); models.main.test(); work(); assertEquals(0, bench.asked.size) // no consent, nothing sent
        models.main.agree(true); assertEquals(Stand.untested, models.stand); assertEquals(graph.texts("maestro.today"), models.row!!.text) // the first thing asked for is the test
        fun after(reply: Reply): Stand { answers(reply); models.main.test(); work(); return models.stand }
        assertEquals(Stand.works, after(Reply.Text("{}"))); assertEquals(SECRET, bench.asked.single().second); assertEquals(1, models.used.all)
        assertEquals(Stand.key, after(Reply.Failed(Failure.key, status = 401))); assertTrue(models.row!!.leads); assertTrue("wait a minute" in models.trouble!!.second)
        assertEquals(Stand.refused, after(Reply.Failed(Failure.refused, status = 404))); assertEquals(Stand.works, after(Reply.Failed(Failure.cut)))
        assertEquals(5 - 1, models.used.all); assertEquals(Stand.offline, after(Reply.Failed(Failure.offline, sent = false))); assertEquals(4, models.used.all) // it never left the phone
        // With a spare, a quota of the first stops nothing.
        models.spare.choose(null)
        assertEquals(Stand.quota, after(Reply.Failed(Failure.quota, now + 60_000))); assertFalse(models.row!!.enabled); val before = bench.asked.size; models.main.test(); work(); assertEquals(before, bench.asked.size)
        now += 61_000; graph.shell.follow(); assertEquals(Stand.works, models.stand); assertEquals(Stand.quota, after(Reply.Failed(Failure.quota))); assertTrue(models.row!!.enabled); assertEquals(Stand.works, after(Reply.Text("{}")))
        // Another provider has its own key and agreement; each is found again on coming back.
        models.main.choose(Provider.openrouter); assertEquals(Stand.connect, models.stand); assertNull(models.keyEnd(Provider.openrouter)); assertFalse(models.main.consent); models.main.choose(Provider.google); assertTrue(models.main.ready)
        // So does the same machine without encryption, or behind another port.
        models.main.choose(Provider.other); models.main.setModel("m"); models.setAddress("https://10.0.0.5/v1"); models.saveKey(Provider.other, SECRET); models.main.agree(true); assertEquals("4f2a", models.keyEnd(Provider.other))
        listOf("http://10.0.0.5/v1", "https://10.0.0.5:8443/v1").forEach { models.setAddress(it); assertNull(models.keyEnd(Provider.other), it); assertFalse(models.main.consent, it) }
        models.setAddress("https://10.0.0.5/v2"); assertEquals("4f2a", models.keyEnd(Provider.other)); assertTrue(models.main.consent)
        models.main.choose(Provider.google); bench.opens = false; val used = models.used.all; models.main.test(); work(); assertEquals(Stand.connect, models.stand); assertNull(models.keyEnd(Provider.google)); assertEquals(used, models.used.all)
    }
    @Test fun `the spares the app picks are free and stand in from the start`() {
        connected(); models.spare.suggest(); models.spare.allowPaid(Provider.google, true); assertEquals(emptyList(), models.spare.payable); assertEquals("gemini-3.8-flash", models.spare.endpoint.model)
        answers(Reply.Failed(Failure.offline), adviceOf()); advise(); assertEquals(2, bench.asked.size); assertNull(models.trouble); assertEquals("gemini-3.8-flash", desk.advice(null)!!.model)
        // A key that is refused would be refused again.
        bench.asked.clear(); answers(Reply.Failed(Failure.key, status = 401), adviceOf()); models.compose(null).ask("Words"); work(); assertEquals(1, bench.asked.size); assertNotNull(models.trouble); assertEquals(Stand.key, models.stand)
    }
    @Test fun `the spare for decisions answers when the first does not`() {
        connected(); models.saveKey(Provider.openrouter, QUICK); models.quick.choose(Provider.openrouter); models.quick.setModel("a/b"); models.quick.agree(true); models.quickSpare.suggest(); assertEquals("gemini-decision-2", models.quickSpare.endpoint.model); assertTrue(models.quickSpare.ready)
        bench.reply = { ask -> if (bench.asked.last().second == QUICK) Reply.Failed(Failure.offline) else Reply.Text(ask.schema.entries.joinToString(",", "{", "}") { (id, q) -> val yes = q.jsonObject.getValue("criteria").jsonObject.entries.find { "Ballade" in it.value.jsonPrimitive.content }?.key ?: "none"; """"$id":{"type":"choice","probabilities":{"$yes":0.98}}""" }) }
        models.recognize("la ballata", ballade.subjectId); work(); assertEquals(ballade.id, models.recognized("la ballata").single().item); assertEquals(QUICK, bench.asked.first().second); assertEquals(SECRET, bench.asked[1].second)
    }
    @Test fun `a score has its model, and the spare one takes over from the one that fails`() {
        connected(); models.saveKey(Provider.openrouter, QUICK); models.spare.choose(Provider.openrouter); models.spare.setModel("spare/one"); assertEquals(Stand.connect, models.spare.stand)
        models.spare.agree(true); assertTrue(models.spare.ready); models.spare.test(); work(); assertEquals(QUICK, bench.asked.single().second); assertEquals(Stand.works, models.spare.stand); bench.asked.clear()
        // A quota that ends at the first: the spare answers, now and while the first is paused.
        bench.reply = { if (bench.asked.last().second == SECRET) Reply.Failed(Failure.quota, now + 3_600_000) else adviceOf() }
        advise(); assertEquals(listOf(SECRET, QUICK), bench.asked.map { it.second }); assertNull(models.trouble); assertEquals("spare/one", desk.advice(null)!!.model); assertEquals(Stand.works, models.stand); assertNull(desk.pausedUntil)
        now += 86_400_000; graph.shell.follow(); now -= 86_400_000; graph.shell.follow(); bench.asked.clear()
        // A test is of the one tested alone, and without a spare the trouble is told.
        models.spare.choose(null); models.main.setModel("another"); bench.reply = { Reply.Failed(Failure.offline) }; models.main.test(); work(); assertEquals(1, bench.asked.size); assertNotNull(models.trouble)
        // The pages go to the model for scores, once there is one.
        bench.asked.clear(); models.scores.choose(Provider.openrouter); models.scores.setModel("sees/all"); models.scores.agree(true); bench.reply = { Reply.Failed(Failure.refused, status = 400) }
        desk.ask(Work(Work.Kind.score, score = ScoreFacts("", null, emptyList(), emptyList()), pages = listOf(byteArrayOf(1)))); work(); assertEquals(listOf(QUICK), bench.asked.map { it.second }); assertEquals(Trouble.blind, desk.trouble!!.second)
    }
    @Test fun `what a version before this one kept is moved to its provider`() {
        val origin = "https://generativelanguage.googleapis.com:-1"; val router = "https://openrouter.ai:-1"; val kept = bench.maestroStorage
        graph.profiles.update { it.show(Feature.maestro, true) }; models.saveKey(Provider.google, SECRET); models.saveKey(Provider.openrouter, QUICK)
        // As 0.10.3 wrote them: one key and one agreement for each way.
        kept["key"] = kept["google.key"]; kept["google.key"] = null; kept["quick.key"] = kept["openrouter.key"]; kept["openrouter.key"] = null
        kept["agreed"] = "\"2 google $origin\""; kept["quick.agreed"] = "\"2 openrouter $router\""; kept["quick.endpoint"] = """{"provider":"openrouter","model":"a/b","decides":true}"""
        val store = MaestroStore(kept, bench.safe)
        assertEquals("4f2a", store.keyEnd(Provider.google)); assertEquals("2b1c", store.keyEnd(Provider.openrouter)); assertTrue(store.main.hasKey && store.quick.hasKey)
        assertFalse(store.main.ready || store.quick.ready) // more is sent now than was agreed to then
        assertTrue(listOf("key", "agreed", "quick.key", "quick.agreed").all { kept[it] == null })
        // One of a provider no longer offered is let go of.
        kept["endpoint"] = """{"provider":"anthropic","model":"claude"}"""; kept["key"] = """{"origin":"https://api.anthropic.com:-1","sealed":"x","end":"zzzz"}"""
        assertEquals(Provider.google, MaestroStore(kept, bench.safe).main.provider); assertNull(kept["key"])
        // The address of one's own server was part of the connection: it is found again, with its key and agreement.
        val own = "http://10.0.0.5:-1"; kept["address"] = null; kept["endpoint"] = """{"provider":"other","address":"http://10.0.0.5/v1","model":"m"}"""
        kept["key"] = """{"origin":"$own","sealed":"f2a4","end":"f2a4"}"""; kept["agreed"] = "\"2 other $own\""
        MaestroStore(kept, bench.safe).let { assertEquals("http://10.0.0.5/v1", it.address); assertEquals("f2a4", it.keyEnd(Provider.other)); assertTrue(it.main.hasKey) }
    }
    @Test fun `an answer is waited for as chosen, and who stops waiting is told`() {
        connected(); models.waitFor(5); assertEquals(30, models.limits.wait); models.waitFor(90); answers(Reply.Failed(Failure.slow)); models.main.test(); work()
        assertEquals(90, bench.asked.last().first.seconds); assertEquals(Stand.offline, models.stand); assertEquals(graph.texts("maestro.fail.slow", "name" to "Maestro AI"), graph.feedback.toasts.last().text)
    }
    @Test fun `every model offered has its file and its words`() {
        models.ways.forEach { way -> way.providers.forEach { way.choose(it); assertTrue(way.endpoint.model.isEmpty() || way.endpoint.model in way.offered, "${way.job} $it"); way.offered.forEach { id -> assertTrue(way.aboutModel(id)!!.isNotEmpty()) }; way.aboutCatalog } }
        models.main.choose(Provider.google); assertEquals("gemini-flash-latest", models.main.endpoint.model); assertTrue("20 requests a day" in models.main.aboutModel(models.main.endpoint.model)!!)
        models.quick.choose(null); models.quick.choose(Provider.google); assertEquals("gemini-decision-2", models.quick.endpoint.model); assertNull(models.quick.lighter)
    }
    @Test fun `a pause for quota is of the model that refused, not of the next one`() {
        connected(); answers(Reply.Failed(Failure.quota, now + 3_600_000)); models.main.test(); work(); assertNotNull(desk.pausedUntil)
        models.main.setModel("another-model"); assertNull(desk.pausedUntil)
    }
    @Test fun `the limit of the day is never passed`() {
        connected(); models.limit(Limits(3, 1)); answers(Reply.Text("nonsense")); advise(); assertEquals(2, bench.asked.size) // the first and one repair
        assertTrue("could not be used" in bench.asked[1].first.user); assertEquals(3, models.used.all); advise(); assertEquals(2, bench.asked.size); assertTrue("3" in models.trouble!!.second)
        now += 86_400_000; graph.shell.follow(); assertEquals(0, models.used.all)
    }
    @Test fun `advice is applied, taken back and turned down`() {
        connected(); models.behave { copy(begin = Begin.model) }; adviseWith { ask -> adviceOf(minutesFor(ask), ask.lines().last().let { (task, _) -> proposalOf("start", task) }) }; val model = models.advice(); assertEquals(1, bench.asked.size); assertEquals(2, model.cards.size)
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
        models.review(models.recent).ask(); work(); assertTrue(sent().getValue("materials").jsonArray.size > 1); assertTrue(bench.asked.last().first.user.length <= MOST_SENT)
        models.review(ReviewOf(from = "1990-01-01", to = "1990-01-02")).ask(); work(); assertEquals(2, bench.asked.size); assertEquals(graph.texts("maestro.fail.nothing"), models.trouble!!.second)
    }
    @Test fun `the analysis of the last days is still there the day after`() {
        connected(); bench.answerMaestro(); models.review(models.recent).ask(); work(); assertNotNull(models.review(models.recent).result); now += 86_400_000; assertNotNull(models.review(models.recent).result)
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
    private fun JsonObject.row(name: String) = getValue("plan").jsonObject.let { p -> listOf(p.getValue("all")) + p.getValue("weekdays").jsonArray + p.getValue("tasks").jsonArray }.map { it.jsonObject }.first { it.getValue("name").jsonPrimitive.content == name }
    private fun JsonObject.count(of: String) = get(of)?.jsonPrimitive?.content?.toInt() ?: 0
    @Test fun `a routine is measured by what was planned, done and skipped, and its changes start from a text`() {
        connected(); bench.reply = { Reply.Text("""{"reading":"Saturdays are left out.","next":[{"line":"","text":"Take Saturday out."}]}""") }
        val event = PerformanceEvent(name = "Secret recital", kind = PerformanceKind.concert, date = shiftDay(bench.today, 20), createdAt = 1); val subject = graph.subjects.active().first().id; val piece = graph.library.saveItem(graph.library.ofSubject(subject).first().copy(id = 0, title = "Only here"), emptyList())
        val on = graph.performances.save(event, listOf(piece)).id; val days = (1..3).map { shiftDay(bench.today, -it) }
        val id = bench.journal.studyRoutines.add(StudyRoutine(name = event.name, subjectId = subject, groups = listOf(StudyGroup("g", event.name, listOf(StudyPoolEntry(PoolType.item, piece)), eventId = on)), matrix = mapOf("6" to mapOf("g" to 2)), weeksAhead = 1, repetitionCap = 7, startDate = days.last()))
        graph.profiles.update { it.copy(countedHolidays = Holiday.entries) }
        fun task(date: String, done: Boolean = false, skipped: Boolean? = null) = bench.journal.tasks.add(Task(date = date, subjectId = subject, title = event.name, plan = listOf(SegmentEntry(minutes = 10)), studyRoutineId = id, done = done, skipped = skipped))
        task(days[0]); task(days[1], done = true).let { t -> graph.sessions.between(null, null).last().let { s -> bench.journal.sessions.add(s.copy(id = 0, date = days[1], taskId = t, itemId = null, marks = emptyList(), notes = null, snapshot = s.snapshot!!.copy(taskTitle = event.name, itemTitle = null))) } }; task(days[2], skipped = true); task(shiftDay(bench.today, 1))
        val model = models.review(ReviewOf(routine = id)); model.ask(); work(); val all = sent().row("all"); assertEquals(listOf(3, 1, 2, 30), listOf("planned", "done", "skipped", "minutes").map { all.count(it) }); assertEquals(3, sent().row("Concert").count("planned"))
        val group = sent().getValue("routine").jsonArray.single().jsonObject; assertEquals("Concert", group.getValue("name").jsonPrimitive.content); assertEquals(listOf("Only here"), group.getValue("materials").jsonArray.map { it.jsonPrimitive.content }); assertEquals(2, group.getValue("weekdays").jsonObject.count("saturday"))
        assertEquals(listOf("Concert"), sent().getValue("materials").jsonArray.map { it.jsonObject.getValue("title").jsonPrimitive.content }); assertFalse(event.name in bench.asked.last().first.user); assertEquals(graph.texts("maestro.review.changeText", "name" to "Concert", "text" to "Take Saturday out."), model.wordsOf(model.result!!.next.single()))
        // Called otherwise since, its old name stays in the routine and still does not leave.
        bench.journal.performances.update(on) { it.copy(name = "New name") }; models.review(models.recent).ask(); work(); assertFalse(event.name in bench.asked.last().first.user); models.tellAbout("Changed"); model.ask(); work(); assertFalse(event.name in bench.asked.last().first.user); assertEquals("Concert", sent().getValue("routine").jsonArray.single().jsonObject.getValue("name").jsonPrimitive.content)
        // The day of a performance asks for nothing.
        graph.performances.save(event.copy(id = 0, name = "Past", date = days[0]), emptyList()); model.ask(); work(); assertEquals(1, sent().row("all").count("skipped"))
        val asked = bench.asked.size; graph.routines.removeRoutine(id); model.ask(); work(); assertEquals(asked, bench.asked.size)
    }
    @Test fun `the name of a performance leaves with nothing, also where an old routine has it`() {
        connected(); val name = "Secret recital"; val subject = graph.subjects.active().first().id; val task = graph.tasks.on(bench.today).first { models.advises(it) }; bench.journal.tasks.update(task.id) { it.copy(title = name) }
        val on = graph.performances.save(PerformanceEvent(name = "Since renamed", kind = PerformanceKind.concert, date = shiftDay(bench.today, 20), createdAt = 1), emptyList()).id
        val id = bench.journal.studyRoutines.add(StudyRoutine(name = name, subjectId = subject, groups = listOf(StudyGroup("g", name, eventId = on), StudyGroup("h", "Slow part", eventId = on)), weeksAhead = 1, repetitionCap = 1, startDate = bench.today))
        fun JsonObject.mine() = getValue("routines").jsonArray.map { it.jsonObject }.single { r -> r.getValue("groups").jsonArray.size == 2 && r.getValue("name").jsonPrimitive.content in setOf("Concert", name) }
        fun JsonObject.names() = getValue("groups").jsonArray.map { it.jsonObject.getValue("name").jsonPrimitive.content }
        models.advice(task); work(); models.tell("Well", LogFacts(name, emptyList(), emptyList(), true)); work()
        bench.reply = { ask -> if (ask.turns.isEmpty()) Reply.Calls(JsonPrimitive("said"), listOf(Call("1", "tasks", JsonObject(emptyMap())))) else Reply.Text("""{"reading":"Well.","suggestions":[]}""") }
        models.goOnline(true); models.compose(null, true).ask("How is it going?"); work(); assertTrue("\"Concert\"" in bench.asked.last().first.turns.single().found.single().second)
        // The name comes back as it was sent: the routine keeps its own.
        bench.reply = { ask -> val r = json.parseToJsonElement(ask.user).jsonObject.mine(); Reply.Text("""{"reading":"","suggestions":[{"kind":"change_routine","target":"${r.id()}","title":"Concert","weeks":9,"groups":[{"id":"${r.getValue("groups").jsonArray[1].jsonObject.id()}","name":"Concert 2","weekdays":[2],"perDay":1}]}]}""") }
        val model = models.compose(null); model.ask("More weeks"); work(); assertEquals(listOf("Concert", "Concert 2"), sent().mine().names()); val changed = model.cards.single().suggestion.routine!!; assertEquals(listOf(name, name, "Slow part"), listOf(changed.name) + changed.groups.map { it.name }); assertEquals(9, changed.weeksAhead); assertEquals(id, changed.id)
        assertEquals(6, bench.asked.size); bench.asked.forEach { (ask) -> assertFalse(name in "${ask.user}${ask.turns.map { it.found }}") }
        // Who writes a name has it understood.
        model.ask("Another day for the slow part"); work(); assertEquals(listOf("Concert", "Slow part"), sent().mine().names())
    }
    @Test fun `the last days are as many as chosen, with what was skipped unless left out`() {
        connected(); bench.answerMaestro(); assertEquals(ReviewOf(days = 30, skipped = true), models.recent); models.review(models.recent).ask(); work(); assertNotNull(sent()["plan"])
        models.readDays(0); assertEquals(1, models.recent.days); models.readDays(60); models.readSkipped(false); assertEquals(ReviewOf(days = 60), models.recent); models.review(models.recent).ask(); work(); assertNull(sent()["plan"])
        assertEquals(60, MaestroStore(bench.maestroStorage, bench.safe).window)
    }
    @Test fun `the button of Today is there all day, and reads the day once it is over`() {
        connected(); bench.answerMaestro(); assertNull(models.row!!.review); val open = graph.tasks.on(bench.today).filter { !it.done }
        graph.sessions.between(bench.today, bench.today).forEach { s -> bench.journal.sessions.update(s.id) { it.copy(date = shiftDay(bench.today, -1)) } }
        graph.tasks.setSkipped(open.map { it.id }, true); models.row!!.let { assertFalse(it.enabled); assertNull(it.review); assertEquals("", it.text) }
        val last = graph.sessions.between(null, null).last { it.itemId != null && it.marks.isNotEmpty() }; bench.journal.sessions.add(last.copy(id = 0, date = bench.today, taskId = null)); val day = models.row!!.review!!; assertEquals(bench.today, day.day)
        models.review(day).ask(); assertTrue(models.row!!.busy); work(); assertEquals(bench.today, sent().getValue("day").jsonPrimitive.content); assertEquals(1, sent().count("sessions")); assertTrue(sent().row("all").count("skipped") > 0)
        graph.profiles.update { it.show(Feature.maestro, false) }; assertNull(models.row)
    }
    @Test fun `what is said about today is sent, and a task can be put off`() {
        connected(); adviseWith { adviceOf() }; assertNull(sent()["wish"]); val model = models.advice()
        bench.reply = { ask -> val r = json.parseToJsonElement(ask.user).jsonObject; adviceOf(proposalOf("later", r.lines().first().first)) }; model.ask(" Only 30 minutes "); work(); assertEquals("Only 30 minutes", sent().getValue("wish").jsonPrimitive.content); assertEquals("Only 30 minutes", model.wish)
        val later = model.cards.single().proposal; assertEquals(ProposalKind.later, later.kind); val task = graph.tasks[later.task]!!; assertTrue(model.accept(later)); assertEquals(shiftDay(bench.today, 1), graph.tasks[task.id]!!.date); assertEquals(0, model.cards.size); undo(); assertEquals(task, graph.tasks[task.id])
        // Not turned down for two weeks: it was a matter of today.
        model.decline(later); assertEquals(0, model.cards.size); model.ask(); work(); assertNull(sent()["declined"])
    }
    @Test fun `what the musician says of themselves goes with every question`() {
        connected(); bench.answerMaestro(); assertTrue(models.tellAbout("  Piano, sixth year ")); models.advice(); work(); models.review(models.recent).ask(); work(); models.compose(null).ask("A new piece"); work()
        assertEquals(3, bench.asked.size); bench.asked.forEach { (ask) -> assertTrue("quality, the stars of a result: ${graph.texts("session.confidenceLabel")}" in ask.system); assertFalse("confidence" in ask.system + ask.user); assertEquals("Piano, sixth year", json.parseToJsonElement(ask.user).jsonObject.getValue("musician").jsonPrimitive.content) }; assertFalse("sixth year" in graph.backup.export())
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
        graph.settingsModels.wipe(); graph.backup.import(fixture()); graph.profiles.update { it.show(Feature.maestro, true) }; assertEquals(Stand.connect, models.stand); assertNull(models.keyEnd(Provider.google)); assertFalse(models.main.consent); assertEquals(0, models.used.all)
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

    // ---------- Quick decisions ----------

    /** A model that decides beside the one that writes: `picks` says the answer to a question by its words, null for one it is not sure of. `written` answers for the other. */
    private fun quick(written: Reply = Reply.Failed(Failure.offline), picks: (String, Map<String, String>) -> String?) {
        models.saveKey(Provider.openrouter, QUICK); models.quick.choose(Provider.openrouter); models.quick.setModel("a/b:free"); models.quick.agree(true)
        bench.reply = { ask -> if (ask.system.isNotEmpty()) written else Reply.Text(ask.schema.entries.joinToString(",", "{", "}") { (id, q) ->
            val offered = q.jsonObject.getValue("criteria").jsonObject.mapValues { it.value.jsonPrimitive.content }; val pick = picks(q.jsonObject.getValue("instructions").jsonPrimitive.content, offered)
            """"$id":{"type":"choice","probabilities":{${offered.keys.joinToString { k -> """"$k":${if (pick == null) 1.0 / offered.size else if (k == pick) 0.98 else 0.0}""" }}}}"""
        }) }
    }
    private val ballade get() = graph.library.active().first { it.title.startsWith("Ballade") }
    /** What fits nothing in particular: none of the materials, nothing said. */
    private fun nothing(offered: Map<String, String>) = listOf("none", "unsaid", "nothing", "other", "no", "past").first { it in offered }
    private fun Map<String, String>.saying(words: String) = entries.find { words in it.value }?.key
    private val written get() = bench.asked.count { it.first.system.isNotEmpty() }

    @Test fun `a second model has its own key, consent and count, and without one nothing changes`() {
        connected(); assertFalse(models.recognizes); assertEquals(Stand.connect, models.quick.stand); models.recognize("Ballade", ballade.subjectId); work(); assertEquals(0, bench.asked.size)
        quick { _, offered -> offered.keys.first() }; assertEquals(Stand.untested, models.quick.stand); models.quick.test(); work(); assertEquals(Stand.works, models.quick.stand); assertEquals(QUICK, bench.asked.single().second); assertEquals(1, models.used.quick); assertEquals(1, models.used.all)
        assertEquals("2b1c", models.keyEnd(Provider.openrouter)); assertEquals("4f2a", models.keyEnd(Provider.google)); models.quick.agree(false); assertFalse(models.recognizes); assertTrue(models.main.consent); models.quick.agree(true); models.withdraw(); assertFalse(models.main.consent || models.quick.consent)
        // The key of a provider serves every job it does.
        models.removeKey(Provider.openrouter); assertFalse(models.quick.hasKey); models.main.choose(Provider.openrouter); models.saveKey(Provider.openrouter, SECRET); assertTrue(models.quick.hasKey); models.quick.choose(null); assertFalse(models.recognizes); assertFalse(QUICK in graph.backup.export())
    }
    @Test fun `what a homework is about is recognized by more than its words`() {
        connected(); val text = "la coda della ballata, lenta"; assertTrue(graph.lessonModels.about(ballade.subjectId).matches(text, emptyList()).isEmpty())
        quick { ask, offered -> if ("Which material" in ask) offered.saying("Ballade") else offered.saying("Coda") ?: nothing(offered) }; models.recognize(text, ballade.subjectId); work()
        val coda = graph.library.sectionsOf(ballade.id).first { "Coda" in it.label }.id; assertEquals(listOf(Picked(ballade.id, listOf(coda))), models.recognized(text)); assertEquals(emptyList(), models.recognized("other words")); assertEquals(2, bench.asked.size)
        val field = graph.lessonModels.about(ballade.subjectId); assertEquals(models.recognized(text), field.matches(text, emptyList(), models.recognized(text))); assertEquals(emptyList(), field.matches(text, models.recognized(text), models.recognized(text)))
        graph.profiles.update { it.show(Feature.maestro, false) }; assertEquals(emptyList(), models.recognized(text)); graph.profiles.update { it.show(Feature.maestro, true) }
        quick { _, _ -> null }; models.recognize("something else", ballade.subjectId); work(); assertEquals(graph.texts("maestro.fail.unsure"), models.trouble!!.second)
    }
    @Test fun `a session is read by the quick model, and by the other when it is not clear`() {
        connected(); val facts = LogFacts("Ballade", listOf(4 to "First theme", 5 to "Coda"), listOf("Hands apart"), true); val text = "First theme at 76, stiff hands. Tomorrow the coda."
        val sure = { ask: String, offered: Map<String, String> -> when { "the number 76" in ask -> offered.saying("tempo of the section «First theme»"); "First theme" in ask && "How relaxed" in ask -> "2"; "Tomorrow" in ask && "next" in offered -> "next"; else -> nothing(offered) } }
        quick(picks = sure); models.tell(text, facts); work(); val told = models.told!!; assertEquals(0, written); models.taken()
        told.marks.single().let { m -> assertEquals(4, m.segmentId); assertEquals(76, m.bpm); assertEquals(2, m.relaxation); assertNull(m.confidence); assertNull(m.fromMemory); assertNull(m.methods) }; assertEquals("First theme at 76, stiff hands.", told.notes); assertEquals("Tomorrow the coda.", told.next); assertNull(told.minutes)
        val other = Reply.Text("""{"marks":[{"section":"s1","bpm":70}],"minutes":0,"notes":"","next":""}"""); quick(other) { ask, offered -> if ("letters" in offered) "letters" else sure(ask, offered) }; models.tell(text, facts); work(); assertEquals(70, models.told!!.marks.single().bpm); assertEquals(1, written); models.taken()
        // One sentence, and about next time: nothing was done, which is for the other model to say.
        quick(other) { ask, offered -> if ("speak of" in ask) "next" else sure(ask, offered) }; models.tell("Next time the coda at 76.", facts); work(); assertEquals(2, written); models.taken()
        // Whatever goes wrong with it, the other answers; a refused key is not tried again.
        val before = bench.asked.size; bench.reply = { ask -> if (ask.system.isEmpty()) Reply.Failed(Failure.key, status = 401) else other }; repeat(2) { models.tell(text, facts); work(); assertEquals(70, models.told!!.marks.single().bpm); models.taken() }; assertEquals(before + 3, bench.asked.size); assertEquals(Stand.key, models.quick.stand); assertEquals(Stand.works, models.stand)
    }
    @Test fun `clear homework is planned by the quick model, the rest by the other`() {
        connected(); graph.lessons.homeworkToPlan().forEach { graph.lessons.ignoreAssignment(it.id, true) }; val clear = give("la coda della ballata a 90, ogni giorno"); val dark = give("quella cosa dell'altra volta")
        quick(Reply.Text("""{"plans":[{"homework":"h1","material":"","sections":[],"why":"Later","bpm":0,"note":"none","minutes":0,"methods":[],"days":[]}]}""")) { ask, offered -> when { "altra volta" in ask -> null; "Which material" in ask -> offered.saying("Ballade"); "which section" in ask -> offered.saying("Coda"); "How often" in ask -> "daily"; "the number 90" in ask -> "i0"; else -> nothing(offered) } }
        models.propose(); work(); val all = graph.lessons.homeworkToPlan().associateBy { it.id }; val plan = assertNotNull(models.planFor(all.getValue(clear))).entries.single(); assertEquals(1, written)
        assertEquals(ballade.id, plan.picked!!.item); assertEquals(1, plan.picked!!.sections.size); assertEquals(90, plan.tempo!!.bpm); assertTrue(plan.days.isNotEmpty()); assertEquals("", plan.why); assertEquals("Later", models.planFor(all.getValue(dark))!!.entries.single().why)
        assertFalse("ballata" in bench.asked.last().first.user) // the other is asked only about what is left
    }
    @Test fun `the quick model is given only names and the words written for it`() {
        graph.backup.import(marked(json.parseToJsonElement(graph.backup.export())).toString()); connected(); models.sendNotes(true); quick { _, offered -> offered.keys.first() }; models.recognize("Something", ballade.subjectId); work(); models.propose(); work(); models.compose(null).ask("Words"); work()
        val sent = bench.asked.filter { it.first.system.isEmpty() }.also { assertTrue(it.size > 3) }.joinToString { "${it.first.schema}${it.first.user}" }; val found = Regex("<([.\\w]+)>").findAll(sent).map { it.groupValues[1] }.toSet(); assertTrue(found.isNotEmpty())
        assertEquals(emptyList(), found.filter { !Regex("^\\.data\\.(library\\.(title|composer)|segments\\.label|subjects\\.practiceModifiers|assignments\\.text)$").matches(it) })
    }

    // ---------- By itself ----------

    @Test fun `nothing is asked by itself unless all of it is so`() {
        connected(); desk.follow(); assertNull(desk.waiting); models.setByItself(Automation.today, true); fun starts(): Boolean { desk.follow(); return (desk.waiting?.byItself == true).also { desk.cancel() } }
        graph.profiles.update { it.show(Feature.maestro, false) }; assertFalse(starts()); graph.profiles.update { it.show(Feature.maestro, true) }
        models.limit(Limits(10, 0)); assertFalse(starts()); models.limit(Limits()); models.main.agree(false); assertFalse(starts()); models.main.agree(true)
        models.main.test(); desk.follow(); assertFalse(desk.waiting!!.byItself); answers(Reply.Failed(Failure.quota, now + 60_000)); work(); assertFalse(starts()); now += 61_000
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
        // All that a question may look up, without notes: the same that is sent elsewhere.
        models.goOnline(true); bench.reply = { ask -> if (ask.turns.isEmpty()) Reply.Calls(JsonPrimitive("said"), listOf("material" to "m1", "performance" to "e1", "performance" to "").map { (what, id) -> Call("1", "sessions", JsonObject(mapOf(what to JsonPrimitive(id)))) } + Call("2", "tasks", JsonObject(emptyMap()))) else Reply.Text("""{"reading":"Well.","suggestions":[]}""") }
        models.compose(null, true).ask("How is it going?"); work(); val looked = bench.asked.last().first.turns.single().found.map { it.second }; assertEquals(4, looked.size); assertTrue(looked.all { it.startsWith("{") || it.startsWith("[") }, "$looked")
        val sent = Regex("<([.\\w]+)>").findAll(looked.joinToString()).map { it.groupValues[1] }.toSet(); assertTrue(sent.isNotEmpty()); val planned = Regex("^\\.data\\.(sessions\\.snapshot\\.taskTitle|series\\.title|studyRoutines\\.(groups\\.)?name)$"); assertEquals(emptyList(), (sent + found()).filter { !always.matches(it) && !planned.matches(it) })
        assertFalse(SECRET in graph.backup.export())
    }
    @Test fun `a request never grows past its limit`() {
        connected(); models.sendNotes(true); run { val item = graph.library.active().first { graph.library.sectionsOf(it.id).size > 1 }; val sections = graph.library.sectionsOf(item.id)
            repeat(60) { n -> graph.tasks.createTask(Task(date = bench.today, subjectId = item.subjectId, linkType = com.virtuoso.practicejournal.core.domain.TaskLinkType.item, itemId = item.id, title = "Task $n " + "long ".repeat(40), executionNotes = "note ".repeat(100), plan = com.virtuoso.practicejournal.core.domain.syncPlan(emptyList(), sections, item))) } }
        answers(adviceOf()); advise(); assertTrue(bench.asked.single().first.user.length <= MOST_SENT); assertTrue(models.advice().isCut)
        repeat(12) { give("Homework $it " + "words ".repeat(200)) }; answers(Reply.Text("""{"plans":[]}""")); models.propose(); work(); assertTrue(bench.asked.last().first.user.length <= MOST_SENT); assertEquals(8, sent()["homework"]!!.jsonArray.size)
    }
}
