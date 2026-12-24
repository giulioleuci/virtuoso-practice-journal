package com.virtuoso.practicejournal

import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.data.shiftBackup
import java.io.File

/** The README's fictitious journal with its own day moved to today, as docs/readme-screenshots/shots.py loads it. */
fun fixture(): String = shiftBackup(File("../docs/readme-screenshots/fixture.json").readText())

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
