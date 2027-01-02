package com.virtuoso.practicejournal.feature.maestro

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Lesson
import com.virtuoso.practicejournal.core.domain.LessonFrequency
import com.virtuoso.practicejournal.core.domain.LessonScheduleSlot
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.SegmentEntry
import com.virtuoso.practicejournal.core.domain.SegmentMark
import com.virtuoso.practicejournal.core.domain.weekday
import com.virtuoso.practicejournal.feature.maestro.domain.AdviceAsk
import com.virtuoso.practicejournal.feature.maestro.domain.Behaviour
import com.virtuoso.practicejournal.feature.maestro.domain.Figures
import com.virtuoso.practicejournal.feature.maestro.domain.LineFacts
import com.virtuoso.practicejournal.feature.maestro.domain.LineResult
import com.virtuoso.practicejournal.feature.maestro.domain.Myself
import com.virtuoso.practicejournal.feature.maestro.domain.Part
import com.virtuoso.practicejournal.feature.maestro.domain.PastFacts
import com.virtuoso.practicejournal.feature.maestro.domain.Priority
import com.virtuoso.practicejournal.feature.maestro.domain.ProposalKind
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewAsk
import com.virtuoso.practicejournal.feature.maestro.domain.WorksAsk
import com.virtuoso.practicejournal.feature.maestro.domain.checkAdvice
import com.virtuoso.practicejournal.feature.maestro.domain.checkReview
import com.virtuoso.practicejournal.fixture
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The choices of the musician: what the app can check it holds to, and a changed one makes another question. */
@RunWith(RobolectricTestRunner::class)
class BehaviourTest {
    private fun mark(bpm: Int, relaxation: Int) = SegmentMark(bpm = bpm, noteVal = NoteVal.quarter, relaxation = relaxation)
    private val figures = Figures(listOf(LineResult("2026-12-10", mark(100, 3), 10)), "2026-12-20")
    private fun asked(b: Behaviour, warmups: Set<String> = emptySet(), lessonDay: Boolean = false) = AdviceAsk(
        "", mapOf("l1" to LineFacts(11, 1, 5, SegmentEntry(minutes = 10), true, figures), "l2" to LineFacts(null, 1, 5, SegmentEntry(segmentId = 6), true, figures)), mapOf("t1" to (11 to 1), "t2" to (12 to 2)), mapOf(11 to 10), mapOf(5 to listOf("A", "B")), emptySet(), true, false,
        behaviour = b, warmups = warmups, lessonDay = lessonDay,
    )
    private fun kept(b: Behaviour, vararg proposals: String, warmups: Set<String> = emptySet(), lessonDay: Boolean = false) = checkAdvice("""{"reading":"Read","proposals":[${proposals.joinToString()}]}""", asked(b, warmups, lessonDay)).value?.second.orEmpty()

    @Test fun `an answer that breaks a choice is refused`() {
        val plain = Behaviour(); fun broken(b: Behaviour, proposal: String, warmups: Set<String> = emptySet(), lessonDay: Boolean = false) {
            assertEquals(emptyList(), kept(b, proposal, warmups = warmups, lessonDay = lessonDay), "$b $proposal") }
        val tempo = proposalOf("tempo", "t1", "l1", bpm = 108); assertEquals(1, kept(plain, tempo).size)
        broken(plain.copy(faster = 5), tempo); broken(plain.copy(relaxation = 3), tempo); broken(plain.copy(proposals = plain.proposals - ProposalKind.tempo), tempo)
        assertEquals(1, kept(plain.copy(faster = 15), proposalOf("tempo", "t1", "l1", bpm = 115)).size)
        val two = proposalOf("method", "t1", "l1", methods = "\"A\",\"B\""); assertEquals(1, kept(plain, two).size); broken(plain.copy(methods = 1), two)
        assertEquals(1, kept(plain.copy(most = 1), proposalOf("start", "t1"), tempo).size)
        val add = proposalOf("add", line = "l2", minutes = 10); assertEquals(1, kept(plain, add).size); broken(plain, add, lessonDay = true)
        broken(plain, proposalOf("minutes", "t1", "l1", minutes = 20), lessonDay = true); assertEquals(1, kept(plain, proposalOf("minutes", "t1", "l1", minutes = 5), lessonDay = true).size)
        assertEquals(1, kept(plain, proposalOf("later", "t1"), lessonDay = true).size)
        broken(plain, proposalOf("start", "t1"), warmups = setOf("t2")); assertEquals(1, kept(plain, proposalOf("start", "t2"), warmups = setOf("t2")).size)
    }
    @Test fun `an analysis holds only the lists and the points asked for`() {
        val points = (1..4).joinToString { """{"line":"","text":"Point number $it of the list"}""" }; val all = """{"reading":"Read","going":[$points],"stuck":[$points],"next":[$points],"questions":[]}"""
        fun read(b: Behaviour, parts: Set<Part> = b.parts, works: WorksAsk? = null) = checkReview(all, ReviewAsk("", emptyMap(), PastFacts("", null), 5, true, b, parts, works)).value!!
        read(Behaviour(points = 2, parts = setOf(Part.going, Part.next))).let { assertEquals(listOf(2, 0, 2), listOf(it.going.size, it.stuck.size, it.next.size)) }
        assertEquals(4, read(Behaviour(points = 0)).going.size)
        read(Behaviour(works = 70), works = WorksAsk(72, 70)).let { assertEquals(emptyList(), it.next); assertEquals(72, it.share); assertEquals(70, it.least) }
        assertTrue(read(Behaviour(works = 80), works = WorksAsk(72, 80)).next.isNotEmpty())
    }

    private val bench = Bench().apply { graph.backup.import(fixture()) }
    private val graph = bench.graph; private val models = graph.maestroModels
    private fun advise(): String { bench.reply = { adviceOf() }; models.advice().ask(); runBlocking { graph.maestroDesk.work() }; return bench.asked.last().first.user }
    private fun teachToday() = graph.lessons.teachers().first().let { t -> graph.lessons.saveTeacher(t.copy(startDate = bench.today, endDate = null, schedules = listOf(LessonScheduleSlot(weekday(bench.today), "15:00", "16:30", LessonFrequency.weekly)))); graph.lessons.teacher(t.id)!! }

    @Test fun `a changed choice is another question, and lessons are told only when asked for`() {
        bench.connectMaestro(); val teacher = teachToday(); bench.journal.lessons.put(Lesson(subjectId = teacher.subjectId, recurrenceId = teacher.id, date = bench.today, createdAt = 0))
        val before = advise(); assertFalse("lessonDay" in before || "choices" in before); val asked = bench.asked.size
        advise(); assertEquals(asked, bench.asked.size) // the same question is not asked twice
        models.behave { copy(tone = com.virtuoso.practicejournal.feature.maestro.domain.Tone.neutral) }; advise(); assertEquals(asked + 1, bench.asked.size)
        models.behave { copy(lessonMinutes = 30, answers = mapOf(Myself.avoid to "no scales")) }; advise().let { assertTrue("\"lessonDay\":{\"hours\":1.5" in it, it); assertTrue("what not to propose: no scales" in it) }
        fun history() = assertNotNull(graph.maestroModels.run { models.review(models.recent).ask(); runBlocking { graph.maestroDesk.work() }; bench.asked.last().first.user })
        bench.reply = { Reply.Text("""{"reading":"Read"}""") }; assertFalse("\"lessons\"" in history()); models.behave { copy(lessonsRead = true) }
        history().let { assertTrue("\"lessons\":[" in it && "\"minutes\":90" in it, it); assertFalse(teacher.teacher in it) }
        models.defaults(); assertEquals(Behaviour(), models.behaviour)
        assertNull(graph.maestroModels.behaviour.sent)
    }
    @Test fun `what belongs to a part switched off is not put first, and is again once it is back`() {
        bench.connectMaestro(); val first = "Put first what serves the coming performances"; fun told(): Boolean { advise(); return first in bench.asked.last().first.system }
        models.behave { copy(priority = Priority.performance) }; assertTrue(told())
        graph.profiles.update { it.show(Feature.performances, false) }; assertEquals(Priority.balance, models.behaviour.priority); assertFalse(told())
        graph.profiles.update { it.show(Feature.performances, true) }; assertEquals(Priority.performance, models.behaviour.priority)
    }
}
