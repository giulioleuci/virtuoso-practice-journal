package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Tempo
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

// Questions for a model that only decides: each comes with the answers to choose from, and what comes back is how likely each of them is. It writes nothing.
// What it is not sure of is left to the model that writes, so every check here says null rather than guess.

// ponytail: one set of thresholds for every model, found on Italian texts with Perplexity's Decider Flash 1.3 and tried on the others (models/README.md). Another model may need its own.
/** From here on an answer is believed. */
private const val SURE = 0.6
/** That nothing fits, that something was done or that a method was used has to be clearer. */
private const val CERTAIN = 0.8
/** Of sections named together each has a share, and together they make nearly all. */
private const val SHARE = 0.25
private const val TOGETHER = 0.75
/** A rating is written only when it is as good as certain that one was given: the model guesses quality from ease. */
private const val HINT = 0.05

/** Seconds a decision is waited for: it takes less than one, and the other model is ready to take over. */
private const val DECIDES = 10
/** Longest question: about 17,000 tokens. */
private const val MOST_DECIDED = 60_000
/** Whether a model that decides can be given all of it. */
val Ask.isShort get() = user.length + "$schema".length <= MOST_DECIDED
private const val MOST_PARTS = 8
private const val MOST_NUMBERS = 12
private const val NONE = "none"
private const val OTHER = "other"
private const val UNSAID = "unsaid"
private const val YES = "yes"

private fun choice(ask: String, answers: Map<String, String>) = buildJsonObject { put("type", "choice"); put("instructions", ask); putJsonObject("criteria") { answers.forEach { (id, words) -> put(id, words) } } }
private fun whether(ask: String, yes: String, no: String) = choice(ask, mapOf(YES to yes, "no" to no))
private fun decision(state: JsonObject, questions: Map<String, JsonObject>) = Ask("", "$state", JsonObject(questions), seconds = DECIDES)

/** The test of a connection to one of these models, without anything of the journal. */
val TEST_DECISION = decision(buildJsonObject { put("text", "A scale") }, mapOf("ok" to whether("Does the text speak of a scale?", "Yes", "No")))

@Serializable private class DecisionAnswer(val choice: String? = null, val probabilities: Map<String, Double> = emptyMap(), val confidence: Double? = null)
/** How likely each answer is, by question: nothing for one that was refused or left out, which so is never sure. */
class Odds(private val all: Map<String, Map<String, Double>>) {
    operator fun get(question: String) = all[question].orEmpty()
    fun of(question: String, answer: String) = this[question][answer] ?: 0.0
    /** The likeliest answer; null when it is not likely enough. */
    fun top(question: String, least: Double = SURE) = this[question].maxByOrNull { it.value }?.takeIf { it.value >= least }?.key
    /** Whether these questions, sure or not, lean to nothing but what was `found`: one that leans elsewhere speaks of something that was not understood. */
    fun leansTo(found: Set<String>, questions: List<String>) = questions.all { q -> this[q].maxByOrNull { it.value }?.key.let { it == NONE || it in found } }
}
fun oddsIn(text: String): Odds? = decoded<Map<String, DecisionAnswer>>(text)?.mapValues { (_, a) -> a.probabilities.ifEmpty { a.choice?.let { mapOf(it to (a.confidence ?: 0.0)) }.orEmpty() } }?.let(::Odds)

private val PAUSE = Regex("[,;\\n、，；。]+")
private val SENTENCE = Regex("(?<=[\\p{L}\\p{N}]{2}[.!?…])\\s+(?=\\p{Lu})|(?<=[。！？])|\\n+")
/** The parts of a text that may each name something else: asked about all of it, a model finds the first and misses the others. `and`: what joins two words in the language of the app. */
fun partsOf(text: String, and: String?): List<String> = text.split(SENTENCE).flatMap { it.split(PAUSE) }.flatMap { if (and == null) listOf(it) else it.split(and, ignoreCase = true) }
    .map { it.trim() }.filter { part -> part.any(Char::isLetterOrDigit) }.distinct().let { all -> if (all.size <= MOST_PARTS) all else all.take(MOST_PARTS - 1) + all.drop(MOST_PARTS - 1).joinToString(", ") }

private val LibraryItem.named get() = "«$title»" + if (composer.isNullOrBlank()) "" else " by $composer"
/** Said once for all: each question quotes the homework it is about, as with all of them here the words of one would answer for another. */
private val HOMEWORK = buildJsonObject { put("about", "Homework given by a music teacher. Each question quotes the homework it is about.") }
private const val QUOTED = 500
private fun homework(text: String) = "the homework «${text.take(QUOTED)}»"

// ---------- Which materials a text names ----------

/** The question about some `texts`, each cut in parts and with the materials it may be about. `cut`: not all of the library was sent, so that "none of these" says little. */
class TieAsk(val texts: List<Pair<String, List<String>>>, private val items: List<Map<String, LibraryItem>>, private val cut: Boolean) {
    val ask = decision(HOMEWORK, buildMap { texts.forEachIndexed { i, (text, parts) ->
        val offered = items[i].mapValues { it.value.named } + (NONE to "None of these, or no material is named")
        parts.forEachIndexed { k, part -> put("t$i.$k", choice(if (parts.size == 1) "Which material of the library is ${homework(text)} about?" else "In ${homework(text)}, which material of the library is this part about: «$part»?", offered)) }
        if (parts.size > 1) put("t$i", choice("Which material of the library is ${homework(text)} about?", offered))
    } })
    /** What each text names. */
    fun read(odds: Odds): List<Named> = texts.mapIndexed { i, (_, parts) ->
        val own = parts.indices.map { "t$i.$it" }; val tops = own.map { odds.top(it) }; val whole = if (parts.size > 1) "t$i" else "t$i.0"
        val found = parts.zip(tops).mapNotNull { (part, top) -> items[i][top]?.let { it to part } }.groupBy({ it.first }, { it.second }).ifEmpty { items[i][odds.top(whole)]?.let { mapOf(it to parts) }.orEmpty() }
        Named(found, if (found.isEmpty()) !cut && odds.of(whole, NONE) >= CERTAIN else odds.leansTo(items[i].filterValues { it in found }.keys, own))
    }
}
/** The materials a text names, each with the parts that do. `sure`: nothing of it was left in doubt. */
class Named(val items: Map<LibraryItem, List<String>>, val sure: Boolean)

// ---------- Which sections, and how to practice them ----------

/** A homework and what is known of its materials: with `tied`, the ones chosen by the musician. */
class Naming(val text: String, val parts: List<String>, val named: Named, val tied: List<Picked> = emptyList())
private val NUMBER = Regex("\\d+")
private fun numbersIn(text: String) = NUMBER.findAll(text).take(MOST_NUMBERS).map { n -> n.value.toIntOrNull() to "What is the number ${n.value} in «…${text.substring(maxOf(0, n.range.first - 30), minOf(text.length, n.range.last + 21))}…»?" }.toList()
/** Whether a number is spelled out: those are not read here. Asked of each part without its figures, which would hide the letters beside them. */
private fun MutableMap<String, JsonObject>.askLetters(id: String, parts: List<String>) = parts.forEachIndexed { n, part -> put("$id$n", choice("Which of these is in «${part.replace(NUMBER, "…")}»?", mapOf("letters" to "A number of minutes or hours, or a tempo, spelled out as a word: \"ten minutes\", \"half an hour\"", "nothing" to "Neither a duration nor a tempo"))) }
private fun Odds.inLetters(id: String, parts: List<String>) = parts.indices.any { top("$id$it") != "nothing" }
/** The note value drawn beside a tempo. One written in words is not read here: the model takes a "semiminima" for a sixteenth. */
private fun noteIn(text: String) = if ("♩" in text) NoteVal.quarter else if ("♪" in text) NoteVal.eighth else null
private const val WHICH_NOTE = "Does the text name, in words, the note value that the metronome beats?"
private fun namesNote(text: String) = whether("$WHICH_NOTE «$text»", "Yes, such as quarter note, crotchet or half note", "No")

/** The second question: which sections of the materials found are meant and, for a homework to plan, when and how. `methods`: of its subject; null when only the sections are asked. */
class DetailAsk(private val all: List<Naming>, private val sections: Map<Int, List<Segment>>, private val methods: List<List<String>>? = null) {
    private fun chosen(at: Int, item: LibraryItem) = all[at].tied.find { it.item == item.id }?.sections.orEmpty()
    private fun partsOf(at: Int, item: LibraryItem) = all[at].named.items.getValue(item)
    private val questions = buildMap { all.forEachIndexed { i, one ->
        one.named.items.keys.forEachIndexed { j, item ->
            val labels = sections[item.id].orEmpty().withIndex().associate { (n, s) -> "s$n" to s.label }
            if (labels.isNotEmpty() && chosen(i, item).isEmpty()) partsOf(i, item).forEachIndexed { k, part -> put("t$i.i$j.$k", choice("In ${homework(one.text)}, if this part is about ${item.named}, which section of it is to be practiced: «$part»?", labels + (NONE to "All of it, or no section is named"))) }
            methods?.get(i)?.forEachIndexed { n, method -> put("t$i.i$j.m$n", whether("Does ${homework(one.text)} ask to practice ${item.named} with the method «$method»?", "Yes, it says so", "No, or it does not say")) }
        }
        if (methods != null) {
            put("t$i.often", choice("How often does ${homework(one.text)} ask to practice?", mapOf("daily" to "Every day", "alternate" to "Every other day", "few" to "Two or three times", "once" to "Once", "named" to "On days of the week it names, or by a date", UNSAID to "It does not say")))
            askLetters("t$i.l", one.parts)
            val numbers = numbersIn(one.text); val m = one.named.items.keys.withIndex()
            numbers.forEachIndexed { n, (_, ask) -> put("t$i.n$n", choice("In ${homework(one.text)}: ${ask.replaceFirstChar { it.lowercase() }}", m.associate { (j, item) -> "i$j" to "The metronome tempo for ${item.named}" } + m.associate { (j, item) -> "min$j" to "The minutes to spend on ${item.named}" } + mapOf("later" to "A metronome tempo for a later week", OTHER to "Part of a title or of an opus, a number of bars, or something else"))) }
            if (numbers.isNotEmpty()) put("t$i.note", namesNote(one.text))
        }
    } }
    /** Null when there is nothing left to ask. */
    val ask = if (questions.isEmpty()) null else decision(HOMEWORK, questions)

    /** The materials of a homework with their sections, and whether nothing of it was left in doubt. */
    fun picked(at: Int, odds: Odds?): Pair<List<Picked>, Boolean> {
        var sure = all[at].named.sure
        return all[at].named.items.keys.mapIndexed { j, item ->
            val own = sections[item.id].orEmpty(); val given = chosen(at, item); if (own.isEmpty() || given.isNotEmpty()) return@mapIndexed Picked(item.id, given)
            val asked = partsOf(at, item).indices.map { "t$at.i$j.$it" }
            val found = asked.flatMap { q -> odds?.get(q).orEmpty().filterValues { it >= SHARE }.takeIf { NONE !in it && it.values.sum() >= TOGETHER }?.keys.orEmpty() }.toSet()
            if (odds?.leansTo(found, asked) != true) sure = false
            Picked(item.id, own.filterIndexed { n, _ -> "s$n" in found }.map { it.id })
        } to sure
    }
    /** What to do for a homework, on which of its days; null when something of it was not clear. */
    fun plan(at: Int, odds: Odds, of: HomeworkFacts, spread: Spread = Spread.few): HomeworkPlan? {
        val (picked, sure) = picked(at, odds); val often = odds.top("t$at.often"); if (!sure || odds["t$at.often"].isEmpty() || odds.of("t$at.often", "named") >= SHARE || odds.inLetters("t$at.l", all[at].parts) || odds.of("t$at.note", YES) > 1 - SURE) return null
        val one = all[at]; val numbers = numbersIn(one.text).mapIndexed { n, (value, _) -> (odds.top("t$at.n$n") ?: return null) to value }; val days = of.days.sorted()
        val on = when (often) { "daily" -> days; "alternate" -> days.filterIndexed { i, _ -> i % 2 == 0 }; "once" -> days.take(1); "few" -> days.spread(3)
            // It does not say, or not clearly: some days, for the musician to change.
            else -> days.filter { it !in of.taught }.ifEmpty { days }.let { free -> when (spread) { Spread.two -> free.spread(2); Spread.few -> free.spread(4); Spread.daily -> free } } }
        return HomeworkPlan(of.homework, of.subject, one.named.items.keys.mapIndexed { j, item ->
            // Of several tempos the first: the others are for the weeks after.
            val bpm = numbers.find { it.first == "i$j" }?.second?.takeIf { item.kind.tempo && it in BPM_MIN..BPM_MAX }
            PlanEntry(picked[j], tempo = bpm?.let { Tempo(it, noteIn(one.text) ?: item.noteVal ?: NoteVal.quarter) }, minutes = numbers.find { it.first == "min$j" }?.second?.takeIf { it in 5..60 } ?: 0,
                methods = methods?.get(at).orEmpty().filterIndexed { n, _ -> odds.of("t$at.i$j.m$n", YES) >= CERTAIN }.take(3), days = on)
        }.ifEmpty { listOf(PlanEntry(days = on)) })
    }
}
/** At most `n` of them, as far apart as they can be. */
private fun List<String>.spread(n: Int) = if (size <= n) this else (0..<n).map { this[it * size / n] }

// ---------- A session told in words ----------

/** What was told, asked one field at a time: the words themselves stay as they are, in the notes. */
class ToldAsk(private val asked: LogAsk) {
    private val words = asked.said; private val facts = asked.facts
    /** The sections by id or, without any, the whole under "". */
    private val places = if (facts.sections.isEmpty()) mapOf("" to "the whole of «${facts.title}»") else asked.sections.keys.zip(facts.sections).associate { (id, s) -> id to "the section «${s.second}»" }
    private val sentences = words.split(SENTENCE).filter { it.isNotBlank() }; private val parts = partsOf(words, null); private val numbers = numbersIn(words)
    val ask = decision(buildJsonObject { put("what the musician says of the practice session", words); put("material", facts.title) }, buildMap {
        places.forEach { (id, place) ->
            if (id.isNotEmpty()) put("$id.done", choice("Did the musician practice $place in this session?", mapOf(YES to "Yes, it says so", "no" to "No, or it is not mentioned, or it is only planned for later")))
            put("$id.quality", choice("What does the musician say of the quality of the playing of $place?", mapOf(UNSAID to "Nothing: the text gives no judgement of how well it was played", "1" to "Very poor", "2" to "Poor", "3" to "Fair", "4" to "Good", "5" to "Very good")))
            put("$id.relaxation", choice("How relaxed was the body while playing $place?", mapOf(UNSAID to "The text says nothing of tension or ease here", "1" to "Very tense or stiff", "2" to "Tense or stiff", "3" to "In between", "4" to "Relaxed", "5" to "Very relaxed")))
            put("$id.memory", choice("Was $place played from memory?", mapOf(YES to "Yes, from memory", "no" to "No, the text says it was not from memory", UNSAID to "The text does not say")))
            facts.methods.forEachIndexed { n, method -> put("$id.m$n", whether("Was $place practiced with the method «$method»?", "Yes, the text says so", "No, or the text does not say")) }
        }
        val named = places.filterKeys { it.isNotEmpty() }
        val kinds = (if (facts.tempo) mapOf("bpm" to "The metronome tempo of the whole session") + named.map { (id, place) -> "$id.bpm" to "The metronome tempo of $place" } else emptyMap()) + ("minutes" to "The minutes of the whole session") + named.map { (id, place) -> "$id.minutes" to "The minutes spent on $place" } + (OTHER to "Something else")
        numbers.forEachIndexed { n, (_, ask) -> put("n$n", choice(ask, kinds)) }
        if (facts.tempo && numbers.isNotEmpty()) put("note", namesNote(words))
        askLetters("l", parts)
        sentences.forEachIndexed { n, s -> put("w$n", choice("What does this sentence speak of: «$s»?", mapOf("next" to "Only of what to work on next time", "past" to "Of what was done, or how it went"))) }
    })
    /** Null when something that was said is not clear: the other model reads it then. */
    fun read(odds: Odds): Told? {
        if (odds.inLetters("l", parts) || odds.of("note", YES) > 1 - SURE) return null
        // All of it about next time: nothing was done that this could mark.
        val next = sentences.filterIndexed { n, _ -> odds.top("w$n") == "next" }; if (next.size == sentences.size) return null
        val said = numbers.mapIndexed { n, (value, _) -> (odds.top("n$n") ?: return null) to value }; val note = noteIn(words)
        // The last one is the one reached.
        fun number(kind: String, most: IntRange) = said.lastOrNull { it.first == kind }?.second?.takeIf { it in most }
        val all = number("bpm", BPM_MIN..BPM_MAX)
        val marks = places.keys.mapNotNull { id ->
            val bpm = number("$id.bpm", BPM_MIN..BPM_MAX); val minutes = number("$id.minutes", 1..180); val methods = facts.methods.filterIndexed { n, _ -> odds.of("$id.m$n", YES) >= CERTAIN }
            val memory = odds.top("$id.memory", CERTAIN)?.takeIf { it != UNSAID }; val confidence = odds.rating("$id.quality"); val relaxation = odds.rating("$id.relaxation")
            // What is said of a section says that it was studied, also where the model does not put the two together; not where it is certain of the contrary.
            val told = bpm != null || minutes != null || (memory != null || confidence != null || relaxation != null || methods.isNotEmpty()) && odds.of("$id.done", "no") < CERTAIN
            if (id.isNotEmpty() && !told && odds.of("$id.done", YES) < CERTAIN) { if (odds.of("$id.done", "no") >= SURE) return@mapNotNull null else return null }
            if (id.isEmpty() && !told && all == null) return@mapNotNull null
            (bpm ?: all).let { tempo -> SegmentMark(asked.sections[id], bpm = tempo, noteVal = note.takeIf { tempo != null }, minutes = minutes, confidence = confidence, relaxation = relaxation, fromMemory = memory?.let { it == YES }, methods = methods.ifEmpty { null }, assisted = if (methods.isEmpty()) null else true) }
        }
        return Told(marks, number("minutes", 1..600), if (next.isEmpty()) words else (sentences - next.toSet()).joinToString(" "), next.joinToString(" "))
    }
}
/** From 1 to 5, between the levels it leans to; null where the text may have said nothing. */
private fun Odds.rating(question: String): Int? {
    val all = this[question]; if (all.isEmpty() || (all[UNSAID] ?: 1.0) > HINT) return null
    val levels = all.mapNotNull { (level, p) -> level.toIntOrNull()?.let { it to p } }; val sum = levels.sumOf { it.second }
    return if (sum <= 0) null else (levels.sumOf { (level, p) -> level * p } / sum).roundToInt().coerceIn(1, 5)
}
