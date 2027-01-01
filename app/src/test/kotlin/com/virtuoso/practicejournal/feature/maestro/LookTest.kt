package com.virtuoso.practicejournal.feature.maestro

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.feature.maestro.data.lookUp
import com.virtuoso.practicejournal.feature.maestro.data.readPage
import com.virtuoso.practicejournal.feature.maestro.data.textOf
import com.virtuoso.practicejournal.feature.maestro.data.workInfo
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.Call
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.Job
import com.virtuoso.practicejournal.feature.maestro.domain.Limits
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.ROUNDS
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.Source
import com.virtuoso.practicejournal.feature.maestro.domain.linksIn
import com.virtuoso.practicejournal.feature.maestro.domain.paragraphs
import com.virtuoso.practicejournal.feature.maestro.state.Stand
import com.virtuoso.practicejournal.feature.maestro.state.Trouble
import com.virtuoso.practicejournal.feature.maestro.state.Work
import com.virtuoso.practicejournal.fixture
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private fun args(vararg all: Pair<String, Any>) = JsonObject(all.associate { (k, v) -> k to if (v is Int) JsonPrimitive(v) else JsonPrimitive("$v") })
private fun calls(vararg all: Pair<String, JsonObject>) = Reply.Calls(JsonPrimitive("said"), all.mapIndexed { i, (name, args) -> Call("c$i", name, args) })
private fun answer(words: String = "It goes well.") = Reply.Text("""{"reading":"$words","suggestions":[]}""")

/** What a model looks up before it answers: in the journal and in the open catalogues. */
@RunWith(RobolectricTestRunner::class)
class LookTest {
    private val bench = Bench().apply { graph.backup.import(fixture()); connectMaestro(); graph.maestroModels.limit(Limits(50)) }
    private val graph = bench.graph; private val models = graph.maestroModels; private val desk = graph.maestroDesk; private val model = models.compose(null, true)
    private val last get() = bench.asked.last().first
    private fun ask(text: String = "How is the Ballade going?", reply: suspend (Ask) -> Reply) { bench.reply = reply; model.ask(text); runBlocking { desk.work() } }
    private fun trouble() = desk.trouble?.second
    private val imslp: suspend (String) -> String? = { at -> if ("list=search" in at) (if ("srwhat=title" in at) "[]" else """{"query":{"search":[{"title":"Ballade No.1, Op.23 (Chopin, Frédéric)"},{"title":"Another"}]}}""")
        else """{"query":{"pages":{"7":{"title":"Ballade No.1, Op.23 (Chopin, Frédéric)","revisions":[{"*":"Files\n| *****WORK INFO*****\n|Work Title=Ballade No.1\n|Language=\n|Key={{Key|g}}\n| *****END OF TEMPLATE***** }}"}]}}}}""" }

    @Test fun `a question reads the sessions and the plan, and keeps its answer apart from the texts`() {
        ask { a -> val r = json.parseToJsonElement(a.user).jsonObject; val m = r.getValue("materials").jsonArray.map { it.jsonObject }.first { "Ballade" in "${it["title"]}" }["id"]!!
            if (a.turns.isEmpty()) calls("sessions" to JsonObject(mapOf("material" to m)), "sessions" to args("material" to "m9999"), "tasks" to args("from" to bench.today), "wipe" to args()) else answer("It goes well.\\n\\nThe coda does not.") }
        val (sessions, unknown, tasks, none) = last.turns.single().found.map { it.second }; assertTrue("cleanBest" in sessions && "Ballade" in sessions); assertEquals("There is no such id.", unknown); assertTrue("\"date\":\"${bench.today}\"" in tasks); assertEquals("There is no such function.", none)
        assertEquals("It goes well.\n\nThe coda does not.", model.result!!.reading); assertNull(models.compose(null).result); assertEquals(2, models.used.all); assertFalse("look_up" in last.tools.map { it.name } || "look_up" in last.guide); assertEquals(0, bench.pages.size)
    }
    @Test fun `what it may suggest is saved like the suggestions from a text`() {
        ask("Plan a new sonatina") { suggestionsOn(json.parseToJsonElement(it.user).jsonObject) }; assertEquals(6, model.cards.size); assertTrue(model.save(model.ready)); assertTrue(graph.library.active().any { it.title == "Sonatina in C" }); assertEquals(0, model.cards.size)
    }
    @Test fun `a material the message leaves out is found, and can be named`() {
        val subject = graph.subjects.active().first().id; repeat(300) { graph.library.saveItem(LibraryItem(subjectId = subject, kind = LibraryKind.study, title = "Étude with a rather long title, number ${it + 100}", createdAt = 1), emptyList()) }
        ask("What is there to do?") { a -> if (a.turns.isEmpty()) calls("find_material" to args("words" to "Étude number 399")) else Regex("\"id\":\"(m\\d+)\"").find(a.turns[0].found[0].second)!!.groupValues[1].let { Reply.Text("""{"reading":"This one.","suggestions":[{"kind":"task","material":"$it","minutes":10}]}""") } }
        assertFalse("399" in last.user); assertEquals("Étude with a rather long title, number 399", model.cards.single().title)
    }
    @Test fun `after so many rounds, or with the last request of the day, it has to answer`() {
        ask { if (it.closing) answer() else calls("tasks" to args()) }; assertEquals(ROUNDS + 1, bench.asked.size); assertEquals(ROUNDS, last.turns.size); assertEquals("It goes well.", model.result!!.reading)
        models.limit(Limits(ROUNDS + 3)); bench.asked.clear(); ask { if (it.closing) answer("In time.") else calls("tasks" to args()) }; assertEquals(2, bench.asked.size); assertEquals("In time.", model.result!!.reading); assertEquals(0, desk.left())
        models.limit(Limits(50)); ask { calls("tasks" to args()) }; assertEquals(Trouble.unusable, trouble()); assertEquals("In time.", model.result!!.reading)
    }
    @Test fun `a model that looks nothing up answers all the same`() {
        ask { if (it.looks) Reply.Failed(Failure.refused, status = 404) else answer() }; assertEquals(2, bench.asked.size); assertEquals("", last.guide); assertEquals("It goes well.", model.result!!.reading); assertEquals(Stand.works, models.stand)
        ask { Reply.Failed(Failure.refused, status = 400) }; assertEquals(4, bench.asked.size); assertEquals(Trouble.refused, trouble())
    }
    @Test fun `the spare starts from the question, not from what the first one wrote`() {
        models.saveKey(Provider.openrouter, "another-made-up"); models.spare.choose(Provider.openrouter); models.spare.setModel("a/b:free"); models.spare.agree(true)
        ask { a -> if (bench.asked.last().second != "another-made-up") (if (a.turns.isEmpty()) calls("tasks" to args()) else Reply.Failed(Failure.offline)) else if (a.turns.isEmpty()) calls("tasks" to args()) else answer() }
        assertEquals(listOf(0, 1, 0, 1), bench.asked.map { it.first.turns.size }); assertEquals("a/b:free", model.result!!.model)
    }
    @Test fun `online it looks works up, tells the pages and pays for a search only where allowed`() {
        bench.page = imslp; models.goOnline(true); val look: suspend (Ask) -> Reply = { if (it.turns.isEmpty()) calls("look_up" to args("site" to "imslp", "words" to "Chopin Ballade")) else answer() }
        ask("Is https://example.org/exam, for the Ballade?", look); assertEquals(listOf("look_up", "read_page"), last.tools.map { it.name }.takeLast(2)); assertFalse(last.searches); assertTrue("Ballade No.1" in last.turns[0].found[0].second)
        assertEquals(listOf(Source("Ballade No.1, Op.23 (Chopin, Frédéric)", "https://imslp.org/wiki/Ballade_No.1%2C_Op.23_%28Chopin%2C_Fr%C3%A9d%C3%A9ric%29")), model.result!!.pages)
        models.main.allowPaid(Provider.google, true); ask(reply = look); assertTrue(last.searches)
        // The other flows that name works have it too, and without it they are what they were.
        models.compose(null).ask("The Moonlight sonata"); runBlocking { desk.work() }; assertEquals(listOf("look_up"), last.tools.map { it.name }); models.goOnline(false); models.compose(null).ask("The Moonlight sonata"); runBlocking { desk.work() }; assertFalse(last.looks); assertEquals("", last.guide)
    }
    @Test fun `a new work is not taken from memory while it can be looked up`() {
        bench.page = imslp; models.goOnline(true); val texts = models.compose(null); val subject = { a: Ask -> json.parseToJsonElement(a.user).jsonObject.getValue("subjects").jsonArray[0].jsonObject["id"] }; fun new(a: Ask, kind: String) = Reply.Text("""{"reading":"New.","suggestions":[{"kind":"item","type":"$kind","subject":${subject(a)},"title":"Something else","catalogue":"W 207"}]}""")
        fun write(reply: suspend (Ask) -> Reply) { bench.asked.clear(); bench.reply = reply; texts.ask("Something"); runBlocking { desk.work() } }
        write { if (it.must) calls("look_up" to args("site" to "imslp", "words" to "x")) else new(it, "piece") }; assertEquals(listOf(false, true, false), bench.asked.map { it.first.must }); assertEquals(1, texts.cards.size); assertEquals(1, texts.result!!.pages.size)
        write { new(it, "piece") }; assertEquals(2, bench.asked.size); write { new(it, "technique") }; assertEquals(1, bench.asked.size); models.goOnline(false); write { new(it, "piece") }; assertEquals(1, bench.asked.size)
    }
    @Test fun `by itself nothing is looked up`() {
        models.goOnline(true); bench.reply = { Reply.Text("""{"plans":[]}""") }; desk.ask(Work(Work.Kind.homework, byItself = true, again = Automation.homework)); runBlocking { desk.work() }; assertFalse(last.looks); desk.ask(Work(Work.Kind.homework)); runBlocking { desk.work() }; assertTrue(last.looks)
    }
    @Test fun `a catalogue is asked for titles, then for the first page`() = runBlocking {
        val asked = mutableListOf<String>(); val it = lookUp("it") { at -> asked += at; imslp(at) }; suspend fun of(site: String, words: String) = it.run(args("site" to site, "words" to words))
        assertEquals("Page: Ballade No.1, Op.23 (Chopin, Frédéric)\nWork Title=Ballade No.1\nKey=g\n\nOther pages: Another", of("imslp", "Chopin & Ballade").text); assertEquals(3, asked.size); assertTrue("srsearch=Chopin+%26+Ballade" in asked[0]); assertTrue(asked.all { a -> a.startsWith("https://imslp.org/api.php?") && a.endsWith("&*") })
        assertTrue(of("elsewhere", "x").pages.isEmpty()); assertEquals(3, asked.size); of("imslp", "Beethoven op 27 no. 2"); assertTrue("srsearch=Beethoven+op.27+no.2" in asked[3]); of("wikipedia", "x"); assertTrue(asked.last().startsWith("https://it.wikipedia.org/")); assertTrue("wikipedia_en" in "${it.takes}"); assertFalse("wikipedia_en" in "${lookUp("en-GB") { null }.takes}")
        assertEquals("The site does not answer now.", lookUp("en") { null }.run(args("site" to "imslp", "words" to "x")).text); assertEquals("The site does not answer now.", lookUp("en") { "<html>" }.run(args("site" to "imslp", "words" to "x")).text); assertEquals("Nothing found.", lookUp("en") { "[]" }.run(args("site" to "imslp", "words" to "x")).text)
    }
    @Test fun `a page is read only at an address of the text`() = runBlocking {
        val opened = mutableListOf<String>(); val tool = readPage(listOf("https://a.org/x")) { opened += it; "<html><style>p{}</style><script>var a = '<p>no</p>'</script><h1>Exam</h1><p>Two studies &amp; a sonata</p><script>open" }!!
        tool.run(args("address" to "https://a.org/x")).let { assertEquals("Exam\nTwo studies & a sonata", it.text); assertEquals("https://a.org/x", it.pages.single().url) }
        assertTrue(tool.run(args("address" to "https://a.org/x?told=secret")).pages.isEmpty()); assertEquals(listOf("https://a.org/x"), opened); assertNull(readPage(emptyList()) { null }); assertTrue(readPage(listOf("https://a.org/x")) { "%PDF-1.7" }!!.run(args("address" to "https://a.org/x")).pages.isEmpty())
    }
    @Test(timeout = 20_000) fun `a page made to keep the phone busy does not`() { for (bad in listOf("{{", "{{a|", "{{#subitem:", "<score>", "<", "[[", "a")) { workInfo("*****WORK INFO*****{{" + bad.repeat(150_000 / bad.length)); textOf("<script>".repeat(5000) + bad.repeat(5000)) } }
    @Test fun `words of a page and of a model are cleaned`() {
        assertEquals("Movements= 3 movements\n# Sonatina in C\nAdagio sostenuto\n* I:", workInfo("|X=1\n| *****WORK INFO*****\n|Movements='''3''' movements<br>\n{{#subitem:id=ab+1|level=1|number=1|title=Sonatina in {{Key|C}}}}\nAdagio [[x|sostenuto]]\n* I: <score>{ a\n|b= c }</score>\n|Tags=\n|External Links={{wp|a|b}}\n| *****END OF TEMPLATE*****"))
        assertEquals("One two\n\nthree", paragraphs("One\u202E  two\n\n\n three ", 100)); assertEquals(listOf("https://A.org/x", "https://a.org/w"), linksIn("See https://A.org/x, and (http://b.org/y?z=1). ftp://c.org https://a.org/w"))
    }
    @Test fun `switched off it opens nothing`() { graph.profiles.update { it.show(Feature.maestro, false) }; model.ask("x"); assertNull(desk.waiting); assertFalse(graph.maestroModels.ways[Job.main.ordinal].busy) }
}
