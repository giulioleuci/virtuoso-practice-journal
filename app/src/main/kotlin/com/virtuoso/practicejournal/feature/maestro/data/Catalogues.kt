package com.virtuoso.practicejournal.feature.maestro.data

import android.text.Html
import com.virtuoso.practicejournal.feature.maestro.domain.Found
import com.virtuoso.practicejournal.feature.maestro.domain.LOOK_UP
import com.virtuoso.practicejournal.feature.maestro.domain.STRING
import com.virtuoso.practicejournal.feature.maestro.domain.Tool
import com.virtuoso.practicejournal.feature.maestro.domain.oneOf
import com.virtuoso.practicejournal.feature.maestro.domain.schema
import com.virtuoso.practicejournal.feature.maestro.domain.sourceOf
import com.virtuoso.practicejournal.feature.maestro.domain.word
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

// The open catalogues of music a model may look in. The phone asks them itself: no key, no cost, and only the words searched for leave it.

private const val MOST_WORDS = 120
private const val MOST_TEXT = 6000
/** Of the source of a page, and of a page a text links to. Anyone can write both, so what goes through them never goes back over the same words. */
private const val MOST_SOURCE = 20_000
private const val MOST_READ = 12_000
private const val TITLES = 5

/** A wiki with the API of MediaWiki. `searches`: where to look, one after the other until something is found; `reads`: what to ask of a page, and `text` what is in it. */
private class Site(val api: String, val searches: List<String>, val reads: String, val text: (JsonObject) -> String?)

private fun JsonElement?.at(key: String) = (this as? JsonObject)?.get(key)
private val JsonElement?.words get() = (this as? JsonPrimitive)?.contentOrNull
private val IMSLP = Site("https://imslp.org/api.php", listOf("title", "text"), "prop=revisions&rvprop=content") { page -> (page["revisions"] as? JsonArray)?.firstOrNull().at("*").words?.let(::workInfo) }
private fun wikipedia(lang: String) = Site("https://$lang.wikipedia.org/w/api.php", listOf("text"), "prop=extracts&explaintext=1") { it["extract"].words }

private val TEMPLATE = Regex("\\{\\{[^{}|]*+(?:\\|([^{}|]*+)[^{}]*+)?+\\}\\}")
private val MUSIC = Regex("<score>.*?</score>", RegexOption.DOT_MATCHES_ALL)
private val MARKUP = Regex("<[^>]*>|'{2,}|\\[\\[(?:[^|\\]]*\\|)?|]]")
private val OTHER = listOf("External Links=", "Discography=", "Authorities=", "Incipit=")
/** What IMSLP knows of a work, without its files: the fields that say something, from the source of the page. */
internal fun workInfo(source: String): String = source.substringAfter("*****WORK INFO*****", "").substringBefore("*****END OF TEMPLATE*****").take(MOST_SOURCE).replace(MUSIC, "").lines()
    .map { if (it.startsWith("{{#subitem:")) "# ${it.substringAfter("title=", "").substringBeforeLast("}}")}" else it } // a movement, or a piece of a set
    .map { it.replace(TEMPLATE) { found -> found.groups[1]?.value.orEmpty() }.replace(MARKUP, " ").replace(Regex(" +"), " ").trim().trimStart('|').trim() }
    .filter { it.isNotEmpty() && !it.endsWith("=") && "*****" !in it && OTHER.none(it::startsWith) }.joinToString("\n")

/** Looks a work up in one of the catalogues; `lang`: of the musician, `page`: what is at an address, null without an answer. */
fun lookUp(lang: String, page: suspend (String) -> String?): Tool {
    val sites = linkedMapOf("imslp" to IMSLP, "wikipedia" to wikipedia(lang.substringBefore('-').lowercase())); if (!lang.startsWith("en")) sites["wikipedia_en"] = wikipedia("en")
    // MediaWiki refuses an address that ends like the name of a file, as "Op.36" does, and asks for this ending.
    suspend fun Site.ask(what: String) = page("$api?format=json&action=query&$what&*")?.let { try { Json.parseToJsonElement(it).takeIf { found -> found !is JsonPrimitive } } catch (_: IllegalArgumentException) { null } }
    suspend fun Site.titles(words: String): List<String>? {
        for (where in searches) { val found = ask("list=search&srlimit=$TITLES&srwhat=$where&srsearch=${coded(words)}") ?: return null
            (found.at("query").at("search") as? JsonArray)?.mapNotNull { it.at("title").words }?.ifEmpty { null }?.let { return it } }
        return emptyList()
    }
    return Tool(LOOK_UP, "Searches an open catalogue of music and gives back its best page with the titles of the others.", schema("site" to oneOf(sites.keys.toList()), "words" to STRING)) { asked -> withContext(Dispatchers.Default) { // a page of IMSLP may be long
        val site = sites[asked.word("site")]; val words = asked.word("words").take(MOST_WORDS).replace(NUMBERS, "$1."); if (site == null || words.isEmpty()) return@withContext Found("Unknown site, or nothing to look for.")
        val titles = site.titles(words) ?: return@withContext Found("The site does not answer now."); val first = titles.firstOrNull() ?: return@withContext Found("Nothing found.")
        // Without `redirects` an old name of a page would give nothing but where it moved.
        val read = (site.ask("redirects=1&${site.reads}&titles=${coded(first)}").at("query").at("pages") as? JsonObject)?.values?.firstOrNull() as? JsonObject
        val title = read?.get("title").words ?: first; val text = read?.let(site.text).orEmpty().take(MOST_TEXT)
        Found("Page: $title\n$text\n\nOther pages: ${titles.drop(1).joinToString("; ").ifEmpty { "none" }}", listOfNotNull(sourceOf(title, "${site.api.substringBefore(".org")}.org/wiki/${coded(title.replace(' ', '_'))}").takeIf { text.isNotEmpty() }))
    } }
}
/** IMSLP finds "Op.27 No.2" and not "Op 27 No 2"; Wikipedia does not mind. */
private val NUMBERS = Regex("\\b(Op|No)\\.? *(?=\\d)", RegexOption.IGNORE_CASE)
private fun coded(text: String) = URLEncoder.encode(text, "UTF-8")

private val HIDDEN = listOf("script", "style")
/** What a page says, without its code. */
internal fun textOf(html: String): String {
    var left = html
    for (tag in HIDDEN) left = buildString { var at = 0
        while (true) { val open = left.indexOf("<$tag", at, true); append(left, at, if (open < 0) left.length else open); if (open < 0) break; at = left.indexOf("</$tag", open, true); if (at < 0) break } }
    return Html.fromHtml(left, Html.FROM_HTML_MODE_COMPACT).lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n").take(MOST_READ)
}
/**
 * Reads the pages a text links to, null when it has none. The phone opens them, and only at the addresses the musician wrote: a model led astray
 * by one of them could otherwise open another with what it knows of the journal in its address.
 */
fun readPage(links: List<String>, page: suspend (String) -> String?): Tool? = if (links.isEmpty()) null else Tool("read_page", "Reads a page \"text\" links to.", schema("address" to oneOf(links))) { asked ->
    val address = asked.word("address").takeIf { it in links } ?: return@Tool Found("Only the addresses in the text can be read.")
    val body = page(address)?.takeIf { !it.startsWith("%PDF") } ?: return@Tool Found("This page cannot be read.")
    withContext(Dispatchers.Default) { Found(textOf(body).ifEmpty { "The page holds no text." }, listOfNotNull(sourceOf(null, address))) }
}
