package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.isDay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

// What a model may look up before it answers: the rest of the journal, open catalogues of music, the web. Everything here only reads.

/** How many times it may look something up before it has to answer, and how many things at once: each time is one more request. */
const val ROUNDS = 3
const val MOST_CALLS = 6
/** Searches of the web in one request, where paying for them is allowed, and dollars for each on OpenRouter. Google's are free up to 5,000 a month. */
const val SEARCHES = 3
const val SEARCH_USD = 0.007

/** A page something was read in. */
@Serializable data class Source(val title: String, val url: String)
/** The pages behind an answer. `searches`: what Google asks to show beside an answer that rests on its search, as HTML. */
class Pages(val all: List<Source> = emptyList(), val searches: String = "") {
    operator fun plus(more: Pages) = Pages((all + more.all).distinctBy { it.url }, more.searches.ifEmpty { searches })
}
/** The page at `url` as it may be shown and opened; null when it is not one of the web. */
fun sourceOf(title: String?, url: String?): Source? = url?.takeIf { it.startsWith("https://") || it.startsWith("http://") }?.let { Source(said(title.orEmpty(), 120).ifEmpty { it.substringAfter("://").substringBefore('/') }, it) }

class Found(val text: String, val pages: List<Source> = emptyList())
/** The name of the one that looks online. */
const val LOOK_UP = "look_up"
/** A function the model may call; `takes`: the form of its arguments. */
class Tool(val name: String, val about: String, val takes: JsonObject, val run: suspend (JsonObject) -> Found)
/** `id`: how the provider tells this call from the others. */
class Call(val id: String?, val name: String, val args: JsonObject)
/** What the model `said` when it called, as its provider wrote it: it has to go back untouched. Then what each call found. */
class Turn(val said: JsonElement, val found: List<Pair<Call, String>>)

fun JsonObject.word(name: String) = (this[name] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
fun JsonObject.number(name: String) = (this[name] as? JsonPrimitive)?.intOrNull ?: 0
fun JsonObject.day(name: String) = word(name).takeIf(::isDay)

private val LINK = Regex("https?://[^\\s<>\"]+")
/** The servers of the pages a text links to: no other page is read by address. */
fun linksIn(text: String): List<String> = LINK.findAll(text).mapNotNull { runCatching { java.net.URI(it.value.trimEnd('.', ',', ';', ')', '!', '?')).host?.lowercase() }.getOrNull() }.distinct().take(5).toList()
