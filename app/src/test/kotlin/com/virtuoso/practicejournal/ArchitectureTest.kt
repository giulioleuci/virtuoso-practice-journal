package com.virtuoso.practicejournal

import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

private const val ROOT = "com.virtuoso.practicejournal."

/** The rules AGENTS.md gives for what may use what, read off the sources. */
class ArchitectureTest {
    private class Source(val path: String, val text: String) {
        /** `core.data`, `feature.today.ui`, or empty for the files that put the app together. */
        val home = path.substringBeforeLast('/', "").replace('/', '.')
        val layer = home.split('.').getOrElse(if (home.startsWith("core")) 1 else 2) { "" }
        /** What it names of the app, imported or in full. */
        val uses = Regex(Regex.escape(ROOT) + "([\\w.]+)").findAll(text.substringAfter('\n')).map { it.groupValues[1] }.toSet()
        val libraries = Regex("^import ((?:android|androidx)\\.[\\w.]+)", RegexOption.MULTILINE).findAll(text).map { it.groupValues[1] }.toSet()
    }
    private val folder = File("src/main/kotlin/${ROOT.replace('.', '/')}")
    private val sources = folder.walk().filter { it.extension == "kt" }.map { Source(it.relativeTo(folder).invariantSeparatorsPath, it.readText()) }.toList()
    private fun layer(name: String) = sources.filter { it.layer == name }.also { assertTrue(it.isNotEmpty(), name) }
    private fun none(what: String, found: List<String>) = assertEquals(emptyList(), found, what)
    private fun Source.reach(vararg layers: String) = uses.filter { use -> layers.any { ".$it." in ".$use" } }.map { "$path uses $it" }

    @Test fun `a layer uses only the ones below`() {
        none("domain", layer("domain").flatMap { it.reach("data", "state", "ui", "audio") + it.libraries.map { use -> "${it.path} uses $use" } })
        none("data", layer("data").flatMap { it.reach("state", "ui", "audio") })
        none("audio", layer("audio").flatMap { it.reach("data", "state", "ui") })
        none("state", layer("state").flatMap { it.reach("ui") })
        none("ui", layer("ui").flatMap { it.reach("data") })
    }
    @Test fun `only the interface draws`() = none("Compose", sources.filter { it.layer in listOf("data", "state", "audio") }.flatMap { s ->
        s.libraries.filter { it.startsWith("androidx.compose.") && !it.startsWith("androidx.compose.runtime.") }.map { "${s.path} uses $it" } + listOfNotNull(s.path.takeIf { "@Composable" in s.text })
    })
    @Test fun `the core knows no feature`() = none("core", sources.filter { it.home.startsWith("core.") }.flatMap { s -> s.uses.filter { it.startsWith("feature.") }.map { "${s.path} uses $it" } })
    @Test fun `features do not depend on each other in circles`() {
        val all = sources.filter { it.home.startsWith("feature.") && it.layer in listOf("domain", "data") }.groupBy { it.home.split('.')[1] }
            .mapValues { (name, own) -> own.flatMap { s -> s.uses.filter { it.startsWith("feature.") }.map { it.split('.')[1] } }.toSet() - name }
        val left = all.toMutableMap()
        while (true) { val free = left.filterValues { needs -> needs.none { it in left } }.keys; if (free.isEmpty()) break; left -= free }
        assertEquals(emptyMap(), left)
    }
    @Test fun `the whole journal is for those who build it, save it and restore it`() {
        none("Journal", sources.filter { "core.data.Journal" in it.uses }.map { it.path } - setOf("App.kt", "AppGraph.kt", "feature/settings/data/Backup.kt"))
        none("AppGraph", sources.filter { Regex("\\bAppGraph\\b") in it.text }.map { it.path } - setOf("App.kt", "AppGraph.kt", "Provide.kt", "Shell.kt"))
    }
    @Test fun `nothing changeable stands outside a class`() = none("globals", sources.flatMap { s ->
        s.text.lines().filter { Regex("^(private |internal )?(lateinit )?var ").containsMatchIn(it) && " get()" !in it || Regex("^(private |internal )?val .*= (by )?mutable\\w+\\(").containsMatchIn(it) }.map { "${s.path}: $it" }
    })
}
