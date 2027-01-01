package com.virtuoso.practicejournal.feature.maestro.domain

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * One question to a model. `schema`: the form of the answer, in JSON Schema. `images`: JPEG, in the order they are to be read. `seconds`: how long its answer is waited for.
 * `tools`: what it may look up first, `guide`: how, told only to a model that can; `turns`: what it looked up so far; `closing`: no more of that, it has to answer.
 * `doubtful`: an answer that is not taken before something was looked up online; then `must` is set, and it has to.
 * `links`: the servers whose pages it may read, `searches`: whether it may search the web.
 */
data class Ask(
    val system: String, val user: String, val schema: JsonObject, val maxTokens: Int = 8192, val images: List<ByteArray> = emptyList(), val seconds: Int = Limits().wait,
    val tools: List<Tool> = emptyList(), val guide: String = "", val turns: List<Turn> = emptyList(), val closing: Boolean = false, val doubtful: (String) -> Boolean = { false }, val must: Boolean = false, val links: List<String> = emptyList(), val searches: Boolean = false,
) {
    /** The same question to a model that looks nothing up. */
    val bare get() = copy(tools = emptyList(), guide = "", turns = emptyList(), closing = false, doubtful = { false }, must = false, links = emptyList(), searches = false)
    val looks get() = tools.isNotEmpty() || links.isNotEmpty() || searches
}

/** What came back. Nothing of a provider is in it: its own words are never shown nor logged. */
sealed interface Reply {
    val used: Used? get() = null
    class Text(val json: String, override val used: Used? = null, val pages: Pages = Pages()) : Reply
    /** It wants to know more before it answers: see [Turn] for what it `said`. */
    class Calls(val said: JsonElement, val calls: List<Call>, override val used: Used? = null, val pages: Pages = Pages()) : Reply
    /** `retryAt`: when it makes sense to ask again, [SOON] when the provider does not say; null when waiting changes nothing. `status`: of HTTP. `sent` false: the question never left the phone. */
    class Failed(val why: Failure, val retryAt: Long? = null, val status: Int? = null, val sent: Boolean = true, override val used: Used? = null) : Reply
}
/** `slow`: it did not come within the time it was given. */
enum class Failure { key, quota, offline, slow, refused, cut }
const val SOON = 0L

/** One call is one HTTP request, always: who counts, waits and asks again is outside. */
typealias Send = suspend (Ask) -> Reply

/** The JSON in an answer, also from a model that wraps it in words or in a block of code; empty without any. */
fun answerIn(text: String): String { val from = text.indexOf('{'); val to = text.lastIndexOf('}'); return if (from in 0..<to) text.substring(from, to + 1) else "" }
/** Words of a model as they may be shown: one line of plain text, without the characters that draw nothing or turn the line around. */
fun said(text: String, max: Int) = text.replace(Regex("[\\p{Cc}\\p{Cf}\\s]+"), " ").trim().take(max).trim()
/** An answer of several paragraphs, each cleaned like [said]. */
fun paragraphs(text: String, max: Int) = text.lines().map { said(it, max) }.filter { it.isNotEmpty() }.joinToString("\n\n").let { if (it.length <= max) it else it.take(max).substringBeforeLast(' ') + "…" }
/** Sentences of a model: too long, they end at a word and show that they went on. */
fun prose(text: String, max: Int) = said(text, Int.MAX_VALUE).let { if (it.length <= max) it else it.take(max).substringBeforeLast(' ') + "…" }

// ---------- Schemas ----------
// Only what every provider accepts: all properties required, nothing optional, null or alternative, no limits on values (the validator has them).

fun schema(vararg fields: Pair<String, JsonObject>) = buildJsonObject {
    put("type", "object"); put("properties", buildJsonObject { fields.forEach { (name, of) -> put(name, of) } }); put("required", buildJsonArray { fields.forEach { add(it.first) } }); put("additionalProperties", false)
}
val STRING = buildJsonObject { put("type", "string") }
val INTEGER = buildJsonObject { put("type", "integer") }
val BOOLEAN = buildJsonObject { put("type", "boolean") }
fun listOfEach(of: JsonObject) = buildJsonObject { put("type", "array"); put("items", of) }
fun oneOf(names: List<String>) = buildJsonObject { put("type", "string"); put("enum", buildJsonArray { names.forEach { add(it) } }) }

/** The test of a connection: a whole request, without anything of the journal. */
val TEST = Ask("You check that a connection works.", "Answer with ok = true.", schema("ok" to BOOLEAN))
