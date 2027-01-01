package com.virtuoso.practicejournal.feature.maestro.state

import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.feature.lessons.data.LiveLesson
import com.virtuoso.practicejournal.feature.maestro.data.Extract
import com.virtuoso.practicejournal.feature.maestro.data.Last
import com.virtuoso.practicejournal.feature.maestro.data.MaestroStore
import com.virtuoso.practicejournal.feature.maestro.data.Tried
import com.virtuoso.practicejournal.feature.maestro.domain.ADVICE_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.ADVICE_SCHEMA
import com.virtuoso.practicejournal.feature.maestro.domain.Advice
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.COMPOSE_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.Checked
import com.virtuoso.practicejournal.feature.maestro.domain.Composed
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.HOMEWORK_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.homeworkSchema
import com.virtuoso.practicejournal.feature.maestro.domain.LOG_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.logSchema
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.domain.Made
import com.virtuoso.practicejournal.feature.maestro.domain.REVIEW_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.REVIEW_SCHEMA
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.Review
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.domain.SCORE_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.SCORE_SCHEMA
import com.virtuoso.practicejournal.feature.maestro.domain.Score
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.domain.Send
import com.virtuoso.practicejournal.feature.maestro.domain.TEST
import com.virtuoso.practicejournal.feature.maestro.domain.Told
import com.virtuoso.practicejournal.feature.maestro.domain.checkAdvice
import com.virtuoso.practicejournal.feature.maestro.domain.checkCompose
import com.virtuoso.practicejournal.feature.maestro.domain.checkHomework
import com.virtuoso.practicejournal.feature.maestro.domain.checkReview
import com.virtuoso.practicejournal.feature.maestro.domain.checkScore
import com.virtuoso.practicejournal.feature.maestro.domain.checkTold
import com.virtuoso.practicejournal.feature.maestro.domain.composeSchema
import com.virtuoso.practicejournal.feature.maestro.domain.repair
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val AGAIN_MS = 15 * 60_000L
private const val MOST_COMPOSED = 8
private const val MOST_REVIEWS = 8
/** A new book of studies has many sections to list. */
private const val COMPOSE_TOKENS = 16_384
/** With all the thought that goes before the answer. */
private const val SCORE_TOKENS = 32_768

/** What Maestro AI is asked to do. `byItself`: by an automation, which may try `again` after a failure of the network. */
class Work(val kind: Kind, val task: Int? = null, val byItself: Boolean = false, val again: Automation? = null, /** What to read, with the `homework` it is when it is one; for an advice, what the musician says of the day. */ val text: String = "", val homework: Int? = null, /** What a review is of. */ val of: ReviewOf? = null, /** The log to fill in. */ val log: LogFacts? = null, /** The material to fill in, from `pages`. */ val score: ScoreFacts? = null, val pages: List<ByteArray> = emptyList()) { enum class Kind { test, advice, homework, compose, review, log, score } }
/** How the connection stands, worked out from the last real request: nothing asks the provider just to know. */
/** `untested`: the first thing asked for is the test. */
enum class Stand(val usable: Boolean = false) { connect, untested(true), works(true), key, quota(true), offline(true), refused }
/** What the last work came to, when it is not a result: the end of a key `maestro.fail.…`. */
enum class Trouble { key, quota, offline, slow, refused, cut, unusable, limit, lost, unsaved, nothing, noTasks, tooLong, blind }

/** The one request at a time: who may ask, how often, and what an answer is worth. A tap or an automation puts a [Work] in the slot; the shell runs [work] whenever it changes. */
@Stable
class MaestroDesk(
    private val store: MaestroStore, private val extract: Extract, private val profiles: ProfileRepository, private val liveLesson: LiveLesson, private val clock: Clock, private val connect: (Endpoint, String) -> Send,
) {
    private var slot by mutableStateOf<Work?>(null)
    /** What is being done; none while the part is switched off, which stops it. */
    val waiting get() = slot?.takeIf { profiles.shows(Feature.maestro) }
    /** Why the last work gave nothing new, and which it was. */
    var trouble by mutableStateOf<Pair<Work, Trouble>?>(null); private set
    /** Told of each trouble as it happens, also to who has left the page that asked. */
    var onTrouble: (Work, Trouble) -> Unit = { _, _ -> }
    /** The last question was the same as the one already answered. */
    var unchanged by mutableStateOf(false); private set
    fun understood() { trouble = null; unchanged = false }
    /** What was told of a session, for the page that asked to take. It is kept nowhere. */
    var told by mutableStateOf<Told?>(null)
    /** The same, of what was read in the pages of a score. */
    var score by mutableStateOf<Score?>(null)

    val stand get() = store.last.let { last -> when {
        !store.hasKey || !store.consent || store.endpoint.model.isEmpty() -> Stand.connect
        last == null -> Stand.untested
        // A pause with an end is over by itself.
        last.why == Failure.quota -> if (store.usage.pausedUntil in 1..now()) Stand.works else Stand.quota
        last.why == Failure.key -> Stand.key
        last.why == Failure.offline || last.why == Failure.slow -> Stand.offline
        last.why == Failure.refused -> Stand.refused
        else -> Stand.works
    } }
    private val usage get() = store.usage.on(clock.today())
    fun left(byItself: Boolean = false) = usage.left(store.limits, byItself)
    /** Until when the provider asked to wait; null when a request may be made. */
    val pausedUntil get() = usage.pausedUntil.takeIf { usage.paused(now()) }
    /** Turns every minute of a pause: nothing else tells the screens that it is over. */
    private var minute by mutableIntStateOf(0)
    private fun now(): Long { minute; return clock.now() }

    fun ask(work: Work) { if (waiting == null) { understood(); slot = work } }
    /** Closes the connection. What was sent stays counted: the provider may have counted it too. */
    fun cancel() { slot = null }

    suspend fun work() {
        val work = waiting ?: return
        try { run(work) } catch (e: CancellationException) { throw e } catch (e: Exception) { Log.w("Virtuoso", e); fail(work, Trouble.unsaved) } finally { if (slot === work) slot = null }
    }
    private suspend fun run(work: Work) {
        val journal = store.journal; val day = clock.today()
        // The journal was replaced or the day turned meanwhile: the answer is about something else.
        fun late() = store.journal != journal || clock.today() != day
        when (work.kind) {
            Work.Kind.test -> send(work, TEST)
            Work.Kind.advice -> {
                val asked = extract.advice(store.notes, work.task, store.declined(day), work.text) ?: return fail(work, Trouble.nothing); val sha = sha(asked.text)
                if (advice(work.task)?.sha == sha) { unchanged = true; return }
                val (reading, proposals) = answered(work, Ask(ADVICE_PROMPT, asked.text, ADVICE_SCHEMA)) { checkAdvice(it, asked) } ?: return
                if (!late()) store.advice = store.advice.filter { it.day == day && it.task != work.task } + Advice(work.task, day, clock.now(), store.endpoint.model, reading, proposals, sha, asked.cut, wish = work.text)
            }
            Work.Kind.homework -> {
                val asked = extract.homework(if (work.byItself) newHomework() else unproposed()) ?: return fail(work, Trouble.noTasks)
                val plans = answered(work, Ask(HOMEWORK_PROMPT, asked.text, homeworkSchema(asked.homework.keys))) { checkHomework(it, asked) } ?: return
                if (!late()) { val now = extract.waiting().associateBy { it.id }; store.plans = store.plans.filter { old -> plans.none { it.homework.id == old.homework.id } } + plans.filter { it.fits(now[it.homework.id], day) }; if (plans.isEmpty()) fail(work, Trouble.noTasks) }
            }
            Work.Kind.review -> {
                val of = work.of ?: return; val asked = extract.history(of, store.notes) ?: return fail(work, Trouble.nothing); val sha = sha(asked.text)
                if (review(of)?.sha == sha) { unchanged = true; return }
                val said = answered(work, Ask(REVIEW_PROMPT, asked.text, REVIEW_SCHEMA)) { checkReview(it, asked) } ?: return
                if (!late()) store.reviews = (store.reviews.filter { it.of != of } + Review(of, clock.now(), store.endpoint.model, said, sha)).takeLast(MOST_REVIEWS)
            }
            Work.Kind.log -> { val asked = extract.log(work.text, work.log ?: return); told = answered(work, Ask(LOG_PROMPT, asked.text, logSchema(asked.sections.keys))) { checkTold(it, asked) } }
            Work.Kind.score -> { val asked = extract.score(work.score ?: return, work.pages.size); score = answered(work, Ask(SCORE_PROMPT, asked.text, SCORE_SCHEMA, SCORE_TOKENS, work.pages)) { checkScore(it, asked) } }
            Work.Kind.compose -> {
                val scope = scope; val asked = extract.compose(work.text, work.homework?.let { extract.assignment(it) ?: return fail(work, Trouble.noTasks) }, scope) ?: return fail(work, Trouble.tooLong)
                val (reading, suggestions) = answered(work, Ask(COMPOSE_PROMPT, asked.text, composeSchema(scope), COMPOSE_TOKENS)) { checkCompose(it, asked) } ?: return
                if (!late()) store.composed = (store.composed.filter { it.homework != work.homework } + Composed(work.homework, work.text, scope, clock.now(), store.endpoint.model, reading, suggestions)).takeLast(MOST_COMPOSED)
            }
        }
    }
    /** What was not asked for fails in silence: the state of the connection is enough. */
    private fun fail(work: Work, why: Trouble) { if (!work.byItself) { trouble = work to why; onTrouble(work, why) } }
    /** The answer to a question once it holds something, asking a second time and no more. */
    private suspend fun <T> answered(work: Work, ask: Ask, check: (String) -> Checked<T>): T? {
        val first = send(work, ask) ?: return null; val checked = check(first); checked.value?.let { return it }
        val second = if (left(work.byItself) > 0) send(work, ask.repair(first, checked.wrong)) ?: return null else null
        return second?.let { check(it).value }.also { if (it == null) fail(work, Trouble.unusable) }
    }
    /** One request, counted before it leaves. Null when it gave nothing, and then `trouble` says why. */
    private suspend fun send(work: Work, ask: Ask): String? {
        if (!store.consent || !store.hasKey) return null
        if (pausedUntil != null) { fail(work, Trouble.quota); return null }
        if (left(work.byItself) == 0) { fail(work, Trouble.limit); return null }
        val journal = store.journal; val to = store.endpoint; val open = store.opener(); store.usage = usage.counted(work.byItself)
        // The key is read only here, and kept nowhere.
        val reply = withContext(Dispatchers.IO) { open()?.let { connect(to, it)(ask.waiting(store.limits.wait)) } }
        if (store.journal != journal || store.endpoint != to) return null
        if (reply == null) { store.usage = usage.counted(work.byItself, -1); store.removeKey(); fail(work, Trouble.lost); return null }
        val failed = reply as? Reply.Failed
        if (failed?.sent == false) store.usage = usage.counted(work.byItself, -1)
        store.usage = if (failed?.why == Failure.quota) usage.refused(failed.retryAt, clock.now()) else if (failed == null) usage.answered() else usage
        // A model that reads no images refuses the pages alone: the connection is as it was.
        if (failed?.why == Failure.refused && failed.status != null && ask.images.isNotEmpty()) { fail(work, Trouble.blind); return null }
        // An answer that was cut, or held back for what it says, came from a connection that works.
        store.last = Last(clock.now(), to.model, failed?.why?.takeUnless { it == Failure.cut || it == Failure.refused && failed.status == null && failed.sent }); if (store.last?.why == null) store.worked = true
        if (failed != null) fail(work, Trouble.valueOf(failed.why.name))
        if ((failed?.why == Failure.offline || failed?.why == Failure.slow) && work.again != null) store.tried[work.again]?.let { store.tried += work.again to it.copy(again = clock.now() + AGAIN_MS) }
        return (reply as? Reply.Text)?.json
    }

    // ---------- Results ----------

    /** Today's advice: about the day, or about one task. */
    fun advice(task: Int?) = store.advice.find { it.task == task && it.day == clock.today() }
    /** What may be suggested from a text: performances only while they are part of the app. */
    val scope get() = store.scope.let { if (profiles.shows(Feature.performances)) it else it.copy(made = it.made - Made.event) }
    fun review(of: ReviewOf) = store.reviews.find { it.of == of }
    fun composed(homework: Int?) = store.composed.find { it.homework == homework }
    /** Whether the same question would be asked again. */
    fun isCurrent(advice: Advice) = extract.advice(store.notes, advice.task, store.declined(clock.today()), advice.wish)?.let { sha(it.text) } == advice.sha
    /** The proposals that still speak of their homework as it is. */
    fun plans() = extract.waiting().associateBy { it.id }.let { now -> store.plans.filter { it.fits(now[it.homework.id], clock.today()) } }
    /** Homework with no proposal waiting. */
    fun unproposed() = plans().map { it.homework.id }.toSet().let { have -> extract.waiting().filter { it.id !in have } }
    private fun newHomework() = unproposed().filter { it.createdAt >= store.homeworkSince }

    // ---------- By itself ----------

    /** Looks for something to prepare: when the app comes to the front, and every minute while it is there. It leaves a result to look at, and nothing more. */
    fun follow() {
        if (!profiles.shows(Feature.maestro)) return
        if (store.usage.pausedUntil > 0) minute++
        val day = clock.today(); if (store.advice.any { it.day != day }) store.advice = store.advice.filter { it.day == day }
        if (store.byItself.isEmpty() || slot != null || stand != Stand.works && stand != Stand.offline || pausedUntil != null || left(true) == 0) return
        if (Automation.today in store.byItself && due(Automation.today, listOf(day)) && advice(null) == null && extract.hasResults()) return start(Automation.today, listOf(day), Work.Kind.advice)
        if (Automation.homework !in store.byItself || liveLesson.address != null) return
        val fresh = newHomework().map { "${it.id}" }; if (fresh.isNotEmpty() && due(Automation.homework, fresh)) start(Automation.homework, fresh, Work.Kind.homework)
    }
    private fun due(of: Automation, what: List<String>) = store.tried[of].let { it == null || what.any { x -> x !in it.what } || it.again != null && clock.now() >= it.again }
    private fun start(of: Automation, what: List<String>, kind: Work.Kind) {
        val before = store.tried[of]; val first = before == null || what.any { it !in before.what }
        // Written before it is sent: whatever happens, not a second time for the same reason. Without a network, once more.
        store.tried += of to Tried(((if (of == Automation.homework) before?.what.orEmpty() else emptyList()) + what).distinct()); ask(Work(kind, byItself = true, again = of.takeIf { first }))
    }
}

private fun sha(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
