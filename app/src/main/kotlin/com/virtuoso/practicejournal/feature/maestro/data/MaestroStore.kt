package com.virtuoso.practicejournal.feature.maestro.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.shiftDay
import com.virtuoso.practicejournal.feature.maestro.domain.Advice
import com.virtuoso.practicejournal.feature.maestro.domain.Automation
import com.virtuoso.practicejournal.feature.maestro.domain.Composed
import com.virtuoso.practicejournal.feature.maestro.domain.Declined
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.HomeworkPlan
import com.virtuoso.practicejournal.feature.maestro.domain.Limits
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Review
import com.virtuoso.practicejournal.feature.maestro.domain.Scope
import com.virtuoso.practicejournal.feature.maestro.domain.Usage
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer

/** Grows when a later version sends more than was agreed to: then the consent is asked again. */
private const val SENT = 2
private const val DECLINED_DAYS = 14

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
        private fun load() = try { storage[name]?.let { json.decodeFromString(form, it) } ?: empty } catch (_: IllegalArgumentException) { empty }
        override fun getValue(thisRef: Any?, property: KProperty<*>): T { version; return (held ?: Result.success(load()).also { held = it }).getOrThrow() }
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) { storage[name] = if (value == empty) null else json.encodeToString(form, value); held = Result.success(value); version++ }
        fun forget() { held = null; version++ }
    }
    private inline fun <reified T> kept(name: String, empty: T) = Kept(name, serializer<T>(), empty)

    // ---------- The connection ----------

    /** One way to a model: where it is, its key and what was agreed to. `lends`: the way whose key serves here too, when it is of the same origin. */
    inner class Way internal constructor(name: String, first: Endpoint, private val lends: Way? = null) {
        private var chosen by kept("${name}endpoint", first)
        private var key by kept<SealedKey?>("${name}key", null)
        private var agreed by kept("${name}agreed", "")
        /** The last request on this connection; null = none yet. */
        var last by kept<Last?>("${name}last", null)
        /** Another provider, address or model has still to prove itself. The key stays with its own server, whatever is chosen. */
        var endpoint get() = chosen; set(value) { if (value != chosen) { chosen = value; untested() } }
        /** A pause for quota was of what refused: it goes with it. */
        private fun untested() { last = null; if (this === main) usage = usage.refused(null, 0) }

        private fun keyFor(origin: String?): SealedKey? = key?.takeIf { it.origin == origin } ?: lends?.keyFor(origin)
        private val held get() = keyFor(endpoint.origin)
        val hasKey get() = endpoint.host != null && (held != null || endpoint.keyless)
        /** The last characters of the key, for the musician to know it by. */
        val keyEnd get() = held?.end
        /** Whether that key was given here, and not lent. */
        val ownsKey get() = held != null && held == key
        fun saveKey(text: String) { key = SealedKey(endpoint.origin ?: return, safe.seal(text), text.takeLast(4)); untested() }
        fun removeKey() { key = null; untested() }
        /** What reads the key, away from the thread that draws: "" without one, null when the phone can no longer open it. */
        fun opener(): () -> String? = held.let { k -> { if (k == null) "" else safe.unseal(k.sealed) } }

        private val terms get() = "$SENT ${endpoint.provider} ${endpoint.origin}"
        var consent get() = agreed == terms; set(on) { agreed = if (on) terms else "" }
        /** A request may be made. */
        val ready get() = endpoint.model.isNotEmpty() && hasKey && consent
    }
    /** The model that reads and writes. */
    val main = Way("", Endpoint())
    /** The one that only decides, quickly; not [Way.ready] until the musician chooses one. */
    val quick = Way("quick.", Endpoint(Provider.openrouter, decides = true), main)

    // ---------- Choices ----------

    /** What the musician says of themselves, sent with every question. */
    var about by kept("about", "")
    /** Whether notes, all homework and the teacher's answers may be sent. */
    var notes by kept("notes", false)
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

    /** Grows when the journal is replaced: an answer still on its way was about the old one. */
    var journal = 0; private set
    /** Lets go of what names records of a journal that is no longer there. */
    fun forgetResults() { journal++; advice = emptyList(); plans = emptyList(); composed = emptyList(); reviews = emptyList(); refused = emptyList(); tried = emptyMap() }
    fun wipe() { journal++; storage.keys("").forEach { storage[it] = null }; all.forEach { it.forget() }; safe.forget() }
}
