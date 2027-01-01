package com.virtuoso.practicejournal.feature.maestro.data

import android.util.Log
import com.virtuoso.practicejournal.BuildConfig
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Call
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.LOOK_UP
import com.virtuoso.practicejournal.feature.maestro.domain.Pages
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.SEARCHES
import com.virtuoso.practicejournal.feature.maestro.domain.SOON
import com.virtuoso.practicejournal.feature.maestro.domain.Send
import com.virtuoso.practicejournal.feature.maestro.domain.Used
import com.virtuoso.practicejournal.feature.maestro.domain.allowed
import com.virtuoso.practicejournal.feature.maestro.domain.isModel
import com.virtuoso.practicejournal.feature.maestro.domain.patience
import com.virtuoso.practicejournal.feature.maestro.domain.sourceOf
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpRetryException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonArrayBuilder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

// The only file that knows how a provider is spoken to: Gemini, and the format of OpenAI for all the others.

private const val MOST_BYTES = 1_000_000
/** For the list of the models, which takes no thought. */
private const val LIST_MS = 60_000L
private const val PAGE_MS = 15_000L
private const val DAY_MS = 86_400_000L

/** Answers one question with one HTTP request: no retries, no redirects (one would carry the key to another host). `base`: elsewhere only in a test. */
fun connect(to: Endpoint, key: String, base: String = to.base): Send = { ask ->
    val path = if (to.decides) "/decisions" else when (to.provider) { Provider.google -> "/models/${to.model.removePrefix("models/")}:generateContent"; else -> "/chat/completions" }
    if (!allowed(base) || !isModel(to.model)) Reply.Failed(Failure.refused, sent = false)
    else when (val got = exchange(base + path, headers(to.provider, key), "${body(to, ask)}", patience(ask.seconds, ask.images.isNotEmpty()) * 1000L)) { is Got.Answer -> read(to, ask, got); is Got.Nothing -> Reply.Failed(if (got.slow) Failure.slow else Failure.offline, sent = got.sent) }.also { if (it is Reply.Failed) Log.w("Virtuoso", "Maestro: ${to.provider} ${it.status} ${it.why}") }
}
/** The models a key can use; null without an answer. It generates nothing, so it is not counted. */
suspend fun models(of: Endpoint, key: String, base: String = of.base): List<String>? {
    val path = when (of.provider) { Provider.google -> "/models?pageSize=200"; Provider.openrouter -> if (of.decides) "/models?output_modalities=decisions" else "/models?supported_parameters=structured_outputs"; else -> "/models" }
    if (!allowed(base)) return null
    val got = exchange(base + path, headers(of.provider, key), null) as? Got.Answer ?: return null; if (got.status != 200) return null
    val root = parsed(got.body) ?: return null
    // Google says what generates, not what decides: that one goes by its name.
    return if (of.provider == Provider.google) root.list("models").filter { m -> if (of.decides) "decision" in m["name"].text.orEmpty() else (m["supportedGenerationMethods"] as? JsonArray).orEmpty().any { it.text == "generateContent" } }.mapNotNull { it["name"].text?.removePrefix("models/") }
    else root.list("data").mapNotNull { it["id"].text }
}

private fun headers(of: Provider, key: String) = when (of) {
    Provider.google -> mapOf("x-goog-api-key" to key)
    else -> if (key.isEmpty()) emptyMap() else mapOf("Authorization" to "Bearer $key")
}

// ---------- What is asked ----------

private fun body(to: Endpoint, ask: Ask) = buildJsonObject {
    if (to.decides) {
        put("model", to.model)
        // Google allows no dots in the names of the questions: they go by their place, and `read` names them again.
        if (to.provider == Provider.google) { put("input", ask.user); putJsonObject("questions") { ask.schema.values.forEachIndexed { i, q -> put("q$i", q) } } }
        else { put("state", parsed(ask.user) ?: JsonPrimitive(ask.user)); put("questions", ask.schema); putJsonObject("provider") { put("data_collection", "deny") } }
    } else when (to.provider) {
        Provider.google -> {
            putJsonObject("systemInstruction") { putJsonArray("parts") { addJsonObject { put("text", ask.told) } } }
            putJsonArray("contents") { addJsonObject { put("role", "user"); putJsonArray("parts") { ask.images.forEach { page -> addJsonObject { putJsonObject("inlineData") { put("mimeType", JPEG); put("data", base64(page)) } } }; addJsonObject { put("text", ask.user) } } }
                ask.turns.forEach { turn -> add(turn.said); addJsonObject { put("role", "user"); putJsonArray("parts") { turn.found.forEach { (call, text) -> addJsonObject { putJsonObject("functionResponse") { call.id?.let { put("id", it) }; put("name", call.name); putJsonObject("response") { put("result", text) } } } } } } }
            }
            if (ask.looks) {
                val own = ask.links.isNotEmpty() || ask.searches
                putJsonArray("tools") {
                    if (ask.tools.isNotEmpty()) addJsonObject { putJsonArray("functionDeclarations") { ask.tools.forEach { addJsonObject { put("name", it.name); put("description", it.about); put("parametersJsonSchema", it.takes) } } } }
                    if (ask.links.isNotEmpty()) addJsonObject { putJsonObject("urlContext") {} }; if (ask.searches) addJsonObject { putJsonObject("googleSearch") {} }
                }
                // What Google looks up by itself goes together with functions only if it is told in the answer, to be sent back with it.
                putJsonObject("toolConfig") { if (ask.tools.isNotEmpty()) { if (own) put("includeServerSideToolInvocations", true); if (ask.closing || ask.must) putJsonObject("functionCallingConfig") { if (ask.closing) put("mode", "NONE") else { put("mode", "ANY"); putJsonArray("allowedFunctionNames") { add(LOOK_UP) } } } } }
            }
            putJsonObject("generationConfig") {
                // Google refuses a schema beside a call it is made to give; nothing but the call can come back then.
                if (!ask.must) { put("responseMimeType", "application/json"); put("responseJsonSchema", ask.schema) }; put("maxOutputTokens", ask.maxTokens)
                // The models before the third answer it with an error. Counting bars takes all the thought there is.
                if (("gemini-3" in to.model || to.model.endsWith("-latest")) && ask.images.isEmpty()) putJsonObject("thinkingConfig") { put("thinkingLevel", if (ask.looks) "MEDIUM" else "LOW") }
            }
        }
        else -> {
            put("model", to.model); put("max_tokens", ask.maxTokens); putJsonArray("messages") { message("system", JsonPrimitive(ask.told)); message("user", ask.seen { page -> put("type", "image_url"); putJsonObject("image_url") { put("url", "data:$JPEG;base64,${base64(page)}"); put("detail", "high") } })
                ask.turns.forEach { turn -> add(turn.said); turn.found.forEach { (call, text) -> addJsonObject { put("role", "tool"); put("tool_call_id", call.id.orEmpty()); put("content", text) } } }
            }
            if (ask.looks) {
                putJsonArray("tools") {
                    ask.tools.forEach { addJsonObject { put("type", "function"); putJsonObject("function") { put("name", it.name); put("description", it.about); put("parameters", it.takes) } } }
                    if (ask.links.isNotEmpty()) addJsonObject { put("type", "openrouter:web_fetch"); putJsonObject("parameters") { put("engine", "openrouter"); put("max_uses", SEARCHES); put("max_content_tokens", MOST_PAGE); putJsonArray("allowed_domains") { ask.links.forEach { add(it) } } } }
                    if (ask.searches) addJsonObject { put("type", "openrouter:web_search"); putJsonObject("parameters") { put("engine", "exa"); put("max_uses", SEARCHES); put("max_results", 5) } }
                }
                if (ask.closing) put("tool_choice", "none") else if (ask.must) putJsonObject("tool_choice") { put("type", "function"); putJsonObject("function") { put("name", LOOK_UP) } }
            }
            putJsonObject("response_format") { put("type", "json_schema"); putJsonObject("json_schema") { put("name", "answer"); put("strict", true); put("schema", ask.schema) } }
            // Without the first it may ignore the schema; the second leaves out who keeps what it is sent.
            if (to.provider == Provider.openrouter) putJsonObject("provider") { put("require_parameters", true); put("data_collection", "deny") }
        }
    }
}
private fun JsonArrayBuilder.message(role: String, content: JsonElement) = addJsonObject { put("role", role); put("content", content) }
private val Ask.told get() = if (guide.isEmpty()) system else "$system\n\n$guide"
/** Tokens read of a page the text links to. */
private const val MOST_PAGE = 20_000
private const val JPEG = "image/jpeg"
private fun base64(page: ByteArray) = Base64.getEncoder().encodeToString(page)
/** The words of the musician, after the images when there are any, each written as `image` does. */
private fun Ask.seen(image: JsonObjectBuilder.(ByteArray) -> Unit): JsonElement = if (images.isEmpty()) JsonPrimitive(user) else buildJsonArray { images.forEach { page -> addJsonObject { image(page) } }; addJsonObject { put("type", "text"); put("text", user) } }

// ---------- What is answered ----------

private val JsonElement?.text get() = (this as? JsonPrimitive)?.contentOrNull
private fun JsonElement?.at(key: String) = (this as? JsonObject)?.get(key)
private fun JsonElement?.list(key: String) = (at(key) as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
private fun parsed(text: String) = try { Json.parseToJsonElement(text) as? JsonObject } catch (_: IllegalArgumentException) { null }

private val UNSAFE = setOf("SAFETY", "RECITATION", "PROHIBITED_CONTENT", "BLOCKLIST", "SPII")

private fun read(of: Endpoint, ask: Ask, got: Got.Answer): Reply {
    if (got.status !in 200..299) return failed(got.status, got.body, got.header)
    if (got.cut) return Reply.Failed(Failure.cut)
    val root = parsed(got.body)
    // OpenRouter tells some errors inside a 200.
    root.at("error").takeIf { it is JsonObject }?.let { return failed(it.at("code").text?.toIntOrNull() ?: 500, got.body, got.header) }
    // What was refused or cut short is billed all the same.
    val used = used(root); val refused = Reply.Failed(Failure.refused, used = used); val cut = Reply.Failed(Failure.cut, used = used)
    if (of.decides) {
        val answers = root.at("answers") as? JsonObject ?: return refused; val names = ask.schema.keys.toList()
        return Reply.Text("${if (of.provider == Provider.google) JsonObject(answers.mapKeys { names.getOrNull(it.key.removePrefix("q").toIntOrNull() ?: -1) ?: it.key }) else answers}", used)
    }
    return when (of.provider) {
        Provider.google -> {
            val first = root.list("candidates").firstOrNull(); val why = first.at("finishReason").text
            if (root.at("promptFeedback").at("blockReason").text != null || why in UNSAFE) refused else if (why == "MAX_TOKENS") cut
            else {
                val parts = first.at("content").list("parts"); val calls = parts.mapNotNull { it["functionCall"] as? JsonObject }.map { Call(it["id"].text, it["name"].text.orEmpty(), it["args"] as? JsonObject ?: JsonObject(emptyMap())) }; val ground = first.at("groundingMetadata")
                val read = first.at("urlContextMetadata").list("urlMetadata").filter { it["urlRetrievalStatus"].text == "URL_RETRIEVAL_STATUS_SUCCESS" }.mapNotNull { sourceOf(null, it["retrievedUrl"].text) }
                val pages = Pages(read + ground.list("groundingChunks").mapNotNull { it["web"].let { web -> sourceOf(web.at("title").text, web.at("uri").text) } }, ground.at("searchEntryPoint").at("renderedContent").text.orEmpty())
                if (calls.isNotEmpty()) Reply.Calls(first.at("content")!!, calls, used, pages) else Reply.Text(parts.filter { it["thought"].text != "true" }.joinToString("") { it["text"].text.orEmpty() }, used, pages)
            }
        }
        else -> {
            val first = root.list("choices").firstOrNull(); val message = first.at("message"); val why = first.at("finish_reason").text
            if (message.at("refusal").text != null || why == "content_filter") refused else if (why == "length") cut
            else {
                val calls = message.list("tool_calls").mapNotNull { c -> c["function"]?.let { Call(c["id"].text, it.at("name").text.orEmpty(), parsed(it.at("arguments").text.orEmpty()) ?: JsonObject(emptyMap())) } }
                val pages = Pages(message.list("annotations").mapNotNull { it["url_citation"].let { page -> sourceOf(page.at("title").text, page.at("url").text) } })
                if (calls.isNotEmpty()) Reply.Calls(message!!, calls, used, pages) else Reply.Text(message.at("content").text.orEmpty(), used, pages)
            }
        }
    }
}

/** Google counts tokens (`usageMetadata`, `usage`); OpenRouter also says the dollars (`usage.cost`). */
private fun used(root: JsonObject?): Used {
    val metadata = root.at("usageMetadata"); val usage = root.at("usage")
    fun count(of: JsonElement?, vararg names: String) = names.sumOf { of.at(it).text?.toIntOrNull() ?: 0 }
    return Used(count(metadata, "promptTokenCount", "toolUsePromptTokenCount") + count(usage, "prompt_tokens", "input_tokens", "total_input_tokens"), count(metadata, "candidatesTokenCount", "thoughtsTokenCount") + count(usage, "completion_tokens", "output_tokens"),
        usage.at("cost").text?.toDoubleOrNull()?.takeIf { it >= 0 })
}

private val BILLING = setOf("credit_balance_exhausted", "billing_not_active", "insufficient_quota", "enforced_spend_limit_reached")
private val SPENT = Regex("spend(ing)? limit|usage limits|credit balance", RegexOption.IGNORE_CASE)
private val NAMES_KEY = Regex("API_KEY_INVALID|API key", RegexOption.IGNORE_CASE)
private val DAILY = Regex("PerDay|quota_exceeded", RegexOption.IGNORE_CASE)
private val DELAY = Regex("\"retryDelay\"\\s*:\\s*\"([\\d.]+)s\"")
private val RESET = Regex("\"X-RateLimit-Reset\"\\s*:\\s*\"?(\\d+)", RegexOption.IGNORE_CASE)
private val PACIFIC = ZoneId.of("America/Los_Angeles")

/** What an error means for whoever asked, and when to ask again. The body is only searched, never passed on. */
fun failed(status: Int, body: String, header: (String) -> String?, now: Long = System.currentTimeMillis()): Reply.Failed {
    val error = parsed(body).at("error"); val codes = listOfNotNull(error.at("code").text, error.at("type").text, error.at("details").at("error_code").text)
    // "…_limit_exceeded" is a limit on spending, save for the ones on the rate.
    val unpaid = status == 402 || status == 429 && codes.any { it in BILLING || it.endsWith("_limit_exceeded") && !it.endsWith("rate_limit_exceeded") } || status == 400 && SPENT.containsMatchIn(body)
    fun why(failure: Failure, retryAt: Long? = null) = Reply.Failed(failure, retryAt, status)
    return when {
        status == 401 || status == 403 || status == 400 && NAMES_KEY.containsMatchIn(body) -> why(Failure.key)
        unpaid -> why(Failure.quota)
        status == 429 && DAILY.containsMatchIn(body) -> why(Failure.quota, Instant.ofEpochMilli(now).atZone(PACIFIC).toLocalDate().plusDays(1).atStartOfDay(PACIFIC).toInstant().toEpochMilli())
        status == 429 -> why(Failure.quota, retryTime(body, header, now)?.coerceIn(now + 1000, now + DAY_MS) ?: SOON)
        status == 408 || status >= 500 -> why(Failure.offline)
        else -> why(Failure.refused)
    }
}
private fun retryTime(body: String, header: (String) -> String?, now: Long): Long? {
    header("retry-after-ms")?.toDoubleOrNull()?.let { return now + it.toLong() }
    header("Retry-After")?.let { given -> (given.toDoubleOrNull()?.let { now + (it * 1000).toLong() } ?: runCatching { ZonedDateTime.parse(given, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }.getOrNull())?.let { return it } }
    // Milliseconds or seconds of the epoch: both are around.
    (header("X-RateLimit-Reset") ?: RESET.find(body)?.groupValues?.get(1))?.toLongOrNull()?.let { if (it > 100_000_000_000) it else it * 1000 }?.takeIf { it > now }?.let { return it }
    return DELAY.find(body)?.groupValues?.get(1)?.toDoubleOrNull()?.let { now + (it * 1000).toLong() }
}

// ---------- The wire ----------

private sealed interface Got {
    class Answer(val status: Int, val body: String, val cut: Boolean, val header: (String) -> String?) : Got
    /** `sent`: it had left the phone. */
    class Nothing(val sent: Boolean, val slow: Boolean = false) : Got
}

/** What is at an address of an open catalogue; null without an answer. The app says who it is, as those sites ask, and nothing of the phone. */
suspend fun page(address: String): String? = (exchange(address, mapOf("User-Agent" to "Virtuoso/${BuildConfig.VERSION_NAME} (Android)"), null, PAGE_MS) as? Got.Answer)?.takeIf { it.status == 200 && !it.cut }?.body
/** One request. Giving up closes the connection, on a thread of its own: the one that gives up may be the one that draws. */
private suspend fun exchange(address: String, headers: Map<String, String>, body: String?, patience: Long = LIST_MS): Got = try {
    withContext(Dispatchers.IO) { withTimeout(patience) { suspendCancellableCoroutine { go ->
        val connection = URI(address).toURL().openConnection() as HttpURLConnection
        go.invokeOnCancellation { thread { try { connection.disconnect() } catch (e: RuntimeException) { Log.w("Virtuoso", e) } } }
        go.resumeWith(runCatching { connection.exchange(headers, body, patience) })
    } } }
} catch (_: TimeoutCancellationException) { Got.Nothing(true, slow = true) }

private fun HttpURLConnection.exchange(headers: Map<String, String>, body: String?, patience: Long): Got {
    connectTimeout = 10_000; readTimeout = patience.toInt(); instanceFollowRedirects = false; useCaches = false
    headers.forEach { (name, value) -> setRequestProperty(name, value) }
    val bytes = body?.toByteArray()
    // A length given beforehand also keeps Java from sending the request a second time by itself.
    if (bytes != null) { requestMethod = "POST"; doOutput = true; setRequestProperty("Content-Type", "application/json"); setFixedLengthStreamingMode(bytes.size) }
    try { connect() } catch (_: IOException) { return Got.Nothing(false) }
    return try {
        if (bytes != null) outputStream.use { it.write(bytes) }
        val status = responseCode; val (text, cut) = (if (status >= 400) errorStream else inputStream)?.use { it.limited() } ?: ("" to false)
        Got.Answer(status, text, cut, ::getHeaderField)
    } catch (e: HttpRetryException) { Got.Answer(e.responseCode(), "", false) { null } } catch (_: SocketTimeoutException) { Got.Nothing(true, slow = true) } catch (_: IOException) { Got.Nothing(true) } finally { disconnect() }
}
/** At most [MOST_BYTES] of an answer, and whether there was more. */
private fun InputStream.limited(): Pair<String, Boolean> {
    val all = ByteArrayOutputStream(); val part = ByteArray(16_384)
    while (all.size() <= MOST_BYTES) { val n = read(part); if (n < 0) return all.toByteArray().decodeToString() to false; all.write(part, 0, n) }
    return "" to true
}
