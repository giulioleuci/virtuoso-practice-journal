package com.virtuoso.practicejournal.core.domain

import com.virtuoso.practicejournal.en
import com.virtuoso.practicejournal.it
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.serialization.json.Json
import org.junit.Test

class TextsTest {
    private val texts = Lang.all.associateWith { I18n.of(it).texts }
    private val english = texts.getValue(Lang.en)
    /** Every text key in the code; a `$name` or `${…}` in it stands for anything. */
    private val used = File("src/main/kotlin").walk().filter { it.extension == "kt" }.flatMap { file ->
        Regex(""""((?:\w|\$\{[^}]*\}|\$)+(?:\.(?:\w|\$\{[^}]*\}|\$)+)+)"""").findAll(file.readText()).map { it.groupValues[1] }
    }.toSet()
    private val patterns = used.filter { '$' in it }.map { key -> Regex(key.split(Regex("""\$\{[^}]*\}|\$\w+""")).joinToString("""[\w.+#-]+""") { Regex.escape(it) }) }

    @Test fun `every language has every text, with the same blanks to fill`() {
        fun blanks(text: String) = Regex("""\{\{(\w+)\}\}""").findAll(text).map { it.value }.sorted().toList()
        // A blank written with one brace is never filled.
        texts.forEach { (lang, own) -> assertEquals(emptyList(), own.filter { Regex("""(?<!\{)\{\w+\}(?!\})""") in it.value }.keys.toList(), "$lang") }
        for ((lang, own) in texts) {
            assertEquals(emptySet(), (english.keys - own.keys) + (own.keys - english.keys), "$lang")
            assertEquals(emptyList(), own.filter { (key, text) -> text.isBlank() || blanks(text) != blanks(english.getValue(key)) }.keys.toList(), "$lang")
        }
    }
    @Test fun `what a language leaves out comes from the default one`() {
        val bare = Lang("xx", "Xx", "fr-FR")
        assertEquals(listOf("12/24/2026", "in 2 days", "yesterday", "a, b, and c"), listOf(formatDate("2026-12-24", bare), relativeDay(2, bare), relativeDay(-1, bare), I18n.of(Lang.default).list(listOf("a", "b", "c"))))
        assertEquals(pickQuote(QuotePool.library, Lang.default, "a"), pickQuote(QuotePool.library, bare, "a"))
        assertEquals(Lang.default, Json.decodeFromString<Lang>("\"xx\"")); assertEquals("\"it\"", Json.encodeToString(Lang.it))
    }
    @Test fun `a variety of a language holds only what it says otherwise`() {
        for (lang in Lang.all.filter { it.from != null }) {
            val base = I18n.of(assertNotNull(lang.parent, "$lang")).texts; val own = resource<Map<String, String>>("i18n/${lang.code}.json")
            assertEquals(emptyList(), own.filter { (key, text) -> base[key] == text }.keys.toList(), "$lang")
        }
        val (uk, latin, portugal) = listOf("en-GB", "es-419", "pt-PT").map { Lang.find(it)!! }
        assertEquals(listOf("🇬🇧", "🌎", "🇵🇹"), listOf(uk, latin, portugal).map { it.flag })
        assertEquals(listOf("Crotchet", "Agregar", "Guardar", "Hoje"), listOf(I18n.of(uk)("note.quarter"), I18n.of(latin)("common.add"), I18n.of(portugal)("common.save"), I18n.of(portugal)("common.today")))
        assertEquals("24/12/2026", formatDate("2026-12-24", uk)); assertEquals(pickQuote(QuotePool.lesson, Lang.find("pt-BR")!!, "a"), pickQuote(QuotePool.lesson, portugal, "a"))
    }
    @Test fun `Chinese writes dates and lists its own way`() {
        val zh = Lang.find("zh")!!; assertEquals("🇨🇳  简体中文", zh.title); assertEquals("a、b和c", I18n.of(zh).list(listOf("a", "b", "c")))
        assertEquals(listOf("2026年12月24日 星期四", "后天", "3 天前"), listOf(formatDate("2026-12-24", zh, DateStyle.long), relativeDay(2, zh), relativeDay(-3, zh)))
        assertEquals(pickQuote(QuotePool.lesson, Lang.default, "a"), pickQuote(QuotePool.lesson, zh, "a"))
    }
    @Test fun `the code asks for no text that is missing`() {
        val families = english.keys.map { it.substringBefore('.') }.toSet()
        val others = setOf("rhythms.json", "recurrence.kind", "tempo.bpm", "dropout.on", "tasks.recurrenceTaskId", "tasks.recurrence.kind", "tasks.seriesId") // a file, fields and indexes
        assertEquals(emptyList(), used.filter { '$' !in it && it !in others && it.substringBefore('.') in families && it !in english })
    }
    @Test fun `no text is left unused`() =
        assertEquals(emptyList(), english.keys.map { it.removeSuffix("_plural") }.distinct().filter { key -> key !in used && patterns.none { it.matches(key) } })
}
