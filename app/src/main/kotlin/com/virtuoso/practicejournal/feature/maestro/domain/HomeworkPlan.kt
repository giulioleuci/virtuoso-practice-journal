package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.BPM_MAX
import com.virtuoso.practicejournal.core.domain.BPM_MIN
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.core.domain.Segment
import com.virtuoso.practicejournal.core.domain.TASK_NOTES
import com.virtuoso.practicejournal.core.domain.TASK_TITLE
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.Tempo
import com.virtuoso.practicejournal.feature.planning.domain.bulkTasks
import kotlinx.serialization.Serializable

// ---------- What is asked ----------

@Serializable class HomeworkRequest(val language: String, val today: String, val musician: String? = null, val homework: List<HomeworkAskRow>, val subjects: List<SubjectAsk>, val materials: List<HomeworkMaterial>, val days: List<DayAsk>)
@Serializable class HomeworkAskRow(val id: String, val text: String, val subject: String, val lesson: String, val nextLesson: String? = null, /** Tied by the musician. */ val materials: List<String> = emptyList())
@Serializable class HomeworkMaterial(val id: String, val subject: String, val title: String, val composer: String? = null, val catalogue: String? = null, val lastTempo: String? = null, val target: String? = null, val sections: List<SectionAsk> = emptyList())
@Serializable class SectionAsk(val id: String, val label: String, val bars: String? = null)
@Serializable class DayAsk(val date: String, val tasks: Int = 0, val off: Boolean = false, /** Hours of lesson on it. */ val lesson: Double? = null)

/** A homework that was asked about: its `subject` and the days its tasks may fall on. */
class HomeworkFacts(val homework: Assignment, val subject: Int, val days: Set<String>, /** Those to keep light, for their lessons. */ val taught: Set<String> = emptySet())
class HomeworkAsk(val text: String, val homework: Map<String, HomeworkFacts>, val materials: Map<String, LibraryItem>, val sections: Map<String, Segment>, val methods: Map<Int, List<String>>, val behaviour: Behaviour = Behaviour())

// ---------- What is answered ----------

@Serializable private class PlansAnswer(val plans: List<PlanAnswer> = emptyList())
@Serializable private class PlanAnswer(val homework: String = "", val material: String = "", val sections: List<String> = emptyList(), val why: String = "", val bpm: Int = 0, val note: String = "", val minutes: Int = 0, val methods: List<String> = emptyList(), val days: List<String> = emptyList())
/** `homework`: the ids of the question. Free to write, a model puts the words of the homework there. */
fun homeworkSchema(homework: Collection<String>) = schema("plans" to listOfEach(schema(
    "homework" to oneOf(homework.toList()), "material" to STRING, "sections" to listOfEach(STRING), "why" to STRING, "bpm" to INTEGER, "note" to oneOf(NoteVal.entries.map { it.key } + "none"), "minutes" to INTEGER, "methods" to listOfEach(STRING), "days" to listOfEach(STRING),
)))

/** What to do for one material of a homework; without a `picked` it is a task of its text alone. */
@Serializable data class PlanEntry(val picked: Picked? = null, val why: String = "", val tempo: Tempo? = null, val minutes: Int = 0, val methods: List<String> = emptyList(), val days: List<String> = emptyList())
/** The tasks proposed for a `homework`, kept as it was: once its words or its materials change, or it is planned, the proposal is gone. */
@Serializable data class HomeworkPlan(val homework: Assignment, val subject: Int, val entries: List<PlanEntry>, /** The answer it came with, in the history. */ val at: Long = 0) {
    /** It still speaks of the homework as it is, and has a day left. */
    fun fits(now: Assignment?, today: String) = now != null && now.text == homework.text && now.about == homework.about && entries.any { e -> e.days.isEmpty() || e.days.any { it >= today } }
    fun ahead(today: String) = copy(entries = entries.map { e -> e.copy(days = e.days.filter { it >= today }) })
    /** What it is about once accepted. */
    val about get() = entries.mapNotNull { it.picked }
    /** About other materials: those that stay keep what was proposed, a new one follows the days of the first. */
    fun about(next: List<Picked>) = copy(entries = next.map { p -> entries.find { it.picked?.item == p.item }?.copy(picked = p) ?: PlanEntry(p, days = entries[0].days) }.ifEmpty { listOf(PlanEntry(days = entries[0].days, minutes = entries[0].minutes)) })
}

private const val MOST_ENTRIES = 24
fun checkHomework(text: String, asked: HomeworkAsk): Checked<List<HomeworkPlan>> {
    val answer = decoded<PlansAnswer>(text) ?: return Checked(null, listOf(NOT_JSON)); val wrong = mutableListOf<String>()
    val rows = answer.plans.filter { p ->
        val given = asked.homework[p.homework]; val item = asked.materials[p.material]
        val problem = if (given == null) "unknown homework" else if (p.material.isNotEmpty() && item?.subjectId != given.subject) "unknown material, or of another subject" else null
        problem?.let { wrong += "${said(p.homework, 20)} ${said(p.material, 20)}: $it" }; problem == null
    }.take(MOST_ENTRIES)
    val plans = rows.groupBy { it.homework }.map { (id, all) ->
        val given = asked.homework.getValue(id); val tied = given.homework.about.orEmpty()
        fun entry(p: PlanAnswer, picked: Picked?) = asked.materials.values.find { it.id == picked?.item }.let { item -> PlanEntry(
            picked, prose(p.why, asked.behaviour.room(WHY)), p.bpm.takeIf { it in BPM_MIN..BPM_MAX && picked != null && item?.kind?.tempo != false }?.let { Tempo(it, NoteVal.entries.find { n -> n.key == p.note } ?: item?.noteVal ?: NoteVal.quarter) },
            p.minutes.takeIf { it in 5..60 } ?: 0, named(p.methods, asked.methods[given.subject].orEmpty()).filterNotNull().take(3), p.days.filter { it in given.days }.distinct().sorted(),
        ) }
        fun PlanAnswer.picked() = asked.materials[material]?.let { item -> Picked(item.id, sections.mapNotNull { asked.sections[it] }.filter { it.itemId == item.id }.map { it.id }.distinct()) }
        // What the musician tied by hand stays, with the sections they chose.
        val entries = if (tied.isEmpty()) all.distinctBy { it.material }.map { entry(it, it.picked()) }
        else tied.map { t -> all.find { it.picked()?.item == t.item }.let { own -> entry(own ?: all[0], if (t.sections.isEmpty() && own != null) own.picked() else t) } }
        HomeworkPlan(given.homework, given.subject, entries)
    }
    return if (plans.isEmpty() && answer.plans.isNotEmpty()) Checked(null, wrong) else Checked(plans, wrong)
}

/** The tasks a proposal makes, on its days. What to do is in their notes or, without a material, in their title. */
fun HomeworkPlan.tasks(items: List<LibraryItem>, sections: List<Segment>): List<Task> = entries.flatMap { e -> e.days.flatMap { date ->
    val made = if (e.picked == null) listOf(Task(date = date, subjectId = subject, linkType = TaskLinkType.free, title = homework.text.take(TASK_TITLE)))
    else bulkTasks(items.filter { it.id == e.picked.item }, sections, e.picked.sections, date, null).map { it.copy(executionNotes = homework.text.take(TASK_NOTES)) }
    made.map { it.copy(plan = it.plan.aimed(e.tempo, e.minutes, e.methods)) }
} }
