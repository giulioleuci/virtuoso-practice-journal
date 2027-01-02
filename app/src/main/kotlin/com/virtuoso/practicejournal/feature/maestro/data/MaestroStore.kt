package com.virtuoso.practicejournal.feature.maestro.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.maestro.domain.Advice
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.Behaviour
import com.virtuoso.practicejournal.feature.maestro.domain.CAP
import com.virtuoso.practicejournal.feature.maestro.domain.Composed
import com.virtuoso.practicejournal.feature.maestro.domain.Declined
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkPlan
import com.virtuoso.practicejournal.feature.maestro.domain.Job
import com.virtuoso.practicejournal.feature.maestro.domain.Limits
import com.virtuoso.practicejournal.feature.maestro.domain.Past
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Review
import com.virtuoso.practicejournal.feature.maestro.domain.SUGGESTED
import com.virtuoso.practicejournal.feature.maestro.domain.Scope
import com.virtuoso.practicejournal.feature.maestro.domain.Spend
import com.virtuoso.practicejournal.feature.maestro.domain.Usage
import com.virtuoso.practicejournal.feature.maestro.domain.kept
import com.virtuoso.practicejournal.feature.maestro.domain.suggestion
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer

/** Grows when a later version sends more than was agreed to: then the consent is asked again. */
private const val SENT = 5
private const val DECLINED_DAYS = 14
/** Ends an agreement given to a model that only decides. */
private const val DECIDING = "decides"

/** The answers of the history, which is one whatever the provider, the model or its key. Each is written by itself: how many, and for how long (the terms of Google, for what rests on its search). */
private const val PAST = "past."
private const val MOST_PAST = 500
private const val PAST_MS = 730 * 86_400_000L

/** A key as it is kept: encrypted, for one `origin` alone, and `end`, all of it that is ever shown. */
@Serializable private data class SealedKey(val origin: String, val sealed: String, val end: String)
/** How the last request went; `why` null = well. `status`: of HTTP. */
@Serializable data class Last(val at: Long, val model: String, val why: Failure? = null)
/** What an automation has already tried to answer, and when to do it once more after a failure of the network. */
@Serializable data class Tried(val what: List<String> = emptyList(), val again: Long? = null)

/** All that Maestro AI keeps, apart from the journal and out of every backup: `storage` is a file of its own. */
class MaestroStore(private val storage: Storage, private val safe: Safe) {
    private val all = mutableListOf<Kept<*>>()
    private var version by mutableIntStateOf(0)
    /** A value read once, when it is first asked for, and written at each change. */
    private inner class Kept<T>(private val name: String, private val form: KSerializer<T>, private val empty: T) : ReadWriteProperty<Any?, T> {
        private var held: Result<T>? = null
        init { all += this }
        // One of another version of the app is as if it were not there.
        private fun load() = try { storage[name].let { if (it == null) empty else json.decodeFromString(form, it) } } catch (_: IllegalArgumentException) { empty }
        override fun getValue(thisRef: Any?, property: KProperty<*>): T { version; return (held ?: Result.success(load()).also { held = it }).getOrThrow() }
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) { storage[name] = if (value == empty) null else json.encodeToString(form, value); held = Result.success(value); version++ }
        fun forget() { held = null; version++ }
    }
    private inline fun <reified T> kept(name: String, empty: T) = Kept(name, serializer<T>(), empty)

    // ---------- Money ----------

    private var paying by kept("paid", emptySet<String>())
    /** Whether this job may be done by a model of this provider that is paid for: off until the musician says so. */
    fun paid(job: Job, of: Provider) = "$job:$of" in paying
    fun allowPaid(job: Job, of: Provider, on: Boolean) { paying = if (on) paying + "$job:$of" else paying - "$job:$of" }
    var spend by kept("spend", Spend())
    /** Dollars a month. */
    var cap by kept("cap", CAP)

    // ---------- The connections ----------

    /** A provider, set up once for all it is used for: its key, for one origin, and what was agreed to. */
    private inner class Account(of: Provider) {
        var key by kept<SealedKey?>("$of.key", null)
        var agreed by kept("$of.agreed", "")
    }
    private val accounts = Provider.entries.associateWith { Account(it) }
    private var typed by kept("address", "")
    /** Of the musician's own server. */
    var address get() = typed; set(value) { if (value != typed) { typed = value; untested(Provider.other) } }

    private fun at(to: Endpoint) = if (to.provider == Provider.other) to.copy(address = address) else to
    private fun origin(of: Provider) = at(Endpoint(of, model = "")).origin
    /** The key stays with its own server, whatever address is typed. */
    private fun held(of: Provider) = accounts.getValue(of).key?.takeIf { it.origin == origin(of) }
    /** The last characters of the key, for the musician to know it by. */
    fun keyEnd(of: Provider) = held(of)?.end
    fun saveKey(of: Provider, text: String) { accounts.getValue(of).key = SealedKey(origin(of) ?: return, safe.seal(text), text.takeLast(4)); untested(of) }
    fun removeKey(of: Provider) { accounts.getValue(of).key = null; untested(of) }
    /** What reads the key, away from the thread that draws: "" without one, null when the phone can no longer open it. */
    fun opener(of: Provider): () -> String? = held(of).let { k -> { if (k == null) "" else safe.unseal(k.sealed) } }

    private fun terms(to: Endpoint) = "$SENT ${to.provider} ${to.origin}"
    /** Agreeing to all that is sent covers the little that a model which only decides is given, not the other way round. */
    fun agreed(to: Endpoint) = accounts.getValue(to.provider).agreed.let { it == terms(to) || to.decides && it == "${terms(to)} $DECIDING" }
    fun agree(to: Endpoint) { if (!agreed(to)) accounts.getValue(to.provider).agreed = if (to.decides) "${terms(to)} $DECIDING" else terms(to) }
    fun withdraw(of: Provider) { accounts.getValue(of).agreed = "" }

    /** One job and the model chosen for it; `first`: what it starts with, null for none. */
    inner class Way internal constructor(val job: Job, first: Endpoint?) {
        private val name = if (job == Job.main) "" else "$job."
        private var chosen by kept("${name}endpoint", first)
        /** The last request of this job; null = none yet. */
        var last by kept<Last?>("${name}last", null)
        /** The app picks the model, among those of its ranking. */
        val suggested: Boolean get() = chosen?.model == SUGGESTED
        /** Of the spare: what it stands in for reads pages, which another ranking is about. Set while one such request is sent. */
        var forPages = false
        private fun pick(agreed: (Endpoint) -> Boolean): Endpoint? = suggestion(
            if (job == Job.spare && forPages) Job.score else job, { held(it) != null }, { !job.isSpare && paid(job, it) }, agreed,
            when (job) { Job.spare -> (if (forPages && score.ready) score else main).endpoint; Job.quickSpare -> quick.endpoint; else -> null },
        )
        /** The provider chosen or picked; null = no model for this job. */
        val provider: Provider? get() = if (suggested) endpoint.takeIf { it.model.isNotEmpty() }?.provider else chosen?.provider
        /** Where it goes and with which model; no model without a provider. A suggestion holds to what was agreed to. */
        val endpoint: Endpoint get() = (if (suggested) pick(::agreed) else chosen?.let(::at)) ?: Endpoint(model = "", decides = job.decides)
        /** A model the ranking puts first, on a provider that was not agreed to yet. */
        val better: Endpoint? get() = if (suggested) pick { true }?.takeIf { it != endpoint && !agreed(it) } else null
        /** Another provider or model has still to prove itself. */
        fun choose(to: Endpoint?) { val bare = to?.copy(address = ""); if (bare != chosen) { chosen = bare; untested() } }
        /** A pause for quota was of what refused: it goes with it. */
        internal fun untested() { last = null; if (this === main) usage = usage.refused(null, 0) }
        val hasKey get() = provider != null && endpoint.host != null && (held(endpoint.provider) != null || endpoint.keyless)
        /** A request may be made. */
        val ready get() = endpoint.model.isNotEmpty() && hasKey && agreed(endpoint)
    }
    /** The model that reads and writes. */
    val main = Way(Job.main, Endpoint(model = SUGGESTED))
    /** Reading pages takes a better model than the texts: it starts on the app's choice, not on theirs. */
    val score = Way(Job.score, Endpoint(model = SUGGESTED))
    val quick = Way(Job.quick, null)
    val spare = Way(Job.spare, Endpoint(model = SUGGESTED))
    val quickSpare = Way(Job.quickSpare, Endpoint(model = SUGGESTED, decides = true))
    val ways = listOf(main, score, quick, spare, quickSpare)
    fun way(job: Job) = ways.first { it.job == job }
    private fun untested(of: Provider) = ways.filter { it.provider == of }.forEach { it.untested() }

    init {
        // Up to 0.10.3 the address and the key belonged to a way to a model, not to its provider. So did what was agreed to, which was for less than is sent now.
        if (main.provider == Provider.other && typed.isEmpty()) legacyAddress()?.let { typed = it }
        moved(""); moved("quick.")
    }
    private fun legacyAddress() = storage["endpoint"]?.let { try { json.decodeFromString<Endpoint>(it).address } catch (_: IllegalArgumentException) { null } }?.ifEmpty { null }
    private fun moved(way: String) {
        var key by kept<SealedKey?>("${way}key", null); var agreed by kept("${way}agreed", "")
        // What was for a provider no longer offered is let go of.
        Provider.entries.forEach { of ->
            val origin = origin(of) ?: return@forEach; val account = accounts.getValue(of)
            key?.takeIf { it.origin == origin && account.key == null }?.let { account.key = it }
        }
        key = null; agreed = ""
    }

    // ---------- Choices ----------

    /** What the musician says of themselves, sent with every question. */
    var about by kept("about", "")
    /** How the musician wants it to behave. */
    var behaviour by kept("behaviour", Behaviour())
    /** Whether notes, all homework and the teacher's answers may be sent. */
    var notes by kept("notes", false)
    /** How many of the last days an analysis reads, and whether with what was planned and skipped. */
    var window by kept("window", 30)
    var skipped by kept("skipped", true)
    /** Whether works may be looked up online: off until the musician says so. */
    var online by kept("online", false)
    var limits by kept("limits", Limits())
    var usage by kept("usage", Usage())
    var byItself by kept("byItself", emptySet<Automation>())
    /** Homework given before this moment is not planned by itself. */
    var homeworkSince by kept("homeworkSince", 0L)
    var tried by kept("tried", emptyMap<Automation, Tried>())

    // ---------- Results ----------

    var advice by kept("advice", emptyList<Advice>())
    var plans by kept("plans", emptyList<HomeworkPlan>())
    /** What came of the last text of the musician's and of the last homework, one each. */
    var composed by kept("composed", emptyList<Composed>())
    /** What may be suggested from a text, as it was last chosen. */
    var scope by kept("scope", Scope())
    /** The last analyses of the history, one for each thing read. */
    var reviews by kept("reviews", emptyList<Review>())
    private var refused by kept("declined", emptyList<Declined>())
    /** What was turned down lately, the latest last. */
    fun declined(today: String) = refused.filter { it.day > shiftDay(today, -DECLINED_DAYS) }.map { it.about }
    fun decline(about: String, today: String) { refused = refused.filter { it.about != about && it.day > shiftDay(today, -DECLINED_DAYS) } + Declined(about, today) }
    fun allow(about: String) { refused = refused.filter { it.about != about } }

    // ---------- The history ----------

    private val read = mutableMapOf<Long, Past?>(); private var moments: List<Long>? = null
    /** When each answer of the history came, the latest first. */
    val pasts: List<Long> get() { version; return moments ?: storage.keys(PAST).mapNotNull { it.removePrefix(PAST).toLongOrNull() }.sortedDescending().also { moments = it } }
    /** Read one at a time, when it is looked at: there may be hundreds. */
    fun past(at: Long): Past? { version; return read.getOrPut(at) { storage["$PAST$at"]?.let { try { json.decodeFromString<Past>(it) } catch (_: IllegalArgumentException) { null } } } }
    /** The moment of a new answer, which is also its name: no two have the same. */
    fun moment(now: Long): Long { var at = now; while (at in pasts) at++; return at }
    fun keep(past: Past) {
        val all = (pasts - past.at + past.at).sortedDescending(); storage["$PAST${past.at}"] = json.encodeToString(past); read[past.at] = past; moments = all; version++
        all.filterIndexed { i, at -> i >= MOST_PAST || at < all[0] - PAST_MS }.forEach(::drop)
    }
    fun drop(at: Long) { storage["$PAST$at"] = null; read -= at; moments = pasts - at; version++ }
    fun dropAll() { storage.clear(PAST); read.clear(); moments = null; version++ }
    /** Notes what became of a suggestion; returns what takes the note back. */
    fun mark(at: Long?, change: (Past) -> Past): () -> Unit { val was = at?.let(::past) ?: return {}; keep(change(was)); return { if (was.at in pasts) keep(was) } }
    /** What an earlier version had kept goes in the history once. */
    private var gathered by kept("gathered", false)
    init { if (!gathered) { composed.forEach { keep(Past(it.at, composed = it.kept)) }; advice.forEach { keep(Past(it.at, advice = it)) }; reviews.forEach { keep(Past(it.at, review = it)) }; gathered = true } }

    /** Grows when the journal is replaced: an answer still on its way was about the old one. */
    var journal = 0; private set
    /** Lets go of what names records of a journal that is no longer there. */
    fun forgetResults() { journal++; advice = emptyList(); plans = emptyList(); composed = emptyList(); reviews = emptyList(); refused = emptyList(); tried = emptyMap(); dropAll() }
    fun wipe() { journal++; storage.clear(""); all.forEach { it.forget() }; read.clear(); moments = null; safe.forget() }
}
