package com.virtuoso.practicejournal.feature.practice.state

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.Task
import com.virtuoso.practicejournal.core.domain.TaskLinkType
import com.virtuoso.practicejournal.core.domain.TaskPrefill
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.covers
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.members
import com.virtuoso.practicejournal.core.domain.sectionIds
import com.virtuoso.practicejournal.core.state.Calendar
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.SectionEvidence
import com.virtuoso.practicejournal.feature.library.domain.pieceEvidence
import com.virtuoso.practicejournal.feature.planning.data.RoutineRepository
import com.virtuoso.practicejournal.feature.planning.data.TaskRepository
import com.virtuoso.practicejournal.feature.planning.state.TaskForm
import com.virtuoso.practicejournal.feature.practice.data.Drafts
import com.virtuoso.practicejournal.feature.practice.domain.SectionChanges
import com.virtuoso.practicejournal.feature.practice.domain.hasContent
import com.virtuoso.practicejournal.feature.practice.domain.startingSections
import com.virtuoso.practicejournal.feature.practice.domain.todaysTask
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.sessions.data.SessionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository
import com.virtuoso.practicejournal.feature.today.domain.DiaryOrder
import com.virtuoso.practicejournal.feature.today.domain.sortDiaryTasks

/** Less than this on the practice clock, with nothing entered, is not practice. */
private const val NOTHING_MS = 60_000L

/** The sections of `item` to practice, being chosen. `planned`: today's task on it, if there is one; `studied`: what the journal says of each section. */
@Stable
class StudyChoice(val item: LibraryItem, val planned: Task?, val studied: List<SectionEvidence>, first: List<Int>) {
    var whole by mutableStateOf(first.isEmpty())
    var picked by mutableStateOf(first); private set
    fun pick(id: Int, on: Boolean) { picked = if (on) picked + id else picked - id }
    /** In the order of the material; none for the whole of it. */
    val sections by live { if (whole) emptyList() else studied.mapNotNull { it.segmentId }.filter { it in picked } }
    val valid by live { whole || sections.isNotEmpty() }
}
/** Today's `task` plans other sections than the `chosen` ones of `item`: change it? `section`: where to start. */
class StudyChange(val item: LibraryItem, val task: Task, val chosen: List<Int>, val section: Int?) { val changes = SectionChanges(task.plan.sectionIds(), chosen) }

/** "Practice" on a material: opens today's task on it, or makes one, after asking what there is to ask. `practicing`, the task in practice, outlives the visit's absence from the screen; `made`: the tasks born this way, which go if nothing comes of them. */
@Stable
class StudyModel(
    practicing: MutableState<Int?>, private val made: MutableSet<Int>, private val drafts: Drafts, private val draftOf: (Task) -> Draft, private val sessions: SessionRepository, private val tasks: TaskRepository, private val routines: RoutineRepository, private val library: LibraryRepository,
    private val subjects: SubjectRepository, private val questions: QuestionRepository, private val clock: Clock, private val calendar: Calendar, private val feedback: Feedback, private val t: Texts,
) {
    private var practicing by practicing
    val task by live { tasks[this.practicing]?.takeIf { it.active } }
    var choice by mutableStateOf<StudyChoice?>(null)
    var change by mutableStateOf<StudyChange?>(null)

    private fun planned(fits: (Task) -> Boolean) = todaysTask(sortDiaryTasks(tasks.on(calendar.today), routines.active(), DiaryOrder.routine, t.lang.locale), { drafts[it.draftScope] != null }, fits)
    /** `section`: only that one. */
    fun start(item: LibraryItem, section: Int? = null) {
        val sections = library.sectionsOf(item.id)
        // A task that joins several materials is linked to none, but plans the section all the same.
        if (section != null) planned { task -> task.plan.any { it.covers(section) } }?.let { return open(it.id, section) }
        val task = planned { it.itemId == item.id }
        if (section != null) study(item, task, task?.plan?.sectionIds().orEmpty() + section, section)
        else if (sections.isEmpty()) study(item, task, emptyList())
        else sessions.ofItem(item.id).let { past -> choice = StudyChoice(item, task, pieceEvidence(null, sections, past).sections, task?.plan?.sectionIds() ?: startingSections(sections, past.firstOrNull())) }
    }
    fun confirm() { choice?.let { choice = null; study(it.item, it.planned, it.sections) } }
    private fun study(item: LibraryItem, task: Task?, chosen: List<Int>, section: Int? = null) {
        val change = task?.let { StudyChange(item, it, chosen, section) }
        if (change == null) make(item, chosen) else if (!change.changes.any) open(change.task.id, section)
        // What was entered on sections cannot pass to the whole material, nor the other way round.
        else if (kept(change.task).any { (it == null) != chosen.isEmpty() }) make(item, chosen) else this.change = change
    }
    /** The sections of a task with something entered or logged today, null for the whole material: they stay in its plan. */
    private fun kept(task: Task) = (drafts[task.draftScope]?.marks.orEmpty().filter { it.hasContent } + sessions.ofTask(task.id).filter { it.date == calendar.today }.flatMap { it.marks }).flatMap { it.members.ifEmpty { listOf(null) } }.toSet()

    /** The answer to [change]: today's task plans the sections chosen, this once. */
    fun changeTask() { change?.let { asked -> change = null; feedback.attempt {
        val form = TaskForm(asked.task, TaskPrefill(), library, subjects, t).apply { pickSections((asked.chosen + kept(asked.task).filterNotNull()).distinct()) }
        tasks.updateTask(asked.task.id) { it.copy(plan = form.plan, customized = if (it.studyRoutineId != null || it.seriesRootId != null) true else it.customized) }; open(asked.task.id, asked.section)
    } } }
    /** The other answer. */
    fun makeAnother() { change?.let { change = null; make(it.item, it.chosen) } }
    private fun make(item: LibraryItem, sections: List<Int>) { feedback.attempt {
        val form = TaskForm(null, TaskPrefill(item.subjectId, item.id, sections), library, subjects, t)
        val id = tasks.createTask(Task(date = calendar.today, subjectId = item.subjectId, linkType = TaskLinkType.item, itemId = item.id, title = form.title, plan = form.plan, createdAt = 0)); made += id; open(id)
    } }
    private fun open(id: Int, section: Int? = null) {
        val task = tasks[id] ?: return
        section?.let { part -> task.plan.find { it.covers(part) }?.let { entry -> draftOf(task).update { it.copy(section = entry.key) } } }
        practicing = id
    }

    /** Back from the page that logs it. */
    fun resume(id: Int) { practicing = id }
    /** On to the page that logs it. */
    fun finish() { practicing = null }
    /** Closed without logging. */
    fun close() {
        val left = task; practicing = null
        if (left == null || !made.remove(left.id)) return
        val draft = draftOf(left); val asked = questions.of(left.itemId).any { it.createdAt >= left.createdAt }
        if (asked || draft.value.hasContent || draft.value.practiced(clock.now()) >= NOTHING_MS || sessions.ofTask(left.id).isNotEmpty()) return
        if (feedback.attempt { tasks.removeTasks(listOf(left.id)) }) draft.clear()
    }
}
