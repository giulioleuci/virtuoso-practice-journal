package com.virtuoso.practicejournal.core.domain

import java.util.Locale
import kotlinx.serialization.KSerializer
import kotlinx.serialization.KeepGeneratedSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json

/** Parses a JSON file bundled with the app. */
internal inline fun <reified T> resource(path: String): T = Json.decodeFromString(text(path))
internal fun text(path: String) = I18n::class.java.getResource("/$path")!!.readText()

/**
 * A language of the app, as `i18n/languages.json` describes it: to add one, add its entry there and its texts beside it. Only the code, the name and
 * the locale are needed: whatever else it leaves out, texts and quotes included, is taken from the first of the list.
 * `from`: the language this one is a variety of (`en-GB` of `en`): its texts are only the ones that differ, and its quotes may be left out.
 * `near`: words for the days around today; `ahead` and `ago` for the others. `and` joins two things, `lastAnd` the last of many; `andBefore`: another word before what matches; `comma` parts the others.
 */
@KeepGeneratedSerializer @Serializable(LangCode::class)
data class Lang(
    val code: String, val label: String, val locale: String, val from: String? = null, val weekStartsOn: Int = 1, val dates: Map<DateStyle, String> = emptyMap(),
    val near: Map<Int, String> = emptyMap(), val ahead: String? = null, val ago: String? = null,
    val and: String? = null, val lastAnd: String? = null, val andBefore: Map<String, String> = emptyMap(), val comma: String = ", ",
) {
    /** Of the country in the locale: its two letters as the symbols that fonts draw as a flag. A region of many countries (`es-419`) has the globe. */
    val flag get() = Locale.forLanguageTag(locale).country.let { if (it[0].isDigit()) "🌎" else it.map { c -> Character.toString(c - 'A' + 0x1F1E6) }.joinToString("") }
    val parent get() = from?.let(::find)
    /** How the language is offered: its flag and its own name. */
    val title get() = "$flag  $label"
    companion object {
        val all: List<Lang> by lazy { Json.decodeFromString(ListSerializer(generatedSerializer()), text("i18n/languages.json")) }
        val default get() = all.first()
        fun find(code: String) = all.find { it.code == code }
    }
}
/** Records hold a language by its code. One this version does not speak (a journal from a later one) reads as the default. */
object LangCode : KSerializer<Lang> {
    override val descriptor = PrimitiveSerialDescriptor("Lang", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Lang) = encoder.encodeString(value.code)
    override fun deserialize(decoder: Decoder) = Lang.find(decoder.decodeString()) ?: Lang.default
}

/** Texts of one language, from `resources/i18n`: `t("key", "name" to value)`. A `count` other than 1 picks the `_plural` text when there is one. */
class I18n private constructor(val lang: Lang) {
    internal val texts: Map<String, String> by lazy { lang.parent?.let { of(it).texts }.orEmpty() + resource<Map<String, String>>("i18n/${lang.code}.json") }

    operator fun invoke(key: String, vararg vars: Pair<String, Any?>): String {
        val count = vars.find { it.first == "count" }?.second
        val raw = (if (count != null && count != 1) text("${key}_plural") else null) ?: text(key) ?: key
        return vars.fold(raw) { out, (name, value) -> if (value == null) out else out.replace("{{$name}}", number(value)) }
    }
    private fun text(key: String) = texts[key] ?: of(Lang.default).texts[key]
    /** Whole numbers never show a decimal part. */
    private fun number(value: Any) = if (value is Double && value % 1 == 0.0) value.toLong().toString() else value.toString()

    /** "A, B and C". */
    fun list(items: List<String>): String {
        if (items.size < 2) return items.joinToString("")
        val last = items.last(); val and = lang.and ?: Lang.default.and!!
        val word = lang.andBefore.entries.find { Regex(it.key, RegexOption.IGNORE_CASE).containsMatchIn(last) }?.value ?: if (items.size > 2) lang.lastAnd ?: and else and
        return items.dropLast(1).joinToString(lang.comma) + word + last
    }

    companion object {
        private val all by lazy { Lang.all.associateWith(::I18n) }
        fun of(lang: Lang) = all.getValue(lang)
    }
}

@Serializable data class Quote(val text: String, val author: String)
enum class QuotePool { practice, library, lesson }
private val quotes: Map<String, Map<String, List<Quote>>> by lazy { resource("quotes.json") }

/** A quote of the pool, in the default language when it has none in `lang` or the one it is a variety of: the same seed (the day) always gives the same one, without a seed any. */
fun pickQuote(pool: QuotePool, lang: Lang, seed: String? = null): Quote = quotes.getValue(pool.name).let { own -> own[lang.code] ?: own[lang.from] ?: own.getValue(Lang.default.code) }.let { all ->
    if (seed == null) all.random() else all[(seed.fold(0x811C9DC5.toInt()) { h, c -> (h xor c.code) * 16777619 }.toUInt() % all.size.toUInt()).toInt()]
}

@Serializable data class RhythmGlyph(val glyph: String, val name: String, val key: String)
@Serializable data class RhythmGroup(val name: String, val glyphs: List<RhythmGlyph>)
/** Musical Rhythms font glyphs, by family. */
val rhythmGlyphs: List<RhythmGroup> by lazy { resource("rhythms.json") }
