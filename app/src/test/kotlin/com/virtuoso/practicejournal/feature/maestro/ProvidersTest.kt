package com.virtuoso.practicejournal.feature.maestro

import com.sun.net.httpserver.HttpServer
import com.virtuoso.practicejournal.feature.maestro.data.connect
import com.virtuoso.practicejournal.feature.maestro.data.failed
import com.virtuoso.practicejournal.feature.maestro.data.models
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Endpoint
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.Provider
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.maestro.domain.SOON
import com.virtuoso.practicejournal.feature.maestro.domain.TEST
import com.virtuoso.practicejournal.feature.maestro.domain.TEST_DECISION
import com.virtuoso.practicejournal.feature.maestro.domain.oddsIn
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
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val KEY = "made-up-key-123"

/** The three formats against a server of this machine, which stands in for every provider: no key and no network is ever used. */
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
    @Test fun `Claude is asked in its format`() {
        answer = """{"content":[{"type":"thinking","thinking":""},{"type":"text","text":"{\"ok\":true}"}],"stop_reason":"end_turn"}"""
        assertEquals("""{"ok":true}""", (ask(Provider.anthropic, "claude-sonnet-5-6") as Reply.Text).json)
        assertEquals("/messages", got[0].address); assertEquals(KEY, got[0].headers["x-api-key"]); assertEquals("2026-10-21", got[0].headers["anthropic-version"])
        val config = body()["output_config"]!!.jsonObject; assertEquals("\"low\"", "${config["effort"]}"); assertEquals(TEST.schema, config["format"]!!.jsonObject["schema"]); assertFalse("temperature" in body() || "thinking" in body())
        ask(Provider.anthropic, "claude-haiku-4-5"); assertFalse("effort" in got.last().body)
        answer = """{"content":[],"stop_reason":"refusal"}"""; assertEquals(Failure.refused, ask(Provider.anthropic).why()); answer = """{"content":[],"stop_reason":"max_tokens"}"""; assertEquals(Failure.cut, ask(Provider.anthropic).why())
    }
    @Test fun `the pages of a score go before the words, in the form of each`() {
        val pages = Ask("Read.", "The data", TEST.schema, images = listOf(byteArrayOf(1, 2, 3), byteArrayOf(4))); fun sent(of: Provider, model: String) = runBlocking { connect(Endpoint(of, base, model), KEY, base)(pages) }.let { body() }
        sent(Provider.google, "gemini-3.8-flash").let { b -> assertEquals("""[{"inlineData":{"mimeType":"image/jpeg","data":"AQID"}},{"inlineData":{"mimeType":"image/jpeg","data":"BA=="}},{"text":"The data"}]""", "${b["contents"]!!.jsonArray[0].jsonObject["parts"]}"); assertFalse("thinkingConfig" in "$b") }
        sent(Provider.anthropic, "claude-sonnet-5-6").let { b -> assertEquals("""[{"type":"image","source":{"type":"base64","media_type":"image/jpeg","data":"AQID"}},{"type":"image","source":{"type":"base64","media_type":"image/jpeg","data":"BA=="}},{"type":"text","text":"The data"}]""", "${b["messages"]!!.jsonArray[0].jsonObject["content"]}"); assertFalse("effort" in "$b") }
        sent(Provider.openai, "gpt").let { b -> assertEquals("""[{"type":"image_url","image_url":{"url":"data:image/jpeg;base64,AQID","detail":"high"}},{"type":"image_url","image_url":{"url":"data:image/jpeg;base64,BA==","detail":"high"}},{"type":"text","text":"The data"}]""", "${b["messages"]!!.jsonArray[1].jsonObject["content"]}") }
    }
    @Test fun `all the others are asked in the format of OpenAI`() {
        answer = """{"choices":[{"message":{"content":"{\"ok\":true}"},"finish_reason":"stop"}]}"""
        assertEquals("""{"ok":true}""", (ask(Provider.openai) as Reply.Text).json); assertEquals("/chat/completions", got[0].address); assertEquals("Bearer $KEY", got[0].headers["authorization"]); assertTrue("max_completion_tokens" in body()); assertFalse("provider" in body())
        ask(Provider.openrouter); assertEquals(Json.parseToJsonElement("""{"require_parameters":true,"data_collection":"deny"}"""), body()["provider"]); assertTrue("max_tokens" in body())
        ask(Provider.other, key = ""); assertNull(got.last().headers["authorization"])
        answer = """{"choices":[{"message":{"content":null,"refusal":"No"},"finish_reason":"stop"}]}"""; assertEquals(Failure.refused, ask(Provider.openai).why())
        answer = """{"error":{"code":402,"message":"More credits"}}"""; assertEquals(Failure.quota, ask(Provider.openrouter).why())
    }
    @Test fun `a model that only decides is asked at an address of its own`() {
        answer = """{"answers":{"ok":{"type":"choice","choice":"yes","probabilities":{"yes":0.9,"no":0.1}}},"usage":{"input_tokens":9}}"""; val to = Endpoint(Provider.openrouter, base, "~a/b:free", decides = true)
        val said = runBlocking { connect(to, KEY, base)(TEST_DECISION) } as Reply.Text; assertEquals("yes", oddsIn(said.json)!!.top("ok")); assertEquals("/decisions", got[0].address); assertEquals("Bearer $KEY", got[0].headers["authorization"])
        assertEquals(setOf("model", "state", "questions", "provider"), body().keys); assertEquals("""{"data_collection":"deny"}""", "${body()["provider"]}"); assertEquals(TEST_DECISION.schema, body()["questions"]); assertTrue(body()["state"] is JsonObject)
        answer = """{"error":{"code":402,"message":"More credits"}}"""; assertEquals(Failure.quota, runBlocking { connect(to, KEY, base)(TEST_DECISION) }.why()); answer = "{}"; assertEquals(Failure.refused, runBlocking { connect(to, KEY, base)(TEST_DECISION) }.why())
        answer = """{"data":[{"id":"a/b"}]}"""; assertEquals(listOf("a/b"), runBlocking { models(to, KEY, base) }); assertEquals("/models?output_modalities=decisions", got.last().address)
    }
    @Test fun `the key is a header, and never leaves for another address`() {
        status = 302; extra = mapOf("Location" to "$base/elsewhere"); Provider.entries.forEach { assertEquals(Failure.refused, ask(it).why(), "$it") }
        assertEquals(Provider.entries.size, got.size); assertTrue(got.none { KEY in it.address || KEY in it.body || "elsewhere" in it.address })
        assertFalse((runBlocking { connect(Endpoint(Provider.other, "http://example.com", "m"), KEY)(TEST) } as Reply.Failed).sent); assertFalse((ask(Provider.google, "../x") as Reply.Failed).sent)
    }
    @Test fun `a huge answer is stopped, and nobody listening is not a request`() {
        answer = "x".repeat(2_000_000); assertEquals(Failure.cut, ask(Provider.openai).why()); server.stop(0)
        (ask(Provider.openai) as Reply.Failed).let { assertEquals(Failure.offline, it.why); assertFalse(it.sent) }
    }
    @Test fun `giving up closes the connection`() = runBlocking {
        waits = 5000; val began = System.currentTimeMillis(); val job = launch(Dispatchers.Default) { connect(Endpoint(Provider.other, base, "m"), KEY)(TEST) }
        while (got.isEmpty()) delay(10)
        job.cancelAndJoin(); assertTrue(System.currentTimeMillis() - began < 4000)
        // And one given too little time says that it was slow, not that nothing is there.
        val late = connect(Endpoint(Provider.other, base, "m"), KEY)(TEST.waiting(1)) as Reply.Failed; assertEquals(Failure.slow, late.why); assertTrue(late.sent)
    }
    @Test fun `the models a key can use`() = runBlocking {
        answer = """{"models":[{"name":"models/a","supportedGenerationMethods":["generateContent"]},{"name":"models/b","supportedGenerationMethods":["embedContent"]}]}"""; assertEquals(listOf("a"), models(Endpoint(Provider.google), KEY, base)); assertFalse(KEY in got[0].address)
        answer = """{"data":[{"id":"x"},{"id":"y"}]}"""; assertEquals(listOf("x", "y"), models(Endpoint(Provider.anthropic), KEY, base)); status = 401; assertNull(models(Endpoint(Provider.openai), KEY, base))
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
