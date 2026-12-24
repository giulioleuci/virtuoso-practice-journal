package com.virtuoso.practicejournal.feature.questions.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.questions.data.QuestionRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** The questions for the teacher, for whatever shows or asks one. */
@Stable
class QuestionModels(private val questions: QuestionRepository, private val library: LibraryRepository, private val subjects: SubjectRepository, private val profiles: ProfileRepository, private val feedback: Feedback, private val t: Texts) {
    /** Questions are for a teacher: they come and go with the lessons. */
    val shown by live { profiles.shows(Feature.lessons) }
    fun sections(itemId: Int?) = live { library.sectionsOf(itemId) }
    /** The name of the section a question is about, deleted ones included. */
    fun sectionName(question: HelpRequest) = live { library.section(question.segmentId)?.label }
    fun title(itemId: Int) = live { library[itemId]?.title.orEmpty() }
    /** On a material: the open ones first, then the latest. */
    fun of(itemId: Int) = live { questions.of(itemId).sortedWith(compareBy<HelpRequest> { it.resolved }.thenByDescending { it.createdAt }) }
    /** The answers of the teacher on a material, the latest first. */
    fun answers(itemId: Int) = live { questions.of(itemId).filter { !it.answer.isNullOrEmpty() }.sortedByDescending { it.answeredAt ?: 0 } }
    /** How many questions on a subject wait for an answer. */
    fun waiting(subjectId: Int) = live { questions.on(subjectId).count { !it.resolved } }
    fun recap(subjectId: Int?) = RecapModel(subjectId, questions, library, subjects, feedback, t)

    // What writes answers whether it was saved.
    fun ask(itemId: Int, question: String, sectionId: Int?, done: String = t("help.questionSaved")) = feedback.attempt(done = done) { questions.ask(itemId, question, sectionId) }
    fun answer(question: HelpRequest, text: String) = feedback.attempt(done = t("toast.answerSaved")) { questions.answer(question.id, text) }
    fun resolve(question: HelpRequest, failed: String? = null) = feedback.attempt(failed, done = t("toast.markedResolved")) { questions.resolve(listOf(question.id)) }
    fun delete(id: Int) = feedback.attempt { questions.delete(id) }
}

/** The questions about one material. */
class AskedOn(val item: LibraryItem?, val questions: List<HelpRequest>)

/** All the questions, or those of one subject: the open ones to ask at the lesson, and the answered ones. */
@Stable
class RecapModel(subjectId: Int?, private val questions: QuestionRepository, private val library: LibraryRepository, private val subjects: SubjectRepository, private val feedback: Feedback, private val t: Texts) {
    var answered by mutableStateOf(false)
    private val shown by live { (if (subjectId == null) questions.all() else questions.on(subjectId)).filter { it.resolved == answered }.sortedByDescending { it.createdAt } }
    /** By subject and material; the ones on no material come under no subject. */
    val groups by live {
        val items = library.active().associateBy { it.id }; val all = subjects.all().associateBy { it.id }
        shown.groupBy { all[items[it.itemId]?.subjectId] }.map { (subject, asked) -> subject to asked.groupBy { it.itemId }.map { (id, them) -> AskedOn(items[id], them) } }
    }
    fun resolveAll() = feedback.attempt(done = t("toast.allMarkedResolved")) { questions.resolve(shown.map { it.id }) }
}
