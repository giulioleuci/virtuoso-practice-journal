package com.virtuoso.practicejournal.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

/** Parses a JSON file bundled with the app. */
internal inline fun <reified T> resource(path: String): T = Json.decodeFromString(I18n::class.java.getResource("/$path")!!.readText())

/** Texts of one language, from `resources/i18n`: `t("key", "name" to value)`. A `count` other than 1 picks the `_plural` text when there is one. */
class I18n private constructor(val lang: Lang) {
    internal val texts: Map<String, String> by lazy { resource("i18n/${lang.name}.json") }

    operator fun invoke(key: String, vararg vars: Pair<String, Any?>): String {
        val count = vars.find { it.first == "count" }?.second
        val raw = (if (count != null && count != 1) text("${key}_plural") else null) ?: text(key) ?: key
        return vars.fold(raw) { out, (name, value) -> if (value == null) out else out.replace("{{$name}}", number(value)) }
    }
    private fun text(key: String) = texts[key] ?: of(Lang.en).texts[key]
    /** Whole numbers never show a decimal part. */
    private fun number(value: Any) = if (value is Double && value % 1 == 0.0) value.toLong().toString() else value.toString()

    /** "A, B and C". English keeps its serial comma; Spanish says "e" before an "i" sound. */
    fun list(items: List<String>): String {
        if (items.size < 2) return items.joinToString("")
        val and = when (lang) { Lang.en -> "and"; Lang.it -> "e"; Lang.es -> if (Regex("^h?i(?![aeo])", RegexOption.IGNORE_CASE).containsMatchIn(items.last())) "e" else "y"; Lang.de -> "und" }
        return items.dropLast(1).joinToString(", ") + (if (lang == Lang.en && items.size > 2) "," else "") + " $and ${items.last()}"
    }

    companion object {
        private val all = Lang.entries.associateWith(::I18n)
        fun of(lang: Lang) = all.getValue(lang)
        /** The device's language when the app speaks it, else English. For screens outside a profile (onboarding, root errors). */
        fun device(): Lang = Lang.entries.find { it.name == Locale.getDefault().language } ?: Lang.en
    }
}

@Serializable data class Quote(val text: String, val author: String)
enum class QuotePool { practice, library, lesson }
private val quotes: Map<String, Map<Lang, List<Quote>>> by lazy { resource("quotes.json") }

/** A quote of the pool: the same seed (the day) always gives the same one, without a seed any. */
fun pickQuote(pool: QuotePool, lang: Lang, seed: String? = null): Quote = quotes.getValue(pool.name).getValue(lang).let { all ->
    if (seed == null) all.random() else all[(seed.fold(0x811C9DC5.toInt()) { h, c -> (h xor c.code) * 16777619 }.toUInt() % all.size.toUInt()).toInt()]
}

@Serializable data class RhythmGlyph(val glyph: String, val name: String, val key: String)
@Serializable data class RhythmGroup(val name: String, val glyphs: List<RhythmGlyph>)
/** Musical Rhythms font glyphs, by family. */
val rhythmGlyphs: List<RhythmGroup> by lazy { resource("rhythms.json") }
