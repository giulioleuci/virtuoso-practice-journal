package com.virtuoso.practicejournal.core.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** McLeod pitch method: the first strong peak of the normalised square difference of `input` with itself. Frequency and clarity (0-1), zeros when there is none. */
fun findPitch(input: FloatArray, sampleRate: Int): Pair<Double, Double> {
    val nsdf = autocorrelation(input); var m = 2 * nsdf[0]; val n = input.size
    for (i in nsdf.indices) { if (m <= 0) break; nsdf[i] = 2 * nsdf[i] / m; m -= input[i].toDouble().let { it * it } + input[n - 1 - i].toDouble().let { it * it } }
    // The highest point between each upward and downward crossing of zero.
    val peaks = mutableListOf<Int>(); var top = -1; var rising = false
    for (i in 1 until n - 1) {
        if (nsdf[i - 1] <= 0 && nsdf[i] > 0) { rising = true; top = i }
        else if (nsdf[i - 1] > 0 && nsdf[i] <= 0) { rising = false; if (top != -1) peaks += top }
        else if (rising && nsdf[i] > nsdf[top]) top = i
    }
    val highest = peaks.maxOfOrNull { nsdf[it] } ?: return 0.0 to 0.0
    val at = peaks.first { nsdf[it] >= 0.9 * highest }
    // A parabola through the peak and its neighbours places it between samples.
    val (a, b, c) = listOf(nsdf[at - 1], nsdf[at], nsdf[at + 1]); val shift = if (a - 2 * b + c == 0.0) 0.0 else (a - c) / (2 * (a - 2 * b + c))
    return sampleRate / (at + shift) to (b - (a - c) * shift / 4).coerceAtMost(1.0)
}

private fun autocorrelation(input: FloatArray): DoubleArray {
    var size = 1; while (size < 2 * input.size) size *= 2
    val re = DoubleArray(size).also { for (i in input.indices) it[i] = input[i].toDouble() }; val im = DoubleArray(size)
    fft(re, im)
    for (i in 0 until size) { re[i] = re[i] * re[i] + im[i] * im[i]; im[i] = 0.0 }
    fft(re, im) // the spectrum is real and even: transforming it again is the inverse, times the size
    return DoubleArray(input.size) { re[it] / size }
}
/** In-place radix-2 transform; the length is a power of two. */
private fun fft(re: DoubleArray, im: DoubleArray) {
    val n = re.size; var j = 0
    for (i in 1 until n) {
        var bit = n shr 1; while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }; j = j xor bit
        if (i < j) { re[i] = re[j].also { re[j] = re[i] }; im[i] = im[j].also { im[j] = im[i] } }
    }
    var len = 2
    while (len <= n) {
        val half = len / 2; val step = -2 * PI / len
        for (k in 0 until half) {
            val wr = cos(step * k); val wi = sin(step * k); var i = k
            while (i < n) {
                val xr = re[i + half] * wr - im[i + half] * wi; val xi = re[i + half] * wi + im[i + half] * wr
                re[i + half] = re[i] - xr; im[i + half] = im[i] - xi; re[i] += xr; im[i] += xi; i += len
            }
        }
        len *= 2
    }
}
