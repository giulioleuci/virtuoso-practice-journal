package com.virtuoso.practicejournal.core.domain

import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/** About five whole-number ticks covering `lo`..`hi`. */
fun ticks(lo: Double, hi: Double): List<Double> {
    val raw = maxOf(1.0, (hi - lo) / 4); val unit = 10.0.pow(floor(log10(raw)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * unit }.first { it >= raw && it % 1 == 0.0 }
    return generateSequence(floor(lo / step) * step) { it + step }.takeWhile { it < hi + step }.toList()
}
/** The places to name among 0..`last`, at least `apart` from each other: both ends and as many as fit evenly between, or the last alone. */
fun spread(last: Int, apart: Int): List<Int> { val gaps = last / maxOf(1, apart); return if (gaps == 0) listOf(last) else (0..gaps).map { it * last / gaps } }
