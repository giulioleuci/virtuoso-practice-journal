package com.virtuoso.practicejournal.feature.questions.data

import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.SessionTarget
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.library.domain.MaterialUser
import com.virtuoso.practicejournal.feature.questions.domain.questionsOn
import kotlinx.serialization.json.add

/** Questions for the teacher, on a material or one of its sections. */
class QuestionRepository(private val questions: Table<HelpRequest>, private val library: LibraryRepository, private val clock: Clock) : MaterialUser {
    fun all(): List<HelpRequest> = questions.rows()
    fun of(itemId: Int?): List<HelpRequest> = if (itemId == null) emptyList() else questions.rows("{itemId} = ?", itemId)
    /** The ones about the materials of a subject. */
    fun on(subjectId: Int): List<HelpRequest> = questionsOn(subjectId, all(), library.active())
    fun countOpen(): Int = questions.count("COALESCE({resolved}, 0) = 0")
    fun countOpen(itemId: Int): Int = questions.count("{itemId} = ? AND COALESCE({resolved}, 0) = 0", itemId)
    /** The materials the teacher answered something about. */
    fun answered(): Map<Int, Int> = questions.rows("{answer} IS NOT NULL AND {itemId} IS NOT NULL").filter { !it.answer.isNullOrEmpty() }.groupingBy { it.itemId!! }.eachCount()

    /** `subjectId`: of a question on no material. */
    fun ask(itemId: Int?, question: String, segmentId: Int? = null, subjectId: Int? = null) = questions.add(HelpRequest(itemId = itemId, segmentId = segmentId, subjectId = subjectId.takeIf { itemId == null }, question = question.trim(), createdAt = clock.now()))
    /** One that came up in a session, which may have been on no material. */
    fun ask(target: SessionTarget, sessionId: Int, question: String, segmentId: Int?, at: Long) =
        questions.add(HelpRequest(sessionId = sessionId, taskId = target.taskId, itemId = target.itemId, subjectId = target.subjectId.takeIf { target.itemId == null }, segmentId = segmentId.takeIf { target.itemId != null }, question = question, createdAt = at))
    /** An empty answer reopens the question. */
    fun answer(id: Int, text: String) { val answer = text.trim().ifEmpty { null }; questions.update(id) { it.copy(answer = answer, answeredAt = answer?.let { clock.now() }, resolved = answer != null) } }
    fun resolve(ids: List<Int>) { questions.updateAll(ids) { it.copy(resolved = true) } }
    fun reopen(id: Int) { questions.update(id) { it.copy(resolved = false) } }
    fun delete(id: Int) = questions.delete(id)

    override fun forget(itemId: Int, segmentIds: Set<Int>) = questions.take("{itemId} = ?", itemId)
}
