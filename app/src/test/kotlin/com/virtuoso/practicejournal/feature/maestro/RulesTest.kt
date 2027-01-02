package com.virtuoso.practicejournal.feature.maestro

import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.feature.maestro.domain.*
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.logSchema
import com.virtuoso.practicejournal.feature.maestro.domain.LogAsk
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.domain.reviewSchema
import com.virtuoso.practicejournal.feature.maestro.domain.SCORE_SCHEMA
import com.virtuoso.practicejournal.feature.maestro.domain.Scope
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreAsk
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.domain.checkScore
import com.virtuoso.practicejournal.feature.maestro.domain.checkTold
import com.virtuoso.practicejournal.feature.maestro.domain.composeSchema
import com.virtuoso.practicejournal.feature.maestro.domain.fitting
import com.virtuoso.practicejournal.feature.maestro.domain.prose
import com.virtuoso.practicejournal.feature.maestro.domain.repair
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Test

private const val DAY = "2026-12-31"

/** What must hold whatever a model answers, a provider says or a musician types. */
class RulesTest {
    @Test fun `requests are counted by the day, and a clock set back gives no more`() {
        val limits = Limits(); val used = Usage().on(DAY).counted(false).counted(true)
        assertEquals(8, used.left(limits, false)); assertEquals(3, used.left(limits, true))
        assertEquals(used, used.on("2026-12-30")); assertEquals(10, used.on("2027-01-01").left(limits, false))
        // A clock that had run years ahead stops nobody once it is right again.
        assertEquals(10, Usage("2040-01-01", all = 10).on(DAY).left(limits, false)); assertFalse(Usage(pausedUntil = 9_000_000_000_000).paused(1_800_000_000_000)); assertTrue(Usage(pausedUntil = 86_400_000).paused(1))
        assertEquals(used.copy(all = 1, automatic = 0), used.counted(true, -1)); assertEquals(0, Usage(DAY).counted(false, -1).all)
        // The automatic ones are part of all, and never outlive a lower limit.
        assertEquals(1, Usage(DAY, all = 9).left(limits, true)); assertEquals(Limits(3, 3), limits.all(3)); assertEquals(0, Usage(DAY, all = 5).left(Limits(3, 3), false)); assertEquals(Limits(MOST_A_DAY, 4), limits.all(999))
    }
    @Test fun `a pause lasts as long as the provider says, or grows by itself`() {
        assertTrue(Usage().refused(5000, 1000).let { it.paused(4999) && !it.paused(5000) })
        val first = Usage().refused(SOON, 0); assertEquals(60_000, first.pausedUntil); assertEquals(3_600_000, first.refused(SOON, 0).pausedUntil)
        assertEquals(0, first.refused(null, 0).pausedUntil); assertEquals(Usage(), first.answered())
    }
    @Test fun `only encrypted addresses, or the ones of one's own network`() {
        listOf("https://api.example.com/v1", "http://127.0.0.1:11434/v1", "http://10.0.2.2", "http://172.16.0.1", "http://172.31.9.9", "http://192.168.1.20:8080/v1", "http://[::1]:80", "http://[fe80::1]", "http://localhost:1234").forEach { assertTrue(allowed(it), it) }
        listOf("http://piano.local/v1", "http://example.com", "http://192.168.1.1.example.com", "http://172.32.0.1", "http://172.15.0.1", "http://11.0.0.1", "http://192.169.1.1", "http://10.0.0.256", "http://010.0.0.1", "http://127.1", "http://2130706433", "http://localhost.example.com", "http://[2001:db8::1]",
            "https://user:pass@example.com", "https://example.com/v1?key=1", "https://example.com/#x", "ftp://10.0.0.1", "file:///etc/hosts", "example.com", "", "http://", "http://10.0.0.1@example.com").forEach { assertFalse(allowed(it), it) }
        assertTrue(isModel("claude-sonnet-5-6") && isModel("meta-llama/llama-4:free") && isModel("models/gemini-3.8-flash")); assertFalse(isModel("") || isModel("a b") || isModel("../keys") || isModel("x?key=1") || isModel("x#y"))
        assertTrue(isKey("AIzaSy-1234")); assertFalse(isKey("short") || isKey("with space 123") || isKey("line\nbreak123") || isKey("è1234567890") || isKey("x".repeat(513)))
    }
    @Test fun `the JSON of an answer is found whatever surrounds it`() {
        listOf("""{"a":1}""", "```json\n{\"a\":1}\n```", "Here it is: {\"a\":1} — enjoy").forEach { assertEquals("""{"a":1}""", answerIn(it)) }
        listOf("", "no", "}{", "{\"a\":1").forEach { assertEquals("", answerIn(it)) }
        assertEquals("two lines and more", said("two\nlines\u0007 and\u202E \u200Bmore  ", 100)); assertEquals("ab", said("abc", 2))
    }
    @Test fun `every provider accepts the schemas`() {
        fun walk(schema: JsonObject) {
            assertTrue(schema.keys.all { it in setOf("type", "properties", "required", "additionalProperties", "items", "enum") }, "${schema.keys}")
            if (schema["type"] == JsonPrimitive("object")) {
                val fields = schema.getValue("properties") as JsonObject; assertEquals(fields.keys.toList(), (schema.getValue("required") as JsonArray).map { (it as JsonPrimitive).content }); assertEquals(JsonPrimitive(false), schema["additionalProperties"])
                fields.values.forEach { walk(it as JsonObject) }
            }
            (schema["items"] as? JsonObject)?.let(::walk)
        }
        assertTrue("\"enum\":[\"s1\",\"s2\"]" in "${logSchema(listOf("s1", "s2"))}" && "\"enum\":[\"h1\"]" in "${homeworkSchema(listOf("h1"))}")
        listOf(TEST.schema, adviceSchema(ProposalKind.entries.toSet()), homeworkSchema(listOf("h1")), reviewSchema(Part.entries.toSet()), logSchema(emptyList()), SCORE_SCHEMA, composeSchema(Scope())).forEach(::walk)
    }

    // ---------- Advice ----------

    private fun mark(bpm: Int, relaxation: Int? = null, methods: List<String>? = null) = SegmentMark(bpm = bpm, noteVal = NoteVal.quarter, confidence = 3, relaxation = relaxation, methods = methods, assisted = methods?.let { true })
    private fun figures(vararg marks: SegmentMark) = Figures(marks.mapIndexed { i, m -> LineResult("2026-12-${10 + i}", m, 10) }, DAY)
    private val line = SegmentEntry(segmentId = 4, bpm = 72, noteVal = NoteVal.quarter, methods = listOf("Hands apart"))
    private val asked = AdviceAsk(
        "", mapOf(
            "l1" to LineFacts(11, 1, 5, line, true, figures(mark(60, 4), mark(72, 4), mark(70, 4), mark(72, 4), mark(84, 4, listOf("Hands apart")))), "l2" to LineFacts(null, 1, 5, SegmentEntry(segmentId = 6), true, figures(mark(60))),
            "l3" to LineFacts(12, 2, 5, SegmentEntry(minutes = 170), true, figures(mark(80, 2)), ruled = false), "l4" to LineFacts(12, 2, 5, SegmentEntry(segmentId = 9, bpm = 60, noteVal = NoteVal.quarter), true, figures(mark(60)), ruled = true),
        ), mapOf("t1" to (11 to 1), "t2" to (12 to 2)), mapOf(11 to 0, 12 to 170), mapOf(5 to listOf("Hands apart", "Più lento")), emptySet(), true, false,
        behaviour = Behaviour(most = 6),
    )
    private fun proposal(kind: String, task: String = "t1", line: String = "l1", why: String = "Because", methods: String = "", minutes: Int = 0, bpm: Int = 0, text: String = "") =
        """{"kind":"$kind","task":"$task","line":"$line","why":"$why","methods":[${methods.split(',').filter { it.isNotEmpty() }.joinToString { "\"$it\"" }}],"minutes":$minutes,"bpm":$bpm,"text":"$text"}"""
    private fun check(vararg proposals: String, asked: AdviceAsk = this.asked) = checkAdvice("""{"reading":"Read","proposals":[${proposals.joinToString()}]}""", asked)
    private fun kept(vararg proposals: String, asked: AdviceAsk = this.asked) = check(*proposals, asked = asked).value?.second.orEmpty()

    @Test fun `the figures are worked out by the app`() {
        val f = asked.lines.getValue("l1").figures
        assertEquals(3, f.held); assertEquals(Tempo(72, NoteVal.quarter), f.cleanBest); assertEquals(84, f.methodBest?.bpm); assertEquals(17, f.daysSince)
        assertEquals(listOf(60, 72, 70, 72), f.evidence.clean.map { it.bpm }); assertEquals(0, figures().held); assertNull(figures().daysSince)
    }
    @Test fun `a sentence too long ends at a word and says so`() { assertEquals("one two", prose("one\ntwo", 7)); assertEquals("one…", prose("one two", 6)); assertEquals("onetwo…", prose("onetwothree", 6)) }
    @Test fun `a task is put off only when the day is said to be short, and then not worked on`() {
        assertNull(check(proposal("later", line = "")).value); val short = AdviceAsk("", asked.lines, asked.tasks, asked.minutes, asked.methods, emptySet(), true, false, wish = true)
        assertEquals(listOf(ProposalKind.later, ProposalKind.start), kept(proposal("later", line = ""), proposal("minutes", minutes = 15), proposal("start", "t2", line = ""), asked = short).map { it.kind }); assertEquals(listOf(ProposalKind.minutes), kept(proposal("minutes", minutes = 15), proposal("later", line = ""), asked = short).map { it.kind })
    }
    @Test fun `a question is not asked again while it waits, and a tempo counts the note of its line`() {
        val waiting = AdviceAsk("", mapOf("l2" to LineFacts(null, 1, 5, SegmentEntry(segmentId = 6), true, figures(mark(60)), asked = true)), asked.tasks, asked.minutes, asked.methods, emptySet(), true, false); assertNull(check(proposal("ask", "", "l2", text = "Which fingering here?"), asked = waiting).value)
        assertEquals(NoteVal.quarter, asked.lines.getValue("l3").note); assertNull(asked.lines.getValue("l4").note); val halves = LineFacts(11, 1, 5, SegmentEntry(bpm = 40, noteVal = NoteVal.half), true, figures(mark(72))); assertEquals(NoteVal.half, halves.note)
        assertEquals(Tempo(36, NoteVal.half), kept(proposal("tempo", bpm = 36), asked = AdviceAsk("", mapOf("l1" to halves), asked.tasks, asked.minutes, asked.methods, emptySet(), true, false)).single().tempo)
    }
    @Test fun `a score gives only what the app keeps, and bars that can be`() {
        val ask = ScoreAsk("", ScoreFacts("", null, listOf(Segment(id = 4, label = "Theme", position = 0)), listOf(7 to "Octaves", 8 to "Trills")), mapOf("s1" to 0))
        fun read(sections: String, more: String = "") = checkScore("""{"systems":[{"page":1,"first":1,"last":4},{"page":1,"first":5,"last":40}],"type":"study","title":" Étude ","composer":"Chopin","catalogue":"Op. 10","bpm":176,"note":"quarter","techniques":["octaves","Invented"],"sections":[$sections]$more}""", ask).value!!
        read("""{"id":"s1","label":"","from":1,"to":16,"bpm":0,"note":"none"},{"id":"","label":"Coda","from":33,"to":41},{"id":"","label":"Middle","from":17,"to":32,"bpm":80,"note":"half"},{"id":"","label":"Bad","from":9,"to":3},{"id":"s9","label":"Whose","from":1,"to":2},{"id":"","label":""}""", ""","doubts":"Page 2 is blurred."""").let { score ->
            assertEquals(LibraryKind.study, score.item.kind); assertEquals("Étude", score.item.title); assertEquals("Op. 10", score.item.catalog); assertEquals(Tempo(176, NoteVal.quarter), score.item.goal); assertEquals(listOf(7), score.item.techniqueIds); assertEquals("Page 2 is blurred.", score.doubts)
            assertEquals(listOf(0 to "Theme", null to "Coda", null to "Middle", null to "Bad", null to "Whose"), score.parts.map { (at, s) -> at to s.label }); assertEquals(listOf(1 to 16, null to null, 17 to 32, null to null, 1 to 2), score.parts.map { (_, s) -> s.barStart to s.barEnd }); assertEquals(Tempo(80, NoteVal.half), score.parts[2].second.goal) }
        // An id of the model's own does not double a section that is there.
        assertEquals(listOf(0), read("""{"id":"x","label":"theme","from":1,"to":8}""").parts.map { it.first })
        assertNull(checkScore("""{"title":"","sections":[]}""", ask).value); assertNull(checkScore("no", ask).value)
        assertEquals(20, fitting(List(25) { ByteArray(10) }).size); assertEquals(2, fitting(List(5) { ByteArray(6_000_000) }).size); assertEquals(1, TEST.repair("", emptyList()).let { Ask(it.system, it.user, it.schema, images = listOf(ByteArray(1))) }.repair("", emptyList()).images.size)
    }
    @Test fun `only what was told is written down`() {
        val ask = LogAsk("", "", LogFacts("Ballade", listOf(4 to "Theme", 5 to "Coda"), listOf("Hands apart"), true), mapOf("s1" to 4, "s2" to 5)); fun told(marks: String, more: String = "", asked: LogAsk = ask) = checkTold("""{"marks":[$marks]$more}""", asked).value
        told("""{"section":"s1","bpm":76,"note":"none","quality":9,"relaxation":2,"fromMemory":"yes","methods":["hands apart","Invented"]},{"section":"s1","bpm":80},{"section":"","bpm":90},{"section":"s2","bpm":9999}""")!!.marks.let { (theme, coda) ->
            assertEquals(76, theme.bpm); assertNull(theme.noteVal); assertNull(theme.confidence); assertEquals(2, theme.relaxation); assertEquals(true, theme.fromMemory); assertEquals(listOf("Hands apart"), theme.methods); assertEquals(true, theme.assisted); assertNull(coda.bpm); assertNull(coda.assisted) }
        assertNull(told("")); assertNull(told("""{"section":"s9","bpm":76}""")); assertEquals("All of it", told("", ""","notes":"All of it"""")!!.notes)
        val whole = LogAsk("", "", LogFacts("Scales", emptyList(), emptyList(), false), emptyMap()); told("""{"section":"","bpm":76,"quality":4}""", asked = whole)!!.marks.single().let { assertNull(it.segmentId); assertNull(it.bpm); assertEquals(4, it.confidence) }
    }
    @Test fun `what is good is kept, with the ids of the journal`() {
        val all = kept(proposal("start", line = ""), proposal("method", methods = "piu lento"), proposal("minutes", minutes = 15), proposal("tempo", bpm = 76), proposal("add", "", "l2", minutes = 10), proposal("ask", "", "l2", text = "Which fingering here?"))
        assertEquals(ProposalKind.entries - ProposalKind.none - ProposalKind.later, all.map { it.kind }); assertEquals(listOf("Più lento"), all[1].methods); assertEquals(11, all[1].task); assertEquals(line, all[1].entry); assertEquals(Tempo(76, NoteVal.quarter), all[3].tempo); assertNull(all[4].task)
        // Nothing to change is an answer too.
        assertEquals("Read" to emptyList(), check().value); assertEquals(emptyList(), check(proposal("none")).value?.second)
    }
    @Test fun `what is not true of the journal is dropped`() {
        listOf(
            proposal("dance"), proposal("start", "t9"), proposal("method", line = "l9", methods = "Più lento"), proposal("method", "t2", methods = "Più lento"), proposal("method", methods = "Invented"), proposal("method", methods = "Hands apart"), proposal("method"),
            proposal("minutes", minutes = 4), proposal("minutes", minutes = 61), proposal("minutes", line = "l2", minutes = 10), proposal("minutes", "t2", "l4", minutes = 20),
            proposal("tempo", bpm = 30), proposal("tempo", bpm = 80), proposal("tempo", bpm = 72), proposal("tempo", "t2", "l4", bpm = 62), proposal("tempo", "t2", "l3", bpm = 84),
            proposal("add", "", "l1", minutes = 10), proposal("add", "", "l2", minutes = 31), proposal("ask", "", "l2", text = "Why?"), proposal("ask", "", "l2", text = "x".repeat(301)), proposal("start", why = " "),
        ).forEach { assertNull(check(it).value, it); assertEquals(1, check(it).wrong.size, it) }
        assertEquals(1, kept(proposal("dance"), proposal("start")).size); assertEquals(1, kept(proposal("start"), proposal("start", "t2")).size); assertEquals(1, kept(proposal("minutes", minutes = 10), proposal("minutes", minutes = 20)).size)
        assertNull(check(proposal("ask", "", "l2", text = "Which fingering here?"), asked = AdviceAsk("", asked.lines, asked.tasks, asked.minutes, asked.methods, emptySet(), false, false)).value)
        assertNull(check(proposal("minutes", minutes = 15), asked = AdviceAsk("", asked.lines, asked.tasks, asked.minutes, asked.methods, setOf(aboutOf(ProposalKind.minutes, 1, "4", 11)), true, false)).value)
        listOf("", "Sorry, I cannot", "[]", """{"proposals": 3}""").forEach { assertEquals(listOf(NOT_JSON), checkAdvice(it, asked).wrong) }
    }

    // ---------- Homework ----------

    private fun item(id: Int, subject: Int = 5, kind: LibraryKind = LibraryKind.exercise) = LibraryItem(id, subject, kind, "Item $id", createdAt = 0)
    private fun homework(about: List<Picked>? = null) = HomeworkAsk(
        "", mapOf("h1" to HomeworkFacts(Assignment(id = 21, lessonId = 1, text = "Hanon 18 at 96", about = about, createdAt = 0), 5, setOf(DAY, "2027-01-01"))),
        mapOf("m1" to item(1), "m2" to item(2), "m3" to item(3, 6), "m4" to item(4, kind = LibraryKind.theory)), mapOf("s1" to Segment(31, 1, "A", 0), "s2" to Segment(32, 2, "B", 0)), mapOf(5 to listOf("Slow")),
    )
    private fun plan(homework: String = "h1", material: String = "m1", sections: String = "\"s1\",\"s2\",\"s9\"", bpm: Int = 96, note: String = "quarter", minutes: Int = 11, methods: String = "\"slow\",\"Fast\"", days: String = "\"$DAY\",\"2027-01-01\",\"2027-01-02\",\"$DAY\"") =
        """{"homework":"$homework","material":"$material","sections":[$sections],"why":"Daily","bpm":$bpm,"note":"$note","minutes":$minutes,"methods":[$methods],"days":[$days]}"""
    private fun plans(vararg all: String, asked: HomeworkAsk = homework()) = checkHomework("""{"plans":[${all.joinToString()}]}""", asked)

    @Test fun `a homework becomes tasks on the days it may fall on`() {
        val made = assertNotNull(plans(plan()).value).single(); val e = made.entries.single()
        assertEquals(Picked(1, listOf(31)), e.picked); assertEquals(Tempo(96, NoteVal.quarter), e.tempo); assertEquals(11, e.minutes); assertEquals(listOf("Slow"), e.methods); assertEquals(listOf(DAY, "2027-01-01"), e.days)
        val tasks = made.tasks(listOf(item(1)), listOf(Segment(31, 1, "A", 0))); assertEquals(listOf(DAY, "2027-01-01"), tasks.map { it.date })
        assertEquals("Hanon 18 at 96", tasks[0].executionNotes); assertEquals(SegmentEntry(segmentId = 31, bpm = 96, noteVal = NoteVal.quarter, minutes = 11, methods = listOf("Slow")), tasks[0].plan.single())
        // The minutes are for the material: its sections share them.
        val two = made.about(listOf(Picked(1, listOf(31, 33)))).tasks(listOf(item(1)), listOf(Segment(31, 1, "A", 0), Segment(33, 1, "C", 1))); assertEquals(listOf(6, 5), two[0].plan.map { it.minutes })
    }
    @Test fun `what a homework cannot be is left out of its tasks`() {
        assertNull(plans(plan("h9")).value); assertNull(plans(plan(material = "m9")).value); assertNull(plans(plan(material = "m3")).value); assertEquals(emptyList(), plans().value)
        fun one(text: String) = plans(text).value!!.single().entries.single()
        assertNull(one(plan(bpm = 0)).tempo); // A tempo said without its note value keeps its number.
        assertEquals(Tempo(96, NoteVal.quarter), one(plan(note = "none")).tempo); assertNull(one(plan(bpm = 900)).tempo); assertNull(one(plan(material = "m4", sections = "")).tempo); assertEquals(0, one(plan(minutes = 90)).minutes); assertEquals(emptyList(), one(plan(days = "\"2027-02-01\"")).days)
        val free = plans(plan(material = "")).value!!.single(); assertNull(free.entries.single().picked); assertEquals(listOf("Hanon 18 at 96"), free.tasks(emptyList(), emptyList()).map { it.title }.distinct())
        // The materials the musician tied stay, whatever was answered.
        assertEquals(listOf(Picked(2, listOf(32))), plans(plan(), asked = homework(listOf(Picked(2, listOf(32))))).value!!.single().about)
        val many = homework().let { HomeworkAsk("", it.homework, (1..40).associate { n -> "m$n" to item(n) }, emptyMap(), it.methods) }; assertEquals(24, plans(*Array(40) { plan(material = "m${it + 1}") }, asked = many).value!!.single().entries.size)
    }
    @Test fun `a proposal goes when its homework changes or its days are past`() {
        val made = plans(plan()).value!!.single(); assertTrue(made.fits(made.homework, "2027-01-01")); assertFalse(made.fits(made.homework, "2027-01-02")); assertFalse(made.fits(made.homework.copy(text = "Other"), DAY)); assertFalse(made.fits(null, DAY))
        assertEquals(1, made.ahead("2027-01-01").entries.sumOf { it.days.size })
    }
}
