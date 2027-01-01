package com.virtuoso.practicejournal.feature.maestro.domain

import java.net.URI
import kotlinx.serialization.Serializable

/** Who can answer. `base`: where it is, typed by the musician for `other`. `keys`: the page that gives a key. `freeKeys`: it gives some without payment, under other terms. */
@Serializable enum class Provider(val label: String, val base: String, val keys: String? = null, val freeKeys: Boolean = false) {
    google("Google (Gemini)", "https://generativelanguage.googleapis.com/v1beta", "https://aistudio.google.com/apikey", freeKeys = true),
    anthropic("Anthropic (Claude)", "https://api.anthropic.com/v1", "https://platform.claude.com/keys/api-keys"),
    openai("OpenAI", "https://api.openai.com/v1", keys = "https://platform.openai.com/api-keys"),
    openrouter("OpenRouter", "https://openrouter.ai/api/v1", keys = "https://openrouter.ai/settings/keys", freeKeys = true),
    other("", ""),;

    /** The one proposed (`resources/models`); none where the names change too often. */
    val model get() = catalog(this).default
}

/** `decides`: the model only chooses among the answers it is given (`Decide.kt`), at an address of its own. */
@Serializable data class Endpoint(val provider: Provider = Provider.google, val address: String = "", val model: String = provider.model, val decides: Boolean = false) {
    val base get() = if (provider == Provider.other) address.trim().trimEnd('/') else provider.base
    /** Who receives the data; null while the address is not one that may be used. */
    val host get() = base.takeIf(::allowed)?.let { URI(it).host }
    /** What the key and the consent hold for: the same host without encryption, or behind another port, is another receiver. */
    val origin get() = base.takeIf(::allowed)?.let { URI(it) }?.let { "${it.scheme}://${it.host}:${it.port}".lowercase() }
    /** A server of one's own may ask for no key. */
    val keyless get() = provider == Provider.other
}

private val MODEL = Regex("[\\w.:/@+~-]{1,200}")
/** The name of a model goes in an address: nothing that could change where it leads. */
fun isModel(name: String) = MODEL.matches(name) && ".." !in name

/** What a key may be: it goes in a header, where a space or a line break would end it. */
fun isKey(key: String) = key.length in 8..512 && key.all { it in '!'..'~' }

/** Encrypted addresses only, or the number of a device on the musician's own network: a name, also one in ".local", could be claimed there by any other device. Without a user, a query or a fragment, which would travel in the open. */
fun allowed(address: String): Boolean {
    val uri = try { URI(address) } catch (_: Exception) { return false }; val host = uri.host?.lowercase() ?: return false
    if (uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null) return false
    return when (uri.scheme?.lowercase()) { "https" -> true; "http" -> isLocal(host); else -> false }
}
private val IPV4 = Regex("(0|[1-9]\\d{0,2})\\.(0|[1-9]\\d{0,2})\\.(0|[1-9]\\d{0,2})\\.(0|[1-9]\\d{0,2})")
private val PRIVATE_IPV6 = Regex("\\[(::1|f[cd][0-9a-f]{2}:[0-9a-f:]+|fe80:[0-9a-f:]+)]")
private fun isLocal(host: String): Boolean {
    if (host == "localhost" || PRIVATE_IPV6.matches(host)) return true
    val (a, b, c, d) = IPV4.matchEntire(host)?.destructured?.toList()?.map { it.toInt() } ?: return false
    return maxOf(a, b, c, d) < 256 && (a == 127 || a == 10 || a == 172 && b in 16..31 || a == 192 && b == 168)
}
