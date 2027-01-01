package com.virtuoso.practicejournal.feature.maestro

import com.sun.net.httpserver.HttpServer
import com.virtuoso.practicejournal.feature.maestro.data.connect
import com.virtuoso.practicejournal.feature.maestro.data.failed
import com.virtuoso.practicejournal.feature.maestro.data.models
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.Found
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.SOON
import com.virtuoso.practicejournal.feature.maestro.domain.Source
import com.virtuoso.practicejournal.feature.maestro.domain.TEST
import com.virtuoso.practicejournal.feature.maestro.domain.TEST_DECISION
import com.virtuoso.practicejournal.feature.maestro.domain.Tool
import com.virtuoso.practicejournal.feature.maestro.domain.Turn
import com.virtuoso.practicejournal.feature.maestro.domain.oddsIn
import com.virtuoso.practicejournal.feature.maestro.domain.word
import java.net.InetSocketAddress
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val KEY = "made-up-key-123"

/** The two formats against a server of this machine, which stands in for every provider: no key and no network is ever used. */
@RunWith(RobolectricTestRunner::class)
class ProvidersTest {
    private class Got(val address: String, val headers: Map<String, String>, val body: String)
    private val got = mutableListOf<Got>(); private var status = 200; private var answer = ""; private var extra = emptyMap<String, String>(); private var waits = 0L
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { x ->
            got += Got("${x.requestURI}", x.requestHeaders.entries.associate { it.key.lowercase() to it.value.first() }, x.requestBody.readBytes().decodeToString()); Thread.sleep(waits)
            extra.forEach { (k, v) -> x.responseHeaders.add(k, v) }; val bytes = answer.toByteArray(); runCatching { x.sendResponseHeaders(status, bytes.size.toLong()); x.responseBody.use { it.write(bytes) } }; x.close()
        }
        executor = java.util.concurrent.Executors.newCachedThreadPool(); start()
    }
    private val base = "http://127.0.0.1:${server.address.port}"
    @After fun stop() = server.stop(0)
    private fun ask(provider: Provider, model: String = "model-1", key: String = KEY): Reply = runBlocking { connect(Endpoint(provider, base, model), key, base)(TEST) }
    private fun Reply.why() = (this as Reply.Failed).why
    private fun body() = Json.parseToJsonElement(got.last().body).jsonObject

    @Test fun `Gemini is asked in its format`() {
        answer = """{"candidates":[{"content":{"parts":[{"text":"hidden","thought":true},{"text":"{\"ok\":"},{"text":"true}"}]},"finishReason":"STOP"}]}"""
        assertEquals("""{"ok":true}""", (ask(Provider.google, "gemini-3.8-flash") as Reply.Text).json)
        assertEquals("/models/gemini-3.8-flash:generateContent", got[0].address); assertEquals(KEY, got[0].headers["x-goog-api-key"])
        val config = body()["generationConfig"]!!.jsonObject; assertEquals(TEST.schema, config["responseJsonSchema"]); assertTrue("LOW" in "${config["thinkingConfig"]}"); assertTrue(TEST.system in "${body()["systemInstruction"]}")
        ask(Provider.google, "gemini-2.5-flash"); assertFalse("thinkingConfig" in got.last().body)
        ask(Provider.google, "gemini-flash-latest"); assertTrue("thinkingConfig" in got.last().body)
        answer = """{"promptFeedback":{"blockReason":"SAFETY"}}"""; assertEquals(Failure.refused, ask(Provider.google).why())
        answer = """{"candidates":[{"finishReason":"MAX_TOKENS","content":{"parts":[{"text":"{"}]}}]}"""; assertEquals(Failure.cut, ask(Provider.google).why())
    }
    @Test fun `the pages of a score go before the words, in the form of each`() {
        val pages = Ask("Read.", "The data", TEST.schema, images = listOf(byteArrayOf(1, 2, 3), byteArrayOf(4))); fun sent(of: Provider, model: String) = runBlocking { connect(Endpoint(of, base, model), KEY, base)(pages) }.let { body() }
        sent(Provider.google, "gemini-3.8-flash").let { b -> assertEquals("""[{"inlineData":{"mimeType":"image/jpeg","data":"AQID"}},{"inlineData":{"mimeType":"image/jpeg","data":"BA=="}},{"text":"The data"}]""", "${b["contents"]!!.jsonArray[0].jsonObject["parts"]}"); assertFalse("thinkingConfig" in "$b") }
        sent(Provider.other, "gpt").let { b -> assertEquals("""[{"type":"image_url","image_url":{"url":"data:image/jpeg;base64,AQID","detail":"high"}},{"type":"image_url","image_url":{"url":"data:image/jpeg;base64,BA==","detail":"high"}},{"type":"text","text":"The data"}]""", "${b["messages"]!!.jsonArray[1].jsonObject["content"]}") }
    }
    @Test fun `what may be looked up goes with the question, and what was found goes back`() {
        val tool = Tool("look_up", "Looks a work up.", TEST.schema) { Found("") }; val asked = TEST.copy(tools = listOf(tool), guide = "How to look."); fun sent(of: Provider, ask: Ask) = runBlocking { connect(Endpoint(of, base, "gemini-3.8-flash"), KEY, base)(ask) }
        // Google: the whole message goes back as it came, with what it signed.
        val said = """{"role":"model","parts":[{"functionCall":{"id":"c1","name":"look_up","args":{"words":"Ballade"}},"thoughtSignature":"xyz"}]}"""
        answer = """{"candidates":[{"content":$said,"finishReason":"STOP","urlContextMetadata":{"urlMetadata":[{"retrievedUrl":"https://a.org/x","urlRetrievalStatus":"URL_RETRIEVAL_STATUS_SUCCESS"},{"retrievedUrl":"https://b.org","urlRetrievalStatus":"URL_RETRIEVAL_STATUS_ERROR"}]}}],"usageMetadata":{"promptTokenCount":10,"toolUsePromptTokenCount":5}}"""
        val calls = sent(Provider.google, asked.copy(links = listOf("a.org"), searches = true)) as Reply.Calls; assertEquals("Ballade", calls.calls.single().args.word("words")); assertEquals(listOf(Source("a.org", "https://a.org/x")), calls.pages.all); assertEquals(15, calls.used!!.input)
        body().let { b -> assertEquals(listOf("functionDeclarations", "urlContext", "googleSearch"), b["tools"]!!.jsonArray.flatMap { it.jsonObject.keys }); assertEquals("""{"includeServerSideToolInvocations":true}""", "${b["toolConfig"]}"); assertTrue("How to look." in "${b["systemInstruction"]}") }
        answer = """{"candidates":[{"content":{"parts":[{"text":"{}"}]},"finishReason":"STOP","groundingMetadata":{"searchEntryPoint":{"renderedContent":"<b>x</b>"},"groundingChunks":[{"web":{"uri":"https://c.org/p","title":"c.org"}},{"web":{"uri":"javascript:alert(1)","title":"no"}}]}}]}"""
        val closed = sent(Provider.google, asked.copy(turns = listOf(Turn(calls.said, listOf(calls.calls[0] to "Op. 23"))), closing = true)) as Reply.Text; assertEquals("<b>x</b>", closed.pages.searches); assertEquals(listOf("https://c.org/p"), closed.pages.all.map { it.url })
        body().let { b -> assertEquals(Json.parseToJsonElement(said), b["contents"]!!.jsonArray[1]); assertEquals("""{"role":"user","parts":[{"functionResponse":{"id":"c1","name":"look_up","response":{"result":"Op. 23"}}}]}""", "${b["contents"]!!.jsonArray[2]}"); assertEquals("""{"functionCallingConfig":{"mode":"NONE"}}""", "${b["toolConfig"]}") }
        sent(Provider.google, asked.copy(must = true)); assertEquals("""{"functionCallingConfig":{"mode":"ANY","allowedFunctionNames":["look_up"]}}""", "${body()["toolConfig"]}"); assertFalse("responseJsonSchema" in body()["generationConfig"]!!.jsonObject); sent(Provider.openrouter, asked.copy(must = true)); assertTrue("response_format" in body()); assertEquals("""{"type":"function","function":{"name":"look_up"}}""", "${body()["tool_choice"]}")
        // OpenRouter: the same with the words of OpenAI, and its own tools for the web.
        val own = """{"role":"assistant","content":null,"tool_calls":[{"id":"c1","type":"function","function":{"name":"look_up","arguments":"{\"words\":\"Ballade\"}"}}]}"""; answer = """{"choices":[{"message":$own,"finish_reason":"tool_calls"}]}"""
        val more = sent(Provider.openrouter, asked.copy(links = listOf("a.org"), searches = true)) as Reply.Calls; assertEquals("Ballade", more.calls.single().args.word("words")); assertEquals(listOf("function", "openrouter:web_fetch", "openrouter:web_search"), body()["tools"]!!.jsonArray.map { it.jsonObject["type"]!!.jsonPrimitive.content }); assertTrue(""""allowed_domains":["a.org"]""" in got.last().body); assertFalse("tool_choice" in body())
        answer = """{"choices":[{"message":{"content":"{}","annotations":[{"type":"url_citation","url_citation":{"url":"https://d.org","title":"D"}}]},"finish_reason":"stop"}]}"""
        assertEquals(listOf(Source("D", "https://d.org")), (sent(Provider.openrouter, asked.copy(turns = listOf(Turn(more.said, listOf(more.calls[0] to "Op. 23"))), closing = true)) as Reply.Text).pages.all)
        body()["messages"]!!.jsonArray.let { m -> assertEquals(Json.parseToJsonElement(own), m[2]); assertEquals("""{"role":"tool","tool_call_id":"c1","content":"Op. 23"}""", "${m[3]}") }; assertEquals("none", body()["tool_choice"]!!.jsonPrimitive.content)
        // Without anything to look up the request is the one it has always been.
        sent(Provider.google, TEST); assertFalse("tools" in body() || "toolConfig" in body()); assertTrue(Endpoint(Provider.google, model = "gemini-helium").looks); assertFalse(Endpoint(Provider.google, model = "gemini-2.5-flash").looks || Endpoint(Provider.other, model = "x").looks)
    }
    @Test fun `all the others are asked in the format of OpenAI`() {
        answer = """{"choices":[{"message":{"content":"{\"ok\":true}"},"finish_reason":"stop"}]}"""
        assertEquals("""{"ok":true}""", (ask(Provider.other) as Reply.Text).json); assertEquals("/chat/completions", got[0].address); assertEquals("Bearer $KEY", got[0].headers["authorization"]); assertTrue("max_tokens" in body()); assertFalse("provider" in body())
        ask(Provider.openrouter); assertEquals(Json.parseToJsonElement("""{"require_parameters":true,"data_collection":"deny"}"""), body()["provider"]); assertTrue("max_tokens" in body())
        ask(Provider.other, key = ""); assertNull(got.last().headers["authorization"])
        answer = """{"choices":[{"message":{"content":null,"refusal":"No"},"finish_reason":"stop"}]}"""; assertEquals(Failure.refused, ask(Provider.other).why())
        answer = """{"error":{"code":402,"message":"More credits"}}"""; assertEquals(Failure.quota, ask(Provider.openrouter).why())
    }
    @Test fun `a model that only decides is asked at an address of its own`() {
        answer = """{"answers":{"ok":{"type":"choice","choice":"yes","probabilities":{"yes":0.9,"no":0.1}}},"usage":{"input_tokens":9}}"""; val to = Endpoint(Provider.openrouter, base, "~a/b:free", decides = true)
        val said = runBlocking { connect(to, KEY, base)(TEST_DECISION) } as Reply.Text; assertEquals("yes", oddsIn(said.json)!!.top("ok")); assertEquals("/decisions", got[0].address); assertEquals("Bearer $KEY", got[0].headers["authorization"])
        assertEquals(setOf("model", "state", "questions", "provider"), body().keys); assertEquals("""{"data_collection":"deny"}""", "${body()["provider"]}"); assertEquals(TEST_DECISION.schema, body()["questions"]); assertTrue(body()["state"] is JsonObject)
        answer = """{"error":{"code":402,"message":"More credits"}}"""; assertEquals(Failure.quota, runBlocking { connect(to, KEY, base)(TEST_DECISION) }.why()); answer = "{}"; assertEquals(Failure.refused, runBlocking { connect(to, KEY, base)(TEST_DECISION) }.why())
        answer = """{"data":[{"id":"a/b"}]}"""; assertEquals(listOf("a/b"), runBlocking { models(to, KEY, base) }); assertEquals("/models?output_modalities=decisions", got.last().address)
    }
    @Test fun `Google decides with names of its own, and they are put back`() {
        val asked = Ask("", """{"text":"A scale"}""", JsonObject(mapOf("t0.i1.2" to TEST_DECISION.schema.getValue("ok"), "h.done" to TEST_DECISION.schema.getValue("ok")))); val to = Endpoint(Provider.google, model = "gemini-decision-2", decides = true)
        answer = """{"answers":{"q1":{"type":"choice","probabilities":{"yes":0.9}},"q0":{"type":"choice","probabilities":{"no":0.8}}}}"""
        val odds = oddsIn((runBlocking { connect(to, KEY, base)(asked) } as Reply.Text).json)!!; assertEquals("yes", odds.top("h.done")); assertEquals("no", odds.top("t0.i1.2"))
        assertEquals("/decisions", got[0].address); assertEquals(KEY, got[0].headers["x-goog-api-key"]); assertEquals(setOf("model", "input", "questions"), body().keys); assertEquals(setOf("q0", "q1"), body()["questions"]!!.jsonObject.keys)
        answer = """{"models":[{"name":"models/gemini-decision-2"},{"name":"models/gemini-3.8-flash"}]}"""; assertEquals(listOf("gemini-decision-2"), runBlocking { models(to, KEY, base) })
    }
    @Test fun `the key is a header, and never leaves for another address`() {
        status = 302; extra = mapOf("Location" to "$base/elsewhere"); Provider.entries.forEach { assertEquals(Failure.refused, ask(it).why(), "$it") }
        assertEquals(Provider.entries.size, got.size); assertTrue(got.none { KEY in it.address || KEY in it.body || "elsewhere" in it.address })
        assertFalse((runBlocking { connect(Endpoint(Provider.other, "http://example.com", "m"), KEY)(TEST) } as Reply.Failed).sent); assertFalse((ask(Provider.google, "../x") as Reply.Failed).sent)
    }
    @Test fun `a huge answer is stopped, and nobody listening is not a request`() {
        answer = "x".repeat(2_000_000); assertEquals(Failure.cut, ask(Provider.other).why()); server.stop(0)
        (ask(Provider.other) as Reply.Failed).let { assertEquals(Failure.offline, it.why); assertFalse(it.sent) }
    }
    @Test fun `giving up closes the connection`() = runBlocking {
        waits = 5000; val began = System.currentTimeMillis(); val job = launch(Dispatchers.Default) { connect(Endpoint(Provider.other, base, "m"), KEY)(TEST) }
        while (got.isEmpty()) delay(10)
        job.cancelAndJoin(); assertTrue(System.currentTimeMillis() - began < 4000)
        // And one given too little time says that it was slow, not that nothing is there.
        val late = connect(Endpoint(Provider.other, base, "m"), KEY)(TEST.copy(seconds = 1)) as Reply.Failed; assertEquals(Failure.slow, late.why); assertTrue(late.sent)
    }
    @Test fun `the models a key can use`() = runBlocking {
        answer = """{"models":[{"name":"models/a","supportedGenerationMethods":["generateContent"]},{"name":"models/b","supportedGenerationMethods":["embedContent"]}]}"""; assertEquals(listOf("a"), models(Endpoint(Provider.google), KEY, base)); assertFalse(KEY in got[0].address)
        answer = """{"data":[{"id":"x"},{"id":"y"}]}"""; assertEquals(listOf("x", "y"), models(Endpoint(Provider.other, base), KEY, base)); status = 401; assertNull(models(Endpoint(Provider.openrouter), KEY, base))
    }
    @Test fun `what an error means, and when to ask again`() {
        val now = 1_798_700_000_000; fun of(status: Int, body: String = "", header: Map<String, String> = emptyMap()) = failed(status, body, { header[it] }, now).let { it.why to it.retryAt }
        assertEquals(Failure.key to null, of(401)); assertEquals(Failure.key to null, of(403)); assertEquals(Failure.key to null, of(400, """{"error":{"details":[{"reason":"API_KEY_INVALID"}]}}""")); assertEquals(Failure.refused to null, of(400)); assertEquals(Failure.refused to null, of(404))
        assertEquals(Failure.quota to null, of(402)); assertEquals(Failure.quota to null, of(429, """{"error":{"code":"insufficient_quota"}}""")); assertEquals(Failure.quota to null, of(429, """{"error":{"details":{"error_code":"enforced_spend_limit_reached"}}}""")); assertEquals(Failure.quota to null, of(400, """{"error":{"message":"You have reached your specified API usage limits"}}"""))
        assertEquals(Failure.quota to now + 30_000, of(429, header = mapOf("Retry-After" to "30"))); assertEquals(Failure.quota to now + 12_500, of(429, """{"error":{"details":[{"retryDelay":"12.5s"}]}}""")); assertEquals(Failure.quota to SOON, of(429)); assertEquals(Failure.quota to SOON, of(429, """{"error":{"code":"rate_limit_exceeded"}}"""))
        assertEquals(Failure.quota to now + 60_000, of(429, header = mapOf("X-RateLimit-Reset" to "${now + 60_000}"))); assertEquals(Failure.quota to now + 86_400_000, of(429, header = mapOf("Retry-After" to "9999999")))
        val midnight = of(429, """{"error":{"details":[{"violations":[{"quotaId":"GenerateRequestsPerDayPerProjectPerModel-FreeTier"}]}]}}""").second!!; assertTrue(midnight in now..now + 90_000_000); assertEquals(0, java.time.Instant.ofEpochMilli(midnight).atZone(java.time.ZoneId.of("America/Los_Angeles")).hour)
        listOf(408, 500, 503, 529).forEach { assertEquals(Failure.offline to null, of(it)) }
    }
}
