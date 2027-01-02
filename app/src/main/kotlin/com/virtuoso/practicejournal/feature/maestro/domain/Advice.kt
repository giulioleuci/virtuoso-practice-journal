package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.EntryRef
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.core.domain.daysBetween
import com.virtuoso.practicejournal.core.domain.inheritMark
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.marksFor
import com.virtuoso.practicejournal.core.domain.plain
import com.virtuoso.practicejournal.core.domain.speed
import com.virtuoso.practicejournal.core.domain.tempo
import kotlinx.serialization.Serializable

// ---------- What is asked: field by field, never a record of the journal ----------

@Serializable class AdviceRequest(
    val language: String, val today: String, val scope: String, val musician: String? = null, /** What the musician says about today. */ val wish: String? = null, val subjects: List<SubjectAsk>, val tasks: List<TaskAsk>, val materials: List<MaterialAsk>, val outside: List<LineAsk> = emptyList(), val declined: List<DeclinedAsk> = emptyList(), val lessonDay: LessonDayAsk? = null, val choices: Behaviour? = null,
)
@Serializable class LessonDayAsk(val hours: Double, /** Minutes of practice that fit; null when the tasks have none. */ val budget: Int? = null)
@Serializable class SubjectAsk(val name: String, val methods: List<String>, val nextLesson: String? = null)
@Serializable class TaskAsk(val id: String, val subject: String, val title: String, /** How insistently it was skipped, 1 to 3. */ val skipped: Int = 0, val notes: String? = null, val lines: List<LineAsk>)
@Serializable class MaterialAsk(
    val id: String, val title: String, val composer: String? = null, val catalogue: String? = null, val kind: String, val homework: Boolean = false, val performance: String? = null, /** The sections still behind for the performance. */ val neverStudied: List<String> = emptyList(), val weak: List<String> = emptyList(), val teacherAnswers: Int = 0,
    val notes: String? = null, val homeworkText: List<String> = emptyList(), val answers: List<String> = emptyList(),
)
@Serializable class LineAsk(
    val id: String, val material: String? = null, val label: String, val why: String? = null, val target: String? = null, /** The note value a tempo proposed for it counts; null: it takes none. */ val note: String? = null, /** A question about it waits for the teacher. */ val asked: Boolean = false, val minutes: Int = 0, val methods: List<String> = emptyList(), val tempoRule: Boolean = false,
    val daysSince: Int? = null, val held: Int = 0, val cleanBest: String? = null, val methodBest: String? = null, val minutes28: Int = 0, val notes: String? = null, val results: List<ResultAsk> = emptyList(),
)
@Serializable class ResultAsk(val date: String, val tempo: String? = null, val quality: Int? = null, val relaxation: Int? = null, val fromMemory: Boolean? = null, val methods: List<String> = emptyList(), val minutes: Int? = null, val notes: String? = null)
@Serializable class DeclinedAsk(val kind: String, val line: String? = null, val task: String? = null)

/** A tempo as a model reads it. */
val Tempo.asked get() = "$bpm ${noteVal.key}"

/** One result of a line. */
class LineResult(val date: String, val mark: SegmentMark, val minutes: Int?, val notes: String? = null)
/** The one result a session gives for `e`: its own or, from its parts, the slowest of the clean ones. */
fun resultFor(e: EntryRef, marks: List<SegmentMark>): SegmentMark? = marksFor(e, marks).let { all -> if (all.size < 2) all.firstOrNull() else all.filter { it.isClean }.ifEmpty { null }?.let { inheritMark(e, it) } ?: all[0] }

/** What the results of a line say, the newest last: worked out here, so that no model has to. */
class Figures(val results: List<LineResult>, today: String) {
    private val clean = results.filter { it.mark.isClean && it.mark.tempo != null }
    val daysSince = results.lastOrNull()?.let { daysBetween(it.date, today) }
    val firstClean = clean.firstOrNull()?.mark?.tempo
    val cleanBest = clean.mapNotNull { it.mark.tempo }.maxByOrNull { it.speed }
    /** How many clean results from the first at the best tempo up to the last: 5 is five sessions without going faster. */
    val held = clean.size - clean.indexOfFirst { it.mark.tempo?.speed == cleanBest?.speed }.coerceAtLeast(0)
    val methodBest = results.filter { !it.mark.isClean && it.mark.tempo != null }.maxByOrNull { it.mark.tempo!!.speed }?.mark
    val relaxation = results.lastOrNull { it.mark.relaxation != null }?.mark?.relaxation
    val evidence = Evidence(clean.takeLast(5).mapNotNull { it.mark.tempo }, methodBest?.tempo, daysSince, results.lastOrNull { it.mark.confidence != null }?.mark?.confidence)
}
/** The figures shown beside a proposal, from the journal and not from the model. */
@Serializable data class Evidence(val clean: List<Tempo> = emptyList(), val withMethods: Tempo? = null, val days: Int? = null, val confidence: Int? = null)

/** A line as it was when it was asked about. `task`: null for what is outside today. `tempo`: its material has one. `ruled`: the app decides it. */
class LineFacts(val task: Int?, val item: Int?, val subject: Int, val entry: SegmentEntry, val tempo: Boolean, val figures: Figures, val ruled: Boolean = entry.progression != null, val asked: Boolean = false) {
    /** The note value of a tempo proposed for it; null when none may be. */
    val note = if (tempo && !ruled) figures.cleanBest?.let { entry.noteVal ?: it.noteVal } else null
}
/** A question about the day with the way back from its ids to the journal: the model can name nothing it was not shown. `minutes`: planned on each task. `cut`: not all of the day fitted. */
class AdviceAsk(
    val text: String, val lines: Map<String, LineFacts>, val tasks: Map<String, Pair<Int, Int?>>, val minutes: Map<Int, Int>, val methods: Map<Int, List<String>>, val declined: Set<String>, val lessons: Boolean, val cut: Boolean, /** The musician said something about today. */ val wish: Boolean = false,
    val behaviour: Behaviour = Behaviour(), /** The tasks a session may start with, while any of them is a warm-up. */ val warmups: Set<String> = emptySet(), val lessonDay: Boolean = false,
)

// ---------- What is answered ----------

@Serializable enum class ProposalKind { /** Begin with this task. */ start, method, minutes, tempo, /** Practice today something outside today. */ add, /** A question for the teacher. */ ask, /** Put this task off to tomorrow. */ later, none; /** About a task, and none of its lines. */ val ofTask get() = this == start || this == later }
@Serializable private class AdviceAnswer(val reading: String = "", val proposals: List<ProposalAnswer> = emptyList())
@Serializable private class ProposalAnswer(val kind: String = "", val task: String = "", val line: String = "", val why: String = "", val methods: List<String> = emptyList(), val minutes: Int = 0, val bpm: Int = 0, val text: String = "")
/** `why` comes before the values: the reason is written before a number is picked. A kind switched off cannot be written. */
fun adviceSchema(kinds: Set<ProposalKind>) = schema("reading" to STRING, "proposals" to listOfEach(schema(
    "kind" to oneOf((kinds + ProposalKind.none).map { it.name }), "task" to STRING, "line" to STRING, "why" to STRING, "methods" to listOfEach(STRING), "minutes" to INTEGER, "bpm" to INTEGER, "text" to STRING,
)))

/** One change to accept or refuse. `entry`: the line as it was, so that a later change of it is noticed. */
@Serializable data class Proposal(
    val kind: ProposalKind, val task: Int? = null, val item: Int? = null, val entry: SegmentEntry = SegmentEntry(), val why: String, val methods: List<String> = emptyList(), val minutes: Int = 0, val tempo: Tempo? = null, val text: String = "", val evidence: Evidence = Evidence(),
) { val about get() = aboutOf(kind, item, entry.key, task) }
/** What makes two proposals the same, on any day. */
fun aboutOf(kind: ProposalKind, item: Int?, key: String, task: Int?) = "$kind:${item ?: "task$task"}:$key"
/** One turned down on `day`. */
@Serializable data class Declined(val about: String, val day: String)
/** The advice of a day, or about one `task` of it, after what the musician said of the day. `sha`: of what was asked. `answered`: every proposal was accepted or refused. */
@Serializable data class Advice(val task: Int? = null, val day: String, val at: Long, val model: String, val reading: String, val proposals: List<Proposal>, val sha: String, val cut: Boolean = false, val answered: Boolean = false, val wish: String = "")

/** What an answer is worth: null when nothing of it can be used, and then what was `wrong`. */
class Checked<T>(val value: T?, val wrong: List<String> = emptyList())
internal inline fun <reified T> decoded(text: String): T? = try { json.decodeFromString<T>(answerIn(text)) } catch (_: IllegalArgumentException) { null }
internal const val NOT_JSON = "the answer was not the JSON asked for"
internal const val WHY = 400
private const val READING = 700
/** Longest word about today, and about oneself. */
const val MOST_WISH = 200
const val MOST_ABOUT = 500
/** The names among `offered` a model meant, written as the subject writes them; null for one that is not there. */
internal fun named(methods: List<String>, offered: List<String>) = methods.map { m -> offered.find { plain(it) == plain(m) } }.distinct()

/** The real boundary: whatever the model was told, only what passes here is ever shown. */
fun checkAdvice(text: String, asked: AdviceAsk): Checked<Pair<String, List<Proposal>>> {
    val answer = decoded<AdviceAnswer>(text) ?: return Checked(null, listOf(NOT_JSON))
    val good = mutableListOf<Proposal>(); val wrong = mutableListOf<String>(); val minutes = asked.minutes.toMutableMap()
    val real = answer.proposals.filter { it.kind != ProposalKind.none.name }
    for (p in real) {
        val found = proposalOf(p, asked, minutes)
        val problem = found.exceptionOrNull()?.message ?: found.getOrThrow().let { new ->
            val all = asked.behaviour.most; val most = when (new.kind) { ProposalKind.start, ProposalKind.ask -> 1; ProposalKind.add -> asked.behaviour.extra; else -> all }
            if (new.about in asked.declined) "already turned down" else if (new.task != null && good.any { it.task == new.task && (it.kind == ProposalKind.later || new.kind == ProposalKind.later) }) "the task is put off or worked on, not both" else if (good.any { it.about == new.about } || good.count { it.kind == new.kind } >= most || good.size >= all) "one too many" else null
        }
        if (problem != null) wrong += "${said(p.kind, 20)} ${said(p.line.ifEmpty { p.task }, 20)}: $problem"
        else found.getOrThrow().let { new -> good += new; if (new.kind == ProposalKind.minutes) minutes[new.task!!] = minutes.getOrDefault(new.task, 0) - (new.entry.minutes ?: 0) + new.minutes }
    }
    return if (real.isNotEmpty() && good.isEmpty()) Checked(null, wrong) else Checked(prose(answer.reading, asked.behaviour.room(READING)) to good, wrong)
}
private fun proposalOf(p: ProposalAnswer, asked: AdviceAsk, planned: Map<Int, Int>): Result<Proposal> = runCatching {
    val kind = ProposalKind.entries.find { it.name == p.kind } ?: error("unknown kind"); val b = asked.behaviour; val why = prose(p.why, b.room(WHY)); check(why.isNotEmpty()) { "\"why\" is empty" }
    check(kind in b.proposals) { "this kind is switched off" }
    if (kind == ProposalKind.later) check(asked.wish || asked.lessonDay) { "nothing was said about having less time today" }
    if (kind == ProposalKind.start) check(asked.warmups.isEmpty() || p.task in asked.warmups) { "the session starts with a warm-up" }
    if (kind.ofTask) return@runCatching (asked.tasks[p.task] ?: error("unknown task")).let { (id, item) -> Proposal(kind, id, item, why = why) }
    val line = asked.lines[p.line] ?: error("unknown line"); val e = line.entry
    val base = Proposal(kind, line.task, line.item, e, why, evidence = line.figures.evidence)
    if (kind == ProposalKind.add) { check(!asked.lessonDay) { "a lesson day takes nothing more" }; check(line.task == null) { "the line is planned today already" }; check(p.minutes in 5..30) { "minutes must be from 5 to 30" }; return@runCatching base.copy(minutes = p.minutes) }
    if (kind == ProposalKind.ask) { val text = said(p.text, 301); check(asked.lessons) { "there is no teacher to ask" }; check(line.item != null) { "the line has no material" }; check(!line.asked) { "a question about it is waiting already" }; check(text.length in 10..300) { "\"text\" must be from 10 to 300 characters" }; return@runCatching base.copy(text = text) }
    check(line.task != null) { "the line is not planned today" }; check(asked.tasks[p.task]?.first == line.task) { "the line is not of that task" }
    when (kind) {
        ProposalKind.method -> {
            val methods = named(p.methods, asked.methods[line.subject].orEmpty())
            check(null !in methods) { "a method is not of the subject" }; check(methods.isNotEmpty() && (b.methods == 0 || methods.size <= b.methods)) { if (b.methods == 0) "one or more methods" else "one to ${b.methods} methods" }; check(methods.any { it !in e.methods.orEmpty() }) { "the methods are planned already" }
            base.copy(methods = methods.filterNotNull())
        }
        ProposalKind.minutes -> {
            check(p.minutes in 5..60) { "minutes must be from 5 to 60" }; check(p.minutes != e.minutes) { "it has those minutes already" }; check(!asked.lessonDay || p.minutes < (e.minutes ?: 0)) { "no minutes are raised on a lesson day" }
            check(planned.getOrDefault(line.task, 0) - (e.minutes ?: 0) + p.minutes <= 180) { "more than 180 minutes on one task" }
            base.copy(minutes = p.minutes)
        }
        else -> {
            check(line.tempo && !line.ruled) { "the app decides the tempo of this line" }; val best = line.figures.cleanBest ?: error("no clean tempo to start from")
            val next = Tempo(p.bpm, line.note!!); check(p.bpm in BPM_MIN..BPM_MAX && next != e.tempo) { "not a new tempo" }
            check(next.speed >= best.speed * 0.5 && next.speed * 100 <= best.speed * (100 + b.faster) + 1e-6) { "too far from the best clean tempo" }
            check(next.speed <= best.speed || (line.figures.relaxation ?: 5) > b.relaxation) { "relaxation comes before speed" }
            base.copy(tempo = next)
        }
    }
}
