package com.virtuoso.practicejournal.domain

import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

class TextsTest {
    private val texts = Lang.entries.associateWith { I18n.of(it).texts }
    private val english = texts.getValue(Lang.en)
    /** Every text key in the code; a `$name` or `${…}` in it stands for anything. */
    private val used = File("src/main/kotlin").walk().filter { it.extension == "kt" }.flatMap { file ->
        Regex(""""((?:\w|\$\{[^}]*\}|\$)+(?:\.(?:\w|\$\{[^}]*\}|\$)+)+)"""").findAll(file.readText()).map { it.groupValues[1] }
    }.toSet()
    private val patterns = used.filter { '$' in it }.map { key -> Regex(key.split(Regex("""\$\{[^}]*\}|\$\w+""")).joinToString("""[\w.+#-]+""") { Regex.escape(it) }) }

    @Test fun `every language has every text, with the same blanks to fill`() {
        fun blanks(text: String) = Regex("""\{\{(\w+)\}\}""").findAll(text).map { it.value }.sorted().toList()
        for ((lang, own) in texts) {
            assertEquals(emptySet(), (english.keys - own.keys) + (own.keys - english.keys), "$lang")
            assertEquals(emptyList(), own.filter { (key, text) -> text.isBlank() || blanks(text) != blanks(english.getValue(key)) }.keys.toList(), "$lang")
        }
    }
    @Test fun `the code asks for no text that is missing`() {
        val families = english.keys.map { it.substringBefore('.') }.toSet()
        val others = setOf("rhythms.json", "recurrence.kind", "tempo.bpm", "dropout.on") // a file and fields
        assertEquals(emptyList(), used.filter { '$' !in it && it !in others && it.substringBefore('.') in families && it !in english })
    }
    @Test fun `no text is left unused`() =
        assertEquals(emptyList(), english.keys.map { it.removeSuffix("_plural") }.distinct().filter { key -> key !in used && patterns.none { it.matches(key) } })
}
