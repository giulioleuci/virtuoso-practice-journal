package com.virtuoso.practicejournal

import com.virtuoso.practicejournal.core.data.ClipStore
import com.virtuoso.practicejournal.core.data.Journal
import com.virtuoso.practicejournal.core.data.Storage
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.feature.maestro.data.Safe
import com.virtuoso.practicejournal.feature.maestro.domain.Ask
import com.virtuoso.practicejournal.feature.maestro.domain.Failure
import com.virtuoso.practicejournal.feature.maestro.domain.Reply
import com.virtuoso.practicejournal.feature.settings.data.shiftBackup
import java.io.File

/** The README's fictitious journal with its own day moved to today, as docs/readme-screenshots/shots.py loads it. */
fun fixture(): String = shiftBackup(File("../docs/readme-screenshots/fixture.json").readText(), Clock().today())

/** Small deterministic generator: the one the TypeScript app was recorded with. */
fun mulberry32(seed: Int): () -> Double {
    var a = seed
    return {
        a += 0x6d2b79f5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        (t xor (t ushr 14)).toUInt().toDouble() / 4294967296.0
    }
}

val Lang.Companion.en get() = find("en")!!
val Lang.Companion.it get() = find("it")!!
val Lang.Companion.de get() = find("de")!!

/** The app without its screens, on a journal of the test: its tables, the parts that work on them, and a clock and draws the test decides. */
class Bench(path: String = ":memory:", clips: File = File("build/none"), storage: String = ":memory:") {
    var clock: () -> Long = System::currentTimeMillis
    var random: () -> Double = mulberry32(1) // the same draws at every run
    /** What GitHub would answer. */
    var release: () -> String? = { error("No answer") }
    val journal = Journal(path)
    /** What a model would answer: no test ever reaches a provider. `asked`: the questions it got, with the key they came with. */
    var reply: suspend (Ask) -> Reply = { Reply.Failed(Failure.offline, sent = false) }
    val asked = mutableListOf<Pair<Ask, String>>()
    /** What an open catalogue would answer, and where it was asked. */
    var page: suspend (String) -> String? = { null }
    val pages = mutableListOf<String>()
    /** Whether the phone can still open what it sealed. */
    var opens = true
    /** What Maestro AI keeps, and how it seals a key. */
    val maestroStorage = Storage(":memory:")
    val safe = Safe({ it.reversed() }, { it.reversed().takeIf { opens } }, {})
    val graph = AppGraph(
        journal, ClipStore(clips), Storage(storage), Clock { clock() }, { random() }, maestroStorage, safe,
        { _, key -> { ask -> asked += ask to key; reply(ask) } }, { _, _ -> listOf("model-b", "model-a") }, { pages += it; page(it) },
    ) { release() }
    val today get() = graph.clock.today()
}
