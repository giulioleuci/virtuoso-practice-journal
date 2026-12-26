package com.virtuoso.practicejournal.core.domain

import java.text.Collator
import java.util.Locale

/** Alphabetical order as people of `locale` expect it. */
fun alphabetical(locale: String): Comparator<in String> = Collator.getInstance(Locale.forLanguageTag(locale))

private val CHUNKS = Regex("\\d+|\\D+")

/** Alphabetical, ignoring case and accents, with the numbers inside read as numbers: "Bars 2" before "Bars 10". */
fun natural(locale: String): Comparator<String> {
    val collator = Collator.getInstance(Locale.forLanguageTag(locale)).apply { strength = Collator.PRIMARY }
    return Comparator { a, b ->
        val x = CHUNKS.findAll(a).map { it.value }.toList(); val y = CHUNKS.findAll(b).map { it.value }.toList()
        x.zip(y) { p, q -> if (p[0].isDigit() && q[0].isDigit()) p.toBigInteger().compareTo(q.toBigInteger()) else collator.compare(p, q) }
            .firstOrNull { it != 0 } ?: (x.size - y.size)
    }
}

/** Whether the typed text appears in the given fields, ignoring case. An empty search matches everything. */
fun matchesSearch(query: String, vararg fields: String?) = query.trim().lowercase() in fields.filter { !it.isNullOrEmpty() }.joinToString(" ").lowercase()

/** A text without its case, its accents and the spaces around it, to tell two titles alike. */
fun plain(text: String) = java.text.Normalizer.normalize(text.trim(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()

/** Whether another entry already has this name, ignoring case. */
fun nameTaken(names: List<Pair<Int, String>>, name: String, ownId: Int? = null) = names.any { it.first != ownId && it.second.equals(name, ignoreCase = true) }

/** What an optional field holds: nothing rather than blanks. */
fun String?.orNull() = if (isNullOrBlank()) null else this

/** The file a recording is shared as: `<material> - <its title, or the section> - <date>.m4a`, without what is missing and what a file name cannot hold. */
fun clipFile(material: String?, title: String?, date: String) = listOfNotNull(material, title, date).map { it.replace(Regex("""[/\\:*?"<>|\s]+"""), " ").trim().take(60).trim() }.filter { it.isNotEmpty() }.joinToString(" - ") + ".m4a"

fun <X> List<X>.with(i: Int, value: X): List<X> = toMutableList().also { it[i] = value }
fun <X> List<X>.moved(from: Int, to: Int): List<X> = toMutableList().apply { add(to, removeAt(from)) }
