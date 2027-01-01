package com.virtuoso.practicejournal.feature.maestro.domain

import com.virtuoso.practicejournal.core.domain.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement

/**
 * An answer as the history keeps it, with all it suggested: one of the four, by what was asked. What was used (`saved`, and when) or `declined` goes by the id of a suggestion, what a proposal is about, or the id of a homework.
 * `ids`: what the new materials and sections of its suggestions became in the library.
 */
@Serializable data class Past(
    val at: Long, val composed: Composed? = null, val advice: Advice? = null, val review: Review? = null, val plans: List<HomeworkPlan> = emptyList(), val saved: Map<String, Long> = emptyMap(), val declined: Set<String> = emptySet(), val ids: Map<Int, Int> = emptyMap(),
) {
    fun used(what: String, now: Long) = copy(saved = saved + (what to now), declined = declined - what)
}
/** As it may be kept: of an answer that rests on a search of Google its terms allow the text alone. */
val Composed.kept get() = if (searches.isEmpty()) this else copy(pages = emptyList(), searches = "")

/** A change made once (`was` to `now`) made again on the record as it is `today`: what it did not touch stays as it has become. */
inline fun <reified T> again(was: T, now: T, today: T): T = json.decodeFromJsonElement(merged(json.encodeToJsonElement(was), json.encodeToJsonElement(now), json.encodeToJsonElement(today))!!)
@PublishedApi internal fun merged(was: JsonElement?, now: JsonElement?, today: JsonElement?): JsonElement? {
    if (now == was || now == today) return today
    if (now is JsonObject && was is JsonObject && today is JsonObject) return JsonObject((today.keys + now.keys).mapNotNull { key -> merged(was[key], now[key], today[key])?.let { key to it } }.toMap())
    val (old, new, here) = listOf(was, now, today).map { keyed(it) ?: return now }
    // What was there and no longer is was taken away since: a change of it has nothing to change.
    return JsonArray(here.mapNotNull { (key, x) -> if (key in old && key !in new) null else if (key in old) merged(old[key], new[key], x) else x } + new.filterKeys { it !in old && it !in here }.values)
}
/** The elements of a list of records by what tells them apart; null for any other list. */
private fun keyed(all: JsonElement?): Map<String, JsonElement>? = (all as? JsonArray)?.takeIf { list -> list.all { it is JsonObject } }?.let { list -> list.associateBy { x -> listOf("type", "id", "segmentId", "with").joinToString(":") { "${(x as JsonObject)[it]}" } }.takeIf { it.size == list.size } }
