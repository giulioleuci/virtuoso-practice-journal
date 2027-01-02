package com.virtuoso.practicejournal.feature.maestro.state

import android.util.Log
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.Assignment
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Feature
import com.virtuoso.practicejournal.core.domain.Picked
import com.virtuoso.practicejournal.feature.lessons.data.LiveLesson
import com.virtuoso.practicejournal.feature.maestro.data.Extract
import com.virtuoso.practicejournal.feature.maestro.data.Last
import com.virtuoso.practicejournal.feature.maestro.data.MaestroStore
import com.virtuoso.practicejournal.feature.maestro.data.Tried
import com.virtuoso.practicejournal.feature.maestro.domain.adviceSchema
import com.virtuoso.practicejournal.feature.maestro.domain.advicePrompt
import com.virtuoso.practicejournal.feature.maestro.domain.everyAnswer
import com.virtuoso.practicejournal.feature.maestro.domain.homeworkPrompt
import com.virtuoso.practicejournal.feature.maestro.domain.reviewPrompt
import com.virtuoso.practicejournal.feature.maestro.domain.reviewSchema
import com.virtuoso.practicejournal.feature.maestro.domain.scorePrompt
import com.virtuoso.practicejournal.feature.maestro.domain.Advice
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.COMPOSE_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.Checked
import com.virtuoso.practicejournal.feature.maestro.domain.Composed
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.Found
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkPlan
import com.virtuoso.practicejournal.feature.maestro.domain.JOURNAL_GUIDE
import com.virtuoso.practicejournal.feature.maestro.domain.Job
import com.virtuoso.practicejournal.feature.maestro.domain.LOG_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.LogFacts
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_CALLS
import com.virtuoso.practicejournal.feature.maestro.domain.MOST_QUICK
import com.virtuoso.practicejournal.feature.maestro.domain.Made
import com.virtuoso.practicejournal.feature.maestro.domain.Naming
import com.virtuoso.practicejournal.feature.maestro.domain.ONLINE_COMPOSE
import com.virtuoso.practicejournal.feature.maestro.domain.ONLINE_GUIDE
import com.virtuoso.practicejournal.feature.maestro.domain.ONLINE_HOMEWORK
import com.virtuoso.practicejournal.feature.maestro.domain.ONLINE_QUESTION
import com.virtuoso.practicejournal.feature.maestro.domain.ONLINE_SCORE
import com.virtuoso.practicejournal.feature.maestro.domain.Odds
import com.virtuoso.practicejournal.feature.maestro.domain.Pages
import com.virtuoso.practicejournal.feature.maestro.domain.Past
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.QUESTION_PROMPT
import com.virtuoso.practicejournal.feature.maestro.domain.ROUNDS
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.Review
import com.virtuoso.practicejournal.feature.maestro.domain.ReviewOf
import com.virtuoso.practicejournal.feature.maestro.domain.SCORE_SCHEMA
import com.virtuoso.practicejournal.feature.maestro.domain.SEARCHES
import com.virtuoso.practicejournal.feature.maestro.domain.SEARCH_USD
import com.virtuoso.practicejournal.feature.maestro.domain.Score
import com.virtuoso.practicejournal.feature.maestro.domain.ScoreFacts
import com.virtuoso.practicejournal.feature.maestro.domain.Send
import com.virtuoso.practicejournal.feature.maestro.domain.TEST
import com.virtuoso.practicejournal.feature.maestro.domain.TEST_DECISION
import com.virtuoso.practicejournal.feature.maestro.domain.Told
import com.virtuoso.practicejournal.feature.maestro.domain.ToldAsk
import com.virtuoso.practicejournal.feature.maestro.domain.Tool
import com.virtuoso.practicejournal.feature.maestro.domain.Turn
import com.virtuoso.practicejournal.feature.maestro.domain.WARN
import com.virtuoso.practicejournal.feature.maestro.domain.checkAdvice
import com.virtuoso.practicejournal.feature.maestro.domain.checkCompose
import com.virtuoso.practicejournal.feature.maestro.domain.checkHomework
import com.virtuoso.practicejournal.feature.maestro.domain.checkReview
import com.virtuoso.practicejournal.feature.maestro.domain.checkScore
import com.virtuoso.practicejournal.feature.maestro.domain.checkTold
import com.virtuoso.practicejournal.feature.maestro.domain.composeSchema
import com.virtuoso.practicejournal.feature.maestro.domain.homeworkSchema
import com.virtuoso.practicejournal.feature.maestro.domain.isShort
import com.virtuoso.practicejournal.feature.maestro.domain.kept
import com.virtuoso.practicejournal.feature.maestro.domain.linksIn
import com.virtuoso.practicejournal.feature.maestro.domain.logSchema
import com.virtuoso.practicejournal.feature.maestro.domain.namesWorks
import com.virtuoso.practicejournal.feature.maestro.domain.oddsIn
import com.virtuoso.practicejournal.feature.maestro.domain.price
import com.virtuoso.practicejournal.feature.maestro.domain.repair
import com.virtuoso.practicejournal.feature.maestro.domain.tokens
import com.virtuoso.practicejournal.feature.maestro.domain.typical
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val AGAIN_MS = 15 * 60_000L
/** How long a quick model is left alone after it had no quota left. */
private const val QUOTA_MS = 60 * 60_000L
private const val MOST_COMPOSED = 8
private const val MOST_REVIEWS = 8
/** A new book of studies has many sections to list. */
private const val COMPOSE_TOKENS = 16_384
/** With all the thought that goes before the answer. */
private const val SCORE_TOKENS = 32_768

/** What Maestro AI is asked to do. `byItself`: by an automation, which may try `again` after a failure of the network. */
class Work(val kind: Kind, val task: Int? = null, val byItself: Boolean = false, val again: Automation? = null, /** What to read, with the `homework` it is when it is one and, for a tie, its `subject`; for an advice, what the musician says of the day. */ val text: String = "", val homework: Int? = null, val subject: Int? = null, /** What a review is of. */ val of: ReviewOf? = null, /** The log to fill in. */ val log: LogFacts? = null, /** The material to fill in, from `pages`. */ val score: ScoreFacts? = null, val pages: List<ByteArray> = emptyList(), /** Whose connection is tested. */ val job: Job = Job.main) { /** `question` wants an answer, where `compose` wants suggestions alone. `tie` asks the model that only decides what a homework is about. */ enum class Kind { test, tie, advice, homework, compose, question, review, log, score } }
/** How the connection stands, worked out from the last real request: nothing asks the provider just to know. */
/** `untested`: the first thing asked for is the test. */
enum class Stand(val usable: Boolean = false) { connect, untested(true), works(true), key, quota(true), offline(true), refused }
/** What the last work came to, when it is not a result: the end of a key `maestro.fail.…`. */
enum class Trouble { key, quota, offline, slow, refused, cut, unusable, limit, lost, unsaved, nothing, noTasks, tooLong, blind, unsure, spent }
/** What the `text` of a homework seems to name, in the journal that was there. */
class Seen(val text: String, val journal: Int, val about: List<Picked>)

/** A request that would take the month past the line the musician is warned at, waiting to be told whether to send it. `cost`: as estimated, null for a model without a known price. */
class Costly(val cost: Double?, val spent: Double, val cap: Int, private val answered: CompletableDeferred<Boolean>) {
    /** With it the month would pass the cap, not only the warning line. */
    val over get() = spent + (cost ?: 0.0) > cap
    fun answer(go: Boolean) { answered.complete(go) }
}

/** The one request at a time: who may ask, how often, and what an answer is worth. A tap or an automation puts a [Work] in the slot; the shell runs [work] whenever it changes. */
@Stable
class MaestroDesk(
    private val store: MaestroStore, private val extract: Extract, private val profiles: ProfileRepository, private val liveLesson: LiveLesson, private val clock: Clock, private val connect: (Endpoint, String) -> Send, /** What looks things up online: the catalogues, and the pages at these addresses. */ private val lookUp: (List<String>) -> List<Tool>,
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
    /** What waits to be said yes or no to, for the money. */
    var costly by mutableStateOf<Costly?>(null); private set
    /** Told when the month passes the line the musician is warned at. */
    var onSpent: () -> Unit = {}
    /** The work that was already said yes to: its second request asks nothing more. */
    private var cleared: Work? = null
    fun spent() = store.spend.on(clock.today()).usd
    private fun near(usd: Double) = usd > store.cap * WARN
    private fun cost(way: MaestroStore.Way, input: Int, output: Int) = way.endpoint.let { price(it, input, output, store.paid(way.job, it.provider)) }
    /** Whether it may be sent: what costs nothing or stays below the warning line asks nothing; an automation never goes past it by itself. */
    private suspend fun affordable(work: Work, way: MaestroStore.Way, ask: Ask): Boolean {
        val cost = cost(way, ask.tokens, typical(if (ask.images.isEmpty()) Job.main else Job.score).second)
            .let { if (ask.searches && way.endpoint.provider == Provider.openrouter) it?.plus(SEARCHES * SEARCH_USD) else it }
        if (cost == 0.0 || !near(spent() + (cost ?: 0.0)) || cleared === work) return true
        if (work.byItself) return false
        val answer = CompletableDeferred<Boolean>(); costly = Costly(cost, spent(), store.cap, answer)
        return try { answer.await().also { if (it) cleared = work } } finally { costly = null }
    }
    /** Writes down what a request cost: as the provider says, else from the tokens it counted. */
    private fun charge(way: MaestroStore.Way, reply: Reply) {
        val used = reply.used ?: return; val usd = used.usd ?: cost(way, used.input, used.output) ?: return; if (usd <= 0) return
        val month = store.spend.on(clock.today()); store.spend = month.copy(usd = month.usd + usd)
        if (!near(month.usd) && near(month.usd + usd)) onSpent()
    }
    fun understood() { trouble = null; unchanged = false }
    /** What was told of a session, for the page that asked to take. It is kept nowhere. */
    var told by mutableStateOf<Told?>(null)
    /** The same, of what was read in the pages of a score. */
    var score by mutableStateOf<Score?>(null)

    /** What the last homework asked about seems to name. */
    private var seen by mutableStateOf<Seen?>(null)
    fun seen(text: String) = seen?.takeIf { it.text == text.trim() && it.journal == store.journal }?.about.orEmpty()

    /** How the texts stand: with a spare that answers, what ails the first model does not stop them. */
    val stand get() = standOf(store.main).let { first -> if (first == Stand.connect || first == Stand.works || first == Stand.untested || !covers(first)) first else Stand.works }
    /** One the app picked has to have answered: it is there before anyone has seen it work. A key that is refused is its key too. */
    private fun covers(first: Stand) = standOf(store.spare).let { it == Stand.works || it == Stand.untested && !store.spare.suggested } && !(first == Stand.key && store.spare.provider == store.main.provider)
    fun standOf(way: MaestroStore.Way) = way.last.let { last -> when {
        !way.ready -> Stand.connect
        // A suggestion moves with the keys and with what may be paid for.
        last == null || last.model != way.endpoint.model -> Stand.untested
        // A pause with an end is over by itself.
        last.why == Failure.quota -> if (way !== store.main) Stand.quota else if (store.usage.pausedUntil in 1..now()) Stand.works else Stand.quota
        last.why == Failure.key -> Stand.key
        last.why == Failure.offline || last.why == Failure.slow -> Stand.offline
        last.why == Failure.refused -> Stand.refused
        else -> Stand.works
    } }
    private val usage get() = store.usage.on(clock.today())
    fun left(byItself: Boolean = false) = usage.left(store.limits, byItself)
    /** Until when the provider asked to wait; null when a request may be made. */
    val pausedUntil get() = usage.pausedUntil.takeIf { usage.paused(now()) && !store.spare.ready }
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
            Work.Kind.test -> store.way(work.job).let { way -> if (!work.job.decides) send(work, TEST, way) else if (decide(TEST_DECISION, way) == null) undecided(work, way) }
            Work.Kind.tie -> {
                val said = work.text.trim(); val named = named(listOf(said to work.subject))?.single() ?: return undecided(work); val details = extract.details(listOf(named)); val odds = details.ask?.let { decide(it) ?: return undecided(work) }
                val about = details.picked(0, odds).first; if (about.isEmpty()) fail(work, Trouble.unsure) else if (!late()) seen = Seen(said, journal, about)
            }
            Work.Kind.advice -> {
                val asked = extract.advice(store.notes, work.task, store.declined(day), work.text) ?: return fail(work, Trouble.nothing); val sha = sha(asked.text)
                if (advice(work.task)?.sha == sha) { unchanged = true; return }
                val (reading, proposals) = answered(work, Ask(advicePrompt(asked.behaviour), asked.text, adviceSchema(asked.behaviour.proposals))) { checkAdvice(it, asked) } ?: return
                if (!late()) store.advice = store.advice.filter { it.day == day && it.task != work.task } + Advice(work.task, day, store.moment(clock.now()), answerer.endpoint.model, reading, proposals, sha, asked.cut, wish = work.text).also { store.keep(Past(it.at, advice = it)) }
            }
            Work.Kind.homework -> {
                val all = if (work.byItself) newHomework() else unproposed(); val (quick, named) = planned(all); val done = quick.map { it.homework.id }.toSet()
                val asked = extract.homework(all.filter { it.id !in done }, named) ?: if (quick.isEmpty()) return fail(work, Trouble.noTasks) else null
                val plans = quick + (asked?.let { answered(work, Ask(homeworkPrompt(it.behaviour), it.text, homeworkSchema(it.homework.keys)).online(work, ONLINE_HOMEWORK)) { answer -> checkHomework(answer, it) } } ?: if (quick.isEmpty()) return else emptyList())
                if (!late()) { val now = extract.waiting().associateBy { it.id }; val at = store.moment(clock.now()); val good = plans.filter { it.fits(now[it.homework.id], day) }.map { it.copy(at = at) }; store.plans = store.plans.filter { old -> plans.none { it.homework.id == old.homework.id } } + good; if (good.isNotEmpty()) store.keep(Past(at, plans = good)); if (plans.isEmpty()) fail(work, Trouble.noTasks) }
            }
            Work.Kind.review -> {
                val of = work.of ?: return; val asked = extract.history(of, store.notes) ?: return fail(work, Trouble.nothing); val sha = sha(asked.text)
                if (review(of)?.sha == sha) { unchanged = true; return }
                val said = answered(work, Ask(reviewPrompt(asked.behaviour, asked.parts), asked.text, reviewSchema(asked.parts))) { checkReview(it, asked) } ?: return
                if (!late()) store.reviews = (store.reviews.filter { it.of != of } + Review(of, store.moment(clock.now()), answerer.endpoint.model, said, sha).also { store.keep(Past(it.at, review = it)) }).takeLast(MOST_REVIEWS)
            }
            Work.Kind.log -> { val asked = extract.log(work.text, work.log ?: return); told = ToldAsk(asked).let { quick -> decide(quick.ask)?.let(quick::read) } ?: answered(work, Ask(LOG_PROMPT, asked.text, logSchema(asked.sections.keys))) { checkTold(it, asked) } }
            Work.Kind.score -> { val asked = extract.score(work.score ?: return, work.pages.size); score = answered(work, Ask(scorePrompt(store.behaviour), asked.text, SCORE_SCHEMA, SCORE_TOKENS, work.pages).online(work, ONLINE_SCORE), if (store.score.ready) store.score else store.main) { checkScore(it, asked) } }
            Work.Kind.compose, Work.Kind.question -> {
                val question = work.kind == Work.Kind.question
                val scope = scope; val homework = work.homework?.let { extract.assignment(it) ?: return fail(work, Trouble.noTasks) }; val named = named(listOf(work.text to homework?.let { extract.facts(listOf(it)).single().subject })).orEmpty().flatMap { one -> one.named.items.keys.map { it.id } }
                val asked = extract.compose(work.text, homework, scope, named, question) ?: return fail(work, Trouble.tooLong)
                val ask = Ask(if (question) QUESTION_PROMPT else COMPOSE_PROMPT, asked.text, composeSchema(scope), COMPOSE_TOKENS).let { if (question) it.copy(tools = extract.journal(asked, store.notes), guide = JOURNAL_GUIDE) else it }
                val (reading, suggestions) = answered(work, ask.online(work, if (question) ONLINE_QUESTION else ONLINE_COMPOSE, web = true)) { checkCompose(it, asked) } ?: return
                if (!late()) store.composed = (store.composed.filter { it.homework != work.homework || it.question != question } + Composed(work.homework, work.text, scope, store.moment(clock.now()), answerer.endpoint.model, reading, suggestions, question, pages.all, pages.searches).also { store.keep(Past(it.at, composed = it.kept)) }).takeLast(MOST_COMPOSED)
            }
        }
    }
    /** With what may be looked up online, where the musician allows it and is there to ask: `how` says what it is for, `web` whether also outside the catalogues. */
    private fun Ask.online(work: Work, how: String, web: Boolean = false) = if (!store.online || work.byItself) this
        else copy(tools = tools + lookUp(if (web) linksIn(work.text) else emptyList()), guide = listOf(guide, ONLINE_GUIDE, how).filter { it.isNotEmpty() }.joinToString("\n\n"), searches = web, doubtful = if (web) ::namesWorks else doubtful)
    /** What was not asked for fails in silence: the state of the connection is enough. */
    private fun fail(work: Work, why: Trouble) { if (!work.byItself) { trouble = work to why; onTrouble(work, why) } }
    /** The answer to a question once it holds something, asking a second time and no more. */
    private suspend fun <T> answered(work: Work, asked: Ask, to: MaestroStore.Way = store.main, check: (String) -> Checked<T>): T? {
        // What is filled in from words or pages is no answer to anyone: it takes no tone and no length.
        val every = store.behaviour.everyAnswer().takeIf { work.kind != Work.Kind.log && work.kind != Work.Kind.score }
        val ask = asked.copy(system = listOfNotNull(asked.system, every, extract.names()).joinToString("\n\n"))
        val first = send(work, ask, to) ?: return null; val checked = check(first); checked.value?.let { return it }
        // The second time nothing is looked up: what the first read still holds.
        val read = pages
        val second = if (left(work.byItself) > 0) send(work, ask.repair(first, checked.wrong), answerer) ?: return null else null
        pages = read + pages
        return second?.let { check(it).value }.also { if (it == null) fail(work, Trouble.unusable) }
    }

    // ---------- Quick decisions ----------

    /** What the model that only decides answers; null without one, or when it gave nothing: whoever asks goes on with the other. `store.quick.last` says how it went. */
    private suspend fun decide(ask: Ask): Odds? {
        if (!store.quick.ready) return null
        // The spare is for an answer that did not come, not for one that is not sure.
        val journal = store.journal
        return decide(ask, store.quick) ?: if (store.journal == journal) decide(ask, store.quickSpare) else null
    }
    /** `way`: asked for by its test, it is tried whatever went before. */
    private suspend fun decide(ask: Ask, way: MaestroStore.Way): Odds? {
        val test = ask === TEST_DECISION; if (!way.ready || usage.quick >= MOST_QUICK || !ask.isShort) return null
        // One that refuses the key goes on refusing it, and a quota takes its time: only a test asks all the same.
        if (!test && way.last.let { it?.why == Failure.key || it?.why == Failure.quota && clock.now() - it.at in 0..QUOTA_MS }) return null
        // Near the cap a decision that is paid for is left to the other model, which asks the musician.
        val cost = cost(way, ask.tokens, 0); if (!test && cost != 0.0 && near(spent() + (cost ?: 0.0))) return null
        val journal = store.journal; val to = way.endpoint; val open = store.opener(to.provider); store.usage = usage.copy(quick = usage.quick + 1)
        val reply = withContext(Dispatchers.IO) { open()?.let { connect(to, it)(ask) } }
        reply?.let { charge(way, it) }
        if (store.journal != journal || way.endpoint != to) return null
        val odds = (reply as? Reply.Text)?.let { oddsIn(it.json) }; val why = if (reply == null) Failure.key else (reply as? Reply.Failed)?.why ?: Failure.refused.takeIf { odds == null }
        if ((reply as? Reply.Failed)?.sent == false) store.usage = usage.copy(quick = maxOf(usage.quick - 1, 0))
        way.last = Last(clock.now(), to.model, why); return odds
    }
    /** Says why a decision was not made, where there is no other model to go on with. */
    private fun undecided(work: Work, way: MaestroStore.Way = store.quick) = fail(work, if (usage.quick >= MOST_QUICK) Trouble.spent else way.last?.why?.let { Trouble.valueOf(it.name) } ?: Trouble.unsure)
    /** The materials each of these texts names, with the subject it is of; null without an answer. */
    private suspend fun named(texts: List<Pair<String, Int?>>): List<Naming>? {
        if (!store.quick.ready) return null
        return extract.ties(texts).flatMap { asked -> val odds = decide(asked.ask) ?: return null; asked.read(odds).zip(asked.texts) { named, (text, parts) -> Naming(text, parts, named) } }
    }
    /** The proposals for the homework that leaves nothing in doubt, and the materials recognized in the rest. */
    private suspend fun planned(all: List<Assignment>): Pair<List<HomeworkPlan>, List<Int>> {
        if (!store.quick.ready || all.isEmpty()) return emptyList<HomeworkPlan>() to emptyList()
        val facts = extract.facts(all); val tied = facts.map { extract.tied(it.homework) }; val open = facts.filterIndexed { i, _ -> tied[i] == null }
        val found = (if (open.isEmpty()) emptyList() else named(open.map { it.homework.text to it.subject }) ?: return emptyList<HomeworkPlan>() to emptyList()).iterator(); val namings = tied.map { it ?: found.next() }
        val clear = facts.zip(namings).filter { it.second.named.sure }; val details = if (clear.isEmpty()) null else extract.details(clear.map { it.second }, clear.map { it.first }); val odds = details?.ask?.let { decide(it) }
        return (if (odds == null) emptyList() else clear.mapIndexedNotNull { i, (of) -> details.plan(i, odds, of, store.behaviour.spread) }) to namings.flatMap { one -> one.named.items.keys.map { it.id } }
    }

    /** The connection that gave the last answer: its model is named beside a result, and a repair goes back to it. */
    private var answerer = store.main
    /** What was read on the web for the last answer. */
    private var pages = Pages()

    /** One question to `to`, and to the spare one when that gives an error. Each request is counted before it leaves. Null when nothing came, and then `trouble` says why. */
    private suspend fun send(work: Work, ask: Ask, to: MaestroStore.Way): String? {
        store.spare.forPages = ask.images.isNotEmpty()
        try { return sent(work, ask, to) } finally { store.spare.forPages = false }
    }
    private suspend fun sent(work: Work, ask: Ask, to: MaestroStore.Way): String? {
        var why: Trouble? = null; var shut: Provider? = null
        ways@ for (way in listOfNotNull(to, store.spare.takeIf { it !== to && work.kind != Work.Kind.test && it.ready })) {
            val at = way.endpoint; if (!store.agreed(at) || !way.hasKey || at.provider == shut) break
            // Another model starts from the question again: what the first one wrote while it looked things up means nothing to it.
            var asking = if (at.looks) ask.copy(searches = ask.searches && store.paid(way.job, at.provider)) else ask.bare; var read = Pages()
            while (true) {
                if (way === store.main && usage.paused(now())) { why = Trouble.quota; continue@ways }
                if (left(work.byItself) == 0) { why = why ?: Trouble.limit; break@ways }
                // The last request there is has to bring the answer.
                asking = asking.copy(closing = asking.looks && (asking.turns.size >= ROUNDS || left(work.byItself) == 1))
                // A no to the money ends it here, with nothing to tell.
                val before = store.journal; if (!affordable(work, way, asking)) break@ways
                if (store.journal != before || way.endpoint != at) return null
                val journal = store.journal; val open = store.opener(at.provider); store.usage = usage.counted(work.byItself)
                // The key is read only here, and kept nowhere.
                val reply = withContext(Dispatchers.IO) { open()?.let { connect(at, it)(asking.copy(seconds = store.limits.wait)) } }
                reply?.let { charge(way, it) }
                if (store.journal != journal || way.endpoint != at) return null
                if (reply == null) { store.usage = usage.counted(work.byItself, -1); store.removeKey(at.provider); why = Trouble.lost; continue@ways }
                val failed = reply as? Reply.Failed
                // A key refused for one model is refused for the next of that provider.
                if (failed?.why == Failure.key) shut = at.provider
                if (failed?.sent == false) store.usage = usage.counted(work.byItself, -1)
                // Only the first model is paused: the others are asked when it gives nothing, or for what it does not do.
                if (way === store.main) store.usage = if (failed?.why == Failure.quota) usage.refused(failed.retryAt, clock.now()) else if (failed == null) usage.answered() else usage
                // A model that looks nothing up may still answer.
                if (failed?.why == Failure.refused && failed.status != null && asking.looks) { asking = ask.bare; read = Pages(); continue }
                // A model that reads no images refuses the pages alone: the connection is as it was.
                if (failed?.why == Failure.refused && failed.status != null && ask.images.isNotEmpty()) { why = Trouble.blind; continue@ways }
                // An answer that was cut, or held back for what it says, came from a connection that works.
                way.last = Last(clock.now(), at.model, failed?.why?.takeUnless { it == Failure.cut || it == Failure.refused && failed.status == null && failed.sent })
                when (reply) {
                    is Reply.Text -> {
                        // Once, and only while there is a request left to answer with.
                        if (!asking.closing && !asking.must && asking.turns.isEmpty() && left(work.byItself) > 1 && ask.doubtful(reply.json)) { asking = asking.copy(must = true); continue }
                        answerer = way; pages = read + reply.pages; return reply.json }
                    is Reply.Calls -> {
                        // Asked for an answer, it still wants to look: that is no answer.
                        if (asking.closing) { why = Trouble.unusable; continue@ways }
                        val found = reply.calls.mapIndexed { i, call -> call to (if (i >= MOST_CALLS) Found("Too many at once.") else ask.tools.find { it.name == call.name }?.run(call.args) ?: Found("There is no such function.")) }
                        if (store.journal != journal) return null
                        read = read + reply.pages + Pages(found.flatMap { it.second.pages }); asking = asking.copy(must = false, turns = asking.turns + Turn(reply.said, found.map { (call, what) -> call to what.text }))
                    }
                    is Reply.Failed -> { why = Trouble.valueOf(reply.why.name); continue@ways }
                }
            }
        }
        why?.let { fail(work, it) }
        if ((why == Trouble.offline || why == Trouble.slow) && work.again != null) store.tried[work.again]?.let { store.tried += work.again to it.copy(again = clock.now() + AGAIN_MS) }
        return null
    }

    // ---------- Results ----------

    /** Today's advice: about the day, or about one task. */
    fun advice(task: Int?) = store.advice.find { it.task == task && it.day == clock.today() }
    /** What may be suggested from a text: performances only while they are part of the app. */
    val scope get() = store.scope.let { if (profiles.shows(Feature.performances)) it else it.copy(made = it.made - Made.event) }
    fun review(of: ReviewOf) = store.reviews.find { it.of == of }
    fun composed(homework: Int?, question: Boolean = false) = store.composed.find { it.homework == homework && it.question == question }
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
